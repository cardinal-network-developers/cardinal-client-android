//! The Android window's way to the applications Cardinal opens itself (D372).
//! The window asks one thing at a time, as JSON, on its main thread; what
//! comes back is JSON too, and its numbers are final. The other way there
//! are three calls: how large some words are, a picture, and that there is
//! something to hear.

mod bringing;
mod window;

use jni::objects::{GlobalRef, JClass, JObject, JString, JValue};
use jni::sys::{jlong, jstring};
use jni::{JNIEnv, JavaVM};
use look::{Size, Words};
use opens::{News, Res, Way};
use std::path::PathBuf;
use std::sync::Arc;
use window::{Ask, Window};

/// The object of the window's that is called.
struct Host {
    vm: JavaVM,
    it: GlobalRef,
}

impl Host {
    /// Calls it on a thread of the service's. What it throws is the answer.
    fn with<T>(&self, f: impl FnOnce(&mut JNIEnv, &JObject) -> jni::errors::Result<T>) -> Res<T> {
        let mut env = self.vm.attach_current_thread().map_err(|e| e.to_string())?;
        f(&mut env, self.it.as_obj()).map_err(|e| thrown(&mut env).unwrap_or(e.to_string()))
    }

    fn picture(&self, file: &str, bytes: &[u8]) {
        let _ = self.with(|env, it| {
            let (file, bytes) = (env.new_string(file)?, env.byte_array_from_slice(bytes)?);
            env.call_method(it, "picture", "(Ljava/lang/String;[B)V", &[JValue::Object(&file), JValue::Object(&bytes)])?.v()
        });
    }
}

fn thrown(env: &mut JNIEnv) -> Option<String> {
    let e = env.exception_occurred().ok().filter(|e| !e.is_null())?;
    env.exception_clear().ok()?;
    let words = env.call_method(&e, "getMessage", "()Ljava/lang/String;", &[]).ok()?.l().ok()?;
    env.get_string(&JString::from(words)).ok().map(Into::into)
}

/// How large the words are in the window's fonts: four numbers for each.
fn sizes(env: &mut JNIEnv, it: &JObject, words: &[(&Words, Option<i32>)]) -> Vec<Size> {
    let mut ask = || -> Option<Vec<i32>> {
        let all = env.new_string(serde_json::to_string(words).ok()?).ok()?;
        let got = env.call_method(it, "measure", "(Ljava/lang/String;)[I", &[JValue::Object(&all)]).ok()?.l().ok()?;
        let mut out = vec![0; words.len() * 4];
        env.get_int_array_region(jni::objects::JIntArray::from(got), 0, &mut out).ok()?;
        Some(out)
    };
    // what went wrong is thrown in the window, once this has returned
    let got = ask().unwrap_or_default();
    got.chunks(4).map(|s| Size { width: s[0], word: s[1], height: s[2], base: s[3] }).collect()
}

/// A new window at the service's `socket`, for as long as the program runs.
/// Files are in `dir` for a moment on their way, and `kept` has the looks
/// picked on this phone.
#[no_mangle]
extern "system" fn Java_network_cardinal_client_look_Look_start(mut env: JNIEnv, _: JClass, it: JObject, socket: JString, dir: JString, kept: JString) -> jlong {
    let mut path = |d| PathBuf::from(String::from(env.get_string(d).expect("a path")));
    let (socket, dir, kept) = (path(&socket), path(&dir), path(&kept));
    let tell = Host { vm: env.get_java_vm().expect("a machine"), it: env.new_global_ref(&it).expect("an object") };
    let (send, heard) = std::sync::mpsc::channel();
    let way = Way {
        name: "Cardinal",
        apps: opens::apps(),
        dial: Arc::new(move || opens::own(&socket)),
        tell: Arc::new(move |n| match n {
            News::Picture { file, bytes } => tell.picture(&file, &bytes),
            n => {
                let _ = send.send(n);
                let _ = tell.with(|env, it| env.call_method(it, "heard", "()V", &[])?.v());
            }
        }),
        dir,
        kept,
    };
    Box::into_raw(Box::new(Window::new(way, heard))) as jlong
}

#[no_mangle]
extern "system" fn Java_network_cardinal_client_look_Look_ask(mut env: JNIEnv, _: JClass, window: jlong, it: JObject, what: JString) -> jstring {
    // SAFETY: from `start`, never freed, and used on the main thread only.
    let window = unsafe { &mut *(window as *mut Window) };
    let what: String = env.get_string(&what).map(Into::into).unwrap_or_default();
    let answer = match serde_json::from_str::<Ask>(&what) {
        Ok(ask) => window.ask(ask, &mut |words| sizes(&mut env, &it, words)),
        Err(e) => {
            // not what was asked, which may hold what a person typed
            let _ = env.throw_new("java/lang/IllegalArgumentException", format!("line {} column {}", e.line(), e.column()));
            return std::ptr::null_mut();
        }
    };
    env.new_string(answer.to_string()).map_or(std::ptr::null_mut(), |s| s.into_raw())
}
