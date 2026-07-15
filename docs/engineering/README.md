# Engineering Phase

> Status: Active  
> Depends on: Architecture Foundation v1.0  
> Governing ADRs: [ADR 0001](../architecture/adr/0001-foundation-v1-accepted.md), [ADR 0002](../architecture/adr/0002-engineering-adapts-to-foundation.md)  
> Last Reviewed: 2026-07-15

---

## 1. Milestone status

| Milestone | Status |
|-----------|--------|
| Architecture Foundation v1.0 | **Closed** (Accepted baseline) |
| Engineering Phase | **Active** |

Architecture Foundation is no longer the primary workspace.  
It is the **reference baseline** for all engineering design.

---

## 2. Working rhythm

When engineering raises a question:

1. Check Foundation v1.0 (Glossary, Runtime, World State, Pipeline).
2. Ask: **Can this be solved within the existing Foundation?**
3. If **yes** — design the engineering solution to fit the Foundation.
4. If **no** — write an ADR before changing architectural meaning.

Rule of thumb:

> Engineering adapts to the Foundation.  
> The Foundation does not continuously adapt to engineering.

---

## 3. Engineering milestone sequence

| # | Milestone | Purpose |
|---|-----------|---------|
| 1 | **Module Boundaries** | What logical parts exist, and who owns Commit / Truth / Proposal / Presentation |
| 2 | **Database Design** | How Continuity is persisted without replacing Instance Truth semantics |
| 3 | **Repository Structure** | How a long-term open-source repo houses backend, frontend, contracts, docs, deploy, plugins |
| 4 | **Service Design** | How modules are deployed/composed for V1 (prefer modular clarity over premature distribution) |
| 5 | **API Design** | External contracts for Intent, Turn results, Instance lifecycle |
| 6 | **Vertical Slice** | One end-to-end flow proving Foundation concepts in software shape |
| 7 | **Coding** | Implementation of the agreed slice |

Do not skip ahead into Coding before Module Boundaries and Repository Structure are written.

---

## 4. What this directory will hold

Future engineering documents (examples):

- `01-module-boundaries.md`
- `02-database-design.md`
- `03-repository-structure.md`
- …
- API specs, diagrams, and slice plans as needed

Exact filenames will be created when each milestone starts.

---

## 5. Non-goals of the Engineering Phase kickoff

This README does **not**:

- define modules yet
- define schemas yet
- choose frameworks as architecture substitutes for Foundation concepts
- reopen Foundation design discussions without an ADR

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-15 | Engineering Phase opened; Foundation milestone closed per ADR 0002 |
