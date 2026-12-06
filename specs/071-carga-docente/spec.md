# Feature Specification: Tablero · Carga docente

**Feature Branch**: `071-carga-docente`

**Created**: 2026-12-06

**Status**: Draft

**Input**: pedido del autor del 2026-12-06: «planifica carga docente como tercera pestaña». Es la User Story 3 de [la spec del tablero](../070-tablero-visual/spec.md) (FR-006), que D-131 dejó condicionada a la holgura y al visto bueno del autor.

**Origen**: después de fusionar y desplegar las historias 1 y 2 del tablero (#314, #315), que tomaron unas 20 h de las 30 h estimadas. No tiene issue todavía. Servicio 09-dashboard. Persona: Vicerrector académico.

**Requerimientos que cubre**: RF-49 (con D-131), en su bloque «Carga docente». RF-27 (los totales del docente) y RN-02 (el tope de horas) ya existen y se reusan; RF-50 (el mapa de calor) sigue en W.

**Requisito previo de gobernanza (bloquea la implementación)**: una decisión nueva, **D-134**, que traiga la historia 3 con su estimación y precise D-131 (la pestaña y la medida de «fuera de la política»). Aprobada el 2026-12-06 ([research.md](research.md) §6).

**Decisiones que aplica**: D-01 (las horas de un docente cuentan en todas las carreras), D-16 y D-130 (quién lee qué), D-75 (las horas disponibles y el límite), D-82 (solo sumas), D-125 (las actividades de una unidad), D-131, D-132 y D-133 (el tablero, su aspecto y sus pestañas).

**Principios de la constitución**: I, II, IV, V, VIII, IX, X (con D-134), XIII y XIV.

## Clarifications

### Session 2026-12-05 (de la spec del tablero)

- Q: En «Carga docente», ¿a qué carrera se cuentan las horas de cada docente? → A: Las horas de clase, a la carrera de cada asignatura; las actividades no lectivas, a la carrera base del docente. Cada hora cuenta una sola vez.

### Session 2026-12-06

- Q: ¿Dónde va el bloque? → A: En una tercera pestaña del tablero, «Carga docente», junto a «Avance por carrera» y «Etapas y aprobaciones» (D-133).
- Q: En la lista «Fuera de la política», ¿contra qué se compara a cada docente? → A: Sus horas asignadas frente a su límite, el menor entre sus horas contratadas y el tope de RN-02: si tiene menos, «Faltan N h»; si tiene más, «Sobran N h». Son las cifras de los totales del docente (RF-27, D-75). La tabla de horas de clase por perfil de Normativa no se usa.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ver cómo está repartida la carga docente (Priority: P1)

Como Vicerrector académico, abro la pestaña «Carga docente» del tablero y veo las horas asignadas por carrera y por dedicación, y la lista de docentes a los que les faltan o les sobran horas, para corregir el reparto antes de aprobar.

**Why this priority**: es la medida que más discute el OCS al aprobar, y es lo único de esta historia.

**Independent Test**: con un periodo cuyo distributivo tiene propuestas y actividades, con un docente por debajo de su límite y otro por encima, abrir la pestaña: las barras dan las horas por carrera y por dedicación; la lista muestra a esos dos docentes con su dedicación, sus horas, su límite y «Faltan N h» o «Sobran N h», igual que en los totales del docente.

**Acceptance Scenarios**:

1. **Given** un distributivo con propuestas y actividades, **When** se abre la pestaña, **Then** cuatro indicadores dicen cuántos docentes hay, cuántas horas hay asignadas frente a las de sus límites, a cuántos les faltan horas y a cuántos les sobran.
2. **Given** el mismo distributivo, **When** se mira «Horas por carrera», **Then** unas barras apiladas muestran, por carrera, las horas de clase (en la carrera de cada asignatura) y las de actividades no lectivas (en la carrera base del docente), de la carrera con más horas a la que tiene menos.
3. **Given** el mismo distributivo, **When** se mira «Horas por dedicación», **Then** se ven el número de docentes y sus horas a tiempo completo, medio tiempo y tiempo parcial.
4. **Given** un docente con menos horas que su límite, o con más, **When** se mira «Fuera de la política», **Then** aparece con su nombre, su dedicación, sus horas, su límite y la diferencia dicha con texto («Faltan 4 h», «Sobran 2 h»): primero a los que les sobran, de más a menos, y después a los que les faltan, de más a menos.
5. **Given** el filtro de unidad o de carrera, **When** se elige uno, **Then** los indicadores, las barras y la lista se recalculan con los docentes que tienen clases en las carreras que quedan o cuya carrera base es una de ellas; las barras cuentan solo las horas de esas carreras, y cada docente de la lista sigue mostrando su carga total en el periodo.
6. **Given** un distributivo sin propuestas ni actividades, **When** se abre la pestaña, **Then** dice que todavía no hay carga asignada, en lugar de mostrar barras en cero.
7. **Given** cualquier gráfico, **When** se elige «Ver como tabla», **Then** se ven los mismos valores en una tabla con encabezados.

### Edge Cases

- **Un docente que dejó de estar activo** pero tiene asignaciones en la versión: sus horas cuentan en las barras por carrera (las no lectivas, en «Sin carrera», porque ya no se sabe su carrera base) y en «Sin dedicación vigente»; no entra en la lista, porque no tiene límite.
- **Un docente activo sin ninguna asignación:** cuenta, con 0 h, y aparece en la lista con «Faltan» todo su límite.
- **Un paralelo retirado:** su propuesta no cuenta, como en los totales del docente.
- **Horas con decimales:** se muestran con hasta dos decimales.
- **Sin distributivo:** el mismo aviso que las otras pestañas («Este periodo todavía no tiene distributivo.»).
- **Generación no responde:** la pestaña dice que no se pudo cargar la carga docente; las otras pestañas no cambian.
- **El permiso solo sobre lo propio** (el Coordinador de carrera): no ve el tablero, como en D-130.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El tablero DEBE tener una tercera pestaña de métricas, «Carga docente», con su dirección (`?vista=carga`), como las otras dos (D-133).
- **FR-002**: La pestaña DEBE mostrar, de la versión vigente del distributivo, las horas asignadas por carrera, separadas en clase y actividades no lectivas, y por dedicación, con el número de docentes y sus horas.
- **FR-003**: Por carrera, las horas de clase DEBEN contarse en la carrera de la asignatura-paralelo y las de actividades no lectivas en la carrera base del docente; cada hora cuenta una sola vez, así que la suma de las carreras es el total del periodo.
- **FR-004**: La lista «Fuera de la política» DEBE mostrar a cada docente activo con horas asignadas distintas de su límite (el menor entre sus horas contratadas y el tope de RN-02 del periodo), con su nombre, su dedicación, sus horas, su límite y la diferencia. Las cifras DEBEN ser las de los totales del docente (RF-27).
- **FR-005**: Los filtros de unidad y de carrera DEBEN recalcular la pestaña sin volver a consultar, con la regla del escenario 5.
- **FR-006**: Cada gráfico DEBE leerse como tabla, y cada diferencia DEBE decirse con texto, no solo con color (FR-009 de la spec del tablero).
- **FR-007**: La consulta DEBE tener el mismo permiso que el tablero (D-130) y no DEBE guardar nada ni dejar entradas en la bitácora.
- **FR-008**: La consulta NO DEBE devolver números de identificación ni datos de contrato distintos de la dedicación, las horas contratadas y el límite (principio IX).

### Key Entities

- **Carga de un docente:** su nombre, su dedicación (o ninguna, si ya no está activo), sus horas contratadas, su límite, sus horas asignadas, las que le faltan o le sobran, su carrera base y sus horas de clase por carrera y de actividades no lectivas.
- **Carga docente del periodo:** la versión vigente y la carga de cada docente activo o con asignaciones en ella.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Para cualquier docente activo, sus horas, su límite y la diferencia en la pestaña son iguales a los de sus totales del docente.
- **SC-002**: Sin filtros, la suma de las barras por carrera es igual a la suma de las horas asignadas de todos los docentes.
- **SC-003**: Cambiar la unidad o la carrera recalcula la pestaña sin una consulta nueva.
- **SC-004**: axe-core no encuentra fallas en la pestaña.
- **SC-005**: Los roles sin el permiso sobre todo reciben 403, y sin token, 401.

## Assumptions

- La versión vigente es la que usan los totales del docente y el panel (`vigenteDe`).
- La carrera base es la que Docentes tiene hoy, no la de cuando se asignó.
- La medida de la tabla de carga horaria por perfil (horas de clase mínimas y máximas) queda fuera: otra historia, si el autor la pide.
