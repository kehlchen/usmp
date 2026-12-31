# Codex review label workflow test

**Temporary test fixture — do not merge.**

This PR verifies the repository's Codex review label automation against real
GitHub events and the configured Codex GitHub app.

Expected transitions:

1. Opening the PR and posting an `@codex review` command applies
   `codex-waiting`.
2. A completed Codex review that identifies the fixture's missing
   `hashCode()` implementation applies `codex-comment`.
3. A follow-up commit that fixes the finding, followed by another
   `@codex review` command, should apply `codex-approved` once the latest
   review is complete and has no unresolved findings.

The Java fixture in this directory is not part of the production or test source
sets. It exists only to make the review transition observable.

## Test run notes

- Initial fixture commit: Codex detected the missing `hashCode()` implementation.
- Fix commit `1cce89a3d4e07f77d5d7b5e1fc4c651ec7bc691e`: Codex completed a review
  with no findings.
- This documentation-only commit retriggers the PR workflow after replacing
  the blocked `pull_request_target` event with `pull_request`.

Do not merge this PR. Close it after the workflow test is complete.
