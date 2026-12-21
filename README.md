# fargate-spring-starter

A small service between hotel systems and a payment system, with its full delivery cycle:
specs, tests, security checks, a Docker image and infrastructure as code.

```
 Opera Cloud (OHIP) --events--> app --booking--> payment system: it asks the guest to pay
 Opera 5.6 (OXI) -----XML-----> app <--payment-- payment system
                                app --payment--> Opera Cloud (OHIP) or Opera 5.6 (OWS)

 every step is printed on the console
```

**Try it without installing anything:** [watch the video](https://hhovhann.github.io/fargate-spring-starter/video/) (7 minutes), or
[follow a message](https://hhovhann.github.io/fargate-spring-starter/demo/) step by step.

Opera is simulated, and nothing has to run in a cloud. What comes next is in
[specs/roadmap.md](specs/roadmap.md).

## Run the demo

Needs only Docker.

```bash
docker compose up --build
```

Bookings from the fake Opera Cloud appear on the console every few seconds. Each one goes on to the fake payment
system. For a new booking it "sends the guest a link", the guest pays a few seconds later, and the payment goes to
the guest's bill in Opera: the whole circle, on its own. In a second terminal,
send one the way Opera 5.6 does:

```bash
curl -i -H 'X-Api-Key: demo-key-opera' -H 'Content-Type: text/xml' \
  --data-binary @samples/booking-onprem.xml http://localhost:8080/opera/onprem/bookings
```

Then send a payment for a hotel on Opera Cloud and one for a hotel on Opera 5.6. Send one of them
twice: the guest's bill still gets it once.

```bash
for f in payment-cloud payment-onprem payment-cloud; do
  curl -i -H 'X-Api-Key: demo-key-payments' -H 'Content-Type: application/json' \
    --data-binary @samples/$f.json http://localhost:8080/api/payments
done
```

```
IN   OHIP  event=UPDATE_RESERVATION hotel=DEMO1 reservation=R-1001
IN   OXI   event=NEW_RESERVATION    hotel=DEMO2 reservation=R-2001
IN   PAY   payment hotel=DEMO1 reservation=R-1001 amount=120.00 EUR card=VISA **** 1234 approval=A12345
OUT  OHIP  payment hotel=DEMO1 reservation=R-1001 amount=120.00 EUR card=VISA **** 1234 approval=A12345 result=POSTED attempt=1
```

The hotel sees with which card a guest has paid: its type, the last four digits and the approval of the bank. There is no
field for a card number, and a field we do not know is refused. An id that looks
like a card number is refused as well.

Everything is saved before it is confirmed. This shows it:

```bash
curl -H 'X-Api-Key: demo-key-support' http://localhost:8080/api/messages
```

**In the browser:** open <http://localhost:8080/swagger-ui.html>, press **Authorize** and enter a key.

**Who may do what:** each caller has its own key and only the permission it needs. Anything else is
refused and written to the audit log (`AUDIT` on the console).

| Key in the demo | Can |
|---|---|
| `demo-key-opera` | send bookings |
| `demo-key-payments` | send payments |
| `demo-key-support` | read the saved messages |
| `demo-key-monitoring` | read the numbers for the monitoring |

The app knows only the SHA-256 of a key. To make a real one:

```bash
KEY=$(openssl rand -hex 32)                  # for the caller, through a secrets manager
printf %s "$KEY" | openssl dgst -sha256 -r   # for our settings: app.callers.<name>.fingerprint
```

**To Opera 5.6 we are a kiosk:** each payment for it carries the name of a kiosk, a user and a password, and the fake
refuses everybody else. The demo login is in `docker-compose.yml`. A real one comes from the secret store.
`scripts/kiosk.sh` sends the same payment with the right and with a wrong password, and shows the difference.

Stop it with `docker compose down -v`.

**Monitoring:** one page shows whether bookings and payments flow. It starts together with the demo:

```bash
docker compose --profile monitoring up --build
```

Open <http://localhost:3000/d/flow?kiosk>. Then stop Opera Cloud in a second terminal, watch the page turn red, and start it again:

```bash
docker compose stop fake-opera
docker compose start fake-opera
```

`scripts/outage.sh` does the same by itself and checks that the alarms ring and stop.
Stop everything with `docker compose --profile monitoring down -v`.

**The crash, before and after:** `scripts/crash.sh` kills the app while Opera keeps sending, starts it
again and counts the missing bookings. It does this with the version before the fix (git tag
`before-crash-fix`), with this version, and with two copies where the second one takes over.

**Many payments at once:** `scripts/load.sh` sends 2,000 payments to six copies of the app, every fifth one twice, and
counts: none lost, none on a bill twice. It can run beside the demo.

**Tests:** `mvn verify` needs Java 25, Maven and Docker. Format the code with `mvn spotless:apply`.
`scripts/e2e.sh` needs only Docker: it starts the real images, sends every sample and checks the console.

## Checks

Every change passes the same six checks, on a laptop and on GitHub. The script needs only Docker, and the
demo has to be stopped first, because the last check uses the same ports.

```bash
scripts/check.sh              # all of them
scripts/check.sh security     # only one
```

| Check | Stops a change when |
|---|---|
| `build` | format, size or structure rules are broken |
| `tests` | a test fails, also one on a real MySQL |
| `security` | there is a known kind of hole, a key in the code, an old library with a known problem, or an unsafe workflow |
| `infrastructure` | Terraform is invalid or unsafe, or an alarm does not ring when it should |
| `image` | the Docker image has a serious problem that can be fixed |
| `e2e` | the real image fails a scenario |

**Do they really stop something?** `scripts/bad-change.sh` makes three bad changes on a copy, SQL injection, a key in
the code and an open endpoint, and shows which check stops each one. `scripts/bad-change.sh all` tries all twenty-two.

| Folder | What is in it |
|---|---|
| `specs/` | What we build and why. Start here |
| `app/` | The service: `core`, `application` and one adapter for each outside system |
| `fake-opera/` | The stand-in for both Operas |
| `monitoring/` | The alarms with their tests, and the page |
| `load/` | The load test |
| `infra/` | Terraform for AWS, never created |
| `docs/` | What it would look like on AWS, [all ways in and out](docs/ways-in-and-out.md), and the interactive page |
| `demo/` | Makes the video and the lines of the page |

## The video and the interactive page

- **[Follow a message](https://hhovhann.github.io/fargate-spring-starter/demo/)** step by step, in the browser. The page replays lines that the
  real app wrote, and sends nothing anywhere. It is `docs/demo/index.html`.
- **[The video](https://hhovhann.github.io/fargate-spring-starter/video/)** with a clickable agenda is `docs/video/`. After a new recording,
  copy `demo/out/watch.html` there as `index.html`, with the `.mp4` and the `.vtt` beside it.
- `demo/make_video.py` records the video. The voice reads [the script](specs/phase-11-demo/script.md), and every sentence is
  compared with the screen. `demo/real.sh` makes the long runs before, and `demo/record_page.py` the lines of the page.

## AWS

[docs/aws.md](docs/aws.md) explains with drawings what the app would need there, how a change gets there, how it grows,
and what it costs. Nothing of it is created.
