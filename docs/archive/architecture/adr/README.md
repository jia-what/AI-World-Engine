# Architecture Decision Records (ADR)

> Status: Accepted  
> Depends on: [Architecture Documentation README](../README.md)  
> Referenced by: Foundation and future engineering documents  
> Last Reviewed: 2026-07-15  
> Scope: How significant architectural meaning changes are proposed and recorded

---

## 1. Purpose

Once Foundation documents are **Accepted**, they become an **architecture baseline**, not living design notes.

Significant changes to architectural meaning must not be applied silently to Accepted documents.

They should first be discussed and recorded as an **Architecture Decision Record (ADR)**.

---

## 2. When an ADR is required

Create an ADR when a change would alter:

- authority or trust boundaries (for example who may Commit)
- meaning of a glossary term
- Instance Truth model
- Runtime / Pipeline responsibilities
- Continuity or Propose/Commit principles
- Foundation invariants that other documents rely on
- major engineering boundary decisions derived from Foundation (for example module ownership of Commit)

### When an ADR is not required

Direct edits to Accepted documents are allowed for:

- typos
- clarification that does not change meaning
- consistency fixes aligned with an existing ADR or already-Accepted wording
- cross-reference / metadata updates
- document history housekeeping

If unsure whether meaning changes, prefer an ADR.

---

## 3. Lifecycle of an ADR

```text
Proposed → Accepted → Deprecated
              │
              └── (optional) Superseded by a newer ADR
```

| Status | Meaning |
|--------|---------|
| **Proposed** | Under discussion; not yet normative |
| **Accepted** | Decision is in force |
| **Deprecated** | No longer in force; keep for history |
| **Superseded** | Replaced by a newer ADR (link required) |

Accepted ADRs may justify a controlled **Revision** of baseline documents.

---

## 4. Naming and location

- Directory: `docs/architecture/adr/`
- Filename: `NNNN-short-title.md` (for example `0001-foundation-v1-accepted.md`)
- Numbers are monotonic and never reused

---

## 5. ADR template

Copy this structure for new ADRs:

```markdown
# ADR NNNN: Title

> Status: Proposed | Accepted | Deprecated | Superseded
> Date: YYYY-MM-DD
> Decision makers: <names or roles>
> Supersedes: <optional ADR links>
> Superseded by: <optional ADR links>
> Affects: <baseline docs / areas>

## Context

What problem or force requires a decision?

## Decision

What exactly do we decide?

## Consequences

What becomes easier, harder, or newly constrained?

## Notes

Optional links to discussion, rejected alternatives, or follow-up work.
```

---

## 6. Relationship to Accepted baseline docs

1. Propose ADR and discuss.
2. Accept ADR.
3. Apply the minimal baseline-doc updates justified by that ADR.
4. Set affected docs to **Revision** only if the edit is normative and non-trivial; then return them to **Accepted** after review.
5. Record the ADR link in the document history of affected files.

Do not reverse this order for meaning-changing edits.

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-15 | Initial ADR process for post-Foundation baseline governance |
