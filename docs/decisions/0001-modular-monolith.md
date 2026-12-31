# ADR 0001 – Start as a Modular Monolith

- Status: Accepted for initial implementation
- Context: Ultimate SMP has many runtime modules but should remain easy to build, test, install, and update as one Paper plugin.
- Decision: Start as one plugin JAR with strict runtime module interfaces and package boundaries. Split into Gradle subprojects only when this improves compile-time boundaries or test isolation.
- Consequences: Easier distribution and shared APIs; requires strong dependency rules and lifecycle cleanup.
