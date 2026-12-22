## What and why

<!-- One or two sentences. Link the issue: "Closes #123". -->

Closes #

## Author

- [ ] Human
- [ ] AI agent (name/version):

## Change type

- [ ] Bug fix
- [ ] Feature / story
- [ ] Tests only
- [ ] Refactor (no behaviour change)
- [ ] Legacy modernisation
- [ ] Dependency / security remediation
- [ ] Documentation

## Ledger integrity

- [ ] Every new posting path produces balanced entries (a test proves it)
- [ ] No update or delete of journal entries or postings; corrections are reversing entries
- [ ] Money as `BigDecimal` with explicit scale and rounding; no `double`
- [ ] Applied migrations untouched; schema changes in a new `V<n>__*.sql`
- [ ] Trial balance still balances after the change (`GET /api/v1/trial-balance`)

## Legacy parity (modernisation PRs)

- [ ] Java output compared with `legacy/intaccr/expected/` for the same input; differences explained

## Checks

- [ ] `mvn verify` passes; `legacy/intaccr/test.sh` passes if `legacy/` changed
