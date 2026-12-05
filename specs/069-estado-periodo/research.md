# Research: Ver el estado del periodo

**Feature**: `069-estado-periodo` · **Fecha**: 2026-12-05

## 1. Quién arma la vista: el Dashboard, con rutas internas

**Decision**: el servicio Dashboard (proceso `salida`) expone una sola operación, `GET /api/dashboard/periodos/{periodo}/estado`, y arma la respuesta con consultas por rutas internas (ADR-023), con el token de proceso:

| Dato | Dueño | Ruta interna | Nueva |
|---|---|---|---|
| Etapa, versión, plazo, parciales, rechazo en firma y publicación | Aprobación (Validación OCS) | `GET /interno/validacionocs/periodos/{periodo}/flujo` | sí |
| Estado del documento firmable y su cadena | Firma | `GET /interno/firma/periodos/{periodo}/documento` | sí |
| Inconsistencias abiertas | Generación | `GET /interno/generacion/periodos/{periodo}/inconsistencias/abiertas` | sí |
| Nombre de cada carrera | Académico | `GET /interno/academico/carreras` | no (F13-H02) |

Cada ruta nueva reusa el caso de uso de su pantalla:
- **Aprobación:** `ConsultarFlujo.flujo` con un solicitante sin roles, así que sin acciones.
- **Firma:** `ConsultarDocumentoFirmable.estado` con un solicitante sin roles.
- **Generación:** `ConsultarPanel.panel`, del que solo sale la cuenta.

Así los números son, por construcción, los de las pantallas de origen (SC-003).

**Rationale**:
- **Permisos:** el Rector, los miembros del OCS y Secretaría general leen el distributivo de toda la institución (D-16), pero no pueden abrir el panel ni el documento firmable. Las dos rutas públicas exigen `CONSOLIDACION:LECTURA` o `DISTRIBUTIVO:ESCRITURA`. Si la SPA llamara a esas rutas, habría que ampliar sus permisos, y esos roles verían el detalle de cada inconsistencia, contra lo que decidiste en la clarificación.
- **D-17:** pide que la vista sea del servicio Dashboard, no de la SPA.
- **Principio V:** el Dashboard no lee tablas ajenas; solo usa los contratos.

**Alternatives considered**:
- **La SPA llama a las cuatro rutas públicas:** obliga a abrir el panel y el documento a más roles (rechazada).
- **Un evento que el Dashboard guarde como foto:** agrega tablas, oyentes y desfase, para una vista que se consulta poco (principio X; la spec dice «sin datos propios»).
- **Ampliar `/interno/firma/…/versiones/{n}/firmas`** (F19-H02): no trae el rótulo, el firmante ni la fecha, ni el estado del documento (SIN_GENERAR, FALLIDA). Ampliarla cambiaría la respuesta que valida el CSV para SIGA.

## 2. Respuestas internas mínimas

**Decision**: cada ruta interna responde un esquema propio, con lo que el Dashboard muestra y nada más (principio IX). No se reusan los esquemas públicos.

| Ruta | Lleva | No lleva |
|---|---|---|
| Flujo | etapa, nombre, versión, plazo, parciales con su estado (EN_ELABORACION, ENVIADO, DEVUELTO), el rechazo en firma (orden, rol, por, en, versiones), la publicación (versión, en) y la reforma en curso (versión publicada, versión de la reforma, desde cuándo) | acciones, transiciones, observaciones, el motivo de la reforma, la configuración |
| Documento | estado (SIN_GENERAR, EN_CURSO, FALLIDA, GENERADO), versión, si está anulado, la cadena (orden, rótulo, firmante, estado, firmado en) | el motivo técnico del fallo, la huella, los archivos |
| Inconsistencias | si hay distributivo, la versión, duras y blandas abiertas | el detalle de cada una, las justificadas |

**Rationale**:
- **Sin rutas espejo:** reusar `EstadoDelFlujo` y `EstadoDelDocumento` haría que las rutas internas cambien con cada historia de esas pantallas.
- **Datos personales:** las transiciones y las observaciones llevan quién y qué dijo; la vista no las necesita.

**El estado del parcial**: Aprobación ya sabe si está enviado y si tiene una devolución vigente:
- `enviado` → ENVIADO;
- con `devolucion` → DEVUELTO;
- si no, EN_ELABORACION.

`pendienteDeConfirmar` (Generación lo marcó enviado y la transición no se registró) se informa como EN_ELABORACION, porque para Aprobación todavía no está enviado. Es un caso de recuperación que la tarjeta del flujo ya muestra.

**El rechazo en firma**: el flujo ya lo trae «desde el rechazo hasta la congelación siguiente» (`RechazoEnFirmaDelFlujo`, D-106). Eso es justo lo que decidiste en la clarificación. El Dashboard lo muestra siempre que viene, sin otra condición, para no repetir esa regla.

## 3. Quién la abre

**Decision**: la operación exige `DISTRIBUTIVO:LECTURA` (`x-mdd-permiso`) y, además, que no sea solo sobre lo propio. Con `ALCANCE_PROPIO_DISTRIBUTIVO:LECTURA` responde el 403 común.

La regla va en un método nuevo de la plataforma, `AlcanceDeCarrera.sobreTodo(autoridades, permiso)`, junto a `propia`, para que la usen otros servicios sin conocer el token (D-124).

En la SPA, `PermisoRequerido` suma `sobreTodo?: true`, y `tienePermiso` lo respeta. La ruta y la entrada del menú usan `{ funcionalidad: 'DISTRIBUTIVO', tipo: 'LECTURA', sobreTodo: true }`.

**Rationale**:
- **Los roles:** coinciden con los seis de FR-007 sin cambiar la matriz D-16.
- **El Coordinador de carrera:** tiene `DISTRIBUTIVO:LECTURA:PROPIO`. Sin esta regla, vería el estado de todas las carreras.

**Alternatives considered**:
- **Un permiso nuevo «Dashboard: lectura»:** cambia la matriz D-16 y la migración de roles para un subconjunto que ya existe.
- **Filtrar las carreras del Coordinador:** la spec lo excluye (US4).

## 4. El enlace al panel

**Decision**: lo decide la SPA, con los permisos de la sesión (`LECTURA_DEL_PANEL`). El servidor siempre manda los mismos totales.

**Rationale**: es la misma regla con la que el menú muestra el panel, y el servidor del panel valida igual.

## 5. Fallas parciales

**Decision**:
- Las consultas van en dos tandas, con hilos virtuales, cada una con el plazo de `ConsultasEntreProcesos` (5 s): primero el flujo y los nombres de las carreras, en paralelo; si hay distributivo, después Firma y Generación, en paralelo.
- Si una falla (`ProcesoConError` o `ProcesoSinRespuesta`), su sección va en `seccionesSinCargar` y las demás se responden.
- La respuesta es un 200 aunque fallen todas.
- Si fallan los nombres de las carreras, los parciales se muestran con su código y la sección no se marca.

**Rationale**:
- **FR-008 y SC-005:** la vista se abre igual, con el aviso solo en la sección afectada.
- **El plazo:** con un proceso colgado, el peor caso es 10 s (dos tandas) y no 20 s (cuatro consultas en serie); tres de ellas van al proceso `distributivo`.
- **Un error del dueño no se disfraza de cero:** la sección no lleva datos.

**Alternatives considered**:
- **En serie:** hasta 20 s con `distributivo` colgado.
- **Las cuatro a la vez:** se consultaría a Firma y Generación aun sin distributivo, y el flujo no podría decidir qué secciones van.
- **Un 502 si falla una:** contradice FR-008.

**La regla de las secciones** (data-model):

| La consulta | La sección |
|---|---|
| El flujo responde 404 | `creado: false`; ninguna otra sección se muestra, y Firma y Generación no se consultan |
| El flujo falla | `FLUJO` sin cargar; Firma y Generación se consultan igual |
| Firma falla | `FIRMAS` sin cargar |
| Generación falla | `INCONSISTENCIAS` sin cargar |

Si el flujo falla, no se sabe si hay distributivo: Firma y Generación se consultan igual, y cada una dice el suyo (Firma responde SIN_GENERAR; Generación, `creado: false`).

## 6. El estado del periodo académico y el selector

**Decision**:
- **El selector:** la SPA usa `listarPeriodos` de Académico (`DISTRIBUTIVO:LECTURA`, que tienen los seis roles), que ya trae el estado de cada periodo.
- **El periodo por omisión (FR-001):** `usePeriodoElegido`, el mismo de las otras pantallas con selector: el de `?periodo=`, si no el más reciente en PLANIFICACION, y si no hay, el más reciente. FR-001 se alineó a este criterio al planificar.
- **El estado académico** sale de esa misma lista, así que el Dashboard no consulta a Académico por el estado.

**Rationale**: es el mismo dato, sin otra llamada entre procesos.

## 7. La hora de la consulta y «Actualizar»

**Decision**:
- La respuesta lleva `consultadoEn`, la hora del servidor.
- «Actualizar» vuelve a pedir la vista (TanStack Query, `refetch`), sin recargar la página.
- No hay sondeo automático.

## 8. Sin bitácora

**Decision**: consultar no deja entrada (FR-010), como las otras consultas de lectura (el flujo, el panel y el documento).

## 9. El script de demostración

**Decision**: `deploy/probar_estado_periodo.sh`, con el arranque de `probar_documento_firmable.sh`, más un paso en `.github/workflows/perfil-consolidado.yml`. El script:
1. lleva un periodo a CONGELADO_EN_FIRMA y firma F1, con los firmantes de demostración;
2. comprueba, como Vicerrector, la etapa, F1 firmada, F2 en turno, F3 pendiente y las inconsistencias iguales a las del panel;
3. comprueba el mismo total como Rector;
4. comprueba el 403 del Coordinador;
5. comprueba un periodo sin distributivo.

## 10. Decisión nueva: D-130

**Decision** (aprobada por el autor el 2026-12-05; el texto completo está en `docs/decisiones.md`):

> **D-130 · El estado del periodo (F02-H03).** El Dashboard arma la vista de un periodo en el momento, sin guardar nada.
> - **Las fuentes:** rutas internas nuevas de Aprobación (el flujo), Firma (el documento y su cadena) y Generación (la cuenta de inconsistencias abiertas), más los nombres de carreras de Académico.
> - **Quién la abre:** quien tiene «Distributivo: lectura» sobre toda la institución. Ven los totales de inconsistencias, no su detalle.
> - **Si un proceso falla:** se responde lo demás, con la sección marcada como sin cargar.
> - **Lo que no hace:** consultar no deja entrada en la bitácora.
>
> Precisa D-17 y usa ADR-023, D-16, D-106 y D-110.
