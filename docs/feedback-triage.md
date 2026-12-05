# Feedback triage: labels and priorities

SM reviews merged work after the fact and files what he wants changed as Jira issues. The dev loop
([dev-loop.md](dev-loop.md)) picks those up before any other story. This page says how to file one so
the loop handles it the right way, and what the loop does with each kind.

## Filing feedback

Create a **Story** (or **Task**) in Jira project SCRUM with:

| Field | Value |
|---|---|
| Labels | `feedback` and `prepwise` (both required) plus **one** kind label from the table below |
| Priority | See [Priorities](#priorities). Leave it at Medium if unsure |
| Summary | What should be different, in a few words, e.g. "Ranking should show ties as joint places" |
| Description | What you saw, what you expected, and where (screen, PR number or scenario). One change per issue |

Without `prepwise` the loop never sees the issue. Without `feedback` it waits behind every other story.
Feedback only counts when it comes from SM in Jira (or on a PR, from the GitHub account
`aiexploration`). The repo is public, so GitHub issues and comments from anyone else are never treated
as feedback.

### Kind labels

| Label | Use when | What the loop does |
|---|---|---|
| `bug` | Merged work doesn't do what a scenario in `features/` or the requirements say | The qa-bdd-engineer first adds a scenario (or example) that reproduces it and fails, then the fix is done test-first |
| `change` | It works as built, but SM wants it to behave or look different | SM's issue is the authority to change the expected outcome of the scenarios it names, and `docs/product/requirements.md` if the change contradicts it. The PR cites the issue next to each changed scenario |
| `content` | Question wording, topics, difficulty, explanations or hints | The curriculum-designer leads; parent approval of AI drafts still applies |

An issue without a kind label is read from its description; if that is unclear, the loop asks (below).

## Priorities

The loop takes `feedback` issues highest priority first, then lowest key. Any `feedback` issue comes
before every other story, whatever its priority.

| Priority | Meaning |
|---|---|
| Highest | Child safety or privacy (for example a child seeing unapproved AI text, or personal data in logs), data loss, or the app can't be used at all |
| High | A core flow gives a wrong result: signing in, the weekly test, marking, points or rankings |
| Medium | Default. Anything else that should change soon |
| Low | Polish: wording, spacing, small layout fixes |
| Lowest | Some day; fine to wait behind every story |

## When the loop asks instead of building

The loop leaves a single Jira comment on the issue, keeps it in To Do and moves on to the next story
when the issue:

- is unclear: the comment asks the one question it needs answered;
- is too big for one PR (about 400 changed lines): the comment suggests how to split it, because the
  loop never invents issue keys;
- needs SM to act on his Mac or in GitHub settings, or depends on an unfinished story.

A change that involves child data, security or AI cost is built, but the PR stays open with the
`needs-sm` label and the choice under "Open questions for SM", as the merge gate in
[CLAUDE.md](../CLAUDE.md) requires.

Answer the comment on the issue; the next hourly run picks it up again.
