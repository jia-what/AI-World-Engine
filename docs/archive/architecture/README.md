# Architecture Documentation

> How AI World Engine architecture documents are created, linked, accepted, and retired.  
> Status: Accepted  
> Foundation: v1.0  
> Depends on: none  
> Referenced by: all documents in this directory  
> Last Reviewed: 2026-07-15  
> Accepted by: [ADR 0001](./adr/0001-foundation-v1-accepted.md)

---

## 1. Purpose

Architecture documents are not a pile of unrelated Markdown files.

They form a **connected knowledge base** with:

- shared vocabulary ([00-glossary.md](./00-glossary.md))
- explicit dependencies
- a lightweight lifecycle
- ADR-governed meaning changes after acceptance
- reviewable status

Treat this documentation set more like an evolving system than like disposable notes.

---

## 2. Foundation v1.0 (Baseline)

**Foundation v1.0** is the Accepted conceptual baseline of AI World Engine.

It answers:

| Question | Document |
|----------|----------|
| What language do we use? | [00-glossary.md](./00-glossary.md) |
| Who governs the world? | [01-world-runtime.md](./01-world-runtime.md) |
| What is the authoritative truth? | [02-world-state.md](./02-world-state.md) |
| How does truth change safely? | [03-state-transition-pipeline.md](./03-state-transition-pipeline.md) |

Accepted by [ADR 0001](./adr/0001-foundation-v1-accepted.md).

After Foundation v1.0, these documents are an **architecture baseline**, not living design notes.

---

## 3. Document Lifecycle

### 3.1 Status values

| Status | Meaning |
|--------|---------|
| **Draft** | Written enough to discuss; not yet a stable baseline. |
| **Discussion** | Actively under review; feedback expected; decisions may reverse. |
| **Revision** | Feedback incorporated; awaiting confirmation that objections are resolved. |
| **Accepted** | Stable enough for other documents and future design to rely on. |
| **Deprecated** | Superseded or retired; kept for history; must point to the replacement. |

### 3.2 Typical flow

```text
Draft → Discussion → Revision → Accepted → (later) Deprecated
```

Notes:

- A document may move **Discussion ↔ Revision** multiple times.
- Skipping **Discussion** is allowed only for trivial housekeeping edits.
- **Accepted** does not mean perfect. It means: *safe to build the next layer upon*.
- Foundation documents may be promoted **as a group** after a coherent slice is complete.

### 3.3 Why “Referenced” is not a status

Being referenced by other documents is a **relationship**, not a lifecycle state.

Use the metadata fields **Depends on** and **Referenced by** to express the graph.

---

## 4. Changes to Accepted Documents

### 4.1 Allowed without ADR

- typos
- clarification that does not change meaning
- consistency fixes aligned with already-Accepted wording or an Accepted ADR
- cross-reference / metadata updates
- document history housekeeping

### 4.2 Requires ADR first

Significant changes to architectural **meaning**, including:

- authority / trust boundaries
- glossary term meaning
- Instance Truth model
- Runtime / Pipeline responsibilities
- Continuity or Propose/Commit principles
- Foundation invariants relied on by downstream design

Process: propose ADR → accept ADR → apply minimal baseline edits → record ADR in document history.  
See [adr/README.md](./adr/README.md).

Do not silently rewrite Accepted meaning.

---

## 5. Required Metadata Block

Every architecture document in this directory must begin with a short metadata block:

```markdown
> AI World Engine — Architecture Document
> Status: Draft | Discussion | Revision | Accepted | Deprecated
> Depends on: <doc links or "none">
> Referenced by: <doc links or "—">
> Last Reviewed: YYYY-MM-DD
> Scope: <one-line scope>
> Non-goals: <optional one-line>
```

Accepted Foundation docs also carry:

```markdown
> Foundation: v1.0
> Accepted by: <ADR link>
```

When a document is **Deprecated**, add:

```markdown
> Superseded by: <link>
```

---

## 6. Dependency Rules

1. Prefer **acyclic** conceptual dependencies for Accepted documents.
2. Draft documents may tentatively depend on other Drafts in the same slice.
3. Do not treat a Draft as normative over an Accepted document.
4. Glossary ([00-glossary.md](./00-glossary.md)) is the naming authority; design docs own depth.
5. After Foundation v1.0, meaning-changing edits require an ADR.

---

## 7. Change Policy

| Change type | Expectation |
|-------------|-------------|
| Typos / clarifying examples | Allowed in place; update **Last Reviewed** if material. |
| Definition / boundary change in Draft | Edit the Draft; note in Document History. |
| Normative meaning change to Accepted | **ADR first**, then controlled baseline update. |
| Replacement | Add new doc; mark old **Deprecated** with **Superseded by**. |

---

## 8. Current Document Map

| Doc | Topic | Status |
|-----|-------|--------|
| [README.md](./README.md) | Documentation process + ADR governance | Accepted (Foundation v1.0) |
| [00-glossary.md](./00-glossary.md) | Ubiquitous language | Accepted (Foundation v1.0) |
| [01-world-runtime.md](./01-world-runtime.md) | How the world runs | Accepted (Foundation v1.0) |
| [02-world-state.md](./02-world-state.md) | Canonical truth | Accepted (Foundation v1.0) |
| [03-state-transition-pipeline.md](./03-state-transition-pipeline.md) | How proposals become commits | Accepted (Foundation v1.0) |
| [adr/](./adr/) | Architecture Decision Records | Active |
| *(later, outside Foundation)* Memory Model | Non-authoritative context continuity | Not started |
| *(later, outside Foundation)* Scenario / Plugin Model | Scenario independence & packing | Not started |

Engineering documents live under [`../engineering/`](../engineering/).

---

## 9. Authoring Principles

1. One document answers **one primary question**.
2. Use glossary terms; do not invent synonyms for the same concept.
3. Record decisions explicitly; do not pretend unresolved items are settled.
4. Prefer milestone stability over continuous conceptual expansion.
5. Continuity, Propose/Commit, and Scenario Independence are design principles — cite them; do not turn them into subsystems.
6. After Foundation v1.0, evolve meaning through ADRs.

---

## 10. Engineering Phase (Active)

Architecture Foundation v1.0 is **closed** as a conceptual baseline.

Primary workspace moves to: [../engineering/README.md](../engineering/README.md)

Governing rule ([ADR 0002](./adr/0002-engineering-adapts-to-foundation.md)):

> Engineering adapts to the Foundation.  
> The Foundation does not continuously adapt to engineering.

### Engineering milestone sequence

1. Module Boundaries  
2. Database Design  
3. Repository Structure  
4. Service Design  
5. API Design  
6. Vertical Slice (End-to-End Flow)  
7. Coding  

Memory and Scenario may remain stubs until a vertical slice proves a true Foundation gap (then ADR).

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-15 | Initial architecture documentation lifecycle and metadata convention |
| 2026-07-15 | Added ADR governance; Foundation v1.0 Accepted ([ADR 0001](./adr/0001-foundation-v1-accepted.md)) |
| 2026-07-15 | Foundation milestone closed; Engineering Phase opened ([ADR 0002](./adr/0002-engineering-adapts-to-foundation.md)) |
