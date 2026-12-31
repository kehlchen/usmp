# ADR 0002 – Public Paper API First

- Status: Accepted
- Context: Version-specific NMS and reflection create maintenance risk.
- Decision: Use public Paper API. NMS/reflection is prohibited by default and requires an explicit reviewed ADR, isolated adapter, and compatibility tests.
- Consequences: Some advanced boss mechanics may need simpler implementations or a later Paper-supported extension point.
