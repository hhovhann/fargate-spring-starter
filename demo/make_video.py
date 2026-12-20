#!/usr/bin/env python3
"""Records the video. The voice says specs/phase-11-demo/script.md, and every sentence is checked against the screen.

Run:      caffeinate -i uv run --project demo python demo/make_video.py
Dry run:  DEMO_FAST=1 DEMO_SHOTS=target/shots uv run --project demo python demo/make_video.py
Needs Docker, ffmpeg, the ports of the demo (stop it first), and the Kokoro files in private/voice. The long runs are done before, by demo/real.sh.
"""
import json
import os
import pathlib
import re
import shutil
import socket
import subprocess
import sys
import tempfile
import threading
import time
import urllib.error
import urllib.request

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import recorder as rec  # noqa: E402
from playwright.sync_api import sync_playwright  # noqa: E402

ROOT = rec.ROOT
STAGE = (ROOT / "demo/stage.html").as_uri()
REAL = ROOT / "demo/real"
APP, PAGE = "http://localhost:8080", "http://localhost:3000/d/flow?kiosk"
GITHUB = "https://github.com/hhovhann/fargate-spring-starter"
IDS = ["hello", "agenda", "problem", "ways", "solution", "stack", "start", "circle", "payment", "kiosk", "twice", "crash", "away", "idea", "code", "pipeline",
       "bad", "checkers", "release", "aws", "load", "honest", "next", "bye"]
AGENDA = [["The problem", "two kinds of hotels, one payment"], ["The solution", "one small app in the middle"], ["See it run", "also when things go wrong"],
          ["From an idea to a release", "one change, step by step"], ["On AWS", "how it would run there"], ["What is real", "and what could come next"]]
CHECKS = ["Build", "Tests", "Security", "Infrastructure", "Image", "End to end"]
CHANGE = "card-details"  # the branch of the change that the video follows
SHOWN = os.environ.get("DEMO_BRANCH", "main")  # where its files are opened on GitHub. Another branch only for a dry run
COMPOSE = ["docker", "compose", "-p", "starter-video", "--profile", "monitoring"]  # its own name: a demo that is running stays untouched
PORTS = [3000, 3306, 8080, 9090]
SCENES = ["opening", "explain", "start", "circle", "pay", "old", "twice", "crash", "away", "change", "pipeline", "bad", "checkers", "release", "aws", "load", "end"]
ONLY = os.environ.get("DEMO_ONLY", "").split()  # some scenes only, to try a change. Never for the real video
NEEDS_APP = not ONLY or bool(set(ONLY) & {"start", "circle", "pay", "old", "twice", "away"})


# ---------------------------------------------------------------- what is said, and the real numbers in it
def real(name):
    return (REAL / name).read_text(encoding="utf-8")


def crash_runs():
    found = re.findall(r"^(before|after)\n.*\n\s+Opera sent (\d+) bookings\. Missing: (\d+)\. Doubled: (\d+)", real("crash.txt"), re.M)
    return {name: (int(sent), int(missing), int(doubled)) for name, sent, missing, doubled in found}


def bad_changes():
    text = re.sub(r"\x1b\[[0-9;]*m", "", real("bad-changes.txt"))
    assert "NOT STOPPED" not in text and "another reason" not in text, "a bad change got through"
    return re.findall(r"^[\w-]+: somebody (.+)\n\s+stopped by '(\w+)'", text, re.M)


def wrong_password():
    """What scripts/kiosk.sh wrote when the app did not know the password of the old Opera."""
    right, wrong = real("kiosk.txt").split("wrong password\n")
    assert "On the guest's bill: 1" in right and "On the guest's bill: 0" in wrong and "NOT AS EXPECTED" not in right + wrong, "the kiosk test says something else"
    return [line.strip() for line in wrong.splitlines() if "OUT" in line or "bill" in line]


def tests():
    return int(re.search(r"Tests run: (\d+), Failures: 0, Errors: 0", real("tests.txt")).group(1))


def script():
    """The sentences by chapter. A number in bold is proved by the real output, or there is no video."""
    runs, bad, load = crash_runs(), bad_changes(), real("load.txt")
    (sent, missing, _), (_, missing_now, doubled_now) = runs["before"], runs["after"]
    assert missing > 0 and missing_now == 0 and doubled_now == 0, f"the crash test says something else: {runs}"
    assert len(bad) == 22, f"the script says twenty-two bad changes, there are {len(bad)}"
    assert "2000 payments, every fifth one sent twice, to 6 copies" in load and "All checks passed" in load, "the load test says something else"
    assert tests() > 200, f"the script says more than two hundred tests, there are {tests()}"
    rows = [[c.strip() for c in line.split("|")] for line in (ROOT / "specs/phase-11-demo/script.md").read_text(encoding="utf-8").splitlines()]
    rows = [r for r in rows if len(r) > 7 and r[1].isdigit()]
    assert len(rows) == len(IDS), "the script and the scenes have a different number of chapters"
    said = {}
    for cid, row in zip(IDS, rows):
        text, found = re.subn(r"\*\*\d+ of \d+\*\*", f"{missing} of {sent}", row[4])
        assert found == (cid == "crash"), f"the number of lost bookings belongs into the chapter about the crash, and only there: {cid}"
        text = text.replace("**", "")
        said[cid] = (int(row[2]), row[3], re.split(r"(?<=[.?!])\s+", text))
    return said


# ---------------------------------------------------------------- the running app
class Console:
    """The real lines of one part of the demo, as they come: by default the messages of the app."""

    def __init__(self, service="app", pattern=r"(IN   |OUT  |AUDIT (?:accepted|refused)).*"):
        self.lines, self.pattern = [], re.compile(pattern)
        self.process = subprocess.Popen(COMPOSE + ["logs", "-f", "--no-log-prefix", service], cwd=ROOT, stdout=subprocess.PIPE, text=True)
        threading.Thread(target=self.read, daemon=True).start()

    def read(self):
        for line in self.process.stdout:
            found = self.pattern.search(line)
            if found:
                self.lines.append(found.group(0).rstrip())

    def count(self, *words):
        return sum(all(w in line for w in words) for line in self.lines)


def call(method, path, key, body=None):
    request = urllib.request.Request(APP + path, method=method, data=json.dumps(body).encode() if body else None,
                                     headers={"X-Api-Key": key, "Content-Type": "application/json"})
    try:
        return urllib.request.urlopen(request, timeout=10).status
    except urllib.error.HTTPError as e:
        return e.code


def payment(number, reservation, hotel="DEMO1"):
    return {"transactionId": number, "hotel": hotel, "reservation": reservation, "amount": 120.00, "currency": "EUR",
            "card": {"type": "VISA", "lastFour": "1234", "approvalCode": "A12345"}}


def wait_for(what, seconds=240):
    end = time.monotonic() + seconds
    while not what():
        assert time.monotonic() < end, "gave up waiting"
        rec.pump()
        time.sleep(0.3)


def alive(url):
    try:
        return urllib.request.urlopen(url, timeout=3).status == 200
    except OSError:
        return False


def ringing():
    with urllib.request.urlopen("http://localhost:9090/api/v1/alerts", timeout=5) as answer:
        return [a["labels"]["alertname"] for a in json.load(answer)["data"]["alerts"] if a["state"] == "firing"]


def compose(*arguments):
    subprocess.run(COMPOSE + list(arguments), cwd=ROOT, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def start_app():
    """Starts everything. Not beside a running demo: we would show and later delete its messages."""
    taken = [port for port in PORTS if socket.socket().connect_ex(("127.0.0.1", port)) == 0]
    if taken:
        raise SystemExit(f"Stop the demo first: these ports are in use: {taken}")
    compose("up", "-d", "--build", "--quiet-pull")


# ---------------------------------------------------------------- the story
class Story:
    def __init__(self, page, clips, said, texts):
        self.pg, self.clips, self.said, self.texts, self.console = page, clips, said, texts, Console()
        self.payment_system = Console("fake-opera", r"fake payment system: (link|R-).*")

    def title(self, cid):
        part, title, sentences = self.said[cid]
        if part:
            rec.chapter(part, len(AGENDA), f"{AGENDA[part - 1][0]} · {title}")
        return sentences

    def tell(self, cid, *actions):
        """Says the sentences of a chapter one by one. An action runs while its sentence is spoken. As a pair, the first runs before it."""
        sentences = self.title(cid)
        assert len(actions) == len(sentences), f"{cid} has {len(sentences)} sentences and {len(actions)} actions"
        for n, action in enumerate(actions):
            before, during = action if isinstance(action, tuple) else (None, action)
            if before:
                before()
            end = rec.say(self.clips, self.texts, f"{cid}-{n}")
            if during:
                during()
            rec.until(end, pad=0.25)
        rec.nap(0.7)

    def part(self, number):
        """The agenda comes back before each part."""
        def show():
            self.stage("agenda")
            self.do("agenda", AGENDA)
            self.do("part", number)
        return show

    def open(self, url, ready=None):
        self.pg.goto(url, wait_until="domcontentloaded", timeout=60000)
        if ready:
            self.pg.get_by_text(ready).first.wait_for(timeout=30000)
        rec.R.shown = None
        rec.pump()

    def stage(self, section, live=None):
        if not self.pg.url.startswith("file:"):
            self.open(STAGE)
        self.do("show", section, live)
        rec.R.shown = None
        rec.pump()

    def do(self, method, *arguments):
        self.pg.evaluate("([m, a]) => window.stage[m](...a)", [method, list(arguments)])

    def on(self, *names):
        return lambda: self.do("on", *names)

    def sees(self, text, where="body"):
        return lambda: rec.expect(self.pg, where, text)

    def note(self, title="", lines=()):
        rec.overlay(self.pg, "note", title, list(lines))

    def line(self, box, text, kind=None):
        self.do("line", box, text, kind or ("in" if text.startswith("IN") else "out" if text.startswith("OUT") else "bad" if "refused" in text else "plain"))

    # the opening, the problem and the solution: cards and drawings
    def opening(self):
        self.stage("hello")
        self.tell("hello", None, None, None, self.on(2), self.on(1))
        point = lambda n: lambda: self.do("point", n)
        self.tell("agenda", (lambda: (self.stage("agenda"), self.do("agenda", AGENDA)), None), *[point(n) for n in range(1, 7)])

    def explain(self):
        blue, green = "#7dd3fc", "#86efac"
        go = lambda *way: self.do("travel", *way)
        self.tell("problem", (self.part(1), None), (lambda: self.stage("map"), None), None, None, None, self.sees("?"))
        self.tell("ways", None, lambda: (self.do("on", "line"), go("w1", blue, "booking")), lambda: (self.do("on", "calls"), go("w2", blue, "booking")),
                  lambda: (self.do("on", "asks"), go("w3", blue, "booking", True)), self.on("secure"), lambda: (self.do("on", "two"), go("w3", green, "payment")), self.on("never"))
        self.tell("solution", (self.part(2), None), (lambda: self.stage("map"), lambda: self.do("app")), lambda: go("w3", green, "payment"), self.on("save"),
                  self.on("choose"), self.on("words"), lambda: (self.do("on", "send"), go("w1", green, "payment", True)),
                  lambda: (self.do("on", "kiosk"), go("w2", green, "payment", True)))
        self.stage("stack")
        self.tell("stack", None, self.one_by_one(["Java", "MySQL", "Docker", "GitHub"], "stack-1"))

    def one_by_one(self, words, cid):
        def act():
            for n, word in enumerate(words, 1):
                rec.at(rec.cue(self.clips, self.texts, cid, word))
                self.do("on", n)
        return act

    def blob(self, path, ready):
        """A file of the change, on GitHub."""
        self.open(f"{GITHUB}/blob/{SHOWN}/{path}", ready)
        button = self.pg.get_by_role("button", name=re.compile("Collapse file tree|Hide file tree", re.I))
        if button.count() and button.first.is_visible():
            button.first.click()
        rec.scroll(self.pg, 150, 0.3)

    def point_at(self, text):
        def act():
            found = self.pg.get_by_text(text)
            found.first.wait_for(timeout=20000)
            # GitHub keeps the whole file in one large box as well. We want the line, not the middle of that box.
            line = next(one for one in found.all() if 0 < (one.bounding_box() or {"height": 0})["height"] < 60)
            line.scroll_into_view_if_needed()
            place = lambda: line.bounding_box()["y"]
            y = None
            while y != (y := place()):  # the page still moves for a moment after it has scrolled
                rec.pump()
                time.sleep(0.4)
            rec.glide(self.pg, line)
            assert abs(place() - y) < 5, f"the page moved, so the pointer is not on '{text}'"
        return act

    # it runs
    def start(self):
        def console():
            self.stage("console", "live")
            self.do("text", "con-title", "docker compose --profile monitoring up")
            self.do("clear", "con")
        states = subprocess.run(COMPOSE + ["ps", "--format", "{{.Service}}: {{.State}}"], cwd=ROOT, capture_output=True, text=True, check=True).stdout.splitlines()
        assert all(f"{name}: running" in states for name in ("app", "mysql", "fake-opera")), states

        def started():
            for state in states:
                self.line("con", state, "ok")
                rec.nap(0.4)

        def bookings():
            shown = len(self.console.lines) - 3  # the last three and every new one
            while rec.R.now() < rec.R.timeline[-1][2] + 4:
                for line in self.console.lines[shown:]:
                    self.line("con", line)
                shown = max(shown, len(self.console.lines))
                rec.nap(0.3)
            rec.expect(self.pg, "#con", "IN   OHIP")
        self.tell("start", (self.part(3), None), (console, started), bookings)

    def circle(self):
        """A booking, the payment system, the guest and the bill, live. The waiting is cut out, and the screen says so."""
        self.problem("The whole circle", "live: the app, and the simulated payment system", "live")
        self.do("why", "What happens", "Opera sends a booking. Nobody touches anything")
        assert len(self.title("circle")) == 5
        start, found = len(self.console.lines), {}
        mine = lambda console, *words: [line for line in console.lines if re.search(rf"{found['r']}\b", line) and all(w in line for w in words)]

        def speak(n, *lines):
            for line in lines:
                self.line("p-con", line, "plain" if line.startswith("fake") else None)
            end = rec.say(self.clips, self.texts, f"circle-{n}")
            rec.expect(self.pg, "#p-con", lines[-1][-40:]) if lines else None
            rec.until(end, pad=0.4)

        def cut(what):
            seconds = rec.skip(lambda: wait_for(what, 120))
            self.note(f"WAITING TIME CUT: {seconds} SECONDS" if seconds > 1 else "")

        def booked():
            got = [re.search(r"IN   OHIP  event=NEW_RESERVATION +hotel=\S+ reservation=(\S+)", line) for line in self.console.lines[start:]]
            found.update(r=next((g.group(1) for g in got if g), None))
            return found["r"] is not None
        speak(0)
        cut(booked)
        speak(1, mine(self.console, "IN   OHIP")[0])
        cut(lambda: mine(self.console, "OUT  PAY", "result=SENT") and mine(self.payment_system, "link sent"))
        speak(2, mine(self.console, "OUT  PAY", "result=SENT")[0], mine(self.payment_system, "link sent")[0])
        cut(lambda: mine(self.payment_system, "paid 202") and mine(self.console, "IN   PAY"))
        speak(3, mine(self.payment_system, "paid 202")[0], mine(self.console, "IN   PAY")[0])
        cut(lambda: mine(self.console, "OUT  OHIP", "result=POSTED"))
        speak(4, mine(self.console, "OUT  OHIP", "result=POSTED")[0])
        self.do("why", "Now", "One booking, one payment, one line on the bill")
        rec.nap(0.7)
        self.note()

    def swagger(self, path):
        return self.pg.locator(".opblock").filter(has=self.pg.locator(f'[data-path="{path}"]'))

    def send(self, path, body=None):
        block = self.swagger(path)
        rec.tap(self.pg, block.locator(".opblock-summary-control"), 0.5)
        rec.tap(self.pg, block.locator(".try-out__btn"), 0.4)
        if body:
            box = block.locator("textarea").first
            rec.glide(self.pg, box)
            box.fill(json.dumps(body, indent=2))
            rec.nap(0.6)
        rec.tap(self.pg, block.locator(".execute"), 0.4)
        status = block.locator(".live-responses-table tbody .response-col_status").first
        status.wait_for(timeout=10000)
        rec.glide(self.pg, status)
        return status.inner_text()[:3]

    def pay(self):
        self.open(f"{APP}/swagger-ui/index.html", "/api/payments")

        def key():
            rec.tap(self.pg, ".btn.authorize", 0.4)
            rec.type_into(self.pg, ".auth-container input", "demo-key-payments", 25)
            rec.tap(self.pg, ".auth-btn-wrapper .authorize", 0.4)
            rec.tap(self.pg, ".auth-btn-wrapper .btn-done", 0.3)

        def pays():
            assert self.send("/api/payments", payment("T-500", "R-5000")) == "202"

        def posted():
            wait_for(lambda: self.console.count("OUT", "R-5000", "POSTED") == 1, 20)
            self.note("CONSOLE OF THE APP", [line for line in self.console.lines if "R-5000" in line])
            rec.expect(self.pg, "#demo-note", "card=VISA **** 1234 approval=A12345 result=POSTED")

        def reads():
            self.note()
            rec.tap(self.pg, self.swagger("/api/payments").locator(".opblock-summary-control"), 0.3)
            assert self.send("/api/messages") == "403"

        def refused():
            self.note("CONSOLE OF THE APP", [line for line in self.console.lines if "AUDIT refused caller=payments" in line][-1:])
            rec.expect(self.pg, "#demo-note", "reason=no permission")
        self.tell("payment", key, pays, self.sees("202"), posted, reads, refused)
        self.note()

    # 9 to 11: real problems
    def problem(self, title, console, live):
        self.stage("problem", live)
        self.do("clear", "p-why")
        self.do("clear", "p-con")
        self.do("text", "p-title", title)
        self.do("text", "p-con-title", console)

    def why(self, label, text):
        return lambda: self.do("why", label, text)

    def crash(self):
        blocks = re.split(r"^(?=before|after)", real("crash.txt"), flags=re.M)
        sent, missing, _ = crash_runs()["before"]

        def output(name):
            for line in next(b for b in blocks if b.startswith(name)).strip().splitlines():
                self.line("p-con", line, "cmd" if line == name else "bad" if name == "before" and "Missing" in line else "ok" if "Missing" in line else "plain")
                rec.nap(0.35)
            self.line("p-con", "")

        def now():
            output("after")
            self.do("why", "Now", "No booking is missing, none is doubled")
            rec.expect(self.pg, "#p-con", "Missing: 0. Doubled: 0.")
        self.tell("crash", (lambda: self.problem("The app crashes while Opera keeps sending", "scripts/crash.sh", "real output"), self.why("What happens", "The app crashes. Opera goes on")),
                  lambda: (output("before"), rec.expect(self.pg, "#p-con", f"Opera sent {sent} bookings. Missing: {missing}.")),
                  None, self.why("Why", "The place in the stream was only in memory"), self.why("Good practice", "Save the place together with the booking"), now)

    def old(self):
        def pays():
            status = call("POST", "/api/payments", "demo-key-payments", payment("T-550", "R-5500", "DEMO2"))
            assert status == 202
            self.line("p-con", f"payment T-550  120.00 EUR  hotel DEMO2  ->  {status} accepted", "in")

        def posted():
            wait_for(lambda: self.console.count("OUT  OWS", "R-5500", "POSTED") == 1, 20)
            self.line("p-con", "")
            self.line("p-con", "sent to Opera 5.6:", "plain")
            self.line("p-con", next(line for line in self.console.lines if line.startswith("OUT  OWS") and "R-5500" in line))
            self.do("why", "Why", "The app signs in as a kiosk that Opera knows")
            rec.expect(self.pg, "#p-con", "result=POSTED")

        def refused():
            self.stage("problem", "real output")
            self.do("clear", "p-con")
            self.do("text", "p-con-title", "scripts/kiosk.sh, with a wrong password")
            for line in wrong_password():
                self.line("p-con", line, "bad" if "OUT" in line else "ok")
                rec.nap(0.35)
            self.do("why", "Wrong password", "Refused. The payment stays saved, and the app tries again")
            rec.expect(self.pg, "#p-con", "On the guest's bill: 0")
        self.tell("kiosk", (lambda: (self.problem("A hotel with the old Opera", "live calls to the app", "live"), self.do("why", "What happens", "A guest pays in a hotel with Opera 5.6")), pays),
                  posted, refused)

    def twice(self):
        def six():
            for _ in range(6):
                status = call("POST", "/api/payments", "demo-key-payments", payment("T-600", "R-6000"))
                assert status == 202
                self.line("p-con", f"payment T-600  120.00 EUR  ->  {status} accepted", "in")
                rec.nap(0.35)

        def once():
            wait_for(lambda: self.console.count("OUT", "R-6000", "POSTED") == 1, 20)
            self.line("p-con", "")
            self.line("p-con", "sent to Opera:", "plain")
            for line in self.console.lines:
                if line.startswith("OUT") and "R-6000" in line:
                    self.line("p-con", line)
            assert self.console.count("OUT", "R-6000") == 1, "the payment went out more than once"
            self.do("why", "Now", "Six calls, one line on the bill")
        self.tell("twice", (lambda: self.problem("The same payment arrives again", "live calls to the app", "live"), None),
                  self.why("What happens", "The answer gets lost, and the payment system tries again"), None,
                  self.why("Good practice", "Every payment has its own number. The database takes it once"), six, once)

    def away(self):
        self.open(PAGE, "Bookings per minute")
        box = lambda title: f'[data-testid="data-testid Panel header {title}"]'
        shows = lambda title, text: self.pg.locator(box(title)).inner_text().split("\n")[-1] == text
        wait_for(lambda: shows("Opera Cloud", "Connected"))
        assert len(self.title("away")) == 5

        def speak(n, action=None):
            end = rec.say(self.clips, self.texts, f"away-{n}")
            if action:
                action()
            rec.until(end, pad=0.4)

        def cut(what, lines=()):
            """Waits for what the next sentence says. The waiting is cut out, and the screen says so."""
            def wait():
                wait_for(what)
                time.sleep(12)  # the page asks for new numbers every 5 seconds, and paints the alarms after that
            seconds = rec.skip(wait)
            self.note(f"WAITING TIME CUT: {seconds} SECONDS", lines() if lines else ())

        speak(0, lambda: compose("stop", "-t", "1", "fake-opera"))
        cut(lambda: shows("Opera Cloud", "Not connected") and {"NotConnectedToOperaCloud", "NoBookings"} <= set(ringing()))
        speak(1, self.sees("Not connected", box("Opera Cloud")))
        assert call("POST", "/api/payments", "demo-key-payments", payment("T-700", "R-7000")) == 202
        cut(lambda: shows("Payments waiting", "1"))
        speak(2, self.sees("1", box("Payments waiting")))
        self.note()
        speak(3, lambda: compose("start", "fake-opera"))
        sent = lambda: [line for line in self.console.lines if line.startswith("OUT") and "R-7000" in line and "POSTED" in line]
        cut(lambda: shows("Opera Cloud", "Connected") and shows("Payments waiting", "0") and len(sent()) == 1 and not ringing(), sent)
        speak(4, lambda: (rec.expect(self.pg, box("Opera Cloud"), "Connected"), rec.expect(self.pg, box("Payments waiting"), "0")))
        rec.nap(0.7)
        self.note()

    # one change, from the idea to the release
    def change(self):
        self.tell("idea", (self.part(4), None), (lambda: self.blob("specs/phase-8-card-details/requirements.md", "the hotel sees on the bill"), None), None,
                  self.point_at("A card number never gets in"))

        def breaks():
            self.problem("We break the code on purpose", "scripts/bad-change.sh card-number lost-approval", "real output")
            self.do("why", "Break 1", "A card number passes as an approval code")
            self.do("why", "Break 2", "The approval of the bank is not saved")
            text = real("bad-changes.txt")
            for name in ("card-number", "lost-approval"):
                for line in re.search(rf"^{name}: .*\n.*\n.*", text, re.M).group(0).splitlines():
                    line = re.sub(r"\(String.*|\[ERROR\] am\.hhovhann\.", "", line)
                    self.line("p-con", line, "cmd" if line.startswith(name) else "ok" if "stopped by" in line else "bad")
                self.line("p-con", "")
            rec.expect(self.pg, "#p-con", "refusesWhatCouldBeACardNumber")
        test = "app/src/test/java/am/hhovhann/core/CardTest.java"
        self.tell("code", (lambda: self.blob(test, "takesAnApprovalCode"), None), self.point_at("takesAnApprovalCode"), self.point_at("refusesWhatCouldBeACardNumberOrAFakeLine"),
                  (breaks, None))

    def pipeline(self):
        asks = ["Is the code tidy, and does it fit together?", f"{tests()} tests, with a real database", "Is there a known hole, a forgotten key, or an old library?",
                "Is the plan for AWS valid and safe?", "The app is packed once, and the package is checked", "The finished package runs, and gets real messages"]
        check = lambda n: lambda: self.do("check", n, asks[n - 1])

        def green():
            self.do("check", 7, None)
            rec.nap(1.2)
            self.open(self.runs[0], "All jobs")
            for job in ("build", "tests", "security", "infrastructure", "image e2e"):
                rec.expect(self.pg, "body", job)
            rec.nap(2.5)
        self.tell("pipeline", (lambda: (self.stage("pipeline"), self.do("checks", CHECKS), self.do("check", 0, None)), None), *[check(n) for n in range(1, 7)], green)

    def bad(self):
        result, merge = self.verdict

        def mixed():
            self.open(f"{GITHUB}/pull/2/files", "ExportController")
            self.point_at("select transaction_id from payment where hotel")()

        def stopped():
            rec.glide(self.pg, self.pg.get_by_text("security", exact=True).first)
            self.note("MAY THIS CHANGE GO INTO main? GITHUB SAYS:", ["tests: " + result["tests"], "security: " + result["security"], "merge: " + merge])
        self.tell("bad", (lambda: self.open(f"{GITHUB}/pull/2", "Never merge this"), None), mixed, None,
                  lambda: (self.open(self.runs[1], "All jobs"), rec.glide(self.pg, self.pg.get_by_text("tests", exact=True).first)), stopped)
        self.note()

    def checkers(self):
        first = [line.strip() for line in real("osv-first.txt").splitlines() if re.search(r"Scanned|Filtered|No issues", line)]

        def stops():
            self.stage("stops", "real output")
            self.do("text", "s-title", f"{len(bad_changes())} bad changes on purpose")
            for what, check in bad_changes():
                self.do("stop", what, check)
                rec.nap(0.22)
            rec.expect(self.pg, "#s-list", "stopped by security")
        self.tell("checkers", (lambda: self.problem("A check can be wrong, too", "the first run of the library scanner", "real output"), None),
                  lambda: (self.do("why", "It said", "No problems found"), self.line("p-con", first[-1], "ok"), rec.expect(self.pg, "#p-con", "No issues found")),
                  lambda: (self.do("why", "The truth", "It had skipped every library"), [self.line("p-con", line, "bad" if "Filtered" in line else "plain") for line in first[:-1]],
                           rec.expect(self.pg, "#p-con", "Filtered 12")), stops)

    def release(self):
        self.tell("release", (lambda: self.stage("release"), self.on("package")), self.on("person"), self.on("old"), self.on("new"), self.on("healthy"), self.on("back"), self.on("off"))

    # on AWS
    def aws(self):
        parts = re.findall(r"^\s*# (\S+) will be created", (ROOT / "docs/aws-plan.txt").read_text(encoding="utf-8"), re.M)
        page = (ROOT / "docs/aws.md").read_text(encoding="utf-8")
        month = re.search(r"\*\*Together.*\*\*\$(\d+)\.\d+\*\*", page).group(1)
        assert month == "72" and "up to 6 copies" in page, "the page and the voice say different things"

        def door():
            self.stage("aws")
            self.do("text", "plan-title", f"The plan: {len(parts)} parts")
            self.do("text", "cost", f"about ${month}")

        def plan():
            self.do("on", "plan")
            for part in parts[:9] + [f"and {len(parts) - 9} more"]:
                self.do("line", "plan-list", part.removeprefix("aws_"))
                rec.nap(0.12)
            rec.expect(self.pg, "#plan-list", parts[0].removeprefix("aws_"))  # a full box drops its first line, and the sum is wrong
        copies = lambda: (self.do("on", "copies"), rec.at(rec.cue(self.clips, self.texts, "aws-2", "up to six")), self.do("on", "more"))
        self.tell("aws", (self.part(5), None), (door, self.on("door")), copies, self.on("listens"), self.on("waits"), self.on("fargate"), self.on("db"), self.on("free"), plan, self.on("cost"))

    def load(self):
        lines = real("load.txt").strip().splitlines()

        def run():
            self.do("why", "Good practice", "Several copies that never take the same payment")
            for line in lines:
                self.line("p-con", line, "cmd" if "every fifth" in line else "ok" if line.startswith("  ok") else "plain")
                rec.nap(0.25)
        self.tell("load", (lambda: self.problem("Many guests pay at once", "scripts/load.sh", "real output"), self.why("What happens", "Many payments arrive at the same moment")), run,
                  lambda: (self.do("why", "Now", "2,000 payments: none lost, none doubled"), rec.expect(self.pg, "#p-con", "different payments on the bills: 2000")))

    def end(self):
        self.tell("honest", (self.part(6), None), (lambda: self.stage("honest"), self.on(1, 2)), self.on(3), self.on(4))
        self.stage("next")
        self.tell("next", None, self.on(1), self.on(2), self.on(3))
        self.stage("bye")
        self.tell("bye", None, self.sees("github.com/hhovhann/fargate-spring-starter"), self.on(1))

    def all(self):
        for name in ONLY or SCENES:
            getattr(self, name)()


def runs():
    """The run of the change that the video follows, and the one of the bad change."""
    def newest(branch, conclusion):
        out = subprocess.run(["gh", "run", "list", "--repo", GITHUB.removeprefix("https://github.com/"), "--branch", branch, "--event", "pull_request", "--limit", "5", "--json", "url,conclusion"],
                             capture_output=True, text=True, check=True).stdout
        return next(r["url"] for r in json.loads(out) if r["conclusion"] == conclusion)
    return newest(CHANGE, "success"), newest("bad-change/sql-injection", "failure")


def verdict():
    """What GitHub says about the bad change. It works out the merge only when somebody asks, so the first answer is "unknown"."""
    command = ["gh", "pr", "view", "2", "--repo", GITHUB.removeprefix("https://github.com/"), "--json", "mergeStateStatus,statusCheckRollup"]
    end = time.monotonic() + 120
    while True:
        state = json.loads(subprocess.run(command, capture_output=True, text=True, check=True).stdout)
        if state["mergeStateStatus"] != "UNKNOWN":
            break
        assert time.monotonic() < end, "GitHub does not say whether the bad change may be merged"
        time.sleep(3)
    result = {c["name"]: c["conclusion"] for c in state["statusCheckRollup"]}
    assert result["tests"] == "SUCCESS" and result["security"] == "FAILURE" and state["mergeStateStatus"] == "BLOCKED", state
    return result, state["mergeStateStatus"]


def watch_page(said):
    """A page beside the video with a clickable agenda."""
    start = {c["id"]: c["start"] for c in json.loads((rec.OUT / f"{rec.NAME}.chapters.json").read_text(encoding="utf-8"))}
    clock = lambda t: f"{int(t // 60)}:{int(t % 60):02d}"
    parts = [(title, [cid for cid in IDS if said[cid][0] == n]) for n, (title, _) in enumerate([["Hello", ""]] + AGENDA)]
    rows = "".join(f"<h2>{title}</h2>" + "".join(f'<button data-t="{start[c + "-0"]}"><b>{clock(start[c + "-0"])}</b> {said[c][1]}</button>' for c in cids) for title, cids in parts)
    page = (ROOT / "demo/watch.html").read_text(encoding="utf-8").replace("<!-- AGENDA -->", rows).replace("VIDEO", f"{rec.NAME}.mp4").replace("CAPTIONS", f"{rec.NAME}.vtt")
    (rec.OUT / "watch.html").write_text(page, encoding="utf-8")


def main():
    assert rec.FAST or not ONLY and SHOWN == "main", "a real recording has all parts, and shows main"
    rec.OUT.mkdir(parents=True, exist_ok=True)
    work = pathlib.Path(tempfile.mkdtemp(prefix="hotel-demo-"))
    said = script()
    texts = {f"{cid}-{n}": s for cid, (_, _, sentences) in said.items() for n, s in enumerate(sentences)}
    links, answer = runs(), verdict()
    clips = {k: (None, 2.0, 24000) for k in texts} if rec.FAST else rec.synth(texts, work)
    if NEEDS_APP:
        start_app()
    try:
        if NEEDS_APP:
            wait_for(lambda: alive(APP + "/actuator/health/readiness") and alive("http://localhost:3000/api/dashboards/uid/flow"))
            eight = "http://localhost:9090/api/v1/query?query=sum(bookings_received_total)%3E8"
            wait_for(lambda: b'"value"' in urllib.request.urlopen(eight, timeout=5).read())  # so that the page has something to show
        with sync_playwright() as p:
            browser = p.chromium.launch()
            video = {} if rec.FAST else {"record_video_dir": str(work / "video"), "record_video_size": {"width": rec.W, "height": rec.H}}
            context = browser.new_context(viewport={"width": rec.W, "height": rec.H}, bypass_csp=True, **video)
            context.add_init_script(rec.INIT_JS)
            page = context.new_page()
            rec.R.page, rec.R.t0 = page, time.monotonic()
            story = Story(page, clips, said, texts)
            story.runs, story.verdict = links, answer
            try:
                story.all()
            except Exception:
                page.screenshot(path=str(rec.OUT / "failure.png"))
                print("FAILED at", rec.R.timeline[-1][0] if rec.R.timeline else "the start", page.url)
                raise
            path = page.video.path() if page.video else None
            context.close()
            browser.close()
        if rec.FAST:
            print("dry run OK")
        else:
            rec.finish(clips, work, path)
            watch_page(said)
    finally:
        if NEEDS_APP:
            compose("down", "-v")
        shutil.rmtree(work, ignore_errors=True)


if __name__ == "__main__":
    main()
