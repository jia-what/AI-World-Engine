# ADR 0001: Accept Architecture Foundation v1.0

> Status: Accepted  
> Date: 2026-07-15  
> Decision makers: Project owner; architecture review  
> Supersedes: —  
> Superseded by: —  
> Affects: [00-glossary.md](../00-glossary.md), [01-world-runtime.md](../01-world-runtime.md), [02-world-state.md](../02-world-state.md), [03-state-transition-pipeline.md](../03-state-transition-pipeline.md), [Architecture README](../README.md)

## Context

The project completed a conceptual foundation milestone answering:

1. What language do we use? (Glossary)
2. Who governs the world? (Runtime)
3. What is the authoritative truth? (World State / Instance Truth)
4. How does truth change safely? (State Transition Pipeline)

An architecture gate review found the set internally consistent enough to become a baseline, after a small consistency patch (Instance Truth alignment, Pipeline cross-references, resolved Open Decisions, glossary World Time, metadata refresh).

The project also needs controlled evolution: Accepted documents must not silently change meaning.

## Decision

1. Promote the Foundation document set to **Accepted** as **Foundation v1.0**:
   - `docs/architecture/00-glossary.md`
   - `docs/architecture/01-world-runtime.md`
   - `docs/architecture/02-world-state.md`
   - `docs/architecture/03-state-transition-pipeline.md`
   - `docs/architecture/README.md` (process baseline, including ADR governance)

2. Treat Foundation v1.0 as the architecture baseline for subsequent engineering work.

3. Require ADRs for significant conceptual meaning changes after this acceptance (see [ADR README](./README.md)).

4. Defer deeper conceptual documents (Memory Model, Scenario / Plugin Model) until needed by engineering, or introduce them later as new Accepted docs without rewriting Foundation meaning ad hoc.

## Consequences

### Positive

- Engineering design (database, modules, services, APIs) can rely on a frozen conceptual baseline.
- Architectural change becomes reviewable and traceable.
- Milestone-based evolution replaces continuous conceptual churn.

### Trade-offs

- Memory and Scenario remain boundary concepts, not fully specified; V1 engineering may use stubs.
- Changing Foundation meaning now costs an ADR and deliberate baseline revision.

### Follow-up

- Enter the engineering layer: database design, module boundaries, service design, API design, then implementation.
- Keep Open Decisions that are still open as explicit unresolved items; do not pretend they are settled.

## Notes

Gate review recommendation: promote as a group after consistency patch; do not expand into Memory/Scenario before freezing Foundation v1.0.
