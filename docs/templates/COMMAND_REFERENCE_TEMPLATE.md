# Command Reference: `/<command>`

> Copy this file when documenting an implemented command. Replace every placeholder and remove sections that do not apply. Do not list planned commands as available commands.

## Summary

- **Purpose:** [What the command does]
- **Syntax:** `/<command> [<argument> ...]`
- **Permission:** `ultimatesmp.[permission]`
- **Default access:** [Who can use it, if explicitly defined]
- **Module:** [Owning module]
- **Availability:** [Enabled by default / optional module / other documented condition]

## Sender and access behavior

| Sender | Allowed? | Behavior |
|---|---|---|
| Player | [Yes/No] | [Expected behavior] |
| Console | [Yes/No] | [Expected behavior] |
| Command block | [Yes/No/Not applicable] | [Expected behavior] |

- **Permission denied:** [Exact user-visible behavior; do not expose internal details]
- **Module unavailable/disabled:** [Expected behavior]
- **World or state restrictions:** [Document only implemented restrictions]

## Arguments

| Argument | Required | Type / accepted values | Validation and failure behavior |
|---|---|---|---|
| `[name]` | [Yes/No] | [Type or allowed values] | [What happens for invalid input] |

Document whether free-text arguments preserve spaces and how ambiguous input is handled.

## Examples

| Command | Result |
|---|---|
| `/[example]` | [Expected result] |

## Errors and edge cases

- [Missing arguments]
- [Invalid or out-of-range values]
- [Unknown or unavailable target]
- [Insufficient permissions]
- [Relevant offline, duplicate, or state-conflict case]

## Side effects and safety

- **Changes state or data:** [Yes/No; explain what changes]
- **Persistence:** [What is saved and when]
- **External effects:** [None, or describe the explicitly approved effect]
- **Sensitive data:** [Confirm that secrets and private data are not displayed or logged]

## Verification

- **Implementation:** [Repository path and class/method]
- **Automated tests:** [Test class and test names]
- **Manual Paper verification:** [Steps and result, or `Not run`]
- **Known limitations:** [Limitations]

Do not claim a command is implemented or supported based only on this document. The implementation and tests are the source of truth.
