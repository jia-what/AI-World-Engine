# State Transition Pipeline Design

> AI World Engine — Architecture Document  
> Status: Accepted  
> Foundation: v1.0  
> Depends on: [00-glossary.md](./00-glossary.md), [01-world-runtime.md](./01-world-runtime.md), [02-world-state.md](./02-world-state.md)  
> Referenced by: — (Memory Model and Scenario / Plugin Model planned)  
> Last Reviewed: 2026-07-15  
> Scope: Conceptual design only — how a Proposal becomes a safe Commit  
> Non-goals: APIs, schemas, frameworks, prompt text, microservice topology, code  
> Accepted by: [ADR 0001](./adr/0001-foundation-v1-accepted.md)

---

## 1. Purpose

This document answers one question:

> **How does a proposed change become canonical truth — or get refused — without breaking Continuity?**

It defines the **State Transition Pipeline**: the ordered conceptual stages inside Runtime that turn **Player Intent** into either:

- a **Commit** that advances **Instance Truth**, or
- a **Rejection** (or clarification) that leaves lasting truth intact.

This document does **not** define Memory internals, Scenario packaging, or storage technology.

---

## 2. Positioning

### 2.1 One-sentence definition

The **State Transition Pipeline** is Runtime’s governed procedure for one progression attempt: assemble context, obtain a Proposal, extract candidate Effects, validate them against Instance Truth and rules, then Commit the safe subset and bind Presentation to that result.

### 2.2 Relationship to neighboring concepts

```text
Runtime              owns *when* the pipeline runs and *that* Commit is mandatory
Pipeline             owns *how* one transition attempt is processed
World State / Truth  owns *what* commits are about
Memory               assists context assembly; never authorizes truth
Scenario             supplies constraints, hooks, and extension meaning
Presentation         shows outcomes; never invents uncommitted facts
```

### 2.3 Design principles applied here

- **Propose / Commit** — generation is untrusted until validation passes.
- **Continuity** — a successful transition should preserve or strengthen consistent existence across turns; a failed transition must not corrupt Instance Truth.
- **Scenario Independence** — pipeline stages are the same for every scenario; only constraints, effect kinds, and hooks vary.

---

## 3. What a “Transition” Is

### 3.1 Definition

A **State Transition** is one Runtime-mediated attempt to move a World Instance from Instance Truth version `N` to a new committed version `N+1` (or to explicitly fail while remaining at `N`).

Not every player message must change World State.  
Some transitions Commit zero world Effects and only produce Presentation (for example clarification). That is still a pipeline run; it is not a world advancement.

### 3.2 Turn

A **Turn** is the player-facing unit of interaction that triggers one pipeline run (unless the turn is a pure lifecycle operation handled outside story progression).

Lifecycle operations (pause, resume, abandon) may bypass story proposal stages; they still must write lifecycle facts only through Runtime authority.

### 3.3 Effect

An **Effect** is a structured candidate or committed change to Instance Truth.

| Form | Meaning |
|------|---------|
| **Candidate Effect** | Proposed change inside a Proposal; untrusted |
| **Accepted Effect** | Passed validation; eligible for Commit |
| **Committed Effect** | Written into Instance Truth (snapshot and/or event history) |

Narration is not an Effect.  
An Effect must be checkable against invariants (existence, exclusion, epistemic rules, scenario constraints, etc.).

---

## 4. Pipeline Overview

```text
0. Gate
1. Admit Intent
2. Assemble Context
3. Obtain Proposal
4. Extract Candidate Effects
5. Validate Effects
6. Decide Commit Set
7. Commit Instance Truth
8. Bind Presentation
9. Close Turn
```

```text
Intent
  │
  ▼
Gate (lifecycle / session / concurrency)
  │
  ▼
Assemble Context ◄── World State + Memory + Scenario constraints
  │
  ▼
Obtain Proposal ◄── Proposal Source(s) (AI / rules / scripts)
  │
  ▼
Extract Candidate Effects
  │
  ▼
Validate ──reject all──► Bind Presentation (refusal / clarify) ──► Close
  │
  │ accept all or partial
  ▼
Commit (Event History + World State)
  │
  ▼
Bind Presentation (must match Commit) ──► Close
```

Hard rule:

> Instance Truth changes only at stage **Commit**.  
> Everything before Commit is reversible scratch work for this Turn.

---

## 5. Stages in Detail

### Stage 0 — Gate

Ensure the instance may accept progression:

- World Instance lifecycle is **Active**
- Runtime Session is allowed to progress this instance
- No conflicting in-flight transition for the same instance (V1: one active progression session)

If the gate fails, stop. Do not call Proposal Sources.

### Stage 1 — Admit Intent

Normalize the incoming **Player Intent** into something the pipeline can process:

- free-form action/speech
- selected option
- system/lifecycle intent (may take a shorter path)

If intent is empty or unusable, short-circuit to clarification Presentation with **no Commit**.

### Stage 2 — Assemble Context

Build the read-only materials needed to reason about this Turn:

- current **World State** snapshot (authoritative)
- relevant **Committed Event History** slices if needed
- **Memory** aids (recent dialogue, summaries, retrieval) as non-authoritative helpers
- active **Scenario** rules / constraints / hooks

Context assembly may reduce volume for practicality, but must not replace World State with Memory when they conflict.  
On conflict, **World State wins**.

### Stage 3 — Obtain Proposal

Ask one or more **Proposal Sources** for a Proposal:

- draft Narration / Presentation plan
- candidate Effects
- optional scenario signals (still non-canonical until committed if they are truth-like)

Proposal Sources may fail or return nonsense.  
Failure here must not invent authoritative World State.

Multiple sources are allowed conceptually (AI + rules). Runtime remains the authority that merges and judges them.

### Stage 4 — Extract Candidate Effects

Separate “what might become true” from “what might be said.”

Responsibilities:

- lift structured Candidate Effects out of the Proposal
- ignore pure stylistic narration as truth claims
- tag Effects with kind/scope where needed (core vs scenario extension; world-true vs epistemic)

If a Proposal contains only prose and no Effects, the Turn may still Present — but Instance Truth stays at `N` unless Scenario rules require an automatic bookkeeping Effect (rare; must be explicit).

### Stage 5 — Validate Effects

Check each Candidate Effect against:

1. **Existence / reference integrity**
2. **Exclusion / contradiction** with current World State
3. **Lifecycle legality**
4. **Epistemic honesty** (who knows what)
5. **Scenario constraints and hooks**
6. **Authority limits** (players/AI cannot grant themselves illegal powers)

Validation outcomes per Effect:

- **Accept**
- **Reject**
- **Reduce / rewrite to safe form** (optional; must remain honest)

Validation is deterministic policy as much as possible.  
AI may assist explanation, but must not be the final authority on legality.

### Stage 6 — Decide Commit Set

Choose what will be committed for this Turn:

- **Full accept** — all candidate Effects accepted
- **Partial commit** — accepted subset only (Runtime OD-3)
- **Reject all** — no world Effects committed
- **Clarify** — no commit; ask the player to disambiguate

Honesty rule for partial commits:

> Presentation must reflect what was actually committed.  
> Rejected Effects must not reappear as implied facts in Narration.

### Stage 7 — Commit Instance Truth

Atomically (conceptually) for this Turn’s commit set:

1. append one or more **Events** to **Committed Event History**
2. update **World State** snapshot to version `N+1`
3. advance progression identity (for example commit/turn index)

After Commit:

- Continuity basis is the new Instance Truth
- previous proposals for this Turn are discarded as authority
- resume/pause must restore from committed truth, not from mid-pipeline scratch

If Commit fails operationally, Instance Truth must remain at `N`.  
There is no “halfway canonical” world.

### Stage 8 — Bind Presentation

Produce player-facing output bound to the decision:

| Decision | Presentation duty |
|----------|-------------------|
| Committed Effects | Narrate/show outcomes consistent with new World State |
| Rejected | Refuse or explain without mutating truth |
| Clarify | Ask for safer / clearer Intent |

Streaming output (as an experience mechanism) does not change authority: streamed words are still Presentation, not Commit.

### Stage 9 — Close Turn

Clear turn-local scratch (uncommitted proposals, temporary validations).  
Keep Memory updates only if they are non-authoritative aids.  
Await the next Intent.

---

## 6. Commit Semantics

### 6.1 What Commit guarantees

After a successful Commit:

1. There is exactly one new current World State for the instance.
2. Event History records what was accepted at a grain sufficient to audit the Turn.
3. Future pipeline runs read the new truth.
4. Presentation for this Turn is obligated to that truth.

### 6.2 What Commit does not guarantee

- literary quality of Narration
- that the AI “liked” the rejection
- that every descriptive detail was stored
- full event-sourcing replay purity in V1 (see World State OD-S6)

### 6.3 Partial Commit

Partial Commit is allowed when:

- some Effects are safe and useful,
- others are illegal or unsupported,
- Presentation can remain honest about the subset.

Prefer partial safe Commit over forcing an all-or-nothing failure when Continuity benefits from the safe subset.

### 6.4 Zero-Effect Turn

Valid and common:

- clarification
- pure dialogue that Scenario policy treats as non-world-changing
- rejected action with in-world refusal text

Zero-Effect Turns still go through the pipeline enough to ensure nothing illegal is smuggled into truth via Narration.

---

## 7. Rejection and Failure Modes

| Mode | Instance Truth | Player experience |
|------|----------------|-------------------|
| Intent unclear | Unchanged | Clarification |
| Illegal intent | Unchanged | Refusal / in-world blockage |
| Proposal source failure | Unchanged | Retry / degraded path / safe failure message |
| Validation failure (all) | Unchanged | Refusal or reduced explanation |
| Partial validation failure | Advanced only by accepted Effects | Honest Narration of partial outcome |
| Commit failure | Unchanged | Safe failure; no corrupted snapshot |

Hard rule (from Runtime, restated):

> Generator hallucination or outage must not corrupt Instance Truth.

---

## 8. Continuity Lens

Evaluate each Turn by Continuity, not by reply length.

A good transition:

- preserves prior commitments,
- adds only validated new facts,
- keeps epistemic boundaries intact,
- remains resumable from Instance Truth alone.

A bad transition:

- sounds coherent in prose while writing contradictory Effects,
- or refuses to Commit needed facts and later “remembers” them only via Memory.

Memory may smooth short-term conversational Continuity.  
Only Commit protects long-term Continuity.

---

## 9. Boundaries

### 9.1 Pipeline ↔ Runtime

Runtime owns lifecycle, session gating, and orchestration entrypoints.  
Pipeline is the story-progression procedure Runtime invokes.

### 9.2 Pipeline ↔ World State / Instance Truth

Pipeline reads truth, proposes candidate Effects, writes only via Commit.  
It does not redefine truth domains.

### 9.3 Pipeline ↔ Memory

Memory feeds Stage 2.  
Pipeline must not Commit Memory contents solely because they were retrieved.

### 9.4 Pipeline ↔ Scenario

Scenario constrains Stages 2–6 and may define extension Effects.  
Scenario does not bypass Stage 7.

### 9.5 Pipeline ↔ Presentation

Stage 8 binds output to decisions.  
Presentation adapters (UI/streaming) are outside this document.

---

## 10. Minimal Viable Pipeline for Version 1

V1 is enough if it can demonstrably:

1. Gate non-Active instances
2. Read World State as authoritative context
3. Obtain a Proposal from at least one Proposal Source
4. Extract at least simple Candidate Effects
5. Reject illegal Effects
6. Commit accepted Effects to Instance Truth
7. Present without promoting rejected Effects
8. Resume later from committed truth with Continuity preserved

Advanced multi-source arbitration, elaborate repair rewrites, and deep epistemic graphs can wait.

---

## 11. Non-Goals

This document does not decide:

- JSON effect schemas
- transactional isolation technologies
- SSE/HTTP shapes
- prompt templates
- whether validation is code rules, schema, or mixed
- exact retry policies and timeouts
- Memory summarization algorithms

---

## 12. Open Decisions

Meaning changes to these decisions after Foundation v1.0 require an ADR.

| ID | Question | Status | Resolution / Recommendation |
|----|----------|--------|-------------------------------|
| OD-P1 | Must every Turn extract Effects via a structured channel (not prose parsing alone)? | **Accepted** | **Yes for anything that can Commit.** Prose-only is Presentation-only. |
| OD-P2 | May validation rewrite Effects automatically? | **Accepted** | **Yes, narrowly** (reduce to safe form). Broad creative rewrite by AI as “validation” is discouraged. |
| OD-P3 | Are lifecycle ops (pause/abandon) part of this pipeline? | **Accepted** | **Same authority, shorter path.** Do not require story Proposal Sources. |
| OD-P4 | Can Scenario inject mandatory Effects on a Turn? | **Accepted** | **Yes**, if explicit and validated; still through Commit. |
| OD-P5 | Is mid-turn crash recovery required to reconstruct uncommitted proposals? | **Accepted** | **No.** Recover to last Commit only. |

---

## 13. Summary

The State Transition Pipeline is how the World Operating System performs one governed write attempt.

It separates:

- **Intent** (request)
- **Proposal** (untrusted imagination)
- **Effects** (checkable change claims)
- **Commit** (Continuity-preserving truth update)
- **Presentation** (honest revelation)

If the engine ever “feels like chat,” inspect where Effects skipped validation or Narration outran Commit.  
If the engine “feels like a living world,” it is usually because this pipeline kept Continuity intact.

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-15 | Initial draft after glossary, documentation lifecycle, and Continuity consensus |
| 2026-07-15 | Foundation v1.0 Accepted ([ADR 0001](./adr/0001-foundation-v1-accepted.md)) |

---

## Related Documents

- [Architecture Documentation Lifecycle](./README.md)
- [Glossary](./00-glossary.md)
- [World Runtime Design](./01-world-runtime.md)
- [World State Design](./02-world-state.md)
- [ADR 0001: Foundation v1.0](./adr/0001-foundation-v1-accepted.md)
