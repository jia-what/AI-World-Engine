# World Runtime Design

> AI World Engine — Architecture Document  
> Status: Accepted  
> Foundation: v1.0  
> Depends on: [00-glossary.md](./00-glossary.md)  
> Referenced by: [02-world-state.md](./02-world-state.md), [03-state-transition-pipeline.md](./03-state-transition-pipeline.md)  
> Last Reviewed: 2026-07-15  
> Scope: Conceptual design only — how a world actually runs  
> Non-goals: databases, APIs, frameworks, deployment, code  
> Accepted by: [ADR 0001](./adr/0001-foundation-v1-accepted.md)

---

## 1. Purpose

This document answers one question:

> **How does the world actually run?**

It defines the **World Runtime**: the conceptual engine that advances a living world over time through player interaction, constrained generation, and authoritative state commits.

This document does **not** define:

- the detailed structure of World State
- the full State Transition Pipeline
- the Memory Model
- the Scenario / Plugin Model
- storage, networking, or implementation technology

Those concerns are reserved for later architecture documents. Where this document must mention them, it treats them as **neighboring concepts**, not as specifications.

---

## 2. Positioning

### 2.1 Relationship to the Product Constitution

The Project Constitution states the product philosophy:

- This is an AI-driven **World Engine**, not a chatbot and not a pre-written visual novel.
- Stories emerge from interaction among Player, World, NPCs, Quests, Events, and AI.
- **World State** is permanent; raw conversation history is not the source of truth.
- The engine must remain **scenario-independent**.

The World Runtime is the missing operational core between that philosophy and any future software architecture.

### 2.2 One-sentence definition

**World Runtime** is the authority that owns *how a world instance progresses*: it accepts player intent, orchestrates proposals, enforces commit rules, updates the canonical world, and returns what the player experiences next.

### 2.3 Core principle

```text
AI proposes.
Runtime validates and commits.
Instance Truth is the lasting authority
(World State snapshot + Committed Event History).
```

The Runtime may *use* AI, but AI never *owns* the world.

---

## 3. What “Running a World” Means

A world is **running** when there exists an active **World Instance** whose state can change through a controlled progression loop.

Running does **not** mean:

- continuously generating text in the background with no player
- freely inventing facts that bypass World State
- replaying a fixed script
- storing an ever-growing chat log as the world itself

Running **does** mean:

1. The world has a current canonical state.
2. Something external (usually the player) introduces **intent**.
3. The Runtime produces a **proposal** for what should happen next.
4. The Runtime **accepts or rejects** that proposal against world constraints.
5. Accepted effects are **committed** to World State.
6. The player receives a **presentation** of the outcome (narrative, signals, options, etc.).
7. The instance remains consistent and resumable.

If step 4–5 are missing, the system is chatting.  
If step 3 is missing and everything is pre-authored, the system is a traditional branching narrative.  
The Runtime exists to keep the system in the middle: **emergent, but governed**.

---

## 4. Core Concepts

### 4.1 World Template

A **World Template** is the reusable definition of a world (or scenario pack): background, rules, initial entities, goals, and scenario-specific behavior hooks.

The Runtime does **not** invent the meaning of a template. Templates are provided by the Scenario / content layer (specified later).

A template is **not** what the player is playing inside. It is the blueprint.

### 4.2 World Instance

A **World Instance** is a concrete playthrough created from a template.

It has:

- identity as a distinct run
- a current **World State** (canonical)
- a lifecycle (see §6)
- a history of committed outcomes (conceptually; persistence format is out of scope)

The Runtime operates on **instances**, not on templates.

### 4.3 Instance Truth / World State (neighbor concepts)

**Instance Truth** is the full authoritative truth of an instance: **World State** (current snapshot) plus **Committed Event History**.

**World State** is the current authoritative snapshot — what is true *now*.

Detailed domains and invariants belong to [World State Design](./02-world-state.md).

Runtime rule:

> No lasting world fact exists unless it is represented in Instance Truth. Conversation text alone is never enough.

### 4.4 Player Intent

**Player Intent** is the Runtime’s input boundary.

Intent is not necessarily raw text. Conceptually it may include:

- free-form speech or action description
- selecting an option
- moving to a location
- using an item
- accepting / rejecting a quest
- waiting / resting / advancing time (if allowed)
- system intents (load, pause, abandon) that affect lifecycle rather than fiction

The Runtime’s job begins when intent is received. How UI captures intent is out of scope.

### 4.5 Proposal

A **Proposal** is a candidate description of what should happen as a result of intent.

A proposal may include:

- narrative to show the player
- candidate state changes
- candidate new facts (NPC reactions, rumors, events)
- candidate scenario signals (e.g. learning feedback), if the active scenario defines them

Proposals are **ephemeral and untrusted** until committed.

AI is one possible **Proposal Source**. Rules engines, scripts, or scenario logic may also propose. The Runtime treats all proposal sources as non-authoritative.

### 4.6 Commit

A **Commit** is the Runtime act of accepting a validated subset of a proposal and applying it to the World Instance.

After commit:

- World State reflects the new truth
- rejected parts of the proposal do not silently become world facts
- the instance can be resumed from the committed result

Commit is the hard boundary between imagination and reality inside the engine.

### 4.7 Presentation

**Presentation** is what the player perceives after a commit (or after a rejected attempt that still needs a response).

Presentation may be streamed narration, state-facing UI signals, errors, or clarifications. Presentation must not invent canonical facts that were not committed. It may embellish *style*, not *truth*.

### 4.8 Runtime Session

A **Runtime Session** is a temporary execution context attached to a World Instance while a player is actively interacting.

Distinction:

| Concept | Durability | Role |
|--------|------------|------|
| World Instance | Long-lived | The playthrough |
| Runtime Session | Short-lived | The active “now playing” execution |
| World State | Long-lived | Canonical truth of the instance |

An instance can exist without an active session (saved, paused).  
A session without an instance is meaningless.

### 4.9 World Time

**World Time** is diegetic time inside the fiction (hour, day, era, etc.), if the scenario uses it. See glossary.

World Time advances only through Runtime-approved progression (for example: an action that costs time, an explicit wait, or a scenario tick). Real-world clock time does not automatically equal World Time unless a scenario explicitly defines that policy.

V1 conceptual default: **player-driven time**. The world does not need a continuous background simulation to be “running.”

---

## 5. Responsibilities

### 5.1 World Runtime owns

1. **Instance lifecycle** — create, start, pause, resume, complete, abandon.
2. **Progression orchestration** — drive the core loop from intent to commit to presentation.
3. **Authority of commit** — decide what becomes real in the world.
4. **Consistency gate** — refuse proposals that violate active world rules / invariants (details of checks belong with World State & Pipeline docs, but the gate belongs here).
5. **Boundary enforcement** — keep AI, memory, and scenario plugins on the correct side of the commit line.
6. **Resumability** — ensure an instance can continue later from committed truth, not from chat recall.

### 5.2 World Runtime does not own

1. **World State schema** — structure and invariants vocabulary (World State Design).
2. **How proposals are validated step-by-step** — detailed pipeline stages (State Transition Pipeline Design).
3. **How context is remembered or summarized** — Memory Model Design.
4. **Scenario content and pedagogy** — Scenario / Plugin Model Design.
5. **User accounts, permissions implementation, deployment** — product / platform concerns.
6. **LLM provider choice or prompt text** — engineering / AI adapter concerns.

The Runtime may *call* those neighbors. It must not *become* them.

---

## 6. Instance Lifecycle

```text
                    ┌──────────┐
                    │ Created  │
                    └────┬─────┘
                         │ start
                         ▼
                    ┌──────────┐
             ┌──────┤  Active  │◄─────┐
             │      └────┬─────┘      │
             │ pause     │            │ resume
             ▼           │            │
        ┌─────────┐      │       ┌────┴────┐
        │ Paused  │──────┘       │ (from   │
        └─────────┘              │ Paused) │
                                 └─────────┘

        Active/Paused ──complete──► Completed
        Active/Paused ──abandon───► Abandoned
```

### 6.1 Created

Instance exists; initial World State has been established from the template. No player progression yet, or only prologue commit has been applied.

### 6.2 Active

A Runtime Session may process intents. The world can progress.

### 6.3 Paused

No progression commits occur. Canonical state is frozen. Useful for leaving and returning.

### 6.4 Completed

The instance reached a scenario-defined end condition. It remains readable / replayable as history, but normal progression stops.

### 6.5 Abandoned

The player (or system) terminated the run before completion. Treated as terminal for progression.

### 6.6 Lifecycle rules

- Only **Active** instances accept story-progression intents.
- Lifecycle transitions themselves are Runtime operations, not AI decisions.
- “Completed” is determined by **committed state + scenario rules**, not by the AI declaring an ending in prose alone.

---

## 7. The Core Progression Loop

This is the heart of “how the world runs.”

```text
                 ┌─────────────────────────┐
                 │     World Instance      │
                 │   (canonical state)     │
                 └────────────▲────────────┘
                              │ commit
                              │
Player Intent ──► Orchestrate ──► Proposal ──► Validate ──► Commit ──► Present
                       │                         │
                       │                         └── reject / repair path
                       │
                       └── uses Memory + Scenario constraints + Proposal Source (e.g. AI)
```

### 7.1 Stages (conceptual)

1. **Receive Intent** — Player (or system) submits intent to an Active instance session.
2. **Assemble Context** — Runtime asks neighboring layers for what is needed to think about this intent (state snapshot, relevant memory, scenario rules). *How memory is selected is not defined here.*
3. **Generate Proposal** — One or more proposal sources suggest narrative and candidate effects.
4. **Validate** — Runtime applies constraints: legality, consistency, scenario rules, authority limits.
5. **Commit or Reject**
   - **Commit:** apply accepted effects; World State advances; record progression.
   - **Reject:** World State unchanged (or only non-world bookkeeping changes); player still receives a presentation explaining failure / clarification.
6. **Present** — Deliver outcome to the player without promoting uncommitted facts into truth.
7. **Await next Intent** — Instance remains Active unless lifecycle changes.

### 7.2 Loop properties

- **Discrete:** the world advances in commits, not in unbounded free association.
- **Governed:** every lasting change passes the commit gate.
- **Interruptible:** pause/resume does not require remembering ephemeral proposals.
- **Scenario-agnostic at the loop level:** English learning, detective play, or RPG all ride the same loop; only constraints, content, and optional signals differ.

### 7.3 Relation to the Pipeline document

The **Progression Loop** is Runtime’s coarse cycle.  
The [State Transition Pipeline](./03-state-transition-pipeline.md) refines a single progression attempt (ordering, Effects, partial commits, commit binding).

This Runtime document owns that **the loop exists** and that **Commit is mandatory**.  
The Pipeline document owns **how one transition is processed**.

---

## 8. Modes of Advancement

### 8.1 Player-Driven Advancement (default)

The world progresses primarily when the player submits intent.

This is the default conceptual mode for Version 1.

Implications:

- No requirement for continuous background simulation.
- “Immersion” comes from consistent state and responsive depth, not from an always-on tick loop.
- Idle instances cost no world progression.

### 8.2 System-Driven Advancement (optional extension)

Some scenarios may request system intents, for example:

- scheduled world events
- time skip resolution
- NPC-initiated interruptions when the player returns

These are still Runtime-mediated: they enter as intents/proposals and must commit to become real.

They are **not** required to define Runtime itself.

### 8.3 What we deliberately do not assume in V1 conceptual design

- full autonomous multi-agent worlds running without a player
- real-time lockstep simulation
- multiplayer shared authorship of one instance

The Runtime model should not forbid these forever, but it must not depend on them to be coherent.

---

## 9. Authority and Trust Boundaries

```text
┌──────────────────────────────────────────────────────────┐
│                     World Runtime                         │
│                                                          │
│   Intent In ──► Propose ──► Validate ──► Commit ──► Out  │
│                    ▲                      │              │
│                    │                      ▼              │
│              Proposal Sources        World State         │
│              (AI / rules /             (canonical)       │
│               scenario logic)                            │
└──────────────────────────────────────────────────────────┘
```

### 9.1 Trust levels

| Actor | Trust | May do | Must not do |
|------|-------|--------|-------------|
| Player | Untrusted input | Submit intent | Directly rewrite canonical state |
| AI / generators | Untrusted proposer | Suggest narrative & effects | Commit state |
| Scenario rules | Trusted constraints | Bound legality / goals / plugins | Bypass Runtime commit |
| Runtime | Authority | Validate & commit | Treat prose as state |
| Instance Truth | Source of truth | Represent committed reality (snapshot + history) | Depend on chat logs |

### 9.2 Invariant

> If a fact matters later, it must survive in **Instance Truth**, not as something the model “remembered saying.”

---

## 10. Interaction with Neighboring Concepts

These interactions define boundaries without specifying neighbor designs.

### 10.1 Runtime ↔ World State

- Runtime reads World State to understand the current world.
- Runtime writes World State **only through commit**.
- World State does not spontaneously change.

### 10.2 Runtime ↔ State Transition Pipeline

- Pipeline is the refined mechanism inside orchestration (context → proposal → validate → commit).
- Runtime is the owner of *when* the pipeline runs and *that* commits are required.
- Pipeline is the owner of *how* a single transition is processed in detail.

### 10.3 Runtime ↔ Memory Model

- Memory helps assemble context for proposals and presentations.
- Memory is not canonical truth.
- Runtime must not promote memory summaries into state without commit-quality validation.

### 10.4 Runtime ↔ Scenario / Plugin Model

- Scenario supplies template content, rules, and optional evaluation hooks.
- Runtime remains scenario-independent: it executes the same loop for every scenario.
- Scenario code/content may propose or constrain; it may not silently become the database of truth outside commit.

### 10.5 Runtime ↔ Player-facing experience

- Runtime provides outcomes and lifecycle.
- Presentation style, immersion UX, and client technology are outside this document.
- Conceptual constraint: presentation must not contradict committed state.

---

## 11. Consistency Model (Conceptual)

The Runtime guarantees **commit-level consistency**, not “the AI never contradicts itself in wording.”

Meaning:

- After each successful commit, the instance has one canonical state.
- Narration may vary in tone; facts must not diverge from state.
- If a proposal would break invariants, it is rejected or reduced until safe.
- Two different narrative phrasings of the same committed fact are allowed; two different facts for the same committed slot are not.

Exact invariant lists belong to World State Design.

---

## 12. Failure and Rejection (Conceptual)

The world keeps running only if failure is explicit.

Categories:

1. **Intent unclear** — no commit; ask for clarification / offer safer options.
2. **Intent illegal** — violates rules or state; reject effects; present in-world or system refusal.
3. **Proposal unsafe / inconsistent** — validate fails; do not commit hallucinated effects.
4. **Proposal source unavailable** — Runtime may fail the turn, retry, or use a degraded proposal path; it must not invent authoritative state to “fill silence” without a defined policy.

Hard rule:

> A generator outage or hallucination must not corrupt Instance Truth.

---

## 13. Non-Goals of This Document

This document intentionally does **not** decide:

- JSON schemas, tables, or storage engines
- REST/SSE API shapes
- monolith vs microservices
- choice of LLM framework
- prompt content
- frontend stack
- multiplayer networking
- full UGC authoring workflow

It does not fully specify Memory, World State field catalogs, or Plugin SPI — only their Runtime-facing boundaries. Pipeline detail lives in the Pipeline document.

---

## 14. Version 1 Intent (Conceptual)

For Version 1, the Runtime should be considered successful if it can support this vertical slice:

> Create a World Instance from a template → accept player intents in a loop → propose outcomes → commit only valid effects → present results → pause/resume later with the same canonical truth → eventually complete or abandon.

Depth of story, number of systems, and scenario richness can be small.  
**Governed progression** cannot be optional.

---

## 15. Open Decisions

| ID | Question | Status | Resolution / Recommendation |
|----|----------|--------|-------------------------------|
| OD-1 | Is V1 advancement strictly player-driven? | **Accepted** | **Yes.** System-driven ticks are an extension point only. |
| OD-2 | Can one World Instance have multiple concurrent active sessions? | **Accepted** | **No for V1.** At most one active progression session per instance. |
| OD-3 | Are partial commits allowed? | **Resolved** | **Yes.** Prefer partial safe commit when Presentation can stay honest. Detail: Pipeline §6.3. |
| OD-4 | Where does event history belong? | **Resolved** | Part of **Instance Truth**; World State is the snapshot. Naming: World State Design §4 / OD-S1. |
| OD-5 | Who may end a run? | **Accepted** | **Both.** Complete via rules; Abandon via player/system lifecycle intent. |

Further meaning changes to these decisions require an ADR after Foundation v1.0.

---

## 16. Summary

The World Runtime is the engine’s **progression authority**.

It runs worlds by:

1. Instantiating templates into durable instances
2. Advancing those instances through a governed intent → proposal → validate → commit → present loop
3. Keeping AI and other generators on the proposal side of the commit boundary
4. Treating **Instance Truth** as lasting authority (World State + Committed Event History)
5. Remaining independent of any single application scenario

Everything else in the architecture should hang off this model — not the other way around.

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-15 | Initial draft from architecture review follow-up |
| 2026-07-15 | Consistency patch + Accepted as Foundation v1.0 ([ADR 0001](./adr/0001-foundation-v1-accepted.md)) |
