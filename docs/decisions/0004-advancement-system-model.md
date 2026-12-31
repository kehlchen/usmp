# ADR 0004 – Separate Personal and Server Advancements

- Status: Accepted
- Date: 2026-12-31

## Context

The initial progression design used Goals for community milestones and Achievements for personal rewards, while chapter requirements, secret content, recurring instances, and player-specific progress were described in overlapping terms. This made it too easy to confuse shared server completion with individual contribution and made the model harder to extend consistently.

## Decision

Use one versioned Advancement Definition model with independent properties for:

- Scope: PLAYER or SERVER.
- Presentation kind: STANDARD, CHALLENGE, SECRET, or EVENT.
- Visibility: VISIBLE, HIDDEN_UNTIL_DISCOVERED, or OBSCURED.
- Repeat policy: ONCE, REPEATABLE, or INSTANCE.
- Criteria completion rule and prerequisite graph.
- Optional chapter-requirement membership for SERVER scope only.

PLAYER progress is stored per UUID. SERVER progress is global. Contributor evidence and per-player reward grants are separate records and must not be inferred from global completion.

Chapters evaluate only SERVER advancements through required IDs and N-of-M quota groups. Personal advancements never block chapter completion. The plugin presents its own advancement GUI and does not replace vanilla advancements.

## Consequences

- Existing Goal language becomes a compatibility/migration concern rather than the primary domain model.
- The system needs separate personal progress, server progress, contributor, completion, and reward ledgers.
- Completion side effects must be idempotent and recoverable.
- Graph and chapter validation must run before publishing definitions.
- The implementation remains a modular Paper plugin feature and must follow the existing persistence/threading rules.

## Alternatives considered

- Keep Goal and Achievement as separate unrelated engines: rejected because criteria, visibility, repeatability, and reward semantics would be duplicated.
- Treat every player as having completed a server advancement: rejected because it creates false personal contribution and reward claims.
- Replace vanilla Minecraft advancements: rejected because it would conflict with player expectations and other server content.
