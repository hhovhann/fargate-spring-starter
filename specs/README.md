# Specs

The specs say **what** and **why**. The code follows them.

| Read | What it holds |
|---|---|
| [mission.md](mission.md) | Why this project exists, for whom, and when it is a success |
| [tech-stack.md](tech-stack.md) | What we build with, and the limits |
| [roadmap.md](roadmap.md) | Small phases, in order |
| `phase-N-.../` | One phase: `requirements.md`, `plan.md`, `validation.md` |
| [backlog/](backlog/) | Notes for later phases. Not agreed yet |

## The loop for each phase

1. **Specify:** write the three files on a new branch. A person reviews them.
2. **Implement:** work through the groups in `plan.md`.
3. **Validate:** run `validation.md`. A person checks the result against the requirements, then it is merged.
4. **Replan:** tick the roadmap, and update the mission, stack or order if we learned something.

Only the next phase gets a detailed spec. If the code should behave differently, change the spec first.
