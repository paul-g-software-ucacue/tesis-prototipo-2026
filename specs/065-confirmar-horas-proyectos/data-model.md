# Data Model: Confirmar las horas de los participantes de los proyectos de la unidad

## Esquema `generacion` (`V12__planificacion_de_unidad.sql`)

### `planificacion_unidad` (tabla nueva)

| Columna | Tipo | Regla |
|---|---|---|
| `version_id` | `uuid` | Llave foránea a `version_distributivo`. |
| `unidad` | `varchar(20)` | El código de la unidad, con la regla de Académico (`^[A-Z0-9_-]{1,20}$`). Sin llave foránea: es de otro servicio (principio V). |

Llave primaria: `(version_id, unidad)`.

### `actividad_no_lectiva` (cambia)

- `carrera` pasa a ser opcional.
- Suma `unidad varchar(20)`, opcional, con la llave foránea `(version_id, unidad)` a `planificacion_unidad`.
- Suma la restricción `(carrera is null) <> (unidad is null)`: exactamente un dueño.
- El índice `actividad_una_por_parcial` se reemplaza por uno sobre `(version_id, coalesce(carrera, ''), coalesce(unidad, ''), docente, actividad, coalesce(proyecto, ''))`.
- Una actividad de la unidad exige proyecto: `unidad is null or proyecto is not null`.

### `registro_cambio`

Sin cambios: las acciones son `ACTIVIDAD_GUARDADA` y `ACTIVIDAD_QUITADA`, con `unidad` en el detalle.

## Generación, dominio

- **`PlanificacionDeUnidad(unidad)`** (nuevo, record): la exige.
- **`VersionDistributivo`** (cambia):
  - suma `planificaciones`;
  - `planificacionDe(unidad)`;
  - `actividadDeUnidad(unidad, docente, actividad, proyecto)`;
  - `horasContraProyecto(docente, proyecto)`;
  - `exigirTopeDelProyecto(ProyectoDelDocente, ActividadNoLectiva)`, que lanza `HorasDelProyectoExcedidas` con las aprobadas y las asignadas;
  - `conActividad` también para las de la unidad.
- **`ActividadNoLectiva`** (cambia): suma `unidad`; exactamente uno de `carrera` y `unidad`. Con `unidad`, exige proyecto.
- **`ProyectoDelDocente`** (cambia): suma `horasAprobadas` (las del participante, `BigDecimal`) y `unidad` (opcional).
- **`HorasDelPeriodo`, `ConsolidadoDelPeriodo` y `ContenidoDelParcial`** (cambian): comparan la carrera con `Objects.equals`.
- **`ContenidoDelParcial.deLaUnidad`** (nuevo).
- **`hashDeLaVersion`** (cambia): suma `UNIDAD:<código>` solo si hay planificaciones.
- **`ActividadCongelada`** (cambia): suma `unidad`; `carrera` pasa a opcional, con uno de los dos.
- **`HorasDelProyectoExcedidas`** (nueva excepción del dominio): `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS`, con `aprobadas` y `asignadas`.

## Generación, aplicación y puertos

- **`ConfirmarHorasDeUnidad`** (puerto de entrada, nuevo): `confirmar(SolicitudDeConfirmacion)` y `quitar(ConfirmacionQuitada)`.
  - La solicitud lleva el periodo, la unidad, la unidad propia (`Optional`), el docente, la actividad, el proyecto, las horas y quién.
- **`ConfirmarHorasDeUnidadServicio`** (nuevo), en el orden del servicio del Coordinador:
  1. el periodo abierto, el distributivo, la actividad del catálogo, el docente activo y sus proyectos;
  2. el proyecto de la unidad (§7 de research);
  3. con la versión bloqueada: la etapa (`enPlanificacionDeUnidades`), las reglas, el tope del proyecto, la planificación si falta, el guardado y el registro.
- **`ConsultarPlanificacionDeUnidad`** (puerto de entrada, nuevo): la etapa abierta, las confirmaciones y las horas de las carreras contra un proyecto.
- **`FueraDeLaEtapaDeUnidades`** (excepción de `puertos.entrada`): `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES`, con la etapa.
- **`EtapaDelConsolidado`** (puerto requerido, cambia): suma `enPlanificacionDeUnidades(periodo, distributivoCreadoEn)`.
- **`AsignarActividadServicio`** (cambia): suma `exigirTopeDelProyecto` (FR-016).
- **`ParcialesDelDistributivoServicio`** (cambia): en la versión nueva de una reforma, copia las planificaciones.
- **`RepositorioDistributivos`** (cambia): lee y guarda las planificaciones y las actividades con `unidad`, y suma `agregarPlanificacion`.

## Validación OCS (Aprobación)

- **`ConsultarEtapaDelConsolidado`** (cambia): suma `enPlanificacionDeUnidades`. Lee el estado con el bloqueo compartido: es verdadero si el proceso del distributivo está en `BORRADOR_UNIDADES`.
- **`flujo-por-defecto.yaml`** (cambia): `BORRADOR_UNIDADES` con `activa: true`.

## Docentes

- **`consultarProyectosYCargosDelDocente`** (operación interna, cambia): cada proyecto suma las horas del participante y la unidad del proyecto. La unidad es la activa de la gestión del tipo; nula si no hay una sola.

## Reporting

- **`ContenidoDesdeGeneracion`** (cambia): una actividad con `unidad` lleva el código de la unidad como `codigoDeCarrera` en el CSV para SIGA, y su proyecto en los reportes.

## SPA

- **`Proyectos.tsx` / `DetalleDelProyecto.tsx`** (cambian): por participante, las aprobadas, las confirmadas, las de las carreras y lo que queda; las acciones, solo con la etapa abierta.
- **`DialogoDeConfirmacion.tsx`** (nuevo).
- **`consultas.ts`** (cambia): la planificación, confirmar y quitar.

## Transiciones

```text
BORRADOR_CARRERA ─(último parcial enviado)→ BORRADOR_UNIDADES ─(el Gestor avanza)→ EN_CONSOLIDACION
                                              │
                                              └─ confirmar, corregir y quitar: solo aquí
```

- **Una confirmación:** no existe → confirmada → corregida → quitada.
- **Fuera de la etapa,** las confirmaciones no cambian. Siguen en la versión y en sus copias.
