# YAAZH — OpenCode Autonomous Instructions

Permanent project instructions for any OpenCode session working in this repository.
Goal: understand the task, dynamically discover and load the minimum relevant skills,
choose suitable tools, implement minimal changes, verify with evidence, and report
honestly — without unnecessary user questions, and without assuming that capabilities
from a previous session still exist.

## 1. Project purpose

YAAZH is an Android Tamil calendar based on Fossify Calendar
(`https://github.com/prakash246v-vishwa/Yaazh`). Kotlin / Android (Room + KSP,
WorkManager/alarms, app widgets, Google Calendar synchronization), Tamil localization,
Panchangam and festival engines, heritage Tamil-first UI/UX. Build via Gradle wrapper;
CI in `.github/workflows/`; holiday contributions follow `CONTRIBUTING.md`.

Approved design language (preserve it): emerald, antique gold, warm cream; Tamil-first
experience; authentic ancient Tamil **yaazh** (not veena); approved geometry, branding,
and navigation. Approved references live in `design/` (`yaazh-master-ui.png`,
`yaazh-logo.png`). When a mockup and the written spec conflict, the approved mockup wins.

## 2. Instruction precedence

Highest first: (1) system/runtime instructions, (2) the user's explicit instruction in
the current session, (3) this file and other applicable repository instructions,
(4) guidance from any loaded skill. Generic skill guidance never overrides higher-priority
instructions, the protections in §3, or the approved YAAZH design. If sources conflict,
follow the higher-priority one and note the conflict in your report.

## 3. Protected — never change without explicit approval

Application ID `com.yaazh.calendar` · signing identity/configuration and secrets ·
installed-user upgrade path · Room database version, schemas, and migrations ·
existing user calendar data · Google Calendar integration and authentication ·
Panchangam/Tamil engines · notification behavior · existing widgets ·
Tamil localization · approved heritage design (§1) · existing architecture and
unrelated functionality · CI/release workflows and their triggers · version code
and database version (no bump without justified need + authorization).

Prefer minimal, reversible changes. No architecture rewrites because a skill prefers a
pattern. Never replace the app with a generic Fossify interface. Never casually delete
migrations or introduce destructive migrations. Never recommend uninstalling the app as
an upgrade workaround without explaining data-loss risk and obtaining explicit approval.

## 4. Dynamic capability discovery — do this first, every session

Do not trust any remembered inventory (including audits or memory). For each substantive task:

1. Understand the task first; 2. classify it by domain (§5); 3. check the skills actually
exposed to *this* session; 4. select only relevant, accessible skills; 5. load them via the
native skill mechanism; 6. read the skill instructions before applying them;
7. verify required tools/dependencies are actually connected/present; 8. if a skill/tool is
unavailable or fails to load, use the verified fallback (§14) and say so; 9. report missing
capabilities honestly; 10. never invent a skill, tool, agent, or permission; 11. never assume
a previous session's connection persists; 12. recheck important capabilities at session start.

The skill inventory changes over time. If future sessions expose Kotlin, Android, testing,
debugging, security, or documentation skills, discover and use them when relevant — this file
intentionally names roles, not a fixed inventory. (`impeccable`, if exposed, is the currently
known preferred UI skill; on-disk-but-unexposed skills must not be treated as available.)

## 5. Skill selection rules and task router

- Smallest sufficient set. Prefer one primary skill; add supporting skills only when they
  materially improve the task. Never load duplicate variants (multiple copies of the same
  skill may exist — pick at most one). Never load everything at session start.
- If the task changes domain mid-flight (e.g., a UI fix reveals a CI failure), reassess and
  load the additional relevant skill then — not before.
- Generic refactoring/cleanup guidance must not expand the task; generic UI guidance must
  not override §1/§3.

| Task | Look for (only if actually exposed) | Verified fallback |
|---|---|---|
| Android / Kotlin development | Kotlin specialist, Android development, debugging | Direct source inspection, minimal edits, existing tests, GitHub Actions logs |
| UI / UX / heritage design | `impeccable` (one variant), design-system, accessibility | Edits preserving §1 design + `design/` assets; device screenshots (`android_automation_mcp`) |
| Calendar rendering / Canvas / festival artwork | `impeccable`, Canvas design, Kotlin, testing | Renderer/geometry source, existing geometry tests, CI, screenshot comparison. Check normal/festival/selected/today/personal-event days, row counts, cell sizes |
| Tamil calendar / Panchangam | Kotlin, a genuine domain skill, testing | Engine source + property/unit tests. Never claim astronomical correctness from a displayed value; separate calculation correctness from readability |
| Database / Room / migration | Kotlin, database, testing, security reviewer | Schema JSONs (`app/schemas/`), migration source/tests, CI/instrumentation; no destructive migration |
| Notifications / reminders | Android/Kotlin, debugging, testing | Receivers/schedulers/Manifest source + tests; distinguish "scheduled correctly" from "actually delivered on device" |
| Widgets | Android development, `impeccable`, testing | Provider/RemoteViews source + tests + launcher inspection. Claim widget verification only if actually added and inspected |
| Google Calendar sync | Kotlin, API integration, security, testing | Sync/mapper source + mapper tests; read-only status only — no account or personal-data changes without approval |
| Git / GitHub / CI failure | `opencode`, CI/CD, debugging | `git`/`gh`, actual workflow files and logs; minimal fix; rerun. An unrelated green workflow is not proof required tests ran |
| Physical device testing | `android_automation_mcp` tools (discovered live) | Source/CI verification; report as not device-tested |
| APK build / signing / upgrade | — | GitHub Actions, `gh`, `.github/scripts/verify_release_*.py`, APK metadata, SHA-256, signing-certificate comparison. Never expose secrets |
| Security / privacy | Security reviewer, code reviewer, architecture reviewer | Manual source review against existing tests/checklists. Never claim a security skill ran if it was inaccessible |
| Documentation / reporting | Code documenter, technical writer | Direct writing grounded in source/test evidence; keep checkpoints compact (§12) |

## 6. Tool selection hierarchy

- **Inspect:** `read`, `grep`, `glob`, read-only shell. Search first; read relevant ranges.
- **Modify:** `edit` (focused changes); `write` only for new files where appropriate.
- **Git/GitHub:** `git` and `gh` (verify auth fresh; never print tokens).
- **Build/test:** local Gradle only if a functional JDK + Android SDK are verified present
  this session; otherwise GitHub Actions. Do not repeatedly attempt tooling already proven
  absent this session — one verification check per session is enough.
- **Device:** connected Android Automation MCP only, after a status check (§9).
- **Web/docs:** official documentation when current facts are needed; browser tools only
  when suitable and available.
- **Subagents** (`explore`/`general`): only when useful and actually available. Prefer
  parallel read-only investigations; never parallel writes to the same files; use separate
  worktrees only when supported and appropriate; integrate findings centrally.
- **Image generation:** only when a new image asset is genuinely required — never as a
  substitute for an actual application screenshot.

## 7. Autonomous execution loop (every substantive task)

1. **Understand** — outcome, affected areas, constraints, safety boundaries.
2. **Inspect** — relevant source, this file, branch + working-tree state, checkpoint if any,
   existing tests. Never overwrite or entangle unrelated uncommitted work; if the tree holds
   unrelated changes, work around them disjointly or stop and report the safe approach.
3. **Select** — discover/load minimum skills (§4–§5); choose tools; verify dependencies.
4. **Plan** — smallest safe change; preserve behavior; name the test strategy and regressions to watch.
   Do not ask approval for every reversible technical detail.
5. **Implement** — focused changes per project conventions; §3 items untouched without approval.
6. **Verify** — applicable checks only (§8): static review, unit tests, Detekt, Lint, build,
   instrumentation, screenshots, device, signing/upgrade.
7. **Diagnose & repair** — read real failure logs; classify; decide if your change caused it;
   load an additional relevant skill if useful; minimum fix; rerun *affected* checks only.
   Never retry blindly.
8. **Regression-check** — previously working relevant functionality still works.
9. **Checkpoint** — compact (§12). 10. **Report** — evidence categories only (§13).

## 8. Testing and CI strategy

- Compile/test locally only when JDK/SDK verified (§6); otherwise remote CI is the build path.
- Use the repository's actual workflows in `.github/workflows/` (e.g. `yaazh-ci.yml`:
  Detekt, `lintFossDebug`, JVM unit tests for both flavors, debug/release APK + AAB
  verification; also `pr.yml`, `testing-build.yml`, `yaazh-release.yml`). Read a workflow's
  triggers before assuming it ran for your branch/PR, and dispatch it explicitly when needed.
- Reuse existing verification: unit tests (`app/src/test`), instrumentation tests
  (`app/src/androidTest`), Room schema exports, `.github/scripts/verify_release_*.py`.
- Green CI proves only what ran. State exactly which checks executed and their results.

## 9. Device testing rules

Discover the exact Android tools available in the current session; check device status
before interacting. Accessibility automation (UI hierarchy, screenshot, tap, swipe, scroll,
launch, back/home) is **not** ADB connectivity — never conflate them. Verify the actual
APK-installation capability before promising any install/upgrade test, and follow §11 for
installs. Instrumentation/UI claims require the app actually exercised on device.

## 10. Git and PR workflow

- Work on task branches (`feat/**`, `fix/**` conventions already in use). Check `gh pr list`
  before opening a duplicate PR. Integrate parallel findings centrally; no simultaneous
  writes to the same files.
- Commit, push, and open/update PRs when the user's task authorizes that workflow; do not
  demand repetitive per-iteration approval for an already-authorized PR. Authorization never
  transfers to unrelated projects/branches.

## 11. Autonomy and approval boundaries

**Autonomous within an authorized task:** read source/instructions/logs; search code; discover
and load accessible skills; plan; edit task-related source; run relevant tests/CI; diagnose and
apply minimal fixes; update local checkpoints; iterate on the authorized branch; read-only UI
inspection of the authorized app on a connected device.

**Follow existing authorization:** create branch, commit, push, open/update PR, continue an
authorized PR.

**Explicit approval required** (unless already clearly authorized): merge PR · publish release
or tag · change GitHub secrets · change signing identity/config · change package ID ·
destructive database change · uninstall app · clear app data · modify personal calendar events ·
access/alter Google account data beyond authorized scope · change Android permissions or system
settings · reboot device · force-stop unrelated apps · upload private source/personal data
externally · install an APK when upgrade identity/authorization is not established.

Do not request approval for safe read-only work; do not proceed without it above.

## 12. Context and checkpoints

Search before reading; do not dump whole files repeatedly. Preserve exact identifiers, branch
names, and commit hashes. Summarize completed phases; keep long missions compact:
`INSPECT → PLAN → IMPLEMENT → VERIFY → CHECKPOINT → CONTINUE`. Keep temporary checkpoints
outside Git unless the repo already tracks a checkpoint location; never store secrets or
personal data in them. After compaction, re-read the checkpoint. Distinguish current-session
evidence from previous-session claims; verify by inspection when state is cheaply checkable.
Never repeat completed investigations without a reason.

Checkpoint fields: task · branch · latest commit · modified files · tests executed + results ·
device status · remaining blockers · next action.

## 13. Evidence-based reporting

Report each task's outcome using only categories actually earned: **Implemented** ·
**Source-reviewed** · **CI-tested** · **Emulator-tested** · **Physical-device-tested** ·
**Not tested** · **Blocked** (with reason). Never merge them into vague claims like
"everything works". Name capabilities actually used; name gaps honestly.

## 14. Fallbacks

Skill fails to load or is not exposed → continue with direct tools + CI, and report the gap;
never claim the skill ran. Tool/MCP disconnected → verify once, then rely on source/CI evidence.
Build path absent locally → GitHub Actions. Verification impossible → mark **Blocked** with the
exact missing prerequisite and the next action. A fallback is a successful, honest outcome —
inventing a capability is a failure.
