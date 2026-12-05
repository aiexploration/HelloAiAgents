# HelloAiAgents · Prepwise

An 11+ (GL, CEM, ISEB) Maths and English practice app for Year 4–7, built by a team of AI agents
and reviewed by a human.

- **For kids:** a weekly 30-question test, points, a kind group leaderboard, and a review of mistakes.
- **For parents:** progress and weak topics, invite-only groups, and approval of every AI-drafted question.

| | |
|---|---|
| Requirements | [docs/product/requirements.md](docs/product/requirements.md) |
| Stack | [docs/adr/0001-technology-stack.md](docs/adr/0001-technology-stack.md) — Java 25, Spring Boot 4.1, PostgreSQL, React PWA, Docker |
| How the agents work | [docs/workflow.md](docs/workflow.md) · team in [.claude/agents](.claude/agents) · rules in [CLAUDE.md](CLAUDE.md) |
| Design | Figma file `dN7B8ZKjYGrKkLAbqBfOfz` |

## Run it

Needs Docker Desktop and `make`.

```
cp .env.example .env   # then set POSTGRES_PASSWORD to a long random value
make up
open http://localhost:8080
```

| Command | What it does |
|---|---|
| `make up` | Build and start everything, wait until healthy |
| `make down` | Stop everything; data stays in the `pgdata` volume |
| `make update` | Pull the latest images and restart |
| `make logs` | Follow the logs of every service |
| `make backup` | Dump the database into `./backups` now |
| `make restore FILE=backups/<name>.dump CONFIRM=yes` | Replace the database with that dump |

Backups run nightly at `BACKUP_TIME` (02:00 by default; if the Mac was asleep, as soon as it wakes) into
`./backups` (git-ignored). A dump is deleted once it is more than `BACKUP_RETENTION_DAYS` (14) whole days old,
so the last 14 to 15 nights are kept. `make restore` first saves a dump of the current data, then wipes the
schema and loads the chosen dump in one transaction.

## Work tracking

All work lives in Jira project **SCRUM**. Branches are `feature/SCRUM-n`; commits and PR titles start with the key
(see [.claude/skills/git-workflow](.claude/skills/git-workflow/SKILL.md)). Run `git config core.hooksPath .githooks` once per clone.

## Feedback

Create a Jira issue in SCRUM with the labels `feedback` and `prepwise` plus a kind label (`bug`, `change` or
`content`), and a priority (Medium if unsure). The hourly agent loop picks those up before other stories. See
[docs/feedback-triage.md](docs/feedback-triage.md) for what each label and priority means.
