# Domain Docs

How engineering skills consume this repository's domain documentation.

## Before exploring

Read these when they exist and are relevant:

- `CONTEXT.md` at the repository root
- ADRs under `docs/adr/`

If these files do not exist, proceed silently. Do not create empty domain
documentation upfront. The `/domain-modeling` skill creates or updates it when
terms and decisions are actually resolved.

## Layout

This is a single-context repository:

```text
/
├── CONTEXT.md
└── docs/
    └── adr/
```

## Vocabulary

Use domain concepts exactly as defined in `CONTEXT.md`. Avoid synonyms that the
glossary explicitly rejects. If a needed concept is missing, reconsider whether
the term belongs to the project or note the gap for `/domain-modeling`.

## ADR conflicts

If proposed work contradicts an existing ADR, surface the conflict explicitly
instead of silently overriding the decision.
