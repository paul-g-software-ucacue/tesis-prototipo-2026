# Specification Quality Checklist: Registrar el acuse de recibo

**Purpose**: Validate specification completeness and quality before proceeding to planning
**Created**: 2026-12-01
**Feature**: [spec.md](../spec.md)

## Content Quality

- [x] No implementation details (languages, frameworks, APIs)
- [x] Focused on user value and business needs
- [x] Written for non-technical stakeholders
- [x] All mandatory sections completed

## Requirement Completeness

- [x] No [NEEDS CLARIFICATION] markers remain
- [x] Requirements are testable and unambiguous
- [x] Success criteria are measurable
- [x] Success criteria are technology-agnostic (no implementation details)
- [x] All acceptance scenarios are defined
- [x] Edge cases are identified
- [x] Scope is clearly bounded
- [x] Dependencies and assumptions identified

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria
- [x] User scenarios cover primary flows
- [x] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification

## Notes

- Primera pasada (2026-12-01): pasa. Como en F21-H01, la spec no nombra clases, tablas ni rutas; usa los permisos de la matriz D-16 por su nombre de negocio y los estados 403 y 409 que ya usan los reportes. Los tres escenarios del issue están en US1 a US3, marcados *(issue)*.
- Sin marcadores [NEEDS CLARIFICATION]. Para `/speckit-clarify` quedan propuestos:
  1. **El permiso del seguimiento** (el de más impacto): la spec propone un permiso nuevo en la matriz D-16, «Acuses: lectura», para el Vicerrector, Talento Humano y el Administrador. La alternativa es reutilizar «Reportes: lectura» (Vicerrector, Rector, OCS, Secretaría y Administrador), que deja fuera a Talento Humano, a quien el issue nombra.
  2. **El acuse durante una reforma en curso:** la spec lo permite para la versión publicada vigente, la anterior a la reforma (D-113); la alternativa es bloquearlo hasta que se publique la reforma.
  3. **Qué ve el seguimiento de quien acusó solo la versión anterior:** la spec lo muestra como pendiente, con la versión anterior que acusó; la alternativa es mostrarlo solo como pendiente.
- `/speckit-clarify` (2026-12-01): el autor aceptó las tres recomendaciones («Acuses: lectura» nuevo en D-16 para el Vicerrector, Talento Humano y el Administrador; el acuse se permite durante una reforma en curso, de la versión vigente; quien solo acusó la anterior aparece pendiente, con esa versión y su fecha). Integradas en Clarifications, el origen, US2, US3, FR-012, FR-013, FR-019 y Assumptions. La lista sigue en 16/16.
- Después de `/speckit-analyze` (2026-12-01), sin críticos; se aplicaron los seis hallazgos: la funcionalidad de la matriz se llama «Acuses», para que su permiso sea «Acuses: lectura» en todos los documentos (I1; data-model, research, contracts/roles.md, D-123 y T003); T007 suma el `hasSize(17)` de `RepositoriosJdbcIntegrationTest` (C1); T011 prueba que un proceso que no responde no deja acuse ni entrada (U1), y T013 los 502 y 504 y un pedido con identificación y versión en el cuerpo y en la URL (U2, SC-003); el acuse sin verificar el hash del contenido (I2) y FR-021 por diseño (E1) quedan para la evidencia (T028). La spec no cambió: la lista sigue en 16/16.
