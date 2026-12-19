# Demo video

> Backlog note: input for phase 8 of the [roadmap](../roadmap.md). Not agreed yet.

**Goal:** a recorded video for a portfolio. Somebody who does not read code understands it.

## What the owner asked for

- **The story, in this order:**
  1. the problem, and who has it
  2. the use case: what has to happen between the hotel systems and the payment system
  3. the solution
  4. how it was built with Claude, step by step and with which checks
  5. the running system
  6. how we see that it runs well ([monitoring](../phase-6-monitoring/requirements.md))
  7. the way from zero to AWS: build, make the image, check it, what Terraform would create, deploy.
     `terraform plan` shows it without creating anything. The deploy itself is explained, not run
- **Four short parts about the project itself:**
  - the stack: what it is built with
  - the development cycle: write down what we want, build it, check it, decide what is next
  - the structure: which part does what
  - what happens when it is started, step by step
- **Real problems, one by one.** For each: what happens, why it happens, what good practice says, how we solved it,
  and what you see live. Only examples from this project, for example:
  - the app crashes while Opera keeps sending: the first version lost 9 of 12 bookings
  - the same payment arrives six times: the guest's bill has it once
  - Opera does not answer: the payment waits and is sent again
  - a scanner says "no issues" and has read nothing
- **Simple words.** It explains what happens and why, not the code. Short and lively, never a lecture.
- **A new project from zero.** Nothing about other companies, their systems or their documents.
- **Honest about who did what:** the code was not written by the owner. The video says so.
- **Honest about Opera:** the demo runs with a simulated one. Every sentence about the real one is checked against the
  official documentation first, with its link. What cannot be confirmed is called an assumption.
- **Honest about the limits:** no paid AWS service is used. What would run there is shown and explained, not created.
- **The voice** is Kokoro, `af_heart` at normal speed, as in an earlier project of the owner. It runs on the laptop and is free.

## Live or explained

- **Live:** the roadmap and one spec, the green and the red pull request, the app, the crash, the monitoring page, the load test.
- **Explained with drawings:** every part on AWS, what it is for, what it costs and how it grows.

## An interactive demo as well

- On the laptop everything is live: Swagger, the dashboard, and the script that crashes the app.
- Proposal for everybody else: one free page on GitHub where a visitor presses "send a booking", "send a payment" or
  "crash the app" and follows it step by step. It replays real output that we recorded, and says so.

## Before anything is recorded

The owner sees and approves the whole plan first: every sentence that is spoken, and every picture that goes with it.

## To check against the real Opera

Done: [what we know about the real Opera](opera-facts.md).

## To decide

- The owner mentioned "20 days". Until it is clear what that means, the video names no number.
- What can be shown of AWS without paying, for example the checked Terraform plan or the free pages of the console.
