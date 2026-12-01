# Research: Consultar mi distributivo publicado

F21-H01 (#270). Cada sección dice qué se decidió, por qué y qué se descartó. Parte de lo que ya existe:
- **De F20-H01 (D-115):** los casos de uso `ConsultarReportes.reporte(periodo, identificacion, quien)` y `DescargarReporte.descargar(periodo, identificacion, formato, quien)` de Reporting, que leen la publicación vigente y el contenido congelado del docente y registran cada descarga antes de entregarla. Sus operaciones públicas exigen `REPORTES:LECTURA` y reciben la identificación en la ruta.
- **De D-16:** la matriz ya tiene `MI_DISTRIBUTIVO:LECTURA` y `MI_DISTRIBUTIVO:ESCRITURA` con alcance propio para el rol Docente, y la SPA ya los conoce (`enlaces.test.ts`). Ninguna operación los usa todavía.
- **De D-102:** Usuarios guarda la identificación de la persona de una cuenta, y la ruta interna `consultarIdentificacion` (`/interno/usuarios/{usuario}/identificacion`) la da a otro proceso con el token de proceso. Firma la usa con su adaptador `IdentificacionDesdeUsuarios`.
- **De D-111 y D-113:** `MensajesDeTransicion`, en Aprobación, arma el enlace de cada notificación por rol; para DOCENTE, en la publicación y en la reforma, es `/`.

Lo que se encontró en el código, y que cambia el diseño:
- **`docente.demo` no tiene identificación** en `usuarios-demo.yaml`: solo la tienen las cuentas de los cargos firmantes (el Vicerrector y el Rector). Sin ella, la demo no tiene a quién mostrarle «Mi distributivo».
- **`CargaUsuariosDemo`** crea o actualiza cada cuenta de la demo al arrancar, también su identificación (si cambia, la actualiza), así que basta con cambiar el YAML.

## §1. Quién es el docente: su cuenta, por la ruta interna de Usuarios (FR-004)

**Decisión.**
- **El puerto:** Reporting suma `IdentificacionDeCuentas.de(usuario)`, que devuelve `Optional<String>`.
- **El adaptador:** `IdentificacionDesdeUsuarios`, propio de Reporting, que llama a `consultarIdentificacion` en el proceso identidad (`mdd.procesos.identidad`, que `salida` ya tiene) con el token de proceso. El 404 de Usuarios (sin cuenta o sin identificación) es vacío; cualquier otro fallo se propaga como 502 o 504.
- **El usuario** sale del token (`ReportesControlador.quien()`), nunca del pedido: ninguna de las operaciones nuevas recibe una identificación.
- **Sin identificación:** el caso de uso lanza `CuentaSinDocente`, que sale como `REPORTING_CUENTA_SIN_DOCENTE` (409, negocio).

**Por qué.**
- La identificación es un dato personal y no va en el token (D-102, principio IX); Usuarios es su dueño (principio V).
- La ruta ya existe y ya se usa con el token de proceso. Solo cambia quién la llama.
- Tomar la identificación del pedido permitiría pedir la de otro (SC-002).
- El adaptador se copia, no se comparte: un servicio no usa clases de otro (principio V).

**Alternativas.**
- **Poner la identificación en el token:** expone un dato personal en cada pedido, y D-102 lo descartó.
- **Que la SPA mande la identificación:** cualquiera podría pedir la de otro.
- **Buscar al docente por su nombre o su correo en Docentes:** no hay un vínculo fiable entre la cuenta y el correo del docente.

## §2. El caso de uso: «Mi distributivo» sobre los de F20-H01 (FR-001 a FR-003, FR-009, FR-010)

**Decisión.**
- **`ConsultarMiDistributivo`:** un puerto de entrada nuevo con tres operaciones:
  - `publicaciones()`: las mismas de `ConsultarReportes.publicaciones()`;
  - `miDistributivo(periodo, usuario)`: el `ReporteIndividual`;
  - `descargar(periodo, formato, usuario)`: el `ArchivoDelReporte`.
- **`ConsultarMiDistributivoServicio`:** resuelve la identificación (§1) y delega en `ConsultarReportes.reporte` y en `DescargarReporte.descargar`, con el mismo `quien`.
- **Reutiliza todo:** la publicación vigente, el contenido congelado, el PDF, el CSV, los errores (`SinPublicacion` 409, `DocenteSinDistributivo` 404, `ContenidoInconsistente` 500) y la bitácora.

**Por qué.**
- FR-003 pide el mismo contenido que el reporte individual, y la única manera de garantizarlo es que sea el mismo cálculo.
- **La bitácora:** cada descarga queda como `REPORTE_INDIVIDUAL_DESCARGADO`, con el usuario `docente.demo` y su identificación en el objeto, igual que las del Rector (Assumptions); ver «Mi distributivo» no se registra (D-115).
- **Durante una reforma,** sale la versión publicada vigente, porque `ConsultarReportes` ya lo hace (D-113).

**Alternativas.**
- **Un cálculo propio para el docente:** dos fuentes para lo mismo.
- **Darle `REPORTES:LECTURA` al docente:** vería a todos los docentes, lo contrario de RF-51.
- **Una acción nueva en la bitácora** (por ejemplo, `MI_DISTRIBUTIVO_DESCARGADO`): es el mismo reporte; quién lo pidió ya va en el usuario.

## §3. La API (FR-005 a FR-008, FR-012, FR-013)

**Decisión.** Cuatro operaciones nuevas en `contratos/reporting/openapi.yaml`, con el tag `MiDistributivo` y `x-mdd-permiso: [MI_DISTRIBUTIVO:LECTURA]`:

| Operación | Ruta | Respuesta |
|---|---|---|
| `listarMisPublicaciones` | `GET /api/reporting/mi-distributivo/publicaciones` | El arreglo de `Publicacion` que ya existe |
| `consultarMiDistributivo` | `GET /api/reporting/periodos/{periodo}/mi-distributivo` | El `ReporteIndividual` que ya existe |
| `descargarMiDistributivoPdf` | `GET /api/reporting/periodos/{periodo}/mi-distributivo.pdf` | Como `descargarReporteIndividualPdf` |
| `descargarMiDistributivoCsv` | `GET /api/reporting/periodos/{periodo}/mi-distributivo.csv` | Como `descargarReporteIndividualCsv` |

- **Los errores:**
  - 400 (el periodo);
  - 401;
  - 403 sin `MI_DISTRIBUTIVO:LECTURA`;
  - 404 `REPORTING_DOCENTE_SIN_DISTRIBUTIVO`;
  - 409 `REPORTING_SIN_PUBLICACION` o `REPORTING_CUENTA_SIN_DOCENTE`;
  - 500 `REPORTING_CONTENIDO_INCONSISTENTE`;
  - 502 y 504, que ahora también cubren a Usuarios.
- **Las operaciones de «Reportes»** no cambian (FR-013).

**Por qué.**
- **Operaciones propias:** con su permiso propio, las de «Reportes» no se tocan. El docente nunca puede llegar a una ruta que reciba una identificación.
- **La lista de publicaciones:** es la de «Reportes», porque el docente ve todos los periodos publicados (aclaración del 2026-11-28).

**Alternativas.**
- **Ampliar el permiso de `listarPublicaciones` y de las descargas a los dos permisos:** mezclaría dos alcances en una operación que recibe la identificación.
- **Una sola operación que devuelva todo:** las descargas necesitan su propio tipo de contenido.

## §4. El error nuevo (FR-008, FR-018)

`REPORTING_CUENTA_SIN_DOCENTE`:
- **Estado y clasificación:** 409, Negocio.
- **Título:** «Cuenta sin docente».
- **Descripción:** «Tu cuenta no está asociada a un docente, así que no hay un distributivo que mostrar. Comunícate con el administrador.».
- **Causa:** pedir «Mi distributivo» con una cuenta que Usuarios no tiene asociada a una identificación.
- **Acción:** «Pedir al administrador que asocie la cuenta al docente.».
- **Descripción técnica:** la excepción es `CuentaSinDocente`, de `ConsultarMiDistributivoServicio`, cuando `IdentificacionDeCuentas` devuelve vacío; la traduce `ErroresReporting`; no se lee nada más.

**Los códigos que se amplían:**
- `REPORTING_SIN_PUBLICACION` y `REPORTING_DOCENTE_SIN_DISTRIBUTIVO` suman «Mi distributivo» en su causa.
- `COMUN_PROCESO_CON_ERROR` y `COMUN_PROCESO_SIN_RESPUESTA` suman a Usuarios.

## §5. La notificación (FR-015, FR-016)

**Decisión.**
- **En `MensajesDeTransicion` (Aprobación):**
  - la publicación lleva al rol DOCENTE a `/mi-distributivo`;
  - la reforma (`enlaceDeLaReforma`), también;
  - OPERADOR_DATOS sigue en `/` (aclaración del 2026-11-28);
  - las coordinaciones siguen en `/oferta`.
- **Las notificaciones ya enviadas** guardan su enlace en Notificaciones y no se tocan.

**Por qué.** El enlace lo decide Aprobación, que conoce el flujo (D-108), y el cambio es una línea por caso. El contrato de Notificaciones no cambia.

**Alternativas.** Que la SPA reemplace `/` por `/mi-distributivo` para los docentes: el enlace es del mensaje, no de la pantalla.

## §6. La cuenta de la demo

**Decisión.**
- **La cuenta:** en `usuarios-demo.yaml`, `docente.demo` suma `identificacion: '0109990341'`. Es la docente ficticia AGUIRRE TAPIA ANDREA VERONICA de `06_docentes.csv`, con clase en el distributivo de prueba. No ocupa un cargo firmante, así que Firma no la confunde con una autoridad.
- **El comentario del archivo:** dice ahora que la identificación es la del docente que representa la cuenta, sea por un cargo (D-102) o para «Mi distributivo» (D-122).
- **`docente.coordinador.demo`** queda sin identificación, para probar el caso de la cuenta sin docente en la pantalla y en el script.

**Por qué.**
- Sin la identificación, el escenario del issue no se puede mostrar en la demo.
- `CargaUsuariosDemo` la actualiza al arrancar, así que no hace falta migrar nada.
- La identificación es única en la base, y `CargaUsuariosDemo` rechaza un archivo con dos iguales; la elegida no la tiene otra cuenta.

**Alternativas.** Una cuenta nueva solo para «Mi distributivo»: `docente.demo` ya existe para el rol Docente, y en el equipo de demostración habría que volver a correr `preparar.sh` para su clave.

## §7. La pantalla (FR-001, FR-002, FR-005, FR-011, FR-017)

**Decisión.**
- **Dónde:** una pantalla nueva, `frontend/src/pantallas/mi-distributivo/MiDistributivo.tsx`, en la ruta `/mi-distributivo`, con el título «Mi distributivo».
- **El menú:** una entrada en `Marco.tsx` con el permiso `{ funcionalidad: 'MI_DISTRIBUTIVO', tipo: 'LECTURA' }`.
- **Lo que reutiliza de «Reportes»:** el contenido se muestra con los mismos componentes (`Reporte`, `Descargas`, `DeLaPublicacion`) y el mismo `AVISO_DEL_CSV`, extraídos a `pantallas/reportes/` como exportaciones, sin cambiar lo que ve «Reportes».
- **Los estados:**
  - cargando;
  - sin publicaciones: «Todavía no hay un distributivo publicado.»;
  - sin carga en el periodo: el 404, que dice «No tienes carga en el distributivo publicado de {periodo}.»;
  - la cuenta sin docente: el 409 con su mensaje;
  - error.
- **El periodo:** lo propone la publicación más reciente y se elige entre todas.

**Por qué.** FR-003 pide lo mismo que el reporte, y mostrarlo con los mismos componentes evita dos formas de presentarlo.

**Alternativas.** Una pantalla propia con otro diseño: duplica el componente del reporte.

## §8. La demostración

Un paso nuevo en `deploy/probar_documento_firmable.sh`, **R12**, después de R11, con la versión 1 publicada.

- **El docente ve lo suyo:** `docente.demo` pide sus publicaciones y su distributivo de 2026-I, y es igual al reporte individual que pide el Rector para `0109990341`. También descarga el CSV, y es idéntico byte a byte al del Rector.
- **El PDF** responde 200 con `%PDF`.
- **La bitácora:** quedan 2 entradas `REPORTE_INDIVIDUAL_DESCARGADO` de `docente.demo`, con su identificación en el objeto.
- **El acceso:**
  - `rectorado.demo` recibe 403 en «Mi distributivo»;
  - `docente.demo` recibe 403 en el reporte de otro docente por las operaciones de «Reportes»;
  - `docente.coordinador.demo` recibe 409 `REPORTING_CUENTA_SIN_DOCENTE`.
- **La notificación:** la de la publicación para `docente.demo` lleva a `/mi-distributivo`.
- **R1 (amplía):** en EN_OCS, «Mi distributivo» responde 409 `REPORTING_SIN_PUBLICACION`.
- **R5 (amplía):** durante la reforma, «Mi distributivo» es igual al de R12, y la notificación de la reforma para `docente.demo` lleva a `/mi-distributivo`.

## §9. Las pruebas

- **Aplicación** (`ConsultarMiDistributivoServicioTest`, con Mockito en los puertos):
  - la identificación de la cuenta llega a `ConsultarReportes` y a `DescargarReporte`;
  - sin identificación, `CuentaSinDocente` sin leer nada más;
  - Usuarios sin respuesta, el error de proceso;
  - `SinPublicacion` y `DocenteSinDistributivo` se propagan.
- **Adaptador:** `ClientesDeReportingTest` suma Usuarios (200, 404 como vacío, 500 como 502 y una identificación vacía como vacío).
- **Contrato:**
  - `MiDistributivoContratoTest`: las cuatro operaciones, el 403 con `REPORTES:LECTURA` y sin `MI_DISTRIBUTIVO:LECTURA`, el 409 de los dos códigos y el 404;
  - `ErroresReportingTest`: el código nuevo.
- **Aprobación** (dominio central, TDD): `MensajesDeTransicionTest`, el enlace del docente en la publicación y en la reforma, y el de Talento Humano y las coordinaciones sin cambio.
- **Usuarios:** la prueba de `CargaUsuariosDemo` sobre el archivo real, con la identificación de `docente.demo` y sin repetidas.
- **SPA:**
  - `MiDistributivo.test.tsx`: los estados, el contenido, la descarga y su aviso, y el cambio de periodo;
  - `Marco.test.tsx`: el menú solo con `MI_DISTRIBUTIVO:LECTURA`;
  - `Reportes.test.tsx` sigue igual después de extraer los componentes;
  - `mi-distributivo.spec.ts`: Playwright con axe-core.
- **Arquitectura:** `ArquitecturaTest` y `ApplicationModules.verify()`. Reporting no usa clases de Usuarios.

## §10. El tamaño

M. Las 26 h de F21 en la planificación (`lean_inception/taller/dia3-features-revision.md`) se reparten en unas 16 h para F21-H01 y unas 10 h para F21-H02, que es S. El autor tiene que confirmar el reparto (T002).

| Parte | Horas |
|---|---|
| Reporting: el puerto de la cuenta, el caso de uso, la API y el error | 5 |
| Aprobación (los enlaces) y Usuarios (la cuenta de la demo) | 2 |
| La pantalla, con los componentes reutilizados | 5 |
| El script, la evidencia y D-122 | 4 |
