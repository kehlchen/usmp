# Configuration Design

This document describes intended config shape; it is not a final schema. Validate all config files and add migration support before making them user-facing.

## Storage (implemented)

The `storage` section below is the only configuration the plugin reads today. All keys and defaults
are documented in [`src/main/resources/config.yml`](../src/main/resources/config.yml): `type`,
`sqlite.*`, `mysql.*`, `executor.worker-threads`, `executor.queue-capacity` and
`shutdown.drain-timeout-seconds`. Invalid or unknown keys stop the plugin; nothing is replaced by a
default silently. Everything else on this page is still design only.

## Global

```yaml
storage:
  type: sqlite
  sqlite:
    file: data/ultimatesmp.db

modules:
  progression: true # Shared community Goals and chapter progression.
  minecraft-advancements: true # Separate personal vanilla-style tree; enabled by default.
  museum: true
  progress-tree: false
  events: true
  economy: false
  kits: false

worlds:
  overworld:
    name: world
    border:
      enabled: true
      center-x: 0.0
      center-z: 0.0
      initial-diameter: 1000
  nether:
    name: world_nether
    border:
      enabled: true
  end:
    name: world_the_end
    border:
      enabled: true
```

## External content policy

```yaml
external-content:
  install-policy: manual # Metadata checks may run; every artifact install/update requires explicit admin confirmation.
```

## Scaling

```yaml
progression:
  scaling:
    active-player-window-days: 14
    minimum-account-playtime-minutes: 60
    freeze-target-on-activation: true
```

## Goal policy examples

- Major: required for chapter completion.
- Minor: group has `required-completions` and candidate IDs.
- Optional: no chapter blocking.
- Secret: pool ID, draw count, draw-without-replacement, hidden-until-discovered.
- Recurring: recurrence interval, unique instance, optional border expansion.

## Security defaults

- kits disabled.
- self-approval disabled.
- web admin endpoints disabled unless explicitly configured.
- public web API read-only.
- no `/back` module.
- ignore module disabled unless enabled by operator.
- no admin bypass by default beyond operator permissions; every bypass is audited.
