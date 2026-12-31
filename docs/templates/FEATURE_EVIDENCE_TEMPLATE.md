# Feature Evidence: [FEATURE-ID]

> Create one record for each feature claimed as implemented or included in a release. Keep automated evidence separate from manual server/client verification. A planned feature or documentation-only stub is not implementation evidence.

## Scope

- **Feature ID:** [Stable ID from `docs/FEATURE_CHECKLIST.md`]
- **Feature name:** [Name from the checklist]
- **Implementation commit:** [Full commit SHA]
- **Release / build:** [Version or artifact identifier, if applicable]
- **Included in release:** [Yes/No; explain exclusions]

## Implementation evidence

| Area | Evidence |
|---|---|
| Runtime implementation | [Repository paths and relevant classes/methods] |
| Configuration / permissions | [Paths and keys, or `Not applicable`] |
| Persistence / migration | [Paths and migration IDs, or `Not applicable`] |
| User-facing documentation | [Paths, or `Not applicable`] |

Explain how the implementation satisfies each relevant acceptance criterion. Do not infer behavior from class names, descriptors, configuration keys, or documentation alone.

## Automated verification

| Command / test | Environment | Result | Evidence |
|---|---|---|---|
| `./gradlew clean check` | [JDK, Gradle, OS] | [Passed / Failed / Not run] | [CI run URL or test report] |
| [Focused test command/name] | [Environment] | [Passed / Failed / Not run] | [CI run URL or test report] |

- **Failure details:** [Relevant failures and fixes, or `None`]
- **Coverage gaps:** [Behavior not covered by automated tests]

## Manual Paper verification

- **Paper build:** [Exact server version/build]
- **Minecraft client version:** [Exact version, if client behavior is involved]
- **Test environment:** [Fresh test server / existing test server; relevant configuration]
- **Steps performed:**
  1. [Reproducible step]
  2. [Reproducible step]
- **Expected result:** [Expected behavior]
- **Actual result:** [Observed behavior]
- **Result:** [Passed / Failed / Not run]
- **Evidence:** [Logs, screenshots, recording, or test notes; remove player data and secrets]

If manual verification was not performed, state `Not run`. Do not describe automated unit tests as live Paper or client testing.

## Compatibility and limitations

- **Supported versions verified:** [Exact versions tested; otherwise `Not verified`]
- **Known limitations:** [List]
- **Unverified assumptions:** [List]
- **Security / privacy considerations:** [Relevant checks]

## Checklist and release decision

- **Checklist acceptance criteria completed:** [IDs and evidence for each]
- **Checklist updated in the same change:** [Yes/No]
- **Implementation status updated:** [Yes/No]
- **Release claim justified:** [Yes/No; explain]

A feature may be marked complete only when its required behavior and tests pass and this record links to the implementation and verification evidence. Never mark an unchecked criterion complete merely because a related class or document exists.
