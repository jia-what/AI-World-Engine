# AI World Engine — Glossary

> AI World Engine — Architecture Document  
> Status: Accepted  
> Foundation: v1.0  
> Depends on: none (naming authority)  
> Referenced by: [01-world-runtime.md](./01-world-runtime.md), [02-world-state.md](./02-world-state.md), [03-state-transition-pipeline.md](./03-state-transition-pipeline.md), [README.md](./README.md)  
> Last Reviewed: 2026-07-15  
> Scope: Authoritative concise definitions for project ubiquitous language  
> Non-goals: Full architecture explanations; implementation details  
> Authority: Prefer this file when documents disagree on naming  
> Accepted by: [ADR 0001](./adr/0001-foundation-v1-accepted.md)

---

## How to use this document

1. Every architecture document should reuse these terms **as defined here**.
2. If a new term is needed, add it here **before** spreading it across docs.
3. If a definition must change, update this file first, then align dependent documents.
4. This glossary does **not** replace design documents. It freezes **names and meanings**.

### Two categories used below

- **Design principle** — a product/architecture invariant that guides decisions.
- **Structural concept** — a named part of the engine’s conceptual model.

---

## A. Core Design Principles

### Continuity

**Design principle.**  
The requirement that a world continues to exist, remember what it must remember, and evolve consistently across turns, sessions, and resumptions.  
Continuity is a product goal. It is **not** a subsystem.

### Persistence

**Implementation concern (not a core product principle).**  
The technical act of storing data across process or machine boundaries.  
Persistence can support Continuity, but is not the purpose of World State.

### Propose / Commit Principle

**Design principle.**  
Generators (including AI) may only **propose** candidate outcomes.  
Only Runtime may **commit** lasting truth into Instance Truth.

### Scenario Independence

**Design principle.**  
The engine’s core progression and truth model must not hard-depend on one application domain (for example English learning). Scenarios plug into the engine; they do not redefine its kernel.

---

## B. World and Execution

### World

**Structural concept (informal umbrella).**  
The fictional domain being experienced: its rules, entities, relationships, and evolving reality.  
In precise architecture speech, prefer **World Template** or **World Instance** instead of bare “World,” except when speaking loosely about the product domain.

### World Template

**Structural concept.**  
The reusable blueprint of a world or scenario pack: initial content, rules, and hooks used to create playthroughs.  
A template is not what the player is currently playing inside.

### World Instance

**Structural concept.**  
A concrete playthrough created from a World Template.  
It has identity, lifecycle, and Instance Truth.  
Runtime executes **instances**, not templates.

### Runtime (World Runtime)

**Structural concept.**  
The progression authority of the engine — conceptually the “operating system” of a World Instance.  
It receives intent, orchestrates proposals, validates, commits truth, and returns outcomes.  
Runtime governs *how the world may change*; it is not the world’s content itself.

### Runtime Session

**Structural concept.**  
A temporary execution context attached to a World Instance while a player is actively interacting.  
An instance can exist without an active session (for example when paused).

### Player Intent

**Structural concept.**  
An input request that asks Runtime to progress or manage an instance (for example speak, act, choose, wait, pause, abandon).  
Intent is untrusted input, not a direct state write.

### Progression Loop

**Structural concept.**  
The conceptual cycle by which an Active instance advances:  
Intent → assemble context → Proposal → Validate → Commit / Reject → Presentation → await next Intent.  
The **State Transition Pipeline** is the detailed procedure for one such progression attempt.

### World Time

**Structural concept.**  
Diegetic time inside the fiction of a World Instance (hour, day, era, etc.), when the Scenario uses it.  
World Time advances only through Runtime-approved progression; it is not automatically equal to real-world clock time.

---

## C. Truth Model

### Canonical Truth

**Structural concept.**  
Facts that the engine treats as authoritative for a World Instance: accepted by initialization or Commit, structured enough to constrain the future, and durable across pause/resume.  
Canonical truth outranks narration, chat logs, and memory aids.

### Instance Truth

**Structural concept.**  
The full authoritative truth model of a World Instance: **World State + Committed Event History**.

### World State

**Structural concept.**  
The current authoritative **snapshot** of a World Instance — what is true *now*.  
World State is the primary read model for progression decisions.  
It exists to serve **Continuity**, not merely to be persisted.

### Committed Event History

**Structural concept.**  
The ordered record of meaningful committed outcomes for an instance — what was accepted as having changed.  
Together with World State, it forms Instance Truth.

### Event

**Structural concept.**  
One recorded committed outcome (or a coherent group of committed effects) in Committed Event History.  
An event is not raw chat. Uncommitted narrative mentions are not events.

### Commit

**Structural concept / action.**  
The Runtime act of accepting validated effects and writing them into Instance Truth (updating World State and appending history as needed).  
After Commit, those effects are canonical.

### Proposal

**Structural concept.**  
An untrusted candidate description of what might happen next, often including draft narration and candidate effects.  
A Proposal has no authority until Commit.

### Proposal Source

**Structural concept.**  
Anything that can produce a Proposal (for example AI, rules engine, scripted scenario logic).  
All proposal sources are non-authoritative.

### Validate / Validation

**Structural concept / action.**  
The Runtime-governed check that a Proposal (or part of it) is legal against current Instance Truth, world rules, and scenario constraints before Commit.

### State Transition Pipeline

**Structural concept.**  
Runtime’s ordered procedure for one progression attempt: gate intent, assemble context, obtain a Proposal, extract Effects, validate, Commit the safe set, and bind Presentation.  
Also called **Pipeline** in short form.

### State Transition

**Structural concept.**  
One Runtime-mediated attempt to move a World Instance from Instance Truth version `N` to `N+1`, or to fail explicitly while remaining at `N`.

### Turn

**Structural concept.**  
The player-facing unit of interaction that normally triggers one Pipeline run.

### Effect

**Structural concept.**  
A structured change claim against Instance Truth.  
Variants: **Candidate Effect** (untrusted), **Accepted Effect** (passed validation), **Committed Effect** (written into Instance Truth).  
Narration is not an Effect.

### Rejection

**Structural concept / outcome.**  
A Pipeline decision that refuses some or all Candidate Effects. Instance Truth remains unchanged for the rejected set.

---

## D. Experience and Context Layers

### Presentation

**Structural concept.**  
What is delivered to the player after a turn attempt: narration, signals, options, refusals, or clarifications.  
Presentation must not introduce lasting facts that were not committed.

### Narration

**Structural concept.**  
The prose (or equivalent storytelling output) portion of Presentation.  
Narration may vary in style; it may not contradict World State.

### Memory

**Structural concept.**  
Non-authoritative context aids used to support short-term interaction Continuity (for example recent dialogue buffer, summaries, retrieval snippets).  
Memory may help build proposals and presentation; it must never outrank Instance Truth.

### Epistemic Fact

**Structural concept.**  
A truth-model distinction about knowledge and belief (for example world-true vs known-by vs rumored).  
Epistemic facts, when used, belong in Instance Truth — not only in narration.

---

## E. Scenario Layer

### Scenario

**Structural concept.**  
An application of the engine to a specific domain or experience pack (for example interactive RPG, English immersion, interview simulation).  
Scenarios supply templates, rules, and optional extension facts; they do not own Commit authority.

### Scenario Extension Slice

**Structural concept.**  
Scenario-specific canonical fields stored within World State / Instance Truth (for example pedagogy signals), committed through Runtime, without redefining core engine domains.

### Content Pack

**Structural concept (informal synonym family).**  
Packaged scenario content used to seed templates and rules.  
Precise packaging/SPI belongs to the Scenario / Plugin design document; the term here only marks “loadable scenario content.”

---

## F. Related Distinctions (keep sharp)

| Prefer saying | Rather than | Why |
|---------------|-------------|-----|
| World Instance | “the save file” | Emphasizes playthrough identity, not storage |
| World State | “the chat history” | Truth is structured and committed |
| Instance Truth | “what the model remembers” | Authority is Commit, not recall |
| Proposal | “AI decided” | AI does not decide lasting reality |
| Commit | “the model answered” | Answering ≠ writing truth |
| Continuity | “we persisted JSON” | Product requirement ≠ storage tactic |
| Memory | “long-term world memory” | Avoid elevating Memory to canon |
| Presentation / Narration | “the new World State” | Words are not facts |
| Instance Truth | “World State is the only lasting truth” | Snapshot + history together are lasting authority |

---

## G. Term Index

| Term | Kind |
|------|------|
| Canonical Truth | Structural |
| Commit | Structural / action |
| Committed Event History | Structural |
| Content Pack | Structural |
| Continuity | Design principle |
| Effect | Structural |
| Epistemic Fact | Structural |
| Event | Structural |
| Instance Truth | Structural |
| Memory | Structural |
| Narration | Structural |
| Persistence | Implementation concern |
| Player Intent | Structural |
| Presentation | Structural |
| Progression Loop | Structural |
| Proposal | Structural |
| Proposal Source | Structural |
| Propose / Commit Principle | Design principle |
| Rejection | Structural / outcome |
| Runtime (World Runtime) | Structural |
| Runtime Session | Structural |
| Scenario | Structural |
| Scenario Extension Slice | Structural |
| Scenario Independence | Design principle |
| State Transition | Structural |
| State Transition Pipeline | Structural |
| Turn | Structural |
| Validate / Validation | Structural / action |
| World | Informal umbrella |
| World Instance | Structural |
| World State | Structural |
| World Template | Structural |
| World Time | Structural |

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-15 | Initial ubiquitous language draft after Runtime, World State, and Continuity consensus |
| 2026-07-15 | Added metadata block; added Pipeline terms (Effect, Turn, State Transition, Rejection, Pipeline) |
| 2026-07-15 | Added World Time; Foundation v1.0 Accepted ([ADR 0001](./adr/0001-foundation-v1-accepted.md)) |
