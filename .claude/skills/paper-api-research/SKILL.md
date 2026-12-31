---
name: paper-api-research
description: Use before implementing or reviewing any Paper/Bukkit API interaction. Verify exact symbols and threading guarantees from local Paper Javadocs and PaperMC docs.
---


# Paper API research workflow

1. Identify the exact Minecraft/Paper API version from `gradle.properties`.
2. Search local API docs using the `paper-docs` MCP tools (`search_paper_api`, `read_paper_reference`, `search_paper_docs`).
3. If missing, inspect the online official docs/Javadocs. Do not infer from old Bukkit examples.
4. Verify: class, method, event timing/cancellation, thread-safety, version availability, nullability, and deprecation status.
5. Prefer Paper API and Adventure. Avoid NMS/reflection unless explicitly approved in an ADR.
6. Record useful API decisions in the implementation task and add compatibility tests.
7. If docs unavailable, state uncertainty and do not fabricate an API signature.
