//! Pages on their way into a space, as the window asks for them: the text to
//! give an AI, the pages, its answer, and how it will look (`opens::Desk`).

use super::window::{keeps, line, Window};
use look::{Id, Session};
use opens::{App, Desk, Do, Goal, News, Place};
use serde::Deserialize;
use serde_json::{json, Value as Json};
use std::path::PathBuf;
use std::sync::Arc;

#[derive(Deserialize)]
pub enum Import {
    /// How it stands.
    Look,
    /// Begins one for the space that is open, or goes on with one for the same application.
    Begin,
    /// Into this space, or into a new one of this name.
    To(Option<Id>, String),
    /// What the AI should know.
    Say(String),
    /// The text to give an AI.
    Text,
    /// One more page, in a file that is taken.
    Page(PathBuf),
    NoPages,
    /// What an AI answered, and when.
    Given(String, i64),
    /// What another app sent here: an answer, or none.
    Sent(String, i64),
    /// An archive an AI made: answers where the pictures in it are.
    Package(PathBuf, i64),
    /// The pictures in it are made anew.
    Settled(i64),
    /// How it will look, in place of what is on the screen; or no longer.
    Trial(bool),
    Keep,
    Leave,
}

/// What is under way, beside what is open.
#[derive(Default)]
pub struct Bringing {
    desk: Option<Desk>,
    looked: bool,
    /// So much of it is in its space, of so much.
    done: Option<(usize, usize)>,
    /// It on trial, beside what is open: or, while a thing is asked of it,
    /// what is open beside it ([`Window::swap`]).
    pub trial: Option<(Option<Place>, Session)>,
    /// What just came, to open once it is seen there.
    pub then: Option<Id>,
}

impl Bringing {
    /// It is all in its space, and there is no more of it here.
    pub fn is_over(&self) -> bool {
        self.desk.is_none()
    }
}

impl Window {
    fn dir(&self) -> PathBuf {
        self.way.kept.with_file_name("import")
    }

    pub fn bring(&mut self, what: Import) -> Json {
        if !std::mem::replace(&mut self.bringing.looked, true) {
            self.bringing.desk = Desk::left(&self.dir(), &self.way.apps, 0);
        }
        match self.brought(what) {
            Ok(answer) => answer,
            Err(why) => json!({ "not": why }),
        }
    }

    fn brought(&mut self, what: Import) -> Result<Json, String> {
        match what {
            Import::Begin => {
                let Some((p, app)) = self.open.as_ref().and_then(|p| Some((p, p.app.clone()?))) else { return Ok(Json::Null) };
                // one under way for the same is gone on with
                if !self.bringing.desk.as_ref().is_some_and(|d| d.fits(p)) {
                    let goal = Goal { space: Some(p.id.clone()), new: false, name: p.name.clone() };
                    self.bringing.desk = Some(Desk::begin(&self.dir(), app, goal)?);
                }
            }
            Import::Sent(text, now) => {
                let waits = self.bringing.desk.as_ref().is_some_and(|d| d.takes(&text));
                if !waits {
                    match Desk::for_answer(&self.dir(), &self.way.apps, &self.places, &text) {
                        Some(d) => self.bringing.desk = Some(d),
                        None => return Err("There is nothing in that which can be brought in.".into()),
                    }
                }
                return self.brought(Import::Given(text, now));
            }
            Import::Leave => {
                self.preview(false);
                if let Some(d) = self.bringing.desk.take() {
                    d.done();
                }
            }
            Import::Trial(on) => {
                self.preview(on);
                let start = self.open.is_none() && !on;
                return Ok(json!({ "start": start.then(|| self.start()) }));
            }
            _ => {}
        }
        let Some(d) = &mut self.bringing.desk else { return Ok(Json::Null) };
        match what {
            Import::To(space, name) => d.aim(Goal { new: space.is_none(), space, name })?,
            // it is in a file from here on, and in the text for an AI
            Import::Say(note) => d.say(if keeps(&note) { &note } else { "" })?,
            Import::Text => return Ok(json!(d.question())),
            Import::Page(at) => d.add_page(&at)?,
            Import::NoPages => d.no_pages(),
            Import::Given(text, now) => d.given(&text, now)?,
            Import::Package(at, now) => {
                let bytes = std::fs::read(&at).map_err(|e| e.to_string())?;
                return Ok(json!(d.package(&bytes, now)?));
            }
            Import::Settled(now) => d.settled(now),
            Import::Keep if d.ready() && self.bringing.done.is_none() => {
                d.aim(d.settle(&self.places))?;
                d.put(&self.way);
                self.bringing.done = Some((0, 0));
            }
            _ => {}
        }
        Ok(self.import())
    }

    /// How it stands, or nothing where there is none.
    pub fn import(&self) -> Json {
        let Some(d) = &self.bringing.desk else { return Json::Null };
        let to = d.settle(&self.places);
        let came = d.came.as_ref().map(|c| {
            json!({
                "summary": c.answer.summary(&c.laid), "repeats": c.answer.repeats(), "unsure": c.answer.unsure, "passed": c.answer.passed_over,
                "odd": c.answer.odd, "missing": c.laid.missing, "again": c.answer.look_again(), "go_on": c.answer.go_on,
            })
        });
        json!({
            "app": d.app.doc.name, "icon": super::window::icon(Some(&d.app)), "to": to.space, "name": to.name,
            "fits": self.places.iter().filter(|p| d.fits(p)).map(line).collect::<Vec<_>>(),
            "note": d.note, "pages": (1..=d.pages).map(|n| d.page(n)).collect::<Vec<_>>(), "source": d.source(), "most": opens::MOST_PAGES,
            "came": came, "wrong": d.wrong.as_ref().map(|w| json!({ "why": w.why, "mend": w.mend })), "ready": d.ready(), "half": d.half,
            "done": self.bringing.done,
        })
    }

    /// Has what came on the screen, as a space of its own that nothing is done to.
    fn preview(&mut self, on: bool) {
        self.visit += 1;
        self.bringing.trial = None;
        let Some(d) = self.bringing.desk.as_ref().filter(|_| on) else { return };
        let to = d.settle(&self.places);
        let there = self.places.iter().find(|p| Some(&p.id) == to.space.as_ref());
        let open = self.open.as_ref().is_some_and(|p| Some(&p.id) == to.space.as_ref());
        // in the look it has there
        let look = match open {
            true => Some(self.session.wears().to_owned()),
            false => there.and_then(|p| self.way.picked(p)).map(str::to_owned),
        };
        let Some(session) = d.trial(look) else { return };
        let place = Place {
            id: Id::new(),
            whole: None,
            name: to.name,
            app: Some(Arc::<App>::clone(&d.app)),
            strange: false,
            change: false,
            rename: false,
            ended: None,
            with: Vec::new(),
            who: Vec::new(),
            was: Vec::new(),
            at: 0,
            bare: false,
        };
        self.bringing.trial = Some((Some(place), session));
    }

    /// While it is looked at, what is drawn, tapped and turned is that, and
    /// what the service says is still of the space behind it.
    pub fn swap(&mut self) {
        if let Some((place, session)) = &mut self.bringing.trial {
            std::mem::swap(place, &mut self.open);
            std::mem::swap(session, &mut self.session);
        }
    }

    /// A picture of what is tried on: from its file, and not from the service.
    pub fn tried(&self, file: &str) -> bool {
        let Some(at) = self.bringing.trial.as_ref().and(self.bringing.desk.as_ref()).and_then(|d| d.file(file)) else { return false };
        let (tell, file) = (self.way.tell.clone(), file.to_owned());
        std::thread::spawn(move || {
            if let Ok(bytes) = std::fs::read(at) {
                tell(News::Picture { file, bytes });
            }
        });
        true
    }

    /// What the service said of it. Answers what is to be said.
    pub fn told(&mut self, n: News) -> Option<String> {
        match n {
            News::Bringing(done, many) => self.bringing.done = Some((done, many)),
            News::NotBrought(why) => {
                self.bringing.done = None;
                return Some(why);
            }
            News::Brought { space, top } => {
                let b = &mut self.bringing;
                (b.done, b.trial) = (None, None);
                if let Some(d) = b.desk.take() {
                    d.done();
                }
                b.then = Some(top).filter(|t| t.len() == 1).and_then(|mut t| t.pop());
                if self.open.as_ref().is_none_or(|p| p.id != space) {
                    (self.open, self.want) = (None, Some((space, String::new())));
                    self.tell(Do::Spaces);
                }
                self.seen();
            }
            _ => {}
        }
        None
    }

    /// Opens what was just brought in, once it is there: it may be read before
    /// it is said to be all in, and after. Not in one that was closed: that is
    /// told of still, and is made anew when it opens.
    pub fn seen(&mut self) {
        if self.open.is_none() {
            return;
        }
        if let Some(id) = self.bringing.then.take_if(|id| self.session.thing(id).is_some()) {
            self.session.view.opened = Some(id);
        }
    }
}
