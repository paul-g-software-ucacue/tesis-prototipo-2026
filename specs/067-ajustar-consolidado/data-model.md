# Data Model: Ajustar el consolidado en la revisión del Vicerrectorado

## Esquema `generacion` (`V13__ajuste_del_vicerrector.sql`)

### `version_distributivo` (cambia)

- El check de `motivo` suma `AJUSTE`: `motivo in ('RECHAZO_EN_FIRMA', 'REFORMA', 'AJUSTE')`. El nombre del check es el que dejó V9.
- La versión creada por un ajuste guarda `creada_por` (el Vicerrector) y `creada_en` (el momento del primer ajuste). Con eso se sabe si es de la revisión en curso (research §2).

### `ajuste` (tabla nueva, solo de inserción)

| Columna | Tipo | Regla |
|---|---|---|
| `id` | `uuid` | Llave primaria. |
| `version_id` | `uuid` | Llave foránea a `version_distributivo`: la versión en la que quedó. |
| `tipo` | `varchar(30)` | `PROPUESTA_GUARDADA`, `PROPUESTA_QUITADA`, `ACTIVIDAD_GUARDADA`, `ACTIVIDAD_QUITADA` o `INCONSISTENCIA_JUSTIFICADA`. |
| `carrera` | `varchar(20)` | La de la propuesta o del parcial; nula para una unidad. |
| `unidad` | `varchar(20)` | La de la planificación (D-125); nula para una carrera. A lo sumo una de las dos; ninguna en una justificación global. |
| `docente` | `varchar(13)` | El afectado; nulo en una inconsistencia que no es de un docente. |
| `objeto` | `jsonb` | Qué se ajustó: `{asignatura, paralelo}`, `{actividad, proyecto}` o `{tipo, objeto}` de la inconsistencia. |
| `anterior` | `jsonb` | Lo que había, o nulo si no había: `{docente, nombreDocente}`, `{horas}` o `{texto}`. |
| `nuevo` | `jsonb` | Lo que quedó, o nulo si se quitó. |
| `motivo` | `varchar(500)` | De 10 a 500 caracteres, sin los espacios de los extremos. |
| `ajustado_por` | `varchar(64)` | El usuario. |
| `ajustado_en` | `timestamptz` | |

- Índice `(version_id, ajustado_en)`, para la lista del consolidado.
- `revoke update, delete, truncate on ajuste from current_user` (principio VII). Los scripts de prueba la borran con el superusuario.
- **No se copia** en `crearVersionNueva` (research §4): `COPIAS` no la suma.
- `registro_cambio.accion` suma `DISTRIBUTIVO_AJUSTADO` en su check.

## Generación, dominio

- **`MotivoDeVersion`** (`puertos.entrada`, cambia): suma `AJUSTE`.
- **`MotivoDelAjuste`** (value object, nuevo): el texto sin los espacios de los extremos, de 10 a 500 caracteres. Con otro largo, `MotivoInvalido`.
- **`Ajuste`** (record, nuevo): la versión, el tipo (`TipoDeAjuste`), la carrera o la unidad, el docente, el objeto, lo anterior, lo nuevo, el motivo, quién y cuándo. Exige la carrera o la unidad según el tipo.
- **`RevisionEnCurso`** (record, nuevo): el momento en que empezó la revisión. Tiene `incluye(VersionDistributivo, Instant creadaEn, MotivoDeVersion)`, que es verdadero si la vigente es un `AJUSTE` creado desde ese momento (research §2).
- **`VersionDistributivo`** (cambia): suma `exigirAjustable()`.
  - Lanza `VersionCongelada` con CONGELADA y `ParcialNoEditable` con ANULADA.
  - No mira el estado de los parciales: todos están enviados en la revisión.
- **`FueraDeLaRevision`** (excepción, nueva): `GENERACION_FUERA_DE_LA_REVISION` (409), con la etapa.

### Cuándo se crea la versión

```text
ajuste en EN_REVISION_VRA, con el rol de la etapa
  ├─ la vigente es AJUSTE y creada_en >= inicio de la revisión → se aplica en la vigente
  └─ si no → crearVersionNueva(vigente, AJUSTE) → se aplica en la nueva
       (la anterior queda en su estado; deja de ser la vigente)
```

Todo pasa en una transacción, con la versión bloqueada (`bloquearVigente`, D-83). El segundo de dos ajustes simultáneos espera y lee la versión que dejó el primero, así que no crea otra.

## Generación, puertos

- **`EtapaDelConsolidado`** (requerido, cambia): suma `RevisionParaAjustar revisionParaAjustar(periodo, distributivoCreadoEn, roles)`. La implementa Validación OCS. Devuelve una de tres respuestas:
  - `Permitida(inicio)`;
  - `FueraDeLaRevision(etapa)`;
  - `RolDeOtraEtapa`.
  Toma el mismo bloqueo compartido que `admiteCambios`.
- **`AjustarDistributivo`** (entrada, nuevo), con sus ocho operaciones (research §8):
  - `proponer(SolicitudDeAjusteDePropuesta)` y `quitarPropuesta(…)`;
  - `asignarActividad(…)` y `quitarActividad(…)`, de carrera y de unidad;
  - `justificar(…)`;
  - `ajustes(periodo)`, que devuelve `AjustesDeLaVersion`: el número, el motivo y la lista.
  Cada solicitud lleva el usuario, sus roles y el motivo.
- **`RepositorioDistributivos`** (salida, cambia): `crearVersionNueva` ya existe y no cambia. Suma:
  - `creadaEn(periodo, numero)`;
  - `guardarAjuste(Ajuste)`;
  - `ajustesDe(versionId)`.
- **`ConsultarConsolidado`** (cambia): el consolidado suma `version {numero, motivo}` y `ajustes[]`. «Desactualizado» se calcula solo si la vigente no es un `AJUSTE` (research §7).
- **`ProponerDocenteServicio`, `AsignarActividadServicio`, `ConfirmarHorasDeUnidadServicio` y `JustificarInconsistenciaServicio`** (cambian): separan la validación, que se comparte, de la exigencia del modo. `AjustarDistributivoServicio` los usa con el modo del ajuste (research §3).

## Validación OCS

- **`EtapaParaGeneracion` y `EtapaDelConsolidadoServicio`** (cambian): implementan `revisionParaAjustar`. Leen el proceso con el bloqueo compartido.
  - La etapa tiene que ser EN_REVISION_VRA, y los roles tienen que incluir el de esa etapa en la copia de la configuración.
  - El inicio es el momento de la última transición cuyo destino es EN_REVISION_VRA.
- **`RepositorioProceso`** (cambia): suma `inicioDeLaEtapa(periodo, etapa)`, el momento de la última transición que llegó a esa etapa.
- **`ProcesoAprobacion.validarAprobacion(quien, CondicionesDeRevision)`** (sobrecarga nueva de `validarAprobacion(quien)`): además de lo de hoy, lanza `InconsistenciasAbiertas` con duras o blandas mayores que 0 (research §6).
- **`FlujoDelDistributivoServicio.aprobarContenido`** (cambia): antes de congelar, le pide a Generación las condiciones, como `enviarARevision`.
- **`AccionDelProceso`** (dominio) y `AccionDelFlujo` (contrato) (cambian): suman `AJUSTAR`, para el rol de EN_REVISION_VRA en esa etapa y con el periodo abierto.

## Bitácora

`DISTRIBUTIVO_AJUSTADO`, con el servicio `generacion` y el usuario del ajuste. El detalle lleva:
- `periodo`, `version` y `versionCreada` (verdadero en el primer ajuste);
- `tipo`, `carrera` o `unidad`, `docente`, `objeto`, `anterior`, `nuevo` y `motivo`.

No lleva datos de contacto ni de contrato (principio IX).
