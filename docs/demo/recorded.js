// Written by demo/record_page.py from the real app. Do not change it by hand.
window.RECORDED = {
 "date": "20 December 2026",
 "booking": [
  "IN   OHIP  event=NEW_RESERVATION    hotel=DEMO1 reservation=R-1001"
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
 "before": [
  "Opera sent 13 bookings. Missing: 8. Doubled: 0."
 ],
 "after": [
  "Opera sent 12 bookings. Missing: 0. Doubled: 0."
 ]
};
