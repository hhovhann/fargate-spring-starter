#!/usr/bin/env python3
"""Records what the real app writes, for the interactive page (docs/demo). Run: uv run --project demo python demo/record_page.py
Stop the demo first. The crash and the wrong password come from demo/real, which demo/real.sh makes."""
import datetime
import json
import os
import re
import time
import urllib.request

import make_video as demo


def firing():
    with urllib.request.urlopen("http://127.0.0.1:9090/api/v1/alerts", timeout=5) as answer:
        return [a["annotations"]["summary"] for a in json.load(answer)["data"]["alerts"] if a["state"] == "firing"]


def pay(number, reservation, times=1, hotel="DEMO1"):
    for _ in range(times):
        assert demo.call("POST", "/api/payments", "demo-key-payments", demo.payment(number, reservation, hotel)) == 202


def main():
    # The page shows our own calls. A guest who pays meanwhile would mix their lines into them.
    os.environ["GUEST_PAYS"] = "false"
    demo.start_app()
    try:
        demo.wait_for(lambda: demo.alive(demo.APP + "/actuator/health/readiness"))
        console = demo.Console()
        demo.wait_for(lambda: console.count("IN   OHIP", "NEW_RESERVATION") > 0)  # the page speaks of a new booking
        out = {"date": datetime.date.today().strftime("%-d %B %Y"), "booking": [line for line in console.lines if "OHIP" in line and "NEW_RESERVATION" in line][:1]}

        with urllib.request.urlopen(urllib.request.Request(demo.APP + "/opera/onprem/bookings", data=(demo.ROOT / "samples/booking-onprem.xml").read_bytes(),
                                                            headers={"X-Api-Key": "demo-key-opera", "Content-Type": "text/xml"}), timeout=10) as answer:
            assert answer.status == 200
        demo.wait_for(lambda: console.count("IN   OXI") == 1)
        out["old"] = [line for line in console.lines if "OXI" in line]

        def part(number, reservation, times, hotel="DEMO1"):
            start = len(console.lines)
            pay(number, reservation, times, hotel)
            demo.wait_for(lambda: console.count("OUT", reservation, "POSTED") == 1)
            return [line for line in console.lines[start:] if reservation in line or line.startswith("AUDIT accepted")]
        out["payment"], out["twice"] = part("P-1", "R-8001", 1), part("P-2", "R-8002", 2)
        out["kiosk"], out["wrong"] = part("P-4", "R-8004", 1, "DEMO2"), [line for line in demo.wrong_password() if line.startswith("OUT")]
        assert len(out["payment"]) == 3 and len(out["twice"]) == 4 and len(out["kiosk"]) == 3 and len(out["wrong"]) == 2, out

        demo.compose("stop", "-t", "1", "fake-opera")
        demo.wait_for(lambda: "Nobody listens to Opera Cloud" in firing())
        out["alarm"] = ["ALARM  Nobody listens to Opera Cloud"]
        pay("P-3", "R-8003")
        demo.wait_for(lambda: console.count("OUT", "R-8003", "FAILED") >= 2)
        out["away"] = [line for line in console.lines if "R-8003" in line]
        demo.compose("start", "fake-opera")
        demo.wait_for(lambda: console.count("OUT", "R-8003", "POSTED") == 1 and not firing())
        out["back"] = [line for line in console.lines if "R-8003" in line and "POSTED" in line]

        # The whole circle needs guests who pay: the simulated payment system starts again with them.
        os.environ["GUEST_PAYS"] = "true"
        since = len(console.lines)
        demo.compose("up", "-d", "fake-opera")
        booked = lambda: next((re.search(r"reservation=(\S+)", line).group(1) for line in console.lines[since:] if "IN   OHIP  event=NEW_RESERVATION" in line), None)
        demo.wait_for(lambda: booked() is not None)
        reservation = booked()
        demo.wait_for(lambda: console.count("OUT  OHIP", f"reservation={reservation} ", "POSTED") == 1)
        out["circle"] = [line for line in console.lines[since:] if re.search(rf"reservation={re.escape(reservation)}(\s|$)", line)]
        assert len(out["circle"]) == 4, out["circle"]

        for name in ("before", "after"):
            block = next(b for b in re.split(r"^(?=before|after)", demo.real("crash.txt"), flags=re.M) if b.startswith(name))
            out[name] = [line.strip() for line in block.splitlines() if "Opera sent" in line]
        target = demo.ROOT / "docs/demo/recorded.js"
        target.write_text("// Written by demo/record_page.py from the real app. Do not change it by hand.\nwindow.RECORDED = " + json.dumps(out, indent=1) + ";\n", encoding="utf-8")
        print(target.read_text(encoding="utf-8"))
    finally:
        demo.compose("down", "-v")


if __name__ == "__main__":
    main()
