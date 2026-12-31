# Java Rules

- Use Java 25 toolchain as configured; do not use preview features unless approved.
- Prefer immutable records/value objects for domain data where appropriate.
- Use explicit types and meaningful names.
- Avoid giant manager classes and static mutable state.
- Validate nullability and external input at boundaries.
- Use `try`-with-resources for JDBC and streams.
- Preserve interruption and handle exceptions explicitly.
- Keep Paper API references out of pure domain packages where practical.
