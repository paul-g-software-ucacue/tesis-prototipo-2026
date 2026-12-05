# Research: Devolver el consolidado desde la revisión con observación

**Feature**: `068-devolver-revision` · **Fecha**: 2026-12-05 · **Spec**: [spec.md](spec.md)

No quedaron «NEEDS CLARIFICATION» en el contexto técnico: las tres preguntas de la spec se cerraron en `/speckit-clarify`. Cada sección es una decisión de diseño con su porqué y las alternativas.

## 1. Dónde vive la devolución

- **Decisión:** solo en Validación OCS (Aprobación). Generación no cambia.
- **Por qué:**
  - La etapa, su rol, si admite devolución y las transiciones son de Aprobación (MD-04).
  - Generación ya pregunta la etapa en el momento (D-99, D-127, `admiteCambios` y `revisionParaAjustar`). Con el distributivo en EN_CONSOLIDACION, el ajuste y la aprobación se rechazan solos, y consolidar, justificar y reemplazar el informe vuelven a estar permitidos (FR-004, FR-005).
  - No hay versión nueva ni parciales que marcar (FR-002, FR-003), así que no hay orden a Generación, como sí la hay en `devolver` (D-98) o en `iniciarReforma` (D-113).
  - La versión y el hash de la transición se leen como al aprobar: `actual(periodo).version()` y `distributivo.hash(periodo)`.
- **Alternativas:**
  - Que Generación marque la versión como «devuelta»: estado nuevo sin uso; la etapa ya lo dice.

## 2. Un tipo de transición propio, con la observación aparte

- **Decisión:** `TipoDeTransicion.DEVOLUCION_DE_REVISION`, de EN_REVISION_VRA a EN_CONSOLIDACION, sin carrera. La observación va en una tabla propia de solo inserción, `validacionocs.devolucion_de_revision` (V11), como el rechazo en firma (V5) y la reforma (V8). `Transicion` suma el componente `Optional<Observacion> observacionDeRevision`, presente si y solo si el tipo es `DEVOLUCION_DE_REVISION`.
- **Por qué:**
  - `DEVOLUCION` (D-98) lleva una observación por carrera, y su tabla tiene la carrera en la clave primaria. Todos sus usos (destinos, mensaje, bitácora, «devuelto» del parcial) leen la carrera.
  - Con un tipo nuevo, los `switch` exhaustivos sobre `TipoDeTransicion` (`destinoDe`, `MensajesDeTransicion`) no compilan hasta que se decide qué hacer con él: el compilador encuentra cada lugar.
  - Es el patrón de la reforma (D-113): el Vicerrector, hacia EN_CONSOLIDACION, con su texto aparte.
- **Alternativas:**
  - Reusar `DEVOLUCION` con una observación sin carrera: obliga a distinguir por `hacia` en cada uso, y los `switch` no avisan.
  - Una columna `observacion` en `transicion`: la tabla tiene columnas comunes a todos los tipos; los datos de un tipo van aparte desde V4.

## 3. Las reglas en el agregado

- **Decisión:** dos métodos en `ProcesoAprobacion`, como el par `validarDevolucion`/`devolver`:
  - `validarDevolucionDeRevision(quien)`: sin cambiar nada.
  - `devolverDeRevision(quien, observacion, version, hash, ahora)`: vuelve a validar, pasa a EN_CONSOLIDACION y agrega la transición.
- **El orden de las comprobaciones:**
  1. El rol de EN_REVISION_VRA en la copia de la configuración: `RolDeOtraEtapa` → 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` (FR-008).
  2. El distributivo en EN_REVISION_VRA: `DevolucionFueraDeLaRevision` → 409 `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION` (FR-009). También la segunda de dos operaciones simultáneas.
  3. EN_REVISION_VRA con `admiteDevolucion` y EN_CONSOLIDACION activa: `RevisionSinDevolucion` → 409 `VALIDACIONOCS_REVISION_SIN_DEVOLUCION` (FR-009, Clarifications).
  4. Sin rechazo en firma pendiente: `RequiereVersionNueva` → 409 `VALIDACIONOCS_REQUIERE_VERSION_NUEVA`. Con D-106 la versión nueva llega en el mismo aviso del rechazo, así que en el flujo normal no se alcanza. Si se alcanzara, devolver dejaría la última transición distinta del rechazo y levantaría el bloqueo de D-105 sin versión nueva.
- **El periodo cerrado:** `exigirAbierto(periodo)` en el caso de uso, antes de todo, como las demás operaciones.
- **La observación:** `Observacion` de 10 a 500 caracteres recortada, la misma clase de D-98. La arma el adaptador de entrada, como en `devolverParciales`: un texto inválido es 400 antes del dominio.
- **Alternativas:**
  - Un solo método `devolver(...)` que reciba el destino: mezcla dos reglas y dos formas de observación.
  - Reusar `EtapaNoAdmiteDevolucion` y `DevolucionDesactivada`: sus mensajes dicen «desde la consolidación» y confundirían al Vicerrector.

## 4. El caso de uso

- **Decisión:** `FlujoDelDistributivoServicio.devolverDesdeLaRevision(periodo, observacion, quien)`, en el puerto de entrada `DevolverDesdeLaRevision`:
  1. `exigirAbierto`, `actual(periodo)` y el hash, sin bloqueo.
  2. En una transacción, con el proceso bloqueado (D-83): `devolverDeRevision`, guardar, notificar, registrar en la bitácora.
- **Por qué:** no hay paso en Generación, así que basta una transacción. La validación vuelve a correr con el bloqueo; dos devoluciones, o una devolución y una aprobación, salen de EN_REVISION_VRA una sola vez (SC-005).
- **El ajuste en curso:** Generación pregunta a Aprobación con su bloqueo compartido dentro de su transacción (D-127). Un ajuste y una devolución simultáneos se serializan: o el ajuste entra en la versión y la devolución lo conserva, o el ajuste se rechaza por estar fuera de la revisión.

## 5. La notificación

- **Decisión:**
  - `destinoDe`: el rol de `transicion.hacia()` (EN_CONSOLIDACION) sin carrera, como `PASO_DE_ETAPA`.
  - `MensajesDeTransicion`: el título «El consolidado de {periodo} volvió a {nombre de la etapa}», el cuerpo «Observación: «…»» y el enlace de EN_CONSOLIDACION, que lleva a «Consolidado del periodo».
  - `PublicadorDeNotificaciones.NOMBRAN_CARRERA` no cambia.
- **Por qué:** D-108. Notificaciones resuelve los usuarios del rol; cada uno recibe una (SC-006). No se notifica a los coordinadores (Out of Scope).

## 6. La bitácora

- **Decisión:** una entrada por devolución con la acción `DISTRIBUTIVO_DEVUELTO` (D-95), el detalle `{version, hash, observacion}`, y antes y después `{estado}`.
- **Por qué:** es la misma acción de negocio, «devolver el distributivo», y la bitácora ya la filtra así. El detalle distingue las dos: `devueltos` por carrera en D-98, `observacion` aquí.
- **Alternativa:** una acción nueva `CONSOLIDADO_DEVUELTO`. Solo agrega un nombre más al filtro de la bitácora.

## 7. El estado del flujo

- **La acción:** `AccionDelProceso.DEVOLVER_CONSOLIDADO`. `acciones(quien)` la suma a `APROBAR_CONTENIDO` y `AJUSTAR` si el distributivo está en EN_REVISION_VRA, `quien` tiene el rol, no hay rechazo pendiente, EN_REVISION_VRA admite devolución y EN_CONSOLIDACION está activa (FR-013).
- **La observación vigente:** `ProcesoAprobacion.devolucionDeRevisionVigente()`, la última `DEVOLUCION_DE_REVISION` si después ninguna transición llegó a EN_REVISION_VRA (como `rechazoVigente` y `reformaEnCurso`). El flujo la expone en el campo nuevo `devolucionDeRevision` `{por, en, observacion}`, para todo el que lee el flujo (FR-012, D-16).
  - Si el Responsable devuelve parciales a las carreras después, la observación sigue a la vista hasta que el distributivo vuelva a la revisión.
- **El historial:** `TransicionDelFlujo` suma `observacion`, opcional, presente en `DEVOLUCION_DE_REVISION` (FR-016). El tipo suma el valor al enum.
- **El plazo:** `llegadaALaEtapa()` ya toma la última transición que cambia de etapa; la devolución reinicia el de EN_CONSOLIDACION sin cambios (D-114).

## 8. La API

- **Decisión:** `POST /api/validacionocs/periodos/{periodo}/devolucion-de-revision`, cuerpo `SolicitudDeDevolucionDeRevision {observacion}` (10 a 500), respuesta `EstadoDelFlujo`. Permiso `DISTRIBUTIVO:APROBACION` (D-16), el mismo de aprobar y reformar; el rol de la etapa, en el dominio.
- **Por qué:** cada transición tiene su recurso (`/devolucion`, `/aprobacion`, `/reforma`). El cuerpo y las reglas son otros que los de `/devolucion`.
- **Errores:**
  - Nuevos: `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION` (409) y `VALIDACIONOCS_REVISION_SIN_DEVOLUCION` (409).
  - Amplían su «Cuándo»: `VALIDACIONOCS_OBSERVACION_INVALIDA` (su mensaje pasa a «La observación de una devolución tiene de 10 a 500 caracteres.») y `VALIDACIONOCS_REQUIERE_VERSION_NUEVA`.

## 9. La SPA

- **Decisión:**
  - `DialogoDeDevolucionDeRevision` en `pantallas/comun`, con el patrón de `DialogoDeReforma`: un campo «Observación» con la ayuda, el contador y el error junto al campo, y «Cancelar» enfocado al abrir. `CampoDeMotivo` no sirve tal cual: su etiqueta es «Motivo del ajuste».
  - `EstadoDelFlujo.tsx` muestra el botón «Devolver a consolidación» si llega la acción, y el aviso con la observación, quién y cuándo si llega `devolucionDeRevision`. «Consolidado del periodo» ya incluye la tarjeta del flujo, así que lo ve sin cambios propios (FR-012, FR-014).
  - El 409 se muestra en la tarjeta, como el de aprobar.
- **Pruebas:** Vitest en `EstadoDelFlujo.test.tsx` y el diálogo; Playwright con axe en `consolidado.spec.ts` (SC-008).

## 10. El script y la demostración

- **Decisión:** `deploy/probar_devolucion_revision.sh`, sobre el arranque de `probar_ajuste_revision.sh` (lleva el periodo a EN_REVISION_VRA), y su paso en `.github/workflows/perfil-consolidado.yml`.
  - Prueba: sin observación (400), con otro rol (403), la devolución (200, EN_CONSOLIDACION, una transición, una entrada en la bitácora, la notificación del Responsable), ajustar y aprobar después (409), la segunda devolución (409) y el reenvío a revisión, después del cual `devolucionDeRevision` desaparece.
  - La limpieza: `devolucion_de_revision` cuelga de `transicion` con `on delete cascade`; al implementar se revisa que los scripts que borran transiciones no lo hagan con `session_replication_role = replica`.
- La demo de 2026-I está en EN_CONSOLIDACION; la comprobación del autor en la demo sigue el quickstart.

## 11. D-129 y el glosario

- **D-129**, antes del código y con la aprobación del autor: la devolución desde la revisión va solo a EN_CONSOLIDACION, con una observación sobre el consolidado; tipo de transición propio; se rechaza si la etapa no la admite o EN_CONSOLIDACION está desactivada; la observación se ve hasta que vuelve a la revisión; sin versión nueva y con los parciales enviados. Precisa a D-98 (que dejó esta devolución para su historia) y a D-108.
- **El glosario** no cambia: «Devolución» y `ProcesoAprobacion` («Devolver exige observación y solo va a una etapa anterior activa») ya lo cubren. La glosa de «Devolución» dice «si había firmas, crea una versión nueva»; en EN_REVISION_VRA no las hay.
