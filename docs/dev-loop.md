# Dev loop: the scheduled agent run

The dev loop is a scheduled task in SM's Claude account. It works the SCRUM backlog without anyone
watching, one story at a time. It is the "Daily loop" in [workflow.md](workflow.md).

| | |
|---|---|
| Where it lives | SM's Claude account, as a scheduled task named "dev loop". It is not in this repo |
| Schedule | Hourly, from 2026-12-05 until the backlog is done |
| Runs in | A cloud session: no access to SM's Mac and no Maven Central, so CI on the pushed branch is the evidence |
| Per run | At most **one** story, merged through the merge gate in [CLAUDE.md](../CLAUDE.md) |
| Stops itself | When there is no eligible story, nothing is open except `needs-sm` PRs, and nothing was merged that run |

## What a run does

1. **Concurrency guard.** If an open PR or a remote `feature/SCRUM-*` branch got a push in the last
   45 minutes, another run is still working, so this run stops quietly. (This is a heuristic: a run that
   waits on CI for longer than that without pushing can overlap the next one.)
2. **Housekeeping.** Issues that are In Progress and whose `feature/<KEY>` PR is merged move to Done.
3. **Finish open work first.** An open `feature/SCRUM-*` PR gets SM's comments addressed, red CI fixed and
   a code-reviewer pass on the head SHA, and is then merged through the gate. If such a PR (one without
   `needs-sm`) can't be merged this run, the run ends there. A PR labelled `needs-sm` is left alone until
   SM answers on the PR or the Jira issue, and the run carries on to the next story. Only comments by SM count (see [workflow.md](workflow.md#daily-loop-from-phase-5)).
4. **Next story.** First `feedback` issues, then any other To Do issue labelled `prepwise`, highest
   priority first, then lowest key:

   ```
   project = SCRUM AND labels = prepwise AND labels = feedback AND issuetype in (Story, Task)
     AND status = "To Do" ORDER BY priority DESC, key ASC
   project = SCRUM AND labels = prepwise AND issuetype in (Story, Task)
     AND status = "To Do" ORDER BY priority DESC, key ASC
   ```

   An issue that needs SM to act (on his Mac, or in GitHub settings), or that depends on an unfinished
   story, is skipped with a single Jira comment saying why. The chosen story runs the slice in
   [workflow.md](workflow.md): tech-lead plan on the issue → scenarios → TDD → code-reviewer → PR.
5. **Report.** After a merge the issue moves to Done with a comment: PR, CI run, merge commit and how
   to try it. A phone notification goes to SM only when something needs him: a new `needs-sm` PR, CI red
   for three runs in a row on the same PR, or a run that couldn't work at all.

## What needs SM

- Answering a `needs-sm` PR (on the PR or its Jira issue). The next run applies the answer and merges.
- Stories the loop skips because only he can do them (for example Tailscale and the self-hosted runner
  for SCRUM-30, or the `ANTHROPIC_API_KEY` secret for SCRUM-16). These stay in To Do; a comment saying
  it's done is enough, because every run looks at To Do again.
- Changing merged work: file a Jira issue labelled `feedback` and `prepwise` (the loop ignores issues
  without `prepwise`). The loop takes feedback first. Kind labels and what each priority means:
  [feedback-triage.md](feedback-triage.md).
- Re-enabling the task after it has stopped itself, if new work is filed after the backlog emptied.

## Pausing or changing it

Pause, resume or edit the task in SM's Claude scheduled tasks. The prompt below is a copy of the stored
prompt, so a change can be reviewed in a PR and the task recreated if it's lost. **When the stored
prompt changes, update this copy in the same change (and the other way round).** If the copy
disagrees with CLAUDE.md or workflow.md, those win: the prompt itself says so. workflow.md adds two
rules the stored prompt doesn't spell out: only SM's comments count, and a run that can't merge its
open PR ends instead of starting another story.

## Stored prompt (copy, 2026-12-05)

````text
You are the Prepwise agent team's dev loop. It runs every hour. Each run moves the backlog forward by at most ONE story, merging it through the merge gate in CLAUDE.md. SM (the owner) asked on 2026-12-05 for this to loop until every story is done. He reviews merged work afterwards and files `feedback` issues.

## 0. Setup
- Attach the GitHub repo aiexploration/HelloAiAgents with push access (add_repo), clone it, then run `git config core.hooksPath .githooks` in the clone.
- Read CLAUDE.md (above all the "Merge gate" section), docs/workflow.md and .claude/skills/git-workflow/SKILL.md and follow them exactly. They override anything below if they conflict.
- Jira: Atlassian MCP, cloudId d7ef8fbc-ecb2-4da8-a1f1-ef7117b6e49d, project SCRUM. GitHub GraphQL is blocked here, so use `gh api` REST only.

## 1. Concurrency guard
List open PRs and remote `feature/SCRUM-*` branches. If any of them had a commit pushed in the last 45 minutes, another run is probably still working: stop now, quietly, with no notification.

## 2. Housekeeping
For each SCRUM issue that is In Progress and whose `feature/<KEY>` PR is merged, move it to Done.

## 3. Finish open work first
If there is an open PR from a `feature/SCRUM-*` branch:
- Labelled `needs-sm`: if SM has answered since the label went on, apply the answer, remove the label and carry on. Otherwise leave it alone and go to step 4 (other stories can still go ahead unless they depend on it).
- Otherwise: address any SM comments (follow .claude/skills/receiving-code-review), fix red CI (.claude/skills/systematic-debugging), get the code-reviewer agent to review the head SHA, and merge once the merge gate passes. Then move the Jira issue to Done, comment the merge commit on it, and end this run (go to step 5).

## 4. Next story
Pick ONE issue. First look for feedback: `project = SCRUM AND labels = prepwise AND labels = feedback AND issuetype in (Story, Task) AND status = "To Do" ORDER BY priority DESC, key ASC`. If there is none: `project = SCRUM AND labels = prepwise AND issuetype in (Story, Task) AND status = "To Do" ORDER BY priority DESC, key ASC`.
- Skip any issue that needs SM to act on his Mac (installing Tailscale, registering a runner) or that depends on an unfinished story, and comment on it in Jira saying why (once only, not every run).
- Run the slice from docs/workflow.md with the project agents: tech-lead (move the issue to In Progress, post the plan as a Jira comment, create branch `feature/<KEY>`) → qa-bdd-engineer (scenarios first) → backend-engineer and/or frontend-engineer (strict TDD) → code-reviewer (fix every blocker; re-review after fixes).
- Keep it to one vertical slice, ideally under 400 changed lines.
- Maven Central is unreachable from cloud sessions: push the branch and use the GitHub Actions run as evidence. Never claim tests pass without the run's conclusion.
- Open the PR via REST with the Jira link on the first line of the body. Recommended defaults go under "Decisions for you". Anything that must wait for SM goes under "Open questions for SM", and the PR gets the `needs-sm` label instead of being merged.
- If the merge gate passes, squash-merge, move the issue to Done and comment the PR and merge commit on it. If CI is still red at the end of the run, leave the PR open. The next run picks it up in step 3.

## 5. Stop condition and report
- If step 4 found no eligible story, nothing is open except `needs-sm` PRs, and nothing was merged this run, the backlog is done: disable this scheduled task with update_trigger (enabled=false) and send SM a PushNotification summarising what was finished, what was skipped and why, and any `needs-sm` PRs.
- Otherwise send PushNotification only when something needs SM: a new `needs-sm` PR, CI red for 3 runs in a row on the same PR, or a run that couldn't work (access denied, a tool failing). Routine merges need no notification; the merged PR and its Jira comment are the record. Add a one-line SendUserMessage with the merged PR link.

## Hard rules
- Merge only through the merge gate. Never push to main. Never weaken CI or a hook. Never edit a scenario's expected outcome to make a build pass.
- No secrets and no real child data in git.
- At most one story per run.
````
