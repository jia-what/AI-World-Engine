# World State Design

> AI World Engine — Architecture Document  
> Status: Accepted  
> Foundation: v1.0  
> Depends on: [00-glossary.md](./00-glossary.md), [01-world-runtime.md](./01-world-runtime.md)  
> Referenced by: [03-state-transition-pipeline.md](./03-state-transition-pipeline.md)  
> Last Reviewed: 2026-07-15  
> Scope: Conceptual design only — what counts as canonical truth  
> Non-goals: database schemas, persistence technologies, APIs, frameworks, code  
> Accepted by: [ADR 0001](./adr/0001-foundation-v1-accepted.md)

---

## 1. Purpose

This document answers one question:

> **What is the canonical truth of a world?**

It defines **World State** and the broader **Instance Truth Model**: what may count as lasting reality inside a World Instance, what must not, and how that truth relates to Runtime, proposals, memory, and presentation.

This document does **not** define:

- how transitions are validated step-by-step (State Transition Pipeline)
- how short-term context and summaries are managed (Memory Model)
- how scenarios extend or package content (Scenario / Plugin Model)
- tables, document formats, storage engines, or APIs

Where those neighbors are mentioned, they appear only as **boundaries**.

---

## 2. Positioning

### 2.1 Relationship to Runtime

The Runtime document established:

- Runtime is the **World Operating System**: it governs progression and commit authority.
- A **World Instance** is what is being executed.
- AI and other generators only **propose**.
- Lasting facts must survive as committed truth, not as chat recall.

This document defines the **domain being protected by that commit gate**.

```text
Runtime  = how the world is allowed to change
World State / Instance Truth = what the world is, authoritatively
```

### 2.2 One-sentence definition

**World State** is the authoritative, structured snapshot of a World Instance at a given progression point: the set of facts the engine treats as real when deciding what may happen next.

### 2.3 Core principle

```text
If it must still be true after the player leaves and returns,
it belongs in Instance Truth — not in conversation, memory, or prose.
```

---

## 3. What “Canonical Truth” Means

### 3.1 Definition

**Canonical truth** is the set of facts about a World Instance that:

1. are **accepted by Runtime commit** (or established at instance creation from a template),
2. are **structured enough** to constrain future progression,
3. remain valid across pause / resume,
4. outrank narrative wording, chat logs, and model “memory.”

Canonical truth is not “everything ever said.”  
It is **everything the world is required to stay consistent with.**

### 3.2 Truth is not narration

| Layer | Example | Authority |
|------|---------|-----------|
| Presentation | “Rain taps on the neon sign as you cross the bridge.” | Non-authoritative style |
| Conversation | Player said they would help Mira | Ephemeral unless committed |
| Memory aid | Summary: “Player agreed to help Mira” | Non-authoritative unless promoted via commit |
| Canonical truth | Quest `help_mira` = accepted; Relationship(Mira) increased | Authoritative |

Two narrations of the same committed fact may differ in tone.  
Two conflicting facts for the same committed slot may not.

### 3.3 Truth is not completeness of fiction

A world can be rich in prose and still have a small canonical state.

The engine does **not** need to store every descriptive detail as truth.  
It needs to store facts that:

- future proposals must respect,
- the player can rely on across sessions,
- scenarios may evaluate,
- the Runtime can validate against.

If forgetting a detail would not break consistency or progress, it may remain narration-only.

---

## 4. Instance Truth Model

Runtime OD-4 left open whether append-only history is “part of World State.”  
This document resolves the naming as follows.

### 4.1 Two complementary faces of truth

For each World Instance, canonical truth has two faces:

```text
┌─────────────────────────────────────────────┐
│              Instance Truth Model             │
│                                               │
│  ┌─────────────────┐   ┌──────────────────┐ │
│  │ Committed Event │──►│ Current World    │ │
│  │ History         │   │ State (snapshot) │ │
│  └─────────────────┘   └──────────────────┘ │
│         record of              “what is      │
│         what changed           true now”     │
└─────────────────────────────────────────────┘
```

1. **Committed Event History**  
   An ordered record of meaningful committed outcomes (what changed and why it matters).  
   Conceptual role: explainability, resume integrity, future replay/debug, dispute resolution between “what the AI said” and “what was accepted.”

2. **Current World State (snapshot)**  
   The materialized “now” used as the primary read model for progression decisions.

### 4.2 Working rule

> **World State** (in the narrow sense) = the current authoritative snapshot.  
> **Instance Truth** (in the broad sense) = snapshot + committed event history.

Everyday engine speech may still say “update World State” to mean “commit truth.”  
Architecturally, a commit may append history **and** update the snapshot.

Exact event grain and whether every commit is fully replayable are owned in spirit by Pipeline / Open Decisions; V1 does not require event-sourcing purity (OD-S6).  
Conceptually, Foundation v1.0 assumes **both faces exist**, even if history is coarse.

### 4.3 Which face answers which question

| Question | Prefer |
|----------|--------|
| Where is the player *now*? What does Mira feel *now*? | World State snapshot |
| Did we already accept the dock quest? When did the sister clue appear? | Event history and/or snapshot flags derived from it |
| The narration said X, but is X real? | Snapshot (and history if auditing the commit) |
| Can we resume after a crash mid-turn? | Last successful commit of Instance Truth |

---

## 5. What Belongs in World State

World State should hold **scenario-independent categories of fact**, not a fixed product feature list for English learning or RPG combat.

The following are **conceptual domains**. They are not a database schema and not a mandate that every domain is populated in Version 1.

### 5.1 Instance identity and lifecycle facts

Facts about the playthrough itself, insofar as they affect progression:

- which template / scenario the instance came from
- lifecycle phase (created, active, paused, completed, abandoned)
- progression counters that are authoritative (e.g. turn/commit index), if used

These are meta relative to fiction, but still canonical for the instance.

### 5.2 Protagonist facts

Structured facts about the player-controlled presence in the world, for example:

- identity / role as defined by the scenario
- status attributes the scenario treats as real
- location / presence
- inventory or held resources
- known abilities or constraints that future actions must respect

### 5.3 World existence facts

What exists in the instance as real entities or places:

- locations that have been established as real
- NPCs / organizations / objects that have been established as real
- presence and coarse status of those entities

Important rule:

> An entity mentioned only in narration is **not** automatically real.  
> It becomes canonical only when committed into World State (or spawned by template initialization).

### 5.4 Relational facts

Structured relationships that constrain social and quest logic:

- player–NPC relationships
- NPC–NPC relationships when they matter
- faction standing / reputation
- obligations, debts, promises **when treated as world facts** rather than flavor text

### 5.5 Progress facts

Facts about goals and causal progress:

- main goal / scenario objective status
- quests or mission-like structures and their stages
- unlock flags, discovery flags, climax / ending flags
- unresolved commitments that future turns must honor

### 5.6 Condition facts

Ambient or systemic conditions the scenario uses as real:

- world time
- weather / environment flags
- access constraints (area locked/open)
- economy or resource climate flags, if the scenario uses them

V1 does not require a full simulation of every condition domain.  
Unused domains may be empty.

### 5.7 Knowledge facts (epistemic state)

Not everything true is known; not everything believed is true.

World State may distinguish, when needed:

- **World-true facts** — objectively committed reality
- **Known-by facts** — which actors know a fact
- **Believed / rumored facts** — claims that exist socially but are not confirmed

This distinction prevents a common failure mode: the narrator reveals a secret to the player in prose, and the engine later treats every NPC as if they also know it — or the reverse.

Version 1 may implement this distinction lightly (e.g. simple flags), but the **concept** should remain first-class.

### 5.8 Scenario extension slice

Scenarios may need extra authoritative facts (language mastery signals, interview score dimensions, medical checklist progress, etc.).

Conceptually:

```text
World State
├── Core domains (engine-common)
└── Scenario extension slice (typed by scenario, still committed)
```

Rules:

- Extensions are still **canonical** and still pass through Runtime commit.
- Extensions must not rewrite the meaning of core domains silently.
- Core Runtime logic should not hard-depend on a specific scenario’s extension fields.

How extension packaging works belongs to the Scenario / Plugin document.

---

## 6. What Must Not Be Treated as Canonical Truth

The following may exist in the system, but are **not** World State:

1. **Raw conversation history**  
   Useful for short-term interaction; not the source of lasting truth.

2. **Uncommitted proposals**  
   Candidate facts have no authority.

3. **Presentation text**  
   Style, voice, and flavor are not facts.

4. **Memory summaries / embeddings / retrieval snippets**  
   Helpful context assembly aids; wrong or stale until/unless reflected by commit.

5. **Prompt templates, model traces, debug logs**  
   Operational artifacts, not world reality.

6. **UI-only state**  
   Tabs open, animation playing, draft input text, etc.

7. **Player private notes that the world has not accepted**  
   Unless the scenario explicitly commits them as diegetic artifacts.

Hard rule:

> No layer outside Instance Truth may override World State in a conflict.

---

## 7. Qualities of a Good World Fact

A candidate fact is fit for World State only if it is:

1. **Decision-relevant** — future validation or scenario logic may need it  
2. **Stable across sessions** — still meaningful after pause/resume  
3. **Conflict-detectable** — can disagree with another fact in a checkable way  
4. **Scoped** — tied to instance identity; not “global chat memory”  
5. **Commit-born** (after creation) — entered through initialization or Runtime commit

Facts should prefer **structured meaning** over natural-language blobs when the fact will be validated later.

Natural-language fields may still appear (e.g. a committed rumor text), but the engine should know *what kind of fact* it is (rumor vs confirmed, who knows it, etc.).

---

## 8. Consistency and Invariants (Conceptual)

World State is where invariants live as **readable truth**.  
Runtime / Pipeline enforce them at commit time.

Conceptual invariant classes (not an exhaustive checklist):

1. **Existence** — references only point at entities that exist in state (or are being created in the same commit).
2. **Exclusion** — mutually exclusive facts do not co-exist (e.g. item cannot be in two places).
3. **Lifecycle** — terminal instance phases do not accept normal progression writes.
4. **Authority** — scenario extensions cannot invent core entities without going through the same commit rules.
5. **Epistemic honesty** — “known by player” does not imply “known by all,” unless committed that way.
6. **Progress monotonicity where required** — some flags may only move forward; others may reverse if the scenario allows.

The detailed invariant catalog will grow with World State examples and Pipeline rules.  
This document only asserts that **World State is the place invariants are about.**

---

## 9. Initialization Truth

At instance creation, canonical truth does not start empty by accident.  
It starts from the **World Template**:

- initial snapshot seeded by the template
- optional initial committed events (“instance created”, “prologue established”)

From that moment on:

> Template content that was not copied into Instance Truth has no runtime authority.

In other words: the template is a blueprint; the instance’s World State is the live truth.

---

## 10. Change Model (Conceptual Only)

World State does not spontaneously mutate.

```text
Template seed ──► Initial Instance Truth
                       │
Player/System Intent   │
        │              │
        ▼              │
   Proposal (untrusted)
        │              │
        ▼              │
   Validate + Commit ──┴──► New Event(s) + New Snapshot
```

Only three conceptual write paths exist:

1. **Initialization** from template  
2. **Runtime commit** of validated effects  
3. **Lifecycle transitions** owned by Runtime (pause/complete/abandon), which may write lifecycle facts

There is no legitimate fourth path such as “the narrator said so.”

Partial commits (accepted in Runtime OD-3) mean:

- only the accepted subset becomes truth,
- rejected candidate facts remain unreal,
- presentation must not smuggle rejected facts back in as if committed.

---

## 11. Boundaries with Neighboring Concepts

### 11.1 World State ↔ Runtime

- Runtime is the only normal writer after initialization.
- World State is the primary read authority for “what is real now.”
- Runtime without World State is an empty scheduler.
- World State without Runtime is a static save file.

### 11.2 World State ↔ State Transition Pipeline

- Pipeline specifies how a proposed change becomes a safe commit.
- World State specifies what kinds of things commits are *about*.
- Pipeline may define effect shapes; this document defines truth domains and authority.

### 11.3 World State ↔ Memory Model

- Memory may cache, summarize, or retrieve for prompting.
- Memory may point at World State facts.
- Memory must not outrank World State.
- Promoting a memory insight into truth requires a commit (or an explicit pipeline promotion rule later).

### 11.4 World State ↔ Scenario / Plugin Model

- Scenario defines which domains are populated and what extensions mean.
- World State remains the store of canonical facts for that instance.
- Scenario-specific meaning lives in the extension slice and scenario rules, not in ad-hoc chat conclusions.

### 11.5 World State ↔ Presentation

- Presentation may illustrate state.
- Presentation may omit state details for drama.
- Presentation may not contradict state.
- If presentation needs a new fact to make sense later, that fact must be committed first (or in the same commit).

---

## 12. Minimal Viable Truth for Version 1

Version 1 does not need every domain above equally deep.

Conceptually, V1 Instance Truth is enough if it can support:

1. A resumable snapshot of “where the playthrough is now”
2. Stable identity for important entities that have been established
3. Progress facts sufficient for the chosen scenario’s main goal
4. Enough relational / inventory / location truth to catch blatant contradictions
5. A coarse committed history of turns/outcomes so the system can audit what was accepted
6. A place for scenario extension facts without polluting core meaning

Rich faction simulations, deep economy, or elaborate epistemic graphs are optional depth — not prerequisites for calling World State “real.”

---

## 13. Non-Goals of This Document

This document intentionally does **not** decide:

- JSON / table schemas
- whether snapshot and event log are one store or two
- caching, Redis, documents vs rows
- indexing, sharding, or backup
- API resource shapes
- exact entity attribute lists for any scenario
- how large a state may grow before summarization (Memory / Pipeline concern)

It also does not invent a universal ontology of all possible story worlds.  
It defines **what kind of thing truth is**, and **which categories of truth the engine recognizes.**

---

## 14. Open Decisions

Recommendations below remain part of Foundation v1.0. Meaning changes require an ADR.

| ID | Question | Status | Resolution / Recommendation |
|----|----------|--------|-------------------------------|
| OD-S1 | Is “World State” the snapshot only, or snapshot + history? | **Resolved** | **Snapshot only** for *World State*; *Instance Truth* includes committed history. |
| OD-S2 | Must every narrated detail become state? | **Accepted** | **No.** Only decision-relevant, session-stable facts. |
| OD-S3 | Are rumors first-class state? | **Accepted** | **Yes as a concept.** V1 may implement minimally. |
| OD-S4 | May scenario extension fields be canonical? | **Accepted** | **Yes**, if committed; scenario-scoped. |
| OD-S5 | Can World State include free-text fact payloads? | **Accepted** | **Sparingly**, with clear fact-kind. |
| OD-S6 | Is reconstructed-from-events purity required in V1? | **Accepted** | **No.** Snapshot primary; history durable enough to audit commits. |

---

## 15. Summary

The canonical truth of a world is **not** its dialogue.

It is the **Instance Truth Model**:

- **World State** — authoritative snapshot of what is true now  
- **Committed Event History** — authoritative record of what was accepted as having changed  

That truth:

- is created from a template, then changed only by Runtime commit,
- is structured enough to constrain the future,
- may include epistemic and scenario-extension facts,
- outranks narration, memory, and AI proposals,
- stays small enough to be useful rather than attempting to store the entire fiction.

Runtime is the operating system.  
**World State is the memory of reality the OS is sworn to protect.**

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-15 | Initial draft; resolves Runtime OD-4 naming for history vs snapshot |
| 2026-07-15 | Foundation v1.0 Accepted ([ADR 0001](./adr/0001-foundation-v1-accepted.md)) |
