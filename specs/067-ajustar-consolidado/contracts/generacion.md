# Contrato: el ajuste del Vicerrector en `contratos/generacion/openapi.yaml`

Un recurso nuevo, `/api/generacion/periodos/{periodo}/ajustes`, con la etiqueta `Ajustes` (research §8). Todas las operaciones tienen las respuestas comunes 401, 500, 502, 503 y 504. El periodo usa el patrón de siempre (`^[A-Za-z0-9._-]{1,20}$`), y los demás parámetros de ruta, los patrones de las operaciones de las carreras.

## Reglas comunes de la escritura

- **Permiso:** `x-mdd-permiso: DISTRIBUTIVO:ESCRITURA`. Sin él, 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO`.
- **`motivo`:** obligatorio, de 10 a 500 caracteres sin los espacios de los extremos.
  - Fuera del largo del esquema (`minLength: 10`, `maxLength: 500`), o ausente: 400 `COMUN_SOLICITUD_INVALIDA`.
  - Corto una vez recortado: 400 `GENERACION_MOTIVO_INVALIDO`.
- **Cuándo** (en este orden):
  1. Periodo cerrado: 409 `GENERACION_PERIODO_CERRADO`.
  2. Sin distributivo: 409 `GENERACION_SIN_DISTRIBUTIVO`.
  3. Versión congelada: 409 `GENERACION_VERSION_CONGELADA`, como hoy: es la causa más fuerte (F13-H01, research §4), y se sabe sin preguntar a Aprobación.
  4. Fuera de EN_REVISION_VRA: 409 `GENERACION_FUERA_DE_LA_REVISION`, con `detalles.etapa`.
  5. Con la etapa, pero sin su rol en los roles del token: 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO`, el mismo cuerpo que cualquier otro rechazo de acceso.
- **Las reglas de la asignación:** las mismas respuestas que la operación de la carrera (horas excedidas, tope de clase, afinidad, docente no activo, paralelo retirado, tope del proyecto, actividad fuera del catálogo), con los mismos códigos y detalles.
- **Respuesta de escritura:** la de la operación de la carrera, más `ajuste`:
  - `version`: el número de la versión en la que quedó;
  - `versionCreada`: verdadero si este ajuste la creó;
  - `id`: el del ajuste.
  Un ajuste que no cambia nada responde 200 sin `ajuste` (D-94).

## `ajustarPropuesta` · `PUT …/ajustes/oferta/{asignatura}/{paralelo}/propuesta`

- **Cuerpo** `AjusteDePropuesta`: `{docente, texto?, motivo}`.
  - `docente` y `texto` siguen las reglas de `PropuestaNueva`.
  - `texto` es la justificación de RN-19, no el motivo.
- **200** `ResultadoDelAjusteDePropuesta`: `ResultadoDePropuesta` + `ajuste`.
  - Sin justificación con RN-19 blanda: `guardada: false` y la advertencia, sin `ajuste`, como hoy.
- **404:** `GENERACION_PARALELO_NO_ENCONTRADO`.

## `quitarPropuestaEnAjuste` · `POST …/ajustes/oferta/{asignatura}/{paralelo}/propuesta/retiro`

- **Cuerpo** `RetiroEnAjuste`: `{motivo}`.
- **200** `AjusteRegistrado`: `{version, versionCreada, id}`.
- **404:** `GENERACION_PROPUESTA_NO_ENCONTRADA`.

## `ajustarActividadDeCarrera` · `PUT …/ajustes/parciales/{carrera}/docentes/{docente}/actividades/{actividad}`

- **Cuerpo** `AjusteDeActividad`: el cuerpo de `asignarActividad` (`{horas, proyecto?}`) más `motivo`.
- **200:** la respuesta de `asignarActividad` + `ajuste`.

## `quitarActividadDeCarreraEnAjuste` · `POST …/ajustes/parciales/{carrera}/docentes/{docente}/actividades/{actividad}/retiro`

- **Cuerpo:** `{proyecto?, motivo}`.
- **200:** `AjusteRegistrado`.
- **404:** `GENERACION_ACTIVIDAD_NO_ENCONTRADA`.

## `ajustarActividadDeUnidad` y `quitarActividadDeUnidadEnAjuste`

- **Rutas:** `PUT …/ajustes/unidades/{unidad}/docentes/{docente}/actividades/{actividad}` y `POST …/retiro`.
- Los mismos cuerpos que las de la carrera.
- Las reglas de la planificación de la unidad (D-125): el proyecto de la unidad, el participante y el tope común. **No** se exige BORRADOR_UNIDADES: se exige la revisión.

## `justificarEnAjuste` · `PUT …/ajustes/inconsistencias/justificacion`

- **Cuerpo:** el de `justificarInconsistencia` (`{tipo, objeto, texto}`). El texto es también el motivo.
- **200:** la respuesta de `justificarInconsistencia` + `ajuste`.
- **404 y 409:** los de hoy (`GENERACION_INCONSISTENCIA_NO_ENCONTRADA`, `GENERACION_INCONSISTENCIA_DURA`).

## `consultarAjustes` · `GET …/ajustes`

- **Permiso:** `x-mdd-permiso: [CONSOLIDACION:LECTURA, DISTRIBUTIVO:LECTURA]`.
- **200** `AjustesDeLaVersion`:
  - `version`: el número;
  - `motivo`: `RECHAZO_EN_FIRMA`, `REFORMA`, `AJUSTE`, o ausente en la versión 1;
  - `ajustes[]`, del más reciente al más viejo: `{id, tipo, carrera?, unidad?, docente?, nombreDocente?, objeto, anterior?, nuevo?, motivo, por, en}`.
  - La lista está vacía si la vigente no es de ajuste.
- **409:** `GENERACION_SIN_DISTRIBUTIVO`.

## Cambios en operaciones que ya existen

- **`consultarConsolidado`:** suma `version {numero, motivo?}`. Con el motivo `AJUSTE`, `desactualizado` es siempre `false` (research §7).
- **`justificarInconsistencia`:** sin cambios. En la revisión sigue respondiendo 409 `GENERACION_CONSOLIDADO_EN_REVISION` (D-99), también al Vicerrector, que usa `justificarEnAjuste`.

## Catálogo (`contratos/comun/errores.md`)

| Código | HTTP | Título | Descripción (en «tú») |
|---|---|---|---|
| `GENERACION_FUERA_DE_LA_REVISION` | 409 | Fuera de la revisión | Solo puedes ajustar el distributivo mientras está en la revisión del Vicerrectorado. |
| `GENERACION_MOTIVO_INVALIDO` | 400 | Motivo inválido | Escribe el motivo del ajuste, de 10 a 500 caracteres. |

Con sus 8 columnas, como los demás. `ErroresGeneracion` los mapea, y `ErroresGeneracionTest` los comprueba.

## Bitácora

La acción `DISTRIBUTIVO_AJUSTADO` se suma al catálogo de acciones de la bitácora de Usuarios y al check de `generacion.registro_cambio`.
