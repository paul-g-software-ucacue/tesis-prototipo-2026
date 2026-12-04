# Specification Quality Checklist: Confirmar las horas de los participantes de los proyectos de la unidad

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

- Primera pasada (2026-12-02): pasa.
  - Como en las specs anteriores, no nombra clases, tablas ni rutas. Usa las etapas del flujo y los permisos de la matriz D-16 por su nombre.
  - Los cuatro escenarios del issue están en US1 a US4, marcados *(issue)*.
  - US5 (ver la planificación) no está en el issue: sin ella, el Gestor no sabe qué confirmó.
- Sin marcadores [NEEDS CLARIFICATION]. Para `/speckit-clarify` quedan propuestos, de más a menos impacto:
  1. **Dónde quedan las horas confirmadas.** La spec propone una «planificación de la unidad» por cada unidad de G06 y G07, dentro de la versión, como el parcial de una carrera. Alternativa: guardarlas en el parcial de la carrera base del docente, lo que mezcla al Gestor con el parcial de otra carrera.
  2. **Las horas que el Coordinador ya asigna contra un proyecto (F06-H04).** La spec mantiene esa vía y pone un tope común a lo aprobado del participante. Alternativas:
     - desde ahora, solo el Gestor asigna horas contra un proyecto, lo que cambia F06-H04;
     - topes separados, que dejan contar dos veces.
  3. **La etapa de unidades activa por defecto.** La spec la activa en la configuración por defecto. Cambia el camino de todos los periodos y obliga a ajustar los scripts que avanzan de carreras a consolidación. Alternativa: dejarla desactivada y que el Administrador cargue una configuración que la active; la historia solo funciona en esos periodos.
- `/speckit-clarify` (2026-12-02): el autor aceptó las tres recomendaciones. Las horas quedan en una planificación por unidad; el tope de lo aprobado es común al Gestor y a las carreras; `BORRADOR_UNIDADES` queda activa por defecto. Integradas en Clarifications, FR-001, FR-004, FR-008 y Assumptions. La lista sigue en 16/16.
- Después de `/speckit-analyze` (2026-12-02), sin críticos ni altos. Se aplicaron los ocho hallazgos: FR-004 dice que la planificación existe desde la primera confirmación (I1); T019 prueba una configuración que desactiva la etapa (C1) y el enlace de la notificación (N1); la confirmación no es una entidad aparte (T1); T010, T015 y T024 nombran sus archivos (U1 a U3); T011 suma el proceso que no responde y T029 anota los otros dos casos límite (E1). La lista sigue en 16/16.
