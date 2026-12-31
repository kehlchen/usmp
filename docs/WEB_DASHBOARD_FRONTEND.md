# Web Dashboard Frontend Preview

The dashboard UI lives in \`src/main/resources/web-dashboard/\` and is intentionally a static, dependency-free frontend. It is not currently served by the plugin and is not connected to a web API.

## Preview

Open \`index.html\` in a browser or serve this directory with any static file server. No build step or package manager is required. The Google Fonts import is optional; system fonts remain the fallback.

## Architecture

- \`index.html\`: semantic application shell, public/admin navigation, accessible dialog and live toast region.
- \`styles.css\`: shared dark design tokens, responsive layout, components, focusable controls and reduced-motion handling.
- \`mock-data.js\`: the only source of illustrative domain data. Replace this module with typed API adapters when WEB-01/WEB-02 exist.
- \`app.js\`: local navigation, page rendering, search/filter interactions, preview dialogs and local-only feedback.

The UI does not write to storage, make network requests, or perform administrative operations. All create/edit buttons explicitly communicate that changes are local preview actions. The preview intentionally does not imply authentication or permission enforcement.

## Product boundaries

- Community Goals and chapter progression are shared server-wide systems.
- Minecraft advancements are personal vanilla-style milestones and are deliberately not conflated with community Goals.
- Public player information is illustrative and should be privacy-filtered by the future API.
- Administrative navigation is a visual area only. WEB-02 must provide real authentication, authorization, CSRF/session security and audit logging before any real administrative operation is connected.
- This frontend must consume the future versioned API boundary; it must never connect directly to plugin persistence.

## Current scope

Public pages: Overview, Goals, Chapters, Players, Leaderboards, Museum, Events and History.

Administrative pages: Overview, Goals, Chapters, Players, Events, Museum, Worldborder, Modules and Server settings.

The server/API integration, authentication, durable edits, role enforcement, real player data, real-time updates and runtime hosting are intentionally out of scope.
