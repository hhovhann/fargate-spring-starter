// Written by demo/record_page.py from the real app. Do not change it by hand.
window.RECORDED = {
 "date": "21 December 2026",
 "booking": [
  "IN   OHIP  event=NEW_RESERVATION    hotel=DEMO1 reservation=R-1004"
 ],
 "old": [
  "IN   OXI   event=NEW_RESERVATION    hotel=DEMO2 reservation=R-2001"
 ],
 "payment": [
  "IN   PAY   payment hotel=DEMO1 reservation=R-8001 amount=120.00 EUR card=VISA **** 1234 approval=A12345",
  "AUDIT accepted caller=payments endpoint=POST /api/payments",
  "OUT  OHIP  payment hotel=DEMO1 reservation=R-8001 amount=120.00 EUR card=VISA **** 1234 approval=A12345 result=POSTED attempt=1"
 ],
 "twice": [
  "IN   PAY   payment hotel=DEMO1 reservation=R-8002 amount=120.00 EUR card=VISA **** 1234 approval=A12345",
  "AUDIT accepted caller=payments endpoint=POST /api/payments",
  "AUDIT accepted caller=payments endpoint=POST /api/payments",
  "OUT  OHIP  payment hotel=DEMO1 reservation=R-8002 amount=120.00 EUR card=VISA **** 1234 approval=A12345 result=POSTED attempt=1"
 ],
 "kiosk": [
  "IN   PAY   payment hotel=DEMO2 reservation=R-8004 amount=120.00 EUR card=VISA **** 1234 approval=A12345",
  "AUDIT accepted caller=payments endpoint=POST /api/payments",
  "OUT  OWS   payment hotel=DEMO2 reservation=R-8004 amount=120.00 EUR card=VISA **** 1234 approval=A12345 result=POSTED attempt=1"
 ],
 "wrong": [
  "OUT  OWS   payment hotel=DEMO2 reservation=R-2001 amount=80.00 EUR card=MASTERCARD **** 5678 approval=B67890 result=FAILED attempt=1",
  "OUT  OWS   payment hotel=DEMO2 reservation=R-2001 amount=80.00 EUR card=MASTERCARD **** 5678 approval=B67890 result=FAILED attempt=2"
 ],
 "alarm": [
  "ALARM  Nobody listens to Opera Cloud"
 ],
 "away": [
  "IN   PAY   payment hotel=DEMO1 reservation=R-8003 amount=120.00 EUR card=VISA **** 1234 approval=A12345",
  "OUT  OHIP  payment hotel=DEMO1 reservation=R-8003 amount=120.00 EUR card=VISA **** 1234 approval=A12345 result=FAILED attempt=1",
  "OUT  OHIP  payment hotel=DEMO1 reservation=R-8003 amount=120.00 EUR card=VISA **** 1234 approval=A12345 result=FAILED attempt=2"
 ],
 "back": [
  "OUT  OHIP  payment hotel=DEMO1 reservation=R-8003 amount=120.00 EUR card=VISA **** 1234 approval=A12345 result=POSTED attempt=3"
 ],
 "circle": [
  "IN   OHIP  event=NEW_RESERVATION    hotel=DEMO1 reservation=R-1001",
  "OUT  PAY   booking event=NEW_RESERVATION    hotel=DEMO1 reservation=R-1001 result=SENT attempt=1",
  "IN   PAY   payment hotel=DEMO1 reservation=R-1001 amount=120.00 EUR card=VISA **** 4242 approval=GR1001",
  "OUT  OHIP  payment hotel=DEMO1 reservation=R-1001 amount=120.00 EUR card=VISA **** 4242 approval=GR1001 result=POSTED attempt=1"
 ],
 "before": [
  "Opera sent 13 bookings. Missing: 8. Doubled: 0."
 ],
 "after": [
  "Opera sent 12 bookings. Missing: 0. Doubled: 0."
 ]
};
