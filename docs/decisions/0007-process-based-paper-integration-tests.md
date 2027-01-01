# ADR 0007 – Process-based Paper integration tests

Status: Proposed (2027-01-01)

## Context
Mocks cannot prove plugin loading, enable/disable or restart behaviour on Paper.

## Decision
A separate Gradle source set starts the official Paper JAR as a child process and drives it through
console input and captured output. No Paper API, mocking library or other new dependency is used.
Assertions match only messages logged by Ultimate SMP itself.

## Consequences
Real server behaviour is observable, but only what reaches the log. Checks that need in-server state
(listeners, tasks, services) will require a test-only probe plugin when such features exist.
EULA acceptance is an explicit opt-in, so these tests are not part of `check`.
