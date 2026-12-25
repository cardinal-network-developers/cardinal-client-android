//! What the window can ask, and what is answered.

use crate::bringing::{Bringing, Import};
use look::when::Zone;
use look::{About, By, Did, Document, Does, Id, Kind, Measure, Room, Session, Tap, Type, Value};
use opens::{App, Bring, Called, Can, Do, Entry, Listed, News, Page, Place, Question, Service, Shown, Way, PROGRAMS};
use serde::{Deserialize, Serialize};
use serde_json::{json, Value as Json};
use std::collections::{HashMap, HashSet};
use std::path::PathBuf;
use std::sync::mpsc::Receiver;

/// A thing as it is found again by a window that was made anew. Its id is
/// this window's own where it was made here, and another then; so there is
/// what it is called, too, and what it stands in.
#[derive(Serialize, Deserialize)]
pub struct Mark {
    id: Id,
    kind: u64,
    title: String,
    within: Option<Box<Mark>>,
}

#[derive(Deserialize)]
pub enum Ask {
    /// Begins to talk to the service, or does so again after it had gone.
    Dial,
    /// What was told since last time; and whether the person is in the middle of something.
    Hear(bool),
    /// Asks what spaces there are now.
    Spaces,
    /// All the spaces there are, leaving the one that is open.
    Close,
    /// The space to open, by its whole id or the start of it, now or as soon
    /// as it is there; and what is said until then.
    Go(Id, String),
    /// Whether somebody is in any, by the start of their identity.
    With(String),
    /// The page of the applications comes on the screen, or the one of what is
    /// shared with somebody.
    Begin(Option<String>),
    /// What stands on it.
    Kinds,
    /// The spaces of one of them are folded away there, or no longer.
    Fold(String, bool),
    /// The page of one of them, of what is shared with somebody where there is
    /// one; and the words that are looked for.
    One(String, Option<String>, String),
    /// A new one of an application, by what the page of them knows it by, and its name.
    New(String, String),
    Share,
    /// The person is asked about leaving the open one, or deleting it: that it is gone then is said there.
    Leaving,
    /// Someone gets a copy of it, or of the one thing that is open.
    Send,
    /// Another with what is in this one now.
    Copy,
    Draw { width: i32, height: i32, bar: i32, dots: f32, text: f32, dark: bool, now: i64 },
    /// Where the phone is, and whether it writes hours up to twelve.
    Clock { zone: Zone, twelve: bool },
    /// The boxes between two heights.
    Near(i32, i32),
    Tap(Tap),
    Delete(Id),
    Undo,
    Clear,
    /// Another of the looks that come with it, by its place among them.
    Wear(usize),
    /// The one it has here is everyone's.
    WearAll,
    /// Its lists stand another way for this person, by the number of it ([`By`]).
    SortBy(u64),
    /// An order of their own begins again from the one everyone has.
    AsListed,
    Back,
    Find(String),
    Lift(Id),
    Over(i32, i32),
    Drop,
    Step(Id, i32),
    /// Whether one can go a place up, and a place down.
    Steps(Id),
    /// What stands on the sheet of a thing, or of a new one.
    Sheet(Option<Id>),
    Again { kind: u64, within: Id, text: String },
    Once(look::Again),
    /// What stands on the sheet; `sure`, that what looks like recovery words is meant to.
    Keep { thing: Option<Id>, kind: u64, within: Id, title: String, fields: Vec<(u64, String)>, now: i64, sure: bool },
    Picture(Id),
    /// It could not be shown as a picture: it is a file.
    NotAPicture(Id),
    /// A file of the phone's, with its name and its type where it is no picture.
    Put { ticket: u64, path: PathBuf, called: Option<(String, Option<String>)> },
    /// A file is wanted at a path of the window's, for another app to open.
    File(Id, PathBuf),
    /// The person is at this one, and this time round where it goes round.
    Here { thing: Id, field: u64, lap: Option<i64> },
    /// The thing that is open is begun again, with nothing in it ticked.
    Afresh,
    /// One more of the thing that is open, with nothing in it ticked.
    Another,
    /// A picture is wanted once more, as large as it is, or because it could not
    /// be had before.
    Large(Id),
    /// Pages on their way into a space.
    Import(Import),
    /// How a thing of the open space is found again later.
    Mark(Id),
    /// The thing that was marked, if it is there by now.
    Marked(Mark),
    /// Whether what somebody was typing may be kept for when they are back:
    /// not what may be their recovery words, nor an invitation.
    Keeps(String),
}

pub struct Window {
    pub way: Way,
    heard: Receiver<News>,
    service: Option<Service>,
    pub places: Vec<Place>,
    page: Page,
    /// The spaces have been told of, at least once.
    known: bool,
    can: Can,
    pub want: Option<(Id, String)>,
    /// The one the person was last asked about leaving.
    leaving: Option<Id>,
    pub open: Option<Place>,
    /// Whom what was written in it has not reached yet, in words.
    waits: String,
    /// Counts the times a space was opened.
    pub visit: u32,
    pub session: Session,
    asked: HashSet<Id>,
    /// What is known of files on their way into the space.
    putting: HashMap<u64, About>,
    zone: Zone,
    twelve: bool,
    pub bringing: Bringing,
}

impl Window {
    pub fn new(way: Way, heard: Receiver<News>) -> Window {
        Window { way, heard, service: None, places: vec![], page: Page::default(), known: false, can: Can::default(), want: None, leaving: None, open: None, waits: String::new(), visit: 0, session: Session::default(), asked: HashSet::new(), putting: HashMap::new(), zone: Zone::default(), twelve: false, bringing: Bringing::default() }
    }

    pub fn tell(&self, what: Do) {
        if let Some(s) = &self.service {
            s.ask(what);
        }
    }

    /// Sends what was done to the service, and answers what is to be said.
    fn did(&self, did: Did) -> Json {
        if let Some((n, ops)) = did.writes {
            self.tell(Do::Write(n, ops));
        }
        if let Some(sort) = did.sort {
            self.tell(Do::Sort(sort));
        }
        json!({ "said": did.said, "undo": did.undo })
    }

    pub fn ask(&mut self, ask: Ask, by: &mut Measure) -> Json {
        if matches!(&ask, Ask::Picture(file) | Ask::Large(file) if self.tried(file)) {
            return Json::Null;
        }
        let on_trial = self.bringing.trial.is_some()
            && matches!(ask, Ask::Draw { .. } | Ask::Near(..) | Ask::Tap(_) | Ask::Back | Ask::Find(_));
        if on_trial {
            self.swap();
        }
        let answer = self.asked(ask, by);
        if on_trial {
            self.swap();
        }
        answer
    }

    fn asked(&mut self, ask: Ask, by: &mut Measure) -> Json {
        let s = &mut self.session;
        match ask {
            Ask::Hear(busy) => return self.hear(busy),
            Ask::Dial => {
                self.service = Some(Service::start(self.way.clone()));
                self.asked.clear();
                if let Some((space, app)) = self.open.as_ref().and_then(|p| Some((p.id.clone(), p.app.clone()?))) {
                    self.tell(Do::Open { space, app });
                }
            }
            Ask::Spaces => self.tell(Do::Spaces),
            Ask::Close => {
                (self.open, self.want) = (None, None);
                self.tell(Do::Spaces);
                return self.start();
            }
            Ask::Go(space, until) => {
                let id: Id = space.chars().take(32).collect();
                if self.open.as_ref().is_some_and(|p| p.id == id) {
                    return Json::Null;
                }
                (self.open, self.want) = (None, Some((id, until)));
                self.tell(Do::Spaces);
                let mut said = Vec::new();
                let start = self.choose(&mut said);
                return json!({ "said": said, "open": self.open.is_some(), "start": start });
            }
            Ask::Leaving => {
                self.leaving = self.open.as_ref().map(|p| p.id.clone());
                return Json::Null;
            }
            Ask::With(who) => {
                return json!(!opens::with(&self.places, &who).is_empty());
            }
            Ask::Begin(who) => self.page = Page::begin(&self.way, who),
            Ask::Kinds => {
                let shown = if self.known { self.page.show(&self.way, &self.places) } else { Shown::default() };
                return self.shown(shown);
            }
            Ask::Fold(key, away) => self.page.fold(&self.way, &key, away),
            Ask::One(key, who, words) => {
                let Some(k) = Page::of(who).one(&self.way, &self.places, &key).filter(|_| self.known) else {
                    return Json::Null;
                };
                let mut all = named(&k);
                all["kept"] = json!(k.kept());
                all["seeks"] = json!(k.seeks());
                all["none"] = json!(k.places.is_empty());
                all["places"] = k.having(&words).iter().map(row).collect();
                return all;
            }
            Ask::New(key, name) => {
                let app = Page::of(None).one(&self.way, &self.places, &key).and_then(|k| k.starts().cloned());
                if let Some(app) = app {
                    self.tell(Do::Ask(Question::New { app, name: name.split_whitespace().collect::<Vec<_>>().join(" ") }));
                }
            }
            Ask::Copy => {
                if let Some(of) = self.open.clone() {
                    let look = s.wears().to_owned();
                    self.tell(Do::Ask(Question::Copy { of, look }));
                }
            }
            Ask::Share => {
                if let Some(p) = &self.open {
                    let q = Question::Share { space: p.id.clone(), holds: s.holds("") };
                    self.tell(Do::Ask(q));
                }
            }
            Ask::Send => {
                if let Some(p) = &self.open {
                    // the one thing that is open, or all there is
                    let thing = s.view.opened.clone().and_then(|id| Some((id.clone(), s.called(&id)?)));
                    let holds = s.holds(thing.as_ref().map_or("", |t| &t.0));
                    self.tell(Do::Ask(Question::Send { space: p.id.clone(), thing, holds }));
                }
            }
            Ask::Clock { zone, twelve } => (self.zone, self.twelve) = (zone, twelve),
            Ask::Draw { width, height, bar, dots, text, dark, now } => {
                let Some(p) = &self.open else { return Json::Null };
                (s.view.text, s.view.dark, s.view.now) = (text, dark, now);
                (s.view.zone, s.view.twelve) = (self.zone.clone(), self.twelve);
                s.dots(dots);
                (s.change, s.name) = (p.change && p.ended.is_none(), p.name.clone());
                s.view.says = p.says();
                let trouble = s.draw(Room { width, height, bar }, by);
                let Some(x) = &s.screen else { return Json::Null };
                let opened = s.view.opened.as_ref();
                let send = opened.map_or(s.holds("").is_some(), |id| s.called(id).is_some());
                let new = x.add.as_ref().and_then(|a| s.doc.kind(a.kinds[0]).filter(|_| a.kinds.len() == 1));
                let looks = p.app.as_ref().map_or(&[][..], |a| a.looks);
                return json!({
                    "said": trouble, "space": p.id, "whole": p.whole.map(|w| hex(&w)), "visit": self.visit, "name": s.name, "under": p.under(), "waits": self.waits,
                    "icon": icon(p.app.as_deref()),
                    "up": s.up().and_then(|id| s.called(&id)), "change": s.change, "undo": s.can_undo(), "opened": s.view.opened,
                    "down": x.down, "high": x.root.at.h, "paper": x.paper, "theme": x.theme, "corners": x.corners, "add": x.add,
                    "looks": looks.iter().map(|l| json!([l.0, l.1 == s.wears()])).collect::<Vec<_>>(),
                    "sorts": s.ways().iter().map(|(by, on)| json!([by.called(), on, by.number()])).collect::<Vec<_>>(), "arranged": s.arranged(),
                    "everyone": s.for_everyone(), "people": !p.with.is_empty(),
                    "new": new.map_or("Add to this".into(), |k| format!("New {}", k.name)), "finished": x.finished.len(),
                    "work": s.at_work(), "whole_of_it": s.view.opened.is_some() && s.another().is_some(), "ticked": s.at_work() && opened.is_some_and(|id| s.ticked(id) > 0),
                    "bring": opened.is_none() && p.change && p.ended.is_none() && p.app.as_ref().is_some_and(|a| opens::brings(a)),
                    "send": send, "leave": self.can.leave, "alone": s.alone() || p.ended.is_some(),
                });
            }
            Ask::Near(from, to) => {
                let keep: Vec<Id> = s.view.held.iter().map(|h| h.0.clone()).collect();
                return s.screen.as_ref().map_or(Json::Null, |x| json!(x.root.near(from - x.down, to - x.down, &keep)));
            }
            Ask::Tap(Tap::Change { thing }) => return json!({ "sheet": thing }),
            Ask::Tap(Tap::File { file }) => {
                let about = s.files.get(&file).cloned().unwrap_or_default();
                return json!({ "file": file, "called": about.called(), "media": about.media });
            }
            Ask::File(file, path) => {
                if let (Some(s), Some(p)) = (&self.service, &self.open) {
                    s.file(&p.id, &file, path);
                }
            }
            // which time round it is only the person can say
            Ask::Tap(Tap::Do { thing, field, does: Does::Here }) if s.laps(&thing).is_some() => {
                let (lap, laps) = s.laps(&thing).unwrap_or_default();
                return json!({ "lap": { "thing": thing, "field": field, "lap": lap, "laps": laps } });
            }
            Ask::Tap(Tap::Do { thing, field, does: Does::Here }) => {
                let did = s.here(&thing, field, None);
                s.view.opened = s.after(&thing);
                return self.did(did);
            }
            Ask::Here { thing, field, lap } => {
                let did = s.here(&thing, field, lap);
                s.view.opened = s.after(&thing);
                return self.did(did);
            }
            Ask::Tap(tap) => {
                let did = s.tap(&tap);
                if let (Tap::Fold { .. }, Some(p)) = (&tap, self.open.as_ref().filter(|p| !p.id.is_empty())) {
                    self.way.keep_unfolded(p, &s.view.unfolded);
                }
                return self.did(did);
            }
            Ask::Afresh => {
                if let Some(id) = s.view.opened.clone() {
                    let did = s.start_again(&id);
                    return self.did(did);
                }
            }
            Ask::Another => {
                let (Some((things, said)), Some(p)) = (s.another(), &self.open) else { return Json::Null };
                let (Some(app), space, way) = (p.app.clone(), p.id.clone(), self.way.clone()) else { return Json::Null };
                std::thread::spawn(move || {
                    let done = Bring::open(&way, app).and_then(|mut b| b.put(&space, &things, &HashMap::new(), |_, _| {}));
                    (way.tell)(News::Said(done.map_or_else(|why| why, |_| said)));
                });
            }
            Ask::Import(what) => return self.bring(what),
            Ask::Large(file) => {
                if let (Some(s), Some(p)) = (&self.service, &self.open) {
                    s.picture(&p.id, &file);
                }
            }
            Ask::Delete(id) => {
                s.view.opened.take_if(|o| *o == id);
                let did = s.delete(&id);
                return self.did(did);
            }
            Ask::Undo => {
                let did = s.undo();
                return self.did(did);
            }
            Ask::Clear => {
                let all = s.screen.as_ref().map(|x| x.finished.clone()).unwrap_or_default();
                let did = s.clear(&all);
                return self.did(did);
            }
            Ask::Wear(which) => {
                let Some((look, kept)) = self.open.as_ref().and_then(|p| self.way.pick(p, which)) else { return Json::Null };
                if s.wear(look) {
                    self.tell(Do::Wear(look.to_owned()));
                }
                return self.did(Did { said: kept.err(), ..Did::default() });
            }
            Ask::WearAll => {
                let look = s.wears().to_owned();
                self.tell(Do::Wear(look));
            }
            Ask::SortBy(n) => {
                let did = s.stand(By::from_number(n));
                return self.did(did);
            }
            Ask::AsListed => {
                let did = s.as_listed();
                return self.did(did);
            }
            Ask::Steps(id) => return json!([-1, 1].map(|by| s.steps(&id, by).is_some())),
            Ask::Back => s.view.opened = s.up(),
            Ask::Find(text) => s.view.find = text,
            Ask::Lift(id) => s.lift(&id),
            Ask::Over(x, y) => return json!(s.over(x, y)),
            Ask::Drop => {
                let did = s.drop();
                return self.did(did);
            }
            Ask::Step(id, by) => {
                let did = s.step(&id, by);
                return self.did(did);
            }
            Ask::Sheet(id) => return self.sheet(id),
            Ask::Again { kind, within, text } => return json!(s.doc.kind(kind).map(|k| s.again(k, &within, &text))),
            Ask::Once(again) => {
                let did = s.back(&again, Vec::new());
                return self.did(did);
            }
            Ask::Keep { thing, kind, within, title, fields, now, sure } => {
                let Some(k) = s.doc.kind(kind).cloned() else { return Json::Null };
                if !sure {
                    let like = |t: &str| look::like_recovery_words(t);
                    let words: Vec<Json> = fields.iter().filter(|f| like(&f.1)).map(|f| json!(f.0)).chain(like(&title).then_some(Json::Null)).collect();
                    if !words.is_empty() {
                        return json!({ "words": words });
                    }
                }
                let mut all = Vec::new();
                for (key, text) in fields {
                    match k.fields.iter().find(|f| f.key == key).map(|f| given(f.ty, text)) {
                        Some(Ok(v)) => all.push((key, v)),
                        Some(Err(why)) => return json!({ "not": why }),
                        None => {}
                    }
                }
                if !Session::enough(&k, &title, &all) {
                    return json!({ "not": "There is nothing in it yet." });
                }
                let did = match thing {
                    Some(t) => {
                        if let Some(name) = k.title() {
                            let title = title.trim();
                            all.push((name.key, (!title.is_empty()).then(|| Value::Text(title.into()))));
                        }
                        s.save(&t, all)
                    }
                    _ => s.add(&k, &within, &title, all, now),
                };
                return self.did(did);
            }
            Ask::Picture(file) => {
                if let (Some(s), Some(p)) = (&self.service, &self.open) {
                    if self.asked.insert(file.clone()) {
                        s.picture(&p.id, &file);
                    }
                }
            }
            Ask::NotAPicture(file) => return json!(s.saw(&file, false)),
            Ask::Put { ticket, path, called } => {
                let called = called.map(|(name, media)| Called { name, media });
                if let Some(c) = &called {
                    self.putting.insert(ticket, About { name: Some(c.name.clone()), media: c.media.clone(), picture: Some(false) });
                }
                self.tell(Do::Put { ticket, path, called })
            }
            Ask::Mark(id) => return json!(self.mark(&id)),
            Ask::Marked(m) => return json!(self.marked(&m)),
            Ask::Keeps(text) => return json!(keeps(&text)),
        }
        Json::Null
    }

    // ---- What the service says ----

    /// Answers what is to be said, whether to draw, and what else there is.
    fn hear(&mut self, busy: bool) -> Json {
        let (mut said, mut put, mut files, mut left, mut lost, mut here, mut start) = (Vec::new(), Vec::new(), Vec::new(), Vec::new(), false, false, None);
        let mut away = Vec::new();
        while let Ok(n) = self.heard.try_recv() {
            match n {
                News::Spaces { mut all, can, .. } => {
                    // opened a moment ago, which this may have been made before
                    let was: HashMap<&Id, u64> = self.places.iter().map(|p| (&p.id, p.at)).collect();
                    for p in &mut all {
                        p.at = p.at.max(was.get(&p.id).copied().unwrap_or_default());
                    }
                    (self.places, self.can, self.known) = (all, can, true);
                    let mut open = self.open.take();
                    // a copy opens in place of what it is of
                    if self.want.as_ref().is_some_and(|w| self.places.iter().any(|p| p.id == w.0)) {
                        open = None;
                    }
                    self.open = open.as_ref().and_then(|o| self.places.iter().find(|p| p.id == o.id).cloned());
                    if let Some(p) = open.filter(|_| self.open.is_none()) {
                        said.extend(self.lost_it(&p));
                    }
                    if self.open.is_none() {
                        start = self.choose(&mut said);
                    }
                }
                News::Named { space, name } => {
                    for p in self.places.iter_mut().chain(&mut self.open).filter(|p| p.id == space) {
                        p.name.clone_from(&name);
                    }
                }
                News::Gone { space, now } => {
                    self.places.retain(|p| p.id != space);
                    if now.is_none() {
                        left.push(space.clone());
                    }
                    match (&mut self.open, now) {
                        // the other has the same things in it, and nothing here is to move for that
                        (Some(p), Some(now)) if p.id == space => p.id = now,
                        (Some(p), None) if p.id == space => {
                            let p = p.clone();
                            self.open = None;
                            said.extend(self.lost_it(&p));
                            start = self.choose(&mut said);
                        }
                        (None, _) => start = self.choose(&mut said),
                        _ => {}
                    }
                }
                News::Members(all) => self.session.members = all,
                News::Waits(whom) => self.waits = whom,
                News::Look { look, mine } => {
                    self.session.brings(look);
                    self.session.mine = mine;
                }
                News::Sort { by, own, number } => self.session.sorts(by, own, number),
                News::Things { whole, now, gone, done, files } => {
                    self.session.told_of(files);
                    self.session.told(whole, now, gone, done);
                    self.seen();
                }
                News::Refused { write, why } if self.open.is_some() => {
                    self.session.refused(write);
                    said.push(format!("That could not be changed: {why}"));
                }
                News::Put { ticket, file } => {
                    if let (Some(about), Some(file)) = (self.putting.remove(&ticket), &file) {
                        self.session.told_of(vec![(file.clone(), about)]);
                    }
                    put.push(json!([ticket, file]));
                }
                News::File { file, path: Some(path) } => files.push(json!([path, self.session.files.get(&file).and_then(|a| a.media.clone())])),
                News::Answered { said: words, space } => {
                    said.extend(words);
                    if let Some(space) = space.filter(|_| self.open.is_none()) {
                        self.want = Some((space, String::new()));
                        start = self.choose(&mut said);
                    }
                }
                // unless the person has gone on to something else
                News::Copied { of, space, short, .. } if self.open.as_ref().is_some_and(|p| p.id == of) && self.session.view.opened.is_none() && !busy => {
                    self.want = Some((space, String::new()));
                    said.extend(short);
                }
                News::Copied { name, short, .. } => said.push([format!("“{name}” is there."), short.unwrap_or_default()].join(" ").trim().to_owned()),
                News::Said(words) => said.push(words),
                News::NoPicture { file, why } => {
                    if let Some(p) = &self.open {
                        away.push(json!([file, p.not_had(&why)]));
                    }
                }
                // the window says so itself
                News::Lost(_) => lost = true,
                News::Refused { .. } | News::Picture { .. } | News::File { .. } => {}
                n @ (News::Bringing(..) | News::Brought { .. } | News::NotBrought(_)) => {
                    said.extend(self.told(n));
                    here = true;
                }
            }
        }
        json!({ "said": said, "put": put, "files": files, "away": away, "gone": left, "lost": lost, "open": self.open.is_some(), "start": start.filter(|_| self.open.is_none()),
            "import": here.then(|| self.import()), "brought": here && self.bringing.is_over() })
    }

    /// What to say of the one that was open, which is no longer the person's to
    /// see: they left it on another device. Left here, it was said already.
    fn lost_it(&mut self, p: &Place) -> Option<String> {
        self.want = None;
        let here = self.leaving.take().is_some_and(|id| id == p.id);
        (!here).then(|| format!("“{}” is no longer among your apps.", p.name))
    }

    /// The page before one is open: whether there are any, and what is waited for.
    pub fn start(&self) -> Json {
        json!({
            "known": self.known,
            "until": self.want.as_ref().map(|w| &w.1).filter(|u| !u.is_empty()),
            "none": self.places.is_empty(),
        })
    }

    /// What stands on the page of the applications.
    fn shown(&self, s: Shown) -> Json {
        let kind = |l: &Listed| {
            let mut all = named(&l.entry);
            all["folds"] = json!(!l.entry.places.is_empty());
            all["folded"] = json!(l.folded);
            all["places"] = l.few.iter().map(row).collect();
            all["rest"] = json!(l.rest);
            all
        };
        let program = |k: &Entry| {
            let mut all = named(k);
            all["many"] = json!(k.places.len());
            all["counted"] = json!(k.counted());
            all
        };
        json!({
            "kinds": s.lines.iter().map(kind).collect::<Vec<_>>(),
            "programs": s.programs.iter().map(program).collect::<Vec<_>>(),
            "others": { "key": PROGRAMS, "name": Shown::HEADING, "says": Shown::SAYS, "folded": s.folded },
        })
    }

    /// Opens the space that is wanted, if it is there; or answers the page before one is open.
    fn choose(&mut self, said: &mut Vec<String>) -> Option<Json> {
        // an icon on the home screen may know it by what it came in place of
        match self.want.as_ref().and_then(|w| self.places.iter().find(|p| p.id == w.0 || p.was.contains(&w.0)).cloned()) {
            Some(p) if p.app.is_some() => self.enter(p),
            Some(p) if p.strange => {
                self.want = None;
                said.push(format!("Cardinal cannot show {}: what it holds is not described in a way this version can read.", p.name));
            }
            _ => {}
        }
        self.open.is_none().then(|| self.start())
    }

    fn enter(&mut self, p: Place) {
        let Some(app) = p.app.clone() else { return };
        self.session = Session::new(app.doc.clone(), app.look.clone(), self.way.picked(&p).map(str::to_owned));
        self.session.view.unfolded = self.way.unfolded(&p);
        self.asked.clear();
        self.want = None;
        self.visit += 1;
        self.tell(Do::Open { space: p.id.clone(), app });
        for x in self.places.iter_mut().filter(|x| x.id == p.id) {
            x.at = opens::now();
        }
        self.open = Some(p);
    }

    // ---- What is found again ----

    fn mark(&self, id: &str) -> Option<Mark> {
        let s = &self.session;
        let t = s.things().iter().find(|t| t.id == id)?;
        let title = s.doc.kind(t.kind).and_then(Kind::title).map(|f| t.text(f.key).to_owned()).filter(|t| keeps(t));
        Some(Mark { id: t.id.clone(), kind: t.kind, title: title.unwrap_or_default(), within: self.mark(&t.within).map(Box::new) })
    }

    /// By its id, or as the only one of its kind that is called that in the same place.
    fn marked(&self, m: &Mark) -> Option<Id> {
        let s = &self.session;
        if s.things().iter().any(|t| t.id == m.id) {
            return Some(m.id.clone());
        }
        let within = m.within.as_ref().map_or(Some(Id::new()), |w| self.marked(w))?;
        let key = s.doc.kind(m.kind)?.title()?.key;
        let mut alike = s.things().iter().filter(|t| t.kind == m.kind && t.within == within && t.text(key) == m.title);
        alike.next().filter(|_| alike.next().is_none() && !m.title.is_empty()).map(|t| t.id.clone())
    }

    // ---- The sheet ----

    fn sheet(&self, id: Option<Id>) -> Json {
        let s = &self.session;
        let was = id.and_then(|id| s.thing(&id));
        let add = s.screen.as_ref().and_then(|x| x.add.as_ref());
        let kinds = was.map_or(add.map(|a| a.kinds.clone()).unwrap_or_default(), |t| vec![t.kind]);
        let text = |key| match was.and_then(|t| t.get(key)) {
            Some(Value::Member(id) | Value::File(id)) => id.clone(),
            Some(Value::Yes(on)) => if *on { "yes" } else { "no" }.into(),
            v => v.map(Value::written).unwrap_or_default(),
        };
        // what a file that is no picture is called
        let named = |key| match was.and_then(|t| t.get(key)) {
            Some(Value::File(f)) => s.files.get(f).filter(|a| !a.is_picture()).map(|a| a.called().to_owned()),
            _ => None,
        };
        let kind = |k: &Kind| {
            let title = k.title();
            let lines: Vec<Json> = s
                .lines(k)
                .iter()
                .map(|f| json!({ "key": f.key, "name": f.name, "type": f.ty, "text": text(f.key), "groups": s.groups(k.kind, f.key), "choices": f.choices, "file": named(f.key) }))
                .collect();
            json!({
                "kind": k.kind, "name": k.name, "called": title.map(|t| &t.name), "choices": title.map(|t| &t.choices),
                "title": title.map(|t| text(t.key)).unwrap_or_default(), "lines": lines,
            })
        };
        let of = |doc: &Document, k: &u64| doc.kind(*k).map(kind);
        json!({
            "thing": was.map(|t| &t.id),
            "within": was.map(|t| t.within.clone()).or(add.map(|a| a.within.clone())),
            "kinds": kinds.iter().filter_map(|k| of(&s.doc, k)).collect::<Vec<_>>(),
            "members": s.members.iter().filter(|m| !m.left || was.is_some_and(|t| t.fields.iter().any(|(_, v)| *v == Value::Member(m.id.clone())))).collect::<Vec<_>>(),
        })
    }
}

/// A line for a space that pages may go into.
pub fn line(p: &Place) -> Json {
    json!({ "id": p.id, "name": p.name, "under": p.under(), "icon": icon(p.app.as_deref()) })
}

/// A line for a space below its application.
fn row(p: &Place) -> Json {
    json!({ "id": p.id, "name": p.name, "under": p.whose() })
}

/// An application by its name, and what a new one of it is called.
fn named(k: &Entry) -> Json {
    json!({ "key": k.key(), "name": k.name, "says": k.says, "icon": icon(k.app.as_deref()), "new": k.starts().map(|_| k.new_one()) })
}

/// What an application's icon is drawn from.
pub fn icon(app: Option<&App>) -> Json {
    let i = app.map_or(opens::Icon { fill: 0xff77767b, ink: 0xffffffff, glyph: look::GLYPH }, App::icon);
    json!({ "fill": i.fill, "ink": i.ink, "glyph": i.glyph })
}

/// So many of the recovery words in a row are not kept: with half of them, nobody is any nearer to the rest.
const MANY: usize = 13;

/// Whether something typed may be written down meanwhile.
pub fn keeps(text: &str) -> bool {
    let link = text.to_lowercase().split("cardinal:").skip(1).any(|t| t.starts_with(|c: char| !c.is_whitespace()));
    if link || look::like_recovery_words(text) {
        return false;
    }
    let (mut row, mut most) = (0, 0);
    for w in text.split(|c: char| !c.is_alphabetic()).filter(|w| !w.is_empty()) {
        // one word is among them if it would do for all of them
        row = if look::like_recovery_words(&vec![w; 24].join(" ")) { row + 1 } else { 0 };
        most = most.max(row);
    }
    most < MANY
}

fn hex(b: &[u8]) -> String {
    b.iter().map(|b| format!("{b:02x}")).collect()
}

/// What stands on a line of the sheet, as a value of its field.
fn given(ty: Type, text: String) -> Result<Option<Value>, &'static str> {
    match ty {
        _ if text.is_empty() => Ok(None),
        Type::Member => Ok(Some(Value::Member(text))),
        Type::File => Ok(Some(Value::File(text))),
        Type::Time | Type::Day => Ok(text.parse().ok().map(Value::Number)),
        Type::Boolean => Ok(Some(Value::Yes(text == "yes"))),
        _ => look::value(ty, &text),
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use look::{Size, Thing, Words};
    use std::sync::{mpsc, Arc};

    fn window() -> (mpsc::Sender<News>, Window) {
        let (news, heard) = mpsc::channel();
        let way = Way { name: "Cardinal", apps: opens::apps(), dial: Arc::new(|| Err(String::new())), tell: Arc::new(|_| {}), dir: PathBuf::new(), kept: PathBuf::new() };
        (news, Window::new(way, heard))
    }

    fn place(id: &str, name: &str) -> Place {
        Place { id: id.into(), whole: Some([7; 32]), name: name.into(), app: Some(opens::apps()[0].clone()), change: true, rename: true, ..Place::default() }
    }

    fn all(places: Vec<Place>) -> News {
        News::Spaces { all: places, yes: vec![true; 3], can: Can { leave: true, send: true } }
    }

    fn ask(w: &mut Window, a: Ask) -> Json {
        let mut by = |all: &[(&Words, Option<i32>)]| all.iter().map(|_| Size { width: 40, word: 40, height: 20, base: 15 }).collect();
        w.ask(a, &mut by)
    }

    fn draw(w: &mut Window) -> Json {
        ask(w, Ask::Draw { width: 390, height: 800, bar: 46, dots: 2.0, text: 1.0, dark: false, now: 0 })
    }

    #[test]
    fn words_are_measured_again_for_other_dots() {
        let (news, mut w) = window();
        ask(&mut w, Ask::Go("0a".into(), "Coming".into()));
        news.send(all(vec![place("0a", "Food")])).unwrap();
        w.hear(false);
        let mut asked = |dots: f32| {
            let mut n = 0;
            let mut by = |all: &[(&Words, Option<i32>)]| {
                n += all.len();
                all.iter().map(|_| Size { width: 40, word: 40, height: 20, base: 15 }).collect()
            };
            w.ask(Ask::Draw { width: 390, height: 800, bar: 46, dots, text: 1.0, dark: false, now: 0 }, &mut by);
            n
        };
        let first = asked(2.0);
        assert!(first > 0);
        assert_eq!((asked(2.0), asked(2.625), asked(2.625)), (0, first, 0));
    }

    #[test]
    fn one_that_goes_on_elsewhere_stays_open_and_one_that_is_gone_does_not() {
        let (news, mut w) = window();
        // by its whole id; and until it is there, that it is on its way
        let whole = "0a".repeat(32);
        let id = &whole[..32];
        let s = ask(&mut w, Ask::Go(whole.clone(), "Coming".into()));
        assert_eq!((&s["start"]["until"], &s["start"]["known"]), (&json!("Coming"), &json!(false)));
        news.send(all(vec![place(id, "Food"), place("0b", "Food")])).unwrap();
        assert!(w.hear(false)["start"].is_null());
        let was = draw(&mut w);
        assert_eq!((&was["space"], &was["whole"], &was["name"], &was["leave"], &was["send"]), (&json!(id), &json!("07".repeat(32)), &json!("Food"), &json!(true), &json!(false)));

        news.send(News::Named { space: id.into(), name: "Suppers".into() }).unwrap();
        news.send(News::Gone { space: id.into(), now: Some("0c".into()) }).unwrap();
        news.send(all(vec![place("0b", "Food"), place("0c", "Suppers")])).unwrap();
        let h = w.hear(false);
        assert_eq!((&h["said"], &h["start"]), (&json!([]), &Json::Null));
        let now = draw(&mut w);
        assert_eq!((&now["space"], &now["name"], &now["visit"]), (&json!("0c"), &json!("Suppers"), &was["visit"]));

        news.send(News::Gone { space: "0c".into(), now: None }).unwrap();
        let h = w.hear(false);
        assert_eq!((&h["said"], &h["start"]["known"]), (&json!(["“Suppers” is no longer among your apps."]), &json!(true)));
        ask(&mut w, Ask::Begin(None));
        let kinds = ask(&mut w, Ask::Kinds);
        let first = &kinds["kinds"][0];
        let key = first["key"].as_str().unwrap();
        assert_eq!((&first["name"], &first["places"], &first["rest"]), (&json!("Shopping list"), &json!([{ "id": "0b", "name": "Food", "under": "Only you" }]), &Json::Null));
        let own = ask(&mut w, Ask::One(key.into(), None, "foo".into()));
        assert_eq!((&own["places"], &own["seeks"], &own["new"]), (&first["places"], &json!(false), &json!("New: Shopping list")));
        // nobody else is in it
        assert_eq!(ask(&mut w, Ask::With("0e".into())), json!(false));
        assert_eq!(ask(&mut w, Ask::One(key.into(), Some("0e".into()), String::new())), Json::Null);

        ask(&mut w, Ask::Go("0b".into(), String::new()));
        ask(&mut w, Ask::Leaving);
        news.send(News::Gone { space: "0b".into(), now: None }).unwrap();
        let h = w.hear(false);
        assert_eq!((&h["said"], &h["open"]), (&json!([]), &json!(false)));
    }

    #[test]
    fn one_nothing_describes_is_said_so_and_not_waited_for() {
        let (news, mut w) = window();
        ask(&mut w, Ask::Go("0a".into(), "Coming".into()));
        news.send(all(vec![Place { app: None, strange: true, ..place("0a", "Odd") }])).unwrap();
        let h = w.hear(false);
        assert!(h["said"][0].as_str().unwrap().starts_with("Cardinal cannot show Odd"));
        assert!(h["start"]["until"].is_null());
    }

    #[test]
    fn what_was_marked_is_found_again_under_another_id() {
        let app = opens::apps().into_iter().find(|a| a.doc.name == "Recipes").unwrap();
        let open = |things: &[(&str, u64, &str, &str)]| {
            let (news, mut w) = window();
            ask(&mut w, Ask::Go("0a".into(), String::new()));
            news.send(all(vec![Place { app: Some(app.clone()), ..place("0a", "Suppers") }])).unwrap();
            let now = things.iter().map(|(id, kind, within, title)| {
                Thing { id: (*id).into(), kind: *kind, within: (*within).into(), by: Id::new(), time: 0, fields: vec![(1, Value::Text((*title).into()))] }
            });
            news.send(News::Things { whole: true, now: now.collect(), gone: vec![], files: vec![], done: None }).unwrap();
            w.hear(false);
            w
        };
        let mut was = open(&[("m1", 1, "", "Soup"), ("m2", 2, "m1", "Basil"), ("m3", 2, "m1", "Salt"), ("m4", 1, "", "Stew"), ("m5", 2, "m4", "Basil")]);
        let found = |mark: &Json, things: &[(&str, u64, &str, &str)]| {
            let mark = serde_json::from_value(mark.clone()).unwrap();
            ask(&mut open(things), Ask::Marked(mark))
        };
        let basil = ask(&mut was, Ask::Mark("m2".into()));
        let anew = [("s1", 1, "", "Soup"), ("s2", 2, "s1", "Basil"), ("s4", 1, "", "Stew"), ("s5", 2, "s4", "Basil")];
        assert_eq!(found(&basil, &anew), json!("s2"));
        // under its own id it is it whatever it is called now
        assert_eq!(found(&basil, &[("m1", 1, "", "Broth"), ("m2", 2, "m1", "Thyme")]), json!("m2"));
        // not there yet, or not to be told from another
        assert_eq!(found(&basil, &anew[..1]), Json::Null);
        assert_eq!(found(&basil, &[("s1", 1, "", "Soup"), ("s2", 2, "s1", "Basil"), ("s3", 2, "s1", "Basil")]), Json::Null);
        assert_eq!(ask(&mut was, Ask::Mark("none".into())), Json::Null);
    }

    #[test]
    fn what_was_brought_in_is_open_whatever_was() {
        let there = |id: &str, title: &str| Thing { id: id.into(), kind: 1, within: Id::new(), by: Id::new(), time: 0, fields: vec![(1, Value::Text(title.into()))] };
        let things = |now: Vec<Thing>, whole| News::Things { whole, now, gone: vec![], files: vec![], done: None };
        let brought = || News::Brought { space: "0a".into(), top: vec!["m2".into()] };
        // while the list is open; and from the page of them all
        for open in [true, false] {
            let (news, mut w) = window();
            ask(&mut w, Ask::Go("0a".into(), String::new()));
            news.send(all(vec![place("0a", "Suppers")])).unwrap();
            news.send(things(vec![there("m1", "Soup")], true)).unwrap();
            w.hear(false);
            if !open {
                ask(&mut w, Ask::Close);
                // the service still tells of it
                news.send(things(vec![there("m1", "Soup"), there("m2", "Stew")], true)).unwrap();
                news.send(brought()).unwrap();
                w.hear(false);
                news.send(all(vec![place("0a", "Suppers")])).unwrap();
                w.hear(false);
                draw(&mut w);
            } else {
                news.send(brought()).unwrap();
                w.hear(false);
                draw(&mut w);
            }
            news.send(things(vec![there("m1", "Soup"), there("m2", "Stew")], true)).unwrap();
            w.hear(false);
            assert_eq!(draw(&mut w)["opened"], json!("m2"), "{open}");
        }
    }

    #[test]
    fn neither_recovery_words_nor_an_invitation_are_kept() {
        for text in [
            "", "Milk, bread and a dozen eggs", "On cardinal: how is it?", "butter rice salt sugar orange lemon coffee cheese",
            "Cream the butter and sugar until pale, beat in the eggs one at a time, then fold in the flour, salt and orange zest",
        ] {
            assert!(keeps(text), "{text}");
        }
        let words = "abandon ability able about above absent absorb abstract absurd abuse access accident account accuse achieve acid acoustic acquire across act action actor actress actual";
        let some = |n: usize| words.split(' ').take(n).collect::<Vec<_>>();
        assert!(keeps(&some(12).join(" ")));
        assert!(!keeps(&some(13).join(" ")));
        assert!(!keeps(&format!("Mine: 1. {}", some(20).join(",\n2) "))));
        assert!(!keeps(&words.replace("acoustic", "acustic").to_uppercase()));
        assert!(!keeps("Use this: CARDINAL:abc123"));
    }

    #[test]
    fn recovery_words_are_asked_about_and_not_said_back() {
        let (news, mut w) = window();
        ask(&mut w, Ask::Go("0a".into(), String::new()));
        news.send(all(vec![place("0a", "Food")])).unwrap();
        w.hear(false);
        draw(&mut w);
        let kind = w.session.doc.kinds[0].kind;
        let words = ["abandon"; 24].join(" ");
        let mut keep = |title: &str, sure| ask(&mut w, Ask::Keep { thing: None, kind, within: String::new(), title: title.into(), fields: vec![], now: 0, sure });
        assert_eq!(keep(&words, false), json!({ "words": [null] }));
        assert!(keep(&words, true)["words"].is_null());
        assert!(keep("Milk", false)["words"].is_null());
    }

    /// Things of a made-up kind with a day, a choice, a yes and a paper.
    #[test]
    fn a_sheet_asks_for_each_kind_of_field_and_keeps_what_is_said() {
        let (news, mut w) = window();
        ask(&mut w, Ask::Go("0a".into(), String::new()));
        news.send(all(vec![place("0a", "Food")])).unwrap();
        w.hear(false);
        let field = |key, name: &str, ty, choices: &[&str]| look::Field { key, name: name.into(), ty, list: false, choices: choices.iter().map(|c| c.to_string()).collect() };
        w.session.doc.kinds = vec![Kind {
            kind: 1,
            name: "bill".into(),
            within: vec![0],
            fields: vec![field(1, "due", Type::Day, &[]), field(2, "how", Type::Text, &["Card", "Cash"]), field(3, "paid", Type::Boolean, &[]), field(4, "paper", Type::File, &[])],
        }];
        let mut keep = |title: &str, fields: &[(u64, &str)]| {
            let fields = fields.iter().map(|(k, v)| (*k, v.to_string())).collect();
            ask(&mut w, Ask::Keep { thing: None, kind: 1, within: String::new(), title: title.into(), fields, now: 5, sure: false })
        };
        assert!(keep("", &[(1, "soon")])["not"].is_string());
        assert!(keep("Card", &[(1, "0"), (3, "yes"), (4, "0f")])["not"].is_null());
        let id = w.session.things().last().unwrap().id.clone();
        news.send(News::Things { whole: false, now: vec![], gone: vec![], done: None, files: vec![("0f".into(), About { name: Some("bill.pdf".into()), media: Some("application/pdf".into()), picture: None })] }).unwrap();
        w.hear(false);
        let s = ask(&mut w, Ask::Sheet(Some(id)));
        let k = &s["kinds"][0];
        // what it is called is one of two
        assert_eq!((&k["called"], &k["choices"], &k["title"]), (&json!("how"), &json!(["Card", "Cash"]), &json!("Card")));
        let says = |i: usize| (k["lines"][i]["type"].as_str().unwrap(), k["lines"][i]["text"].as_str().unwrap());
        assert_eq!([says(0), says(1), says(2)], [("day", "0"), ("boolean", "yes"), ("file", "0f")]);
        assert_eq!(k["lines"][2]["file"], json!("bill.pdf"));
    }
}
