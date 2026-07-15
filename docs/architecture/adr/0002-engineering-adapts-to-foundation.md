# ADR 0002: Engineering Adapts to Foundation

> Status: Accepted  
> Date: 2026-07-15  
> Decision makers: Project owner; architecture review  
> Supersedes: —  
> Superseded by: —  
> Affects: Engineering phase workflow; relationship to Foundation v1.0

## Context

Foundation v1.0 is Accepted and is now the architecture baseline of AI World Engine.

If engineering continually forces Foundation edits, the baseline will decay into living notes again.

The project needs an explicit post-Foundation working rhythm.

## Decision

1. **Close the Architecture Foundation milestone.**  
   Foundation v1.0 (`00–03` + architecture process docs + ADR 0001) is complete as a conceptual baseline.

2. **Foundation is a reference, not the primary workspace.**  
   Day-to-day work moves to the engineering layer.

3. **Engineering adapts to the Foundation.**  
   When engineering raises a question, ask first:

   > Can this be solved within the existing Foundation?

   Only if the answer is **no** should a new ADR be created.

4. **The Foundation must not continuously adapt to engineering convenience.**  
   Persistence choices, framework choices, and repository layout must realize Foundation concepts (Runtime, Instance Truth, Pipeline, Continuity, Propose/Commit). They must not redefine those concepts casually.

5. **Engineering Phase milestone sequence** (ordered):

   1. Module Boundaries  
   2. Database Design  
   3. Repository Structure  
   4. Service Design  
   5. API Design  
   6. Vertical Slice (End-to-End Flow)  
   7. Coding  

   Repository Structure is intentionally after Module Boundaries: decide *what* the parts are, then decide *how the long-term repository houses them* (backend modules, frontend apps, shared contracts, docs, deployment, future plugins).

## Consequences

### Positive

- Architecture remains stable while software takes shape.
- ADR volume stays low and high-signal.
- Open-source repository shape is treated as architecture, not an afterthought of coding.

### Trade-offs

- Some engineering preferences (for example premature microservice split) may be rejected because Foundation prefers governed progression and clear Commit authority.
- Memory / Scenario remain underspecified; engineering may use stubs until a later milestone proves a Foundation gap.

### Follow-up

- Begin Engineering Phase with **Module Boundaries**.
- Keep Foundation documents Accepted; apply only allowed non-meaning edits or ADR-justified revisions.

## Notes

This ADR does not design modules, databases, or repository trees. It freezes the *process rule* that starts the engineering layer.
