# Research: Registrar el acuse de recibo

F21-H02 (#271). Las decisiones del plan, cada una con su porqué y sus alternativas. No quedan dudas abiertas: las tres aclaraciones del 2026-12-01 resolvieron las de la spec.

**El punto de partida en el código:**
- Reporting (`backend/servicios/reporting`, proceso `salida`) ya tiene su esquema (`reporting`, V1 a V3), con una tabla que solo admite agregar: `exportacion_siga` (F19-H02), protegida por un disparador que rechaza `update` y `delete`.
- La bitácora se escribe con `RegistroEnBitacora`, que publica el evento `reporting.EntradaBitacora` en la transacción en curso; el registro de publicaciones del proceso lo entrega a Usuarios después de confirmarla (ADR-018). `GenerarCsvSigaServicio` guarda la exportación y su entrada en una sola transacción (`Transaccion`).
- «Mi distributivo» (F21-H01, D-122) resuelve la identificación de la cuenta con `IdentificacionDeCuentas` y lee la publicación vigente con `PublicacionesDelDistributivo`.
- `ContenidoDeLaVersion.docentes(periodo, version)` da los docentes con carga de una versión congelada (D-117), y `contenido(periodo, version, identificacion)` el de uno.
- La matriz D-16 vive en Roles (`V2__matriz_d16.sql`); cada cambio va en una migración nueva con su decisión (D-63, como V9 con D-107).

## §1. El acuse: una tabla propia en Reporting, uno por docente y versión (FR-003 a FR-006)

**Decisión.**
- **La tabla** `reporting.acuse` (V4): `id`, `periodo`, `version`, `hash_version` (el de la publicación: lo que el docente vio), `identificacion`, `usuario` (la cuenta que lo registró) y `registrado_en`.
- **Uno por docente y versión:** la restricción única `(periodo, version, identificacion)`. El registro inserta con `on conflict do nothing`: si no inserta, ya había uno, y se lee para responder con su fecha. Dos pedidos a la vez dejan uno solo, sin depender de una lectura previa (FR-005, el caso límite de los pedidos simultáneos).
- **Sin cambios ni borrado:** un disparador rechaza `update` y `delete`, como en `exportacion_siga` (FR-006, principio VII).
- **El momento** sale del `Clock` del proceso, nunca del pedido (FR-003).

**Por qué.**
- El acuse es de Publicación y consulta (glosario: `Acuse`, `AcuseRegistrado`), y Reporting ya tiene su esquema y el patrón de una tabla solo para agregar.
- La restricción única es la única forma de garantizar «uno solo» con pedidos simultáneos; un `select` antes del `insert` deja una carrera.

**Alternativas.**
- Guardar el acuse en Aprobación o en Distributivo: el acuse no cambia la versión (MD-11, FR-021) y es de Publicación y consulta.
- Guardarlo solo en la bitácora: la bitácora es de Usuarios, se escribe después de confirmar (ADR-018) y no puede responder «ya registrado» ni alimentar el seguimiento.
- Una clave por docente y periodo, con la versión como dato: impediría acusar la versión de una reforma (US3).

## §2. El caso de uso: el docente y la versión salen del servidor (FR-001, FR-004, FR-007, FR-008, FR-012)

**Decisión.** `RegistrarAcuseServicio` (puerto `RegistrarAcuse`):
1. La identificación, de la cuenta (`IdentificacionDeCuentas`); sin ella, `CuentaSinDocente` (409).
2. La publicación vigente del periodo (`PublicacionesDelDistributivo`); sin ella, `SinPublicacion` (409). Durante una reforma sin publicar, la vigente es la anterior (D-113): el acuse es de ella, sin bloquearse (aclaración del 2026-12-01).
3. Que el docente tenga carga en esa versión (`ContenidoDeLaVersion.contenido`); si no, `DocenteSinDistributivo` (404). Lo mismo que responde «Mi distributivo».
4. En una transacción: insertar el acuse y, solo si se insertó, publicar su entrada en la bitácora (FR-008). Si ya había uno, `AcuseYaRegistrado` (409) con la versión y la fecha del existente, sin entrada.

`ConsultarAcusesServicio` (puerto `ConsultarAcuses`) da el estado del acuse del docente de la sesión en un periodo (§4) y el seguimiento (§5).

**Por qué.** Los mismos pasos y los mismos errores que «Mi distributivo» (FR-007): el docente que ve su distributivo es el que puede acusarlo. Insertar y publicar en la misma transacción es lo que ya hace la exportación a SIGA (FR-013 de F19-H02).

**Alternativas.**
- Recibir la versión en el pedido y compararla con la vigente: el pedido no elige la versión (FR-004); si la reforma se publica en medio, el acuse es de la vigente al registrarlo, y la respuesta dice cuál (caso límite).
- Responder 200 con el acuse existente en el segundo pedido: el issue dice «no se puede registrar dos veces»; el 409 con la fecha lo dice sin ambigüedad, y la pantalla lo trata como «ya registrado».

## §3. La bitácora: la acción `ACUSE_REGISTRADO` (FR-008, FR-017)

**Decisión.** `RegistroEnBitacora` suma `registrar(Acuse)`: la acción `ACUSE_REGISTRADO`, con el usuario y el momento del acuse, el periodo, el objeto `{periodo, version, identificacion}` y lo nuevo `{acuse}` (su id). Sin nombres ni hashes, como las demás entradas de Reporting. Consultar el estado o el seguimiento no publica nada.

**Por qué.** RF-44 y el evento `AcuseRegistrado` del glosario. La identificación va en el objeto, como en `REPORTE_INDIVIDUAL_DESCARGADO`, para saber de quién es el acuse.

**Alternativas.** Registrar también las consultas del seguimiento: consultar no es un cambio (FR-017), como ver un reporte en pantalla (D-115).

## §4. El acuse en «Mi distributivo» (FR-002, FR-009)

**Decisión.**
- **La API**, en el tag `MiDistributivo`:
  - `consultarMiAcuse` · `GET /api/reporting/periodos/{periodo}/mi-distributivo/acuse`, con `MI_DISTRIBUTIVO:LECTURA`: `EstadoDelAcuse` con la versión vigente, el acuse de esa versión si lo hay y, si no, el último de una versión anterior del periodo.
  - `registrarMiAcuse` · `POST` a la misma ruta, sin cuerpo, con `MI_DISTRIBUTIVO:ESCRITURA`: 201 con el `Acuse`; 409 `REPORTING_ACUSE_YA_REGISTRADO` con la versión y la fecha en los detalles.
  - Los dos responden los mismos 404, 409, 502 y 504 que `consultarMiDistributivo`.
- **La pantalla:** bajo la cabecera de la versión, la sección «Acuse de recibo»:
  - pendiente: el texto «Todavía no acusaste recibo de la versión N.» y el botón «Acusar recibo»; si acusó una anterior, «Acusaste la versión M el …»;
  - el botón abre un diálogo de confirmación con el texto de FR-002 («Acusar recibo» y «Cancelar»);
  - registrado: «Acusaste recibo de la versión N el aaaa-mm-dd hh:mm.», sin botón;
  - el resultado se anuncia en una región viva (`role="status"`); un 409 «ya registrado» vuelve a pedir el estado y lo muestra igual.
- Sin carga en el periodo o sin publicación, la sección no aparece: la pantalla ya muestra su aviso (F21-H01).

**Por qué.** Un recurso propio no cambia `ReporteIndividual`, que comparten «Reportes» y «Mi distributivo» (FR-020). Dos acciones, el botón y la confirmación, cumplen SC-001.

**Alternativas.** Agregar el acuse a la respuesta de `consultarMiDistributivo`: cambiaría el esquema del reporte individual. Un `PUT` idempotente: el segundo pedido no diría «ya registrado».

## §5. El seguimiento (FR-013 a FR-017)

**Decisión.**
- **La API**, con el tag nuevo `Acuses` y `x-mdd-permiso: [ACUSES:LECTURA]`:
  - `listarPublicacionesDeAcuses` · `GET /api/reporting/acuses/publicaciones`: las publicaciones vigentes, como `listarPublicaciones` (Talento Humano no tiene «Reportes: lectura»).
  - `consultarAcuses` · `GET /api/reporting/periodos/{periodo}/acuses`: `SeguimientoDeAcuses` con la publicación, el resumen (`acusados`, `pendientes`, `total`) y, por cada docente de la versión vigente (`ContenidoDeLaVersion.docentes`), su identificación, su nombre, su acuse de esa versión y, si no tiene, su último acuse de una versión anterior. Ordenados como el reporte general (por nombre).
- **El cálculo**, en el dominio (`SeguimientoDeAcuses.de(publicacion, docentes, acuses)`): cada docente una vez; los acuses de docentes que ya no están en la versión no cuentan.
- **El filtro** (todos, pendientes, acusados) es de la pantalla: el resumen siempre es el de toda la versión (FR-015).
- **La pantalla** «Acuses» (`/acuses`), con `ACUSES:LECTURA`: la elección del periodo, el resumen, el filtro (un grupo de botones) y la tabla (Identificación, Docente, Estado, Fecha; para los pendientes que acusaron una anterior, «Pendiente (acusó la versión M el …)»).

**Por qué.** Los docentes con carga ya están en el contenido congelado de la versión (D-117); el seguimiento es un cálculo, no se guarda. Filtrar en la pantalla evita un parámetro que el resumen no usa.

**Alternativas.** Filtrar en la API; guardar el seguimiento; exportarlo a CSV (fuera de alcance).

## §6. El permiso «Acuses: lectura» (FR-019, aclaración del 2026-12-01)

**Decisión.**
- **Roles, `V10__acuses_lectura.sql`:** la funcionalidad `ACUSES` («Acuses», orden 17, para que el permiso se lea «Acuses: lectura», como «Reportes: lectura») con el tipo `LECTURA`, y `ACUSES:LECTURA` con alcance `TODO` para `VICERRECTOR`, `OPERADOR_DATOS` y `ADMINISTRADOR`.
- **Las pruebas de la matriz** (`MatrizD16IntegrationTest`) suman la funcionalidad y los tres permisos.
- **La SPA:** `FUNCIONALIDADES` suma «Acuses»; el menú, «Acuses» con `ACUSES:LECTURA`.
- **La decisión:** D-123.

**Por qué.** El issue pide el seguimiento para el Vicerrector y Talento Humano; un permiso propio es el mínimo que lo cumple (principio IX). El Administrador lee todo (D-16).

**Alternativas.** Las del `/speckit-clarify`: reutilizar «Reportes: lectura» (deja fuera a Talento Humano), dárselo a Talento Humano (le abre todos los reportes) o aceptar «Docentes: lectura» (los coordinadores verían los acuses de toda la institución).

## §7. Los errores (FR-023)

| Código | Estado | Clasificación | Lo nuevo |
|---|---|---|---|
| `REPORTING_ACUSE_YA_REGISTRADO` | 409 | Negocio | Código nuevo. Título «Acuse ya registrado»; descripción «Ya acusaste recibo de esta versión del distributivo; el acuse no se registra dos veces.»; detalles: `version` y `registradoEn` |
| `REPORTING_SIN_PUBLICACION`, `REPORTING_DOCENTE_SIN_DISTRIBUTIVO` y `REPORTING_CUENTA_SIN_DOCENTE` | 409, 404 y 409 | Negocio | Amplían la causa: el acuse y el seguimiento (F21-H02) |

## §8. La demostración

`deploy/probar_documento_firmable.sh`:
- **R1 (ampliado):** en EN_OCS, el acuse de `docente.demo` responde 409 `REPORTING_SIN_PUBLICACION`, sin fila ni entrada.
- **R13 (nuevo, después de R12):** el estado de `docente.demo` está pendiente; registra el acuse con dos pedidos a la vez: uno 201 (versión 1) y el otro 409 `REPORTING_ACUSE_YA_REGISTRADO` con la misma fecha, y una sola fila; un pedido más, 409; una sola entrada `ACUSE_REGISTRADO`; `update` y `delete` de la fila, rechazados; `docente.coordinador.demo`, 409 `REPORTING_CUENTA_SIN_DOCENTE`; el Rector, 403 al registrar. El seguimiento de 2026-I por `vicerrectorado.demo` y por `datos.demo`: los mismos docentes que el reporte general, una vez cada uno, `docente.demo` acusado y el resumen que suma el total; el Rector y `docente.demo`, 403; consultarlo no deja entrada.
- **R5 (ampliado):** durante la reforma, el acuse sigue siendo de la versión 1 (409 ya registrado) y el seguimiento es el de la versión 1.
- **R6 (ampliado):** con la versión 2 publicada, `docente.demo` está pendiente con «acusó la versión 1»; registra el de la versión 2; los dos acuses quedan.

## §9. Las pruebas

- **Dominio (Reporting):** `AcuseTest` y `SeguimientoDeAcusesTest` (el resumen, cada docente una vez, la versión anterior, los acuses de quien ya no está).
- **Aplicación (Mockito en los puertos):** `RegistrarAcuseServicioTest` (los pasos de §2, la transacción, sin entrada si ya estaba) y `ConsultarAcusesServicioTest`.
- **Adaptadores:** `AcusesJdbcIntegrationTest` con Testcontainers: la restricción única con dos hilos a la vez, el disparador y la consulta por periodo.
- **Contrato:** `AcusesContratoTest` y `MiDistributivoContratoTest` ampliada, con los permisos, el 201, los 409 y los 403; `ErroresReportingTest`.
- **Roles:** `MatrizD16IntegrationTest`.
- **SPA:** Vitest (`MiDistributivo.test.tsx` ampliada, `Acuses.test.tsx`, `Marco.test.tsx`) y Playwright con axe-core (`mi-distributivo.spec.ts` ampliada, `acuses.spec.ts`).
- **Punta a punta:** R1, R5, R6 y R13.

## §10. El tamaño

Unas 10 h, las que D-122 dejó para F21-H02 (por confirmar por el autor): la tabla y el caso de uso son pequeños y siguen el patrón de F19-H02; el permiso es una migración como V9; las pantallas reutilizan las piezas de «Mi distributivo» y «Reportes».
