# Chapters and Advancement Tree

Read docs/ADVANCEMENT_SYSTEM.md before making changes. Inspect the current domain APIs and implementation status; do not duplicate or reintroduce the old Goal model.

Implement chapter evaluation and tree availability as separate services:

- Chapters consume SERVER advancements only.
- Each chapter has stable IDs, activation rules, required advancement IDs, and N_OF_M quota groups.
- All required IDs must complete; every quota group must meet its threshold.
- Reject duplicate quota membership, missing advancement IDs, personal-scope references, and impossible thresholds.
- Overworld is the largest chapter; Nether follows Overworld Mastery; End follows Nether Mastery.
- Quality of Life is an independent optional branch configurable to unlock after End or progress independently.
- New players inherit current shared chapter state without receiving false personal contributor credit.
- The advancement dependency graph supports ALL / ANY / N_OF_M and is validated independently of chapter completion.
- A disabled advancement must be handled by an explicit publication policy; never silently alter a quota denominator.

Expose immutable query data for future GUIs and web views. Add pure tests for activation, required gates, N-of-M groups, independent branches, newcomers, disabled definitions, and graph/chapter separation. Keep this task bounded to chapter and graph integration; do not implement GUI presentation here.

Run ./gradlew check, update docs/IMPLEMENTATION_STATUS.md, and report exact outcomes. Never push, publish, or release without explicit approval.
