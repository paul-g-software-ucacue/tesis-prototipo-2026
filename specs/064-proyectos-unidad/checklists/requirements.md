# Specification Quality Checklist: Ver los proyectos aprobados de mi unidad

**Purpose**: Validate specification completeness and quality before proceeding to planning
**Created**: 2026-12-02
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

- Primera pasada (2026-12-02): pasa. Como en las specs anteriores, no nombra clases, tablas ni rutas; usa los permisos de la matriz D-16 por su nombre de negocio y el 403 común. Los dos escenarios del issue están en US1 y US2, marcados *(issue)*. US3 (la unidad del Gestor) no está en el issue: es la condición para aplicar «solo lo propio» (D-64), como F06-H05 lo fue para el coordinador.
- Sin marcadores [NEEDS CLARIFICATION]. Para `/speckit-clarify` quedan propuestos, de más a menos impacto:
  1. **Cómo se sabe la unidad del Gestor:** la spec propone que el Administrador la indique en «Roles de usuarios», como la carrera del coordinador (D-76). La alternativa es deducirla del cargo vigente (G06 o G07) del docente de la cuenta (D-122), que exige darle una identificación a `gestion.demo`.
  2. **Cómo se sabe la unidad de un proyecto:** la spec la deduce del tipo (investigación → G07; vinculación, prácticas y servicio comunitario → G06). La alternativa es un campo nuevo «unidad» en el proyecto, que cambia la carga 9 y F03-H05; otra, que las prácticas sean de las coordinaciones de carrera y no del Gestor de vinculación.
  3. **Qué proyectos lista:** la spec lista todos los de la unidad, con su condición de asignable y un filtro. La alternativa es listar solo los asignables del periodo, que deja fuera el escenario «aparece como no vigente».
- `/speckit-clarify` (2026-12-02): el autor aceptó las tres recomendaciones (la unidad del Gestor la indica el Administrador en «Roles de usuarios»; la de un proyecto sale de su tipo; se listan todos los proyectos de la unidad, con su condición de asignable y un filtro). Integradas en Clarifications, el punto de partida, FR-001, FR-006, FR-010 y Assumptions. La lista sigue en 16/16.
- Después de `/speckit-analyze` (2026-12-02), sin críticos; se aplicaron los ocho hallazgos: FR-002 dice que la pantalla ofrece solo G06 y G07 y que el servidor valida el formato, con falla cerrada (I1); T024–T025 muestran la resolución, su fecha y las carreras (C1) y prueban el fallo de las referencias y la pantalla sin periodos (U1); la demo recibe la unidad en `poblar_demo.sh` (I2); T023 prueba la ruta en `Marco.test.tsx` (U2); T018 usa `TipoDeProyectoTest` (U3); la spec y las tareas fijan el nombre del rol (T1); D1 ya lo resuelve T001. La lista sigue en 16/16.
