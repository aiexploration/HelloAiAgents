# How the agent team works

## Roles

| Agent | Owns | Never does |
|---|---|---|
| `tech-lead` | Breaks an issue into a plan, picks the agents, keeps PRs small, writes the PR description, merges through the merge gate | Writes large amounts of code itself; merges with CI red or blockers open |
| `qa-bdd-engineer` | Gherkin scenarios, Cucumber step definitions, Playwright e2e | Changes a scenario to make a failing build pass |
| `backend-engineer` | Spring Boot code, Flyway migrations, unit and integration tests | Adds endpoints without a scenario |
| `frontend-engineer` | React PWA, matching Figma, component tests | Invents colours or spacing outside the tokens |
| `curriculum-designer` | Topic taxonomy, question templates, AI prompts, answer checking | Writes questions that skip parent approval |
| `devops-engineer` | Docker, Compose, GitHub Actions, backups | Commits secrets; weakens a CI check |
| `code-reviewer` | Independent review of the diff against requirements and conventions | Reviews its own work; approves on SM's behalf |

Humans: **SM** answers open questions on anything risky and reviews merged work after the fact, filing
feedback as Jira issues. Agents merge through the merge gate in `CLAUDE.md`.

## One slice, end to end

```
Jira story SCRUM-n (SM or feedback)
   │
   ▼
tech-lead ── writes plan on the Jira issue; branch feature/SCRUM-n
   │
   ▼
qa-bdd-engineer ── adds/updates .feature scenarios  ──► commit "SCRUM-n test: …" (red)
   │
   ▼
backend / frontend engineers ── TDD: failing unit test → code → refactor, per behaviour
   │
   ▼
CI (GitHub Actions) ── build, format check, unit, Cucumber, Playwright
   │
   ▼
code-reviewer ── independent review of the head SHA; blockers fixed before merge
   │
   ▼
Pull request ── agent squash-merges once the merge gate in CLAUDE.md passes
   │
   ▼
CI on main ── publishes images to GHCR ──► runner on the Mac redeploys
```

## Daily loop (from Phase 5)

A scheduled cloud session runs each weekday morning:

1. Reads Jira issues in SCRUM labelled `feedback` or `ready` with status To Do, highest priority first.
2. Picks **one** and runs the slice above, ending with a PR merged through the merge gate
   (or left open for SM when the gate says a question needs him).
3. Comments on the Jira issue: PR link, CI link, merge commit, how to try it; moves it to Done.

SM's routine: read the merged PR → use the app (CI deploys to the Mac) → file feedback as Jira issues
(label `feedback`), which the daily loop picks up first.

## Traceability

Branch `feature/SCRUM-n`, commits and PR titles starting with `SCRUM-n` let the GitHub for Jira app show
the branch, commits, PR, CI runs and deployments on the Jira issue. Rules: `.claude/skills/git-workflow`.

## Phases

| # | Phase | Output |
|---|---|---|
| 0 | Setup | Tools installed, repo access, branch protection |
| 1 | Team and conventions | This PR |
| 2 | Behaviour spec | `features/` for login, groups, weekly test, scoring, rankings, dashboards |
| 3 | Walking skeleton | Boot app + Postgres + React shell + CI + Compose, deployed to the Mac |
| 4 | Vertical slices | Auth → question bank → weekly test → scoring → rankings → dashboards → approval |
| 5 | Daily loop | Scheduled task working the backlog |
