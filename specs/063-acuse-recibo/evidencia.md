# Evidencia: Registrar el acuse de recibo

F21-H02 (#271). Cada sección dice qué se verificó, cómo y con qué resultado. Las comprobaciones son del 2026-12-01 y 2026-12-02, sobre la rama `063-acuse-recibo`, antes del pull request.

## Pruebas y comprobaciones (T024)

| Comprobación | Resultado | Cómo |
|---|---|---|
| Build completo del backend | 4187 pruebas unitarias y de integración (4 omitidas), 0 fallas. La primera corrida falló en `BitacoraSinBorradoContratoTest` (Usuarios): la descripción de `registrarMiAcuse` nombraba la bitácora, y la única escritura que puede nombrarla es `recibirEvento`. Se reescribió («Publica el evento ACUSE_REGISTRADO en la misma transacción») sin cambiar la operación | `./gradlew build integrationTest jacocoTestReport --continue` |
| Cobertura (60 %, D-32) | Reporting 91,3 % de líneas; Roles 77,9 % | `jacocoTestReport` |
| Spotless, SpotBugs y arquitectura | En verde: `ArquitecturaTest` y `ApplicationModules.verify()` | `build` |
| `BitacoraSinBorradoContratoTest` | En verde con `--rerun-tasks`, después del arreglo | `:servicios:usuarios:test --rerun-tasks` |
| Roles | `MatrizD16IntegrationTest`: `ACUSES` con `LECTURA` y `ACUSES:LECTURA` solo en `VICERRECTOR`, `OPERADOR_DATOS` y `ADMINISTRADOR`. `RepositoriosJdbcIntegrationTest`: 17 funcionalidades, la última `ACUSES` | `:servicios:roles:integrationTest` |
| Reporting, dominio | `AcuseTest` (4) y `SeguimientoDeAcusesTest` (4): el acuse toma la versión y el hash de la publicación; cada docente una vez, por nombre; la última versión anterior, nunca una igual o mayor; el acuse de quien no está en la versión no cuenta | `:servicios:reporting:test` |
| Reporting, aplicación (Mockito en los puertos) | `RegistrarAcuseServicioTest` (7): la identificación de la cuenta, la versión vigente, el reloj; la transacción con su entrada solo si se guardó; `AcuseYaRegistrado` sin entrada; los errores de «Mi distributivo» sin guardar nada; la reforma en curso no bloquea; la versión 2; un proceso que no responde no deja acuse ni entrada. `ConsultarAcusesServicioTest` (7) | `:servicios:reporting:test` |
| Reporting, adaptadores (Testcontainers) | `AcusesJdbcIntegrationTest` (4): el segundo devuelve el primero; otra versión se guarda; **dos hilos a la vez dejan una fila** y uno recibe el existente; `update` y `delete` rechazados por el disparador. `RegistroEnBitacoraEventosTest`: `ACUSE_REGISTRADO` con el periodo, la versión y la identificación, sin nombre ni hash | `:servicios:reporting:integrationTest` |
| Reporting, contrato | `MiDistributivoContratoTest` (9; +5): el estado pendiente, registrado y con anterior; el 201; el 409 `REPORTING_ACUSE_YA_REGISTRADO` con `version` y `registradoEn` en los detalles; los 404, 409, 400, 502 y 504; el 403 con solo lectura, con `REPORTES:LECTURA` y con `ACUSES:LECTURA`; **SC-003: un `POST` con `{identificacion, version}` en el cuerpo y en la URL registra igual el acuse propio de la versión vigente**. `AcusesContratoTest` (3, nueva). `ErroresReportingTest` | `:servicios:reporting:test` |
| SPA: tipos, ESLint y Prettier | En verde. La primera corrida de ESLint marcó `react-refresh/only-export-components` por exportar el formato de fecha de «Reportes»; cada pantalla tiene ahora el suyo, como el resto de la SPA | `node:24-bookworm-slim` |
| SPA: Vitest | `MiDistributivo.test.tsx` (15; +7): pendiente, confirmar, el anuncio y la fecha; el `POST` sin cuerpo; «Cancelar» con el foco devuelto; el 409 ya registrado; otro error en el diálogo; la versión anterior; sin `ESCRITURA` sin botón; sin carga sin sección. La prueba de F21-H01 que decía «nada del acuse» se quitó. `Acuses.test.tsx` (5, nueva). `Marco.test.tsx` (+5): «Acuses» después de «Reportes», para Talento Humano y no para el Rector, el docente ni el coordinador | `vitest run` |
| SPA: Playwright | 143 de 143 en Chromium, toda la suite. `mi-distributivo.spec.ts` (+1): el acuse con el teclado y axe-core pendiente, con el diálogo abierto y registrado. `acuses.spec.ts` (4, nueva): el Vicerrector filtra con el teclado, Talento Humano lo ve sin «Reportes», sin publicaciones y el Rector sin la opción | `mcr.microsoft.com/playwright:v1.64.0-noble` |
| Gitleaks | Sin hallazgos en los 59 archivos de la rama (copiados aparte y escaneados con `.gitleaks.toml`). Los 17 que reporta el modo `dir` sobre el repositorio son las copias de la CA de prueba en `backend/servicios/firma/build/`, que git ignora | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |

## El script

Sobre un perfil construido desde la rama (`docker compose build identidad salida frontend`), con `docker compose down -v` antes de cada corrida, con la aprobación del autor.

### `probar_documento_firmable.sh`: 41 de 41, del 0 al 27 y de R1 a R13

La primera corrida falló en R13 y, en cascada, en 18, 20, 25, 26, R6 y 27, por dos errores del script, no del código:
- **Una variable global pisada:** el bucle que prueba el `update` y el `delete` usaba `orden`, que es la lista de carreras del script; las bandejas esperaron entonces «La carrera  envió su parcial» y la devolución de la versión 2 mandó una carrera inválida. Se renombró (`sentencia`) y quedó local.
- **El seguimiento en un subshell:** `$cuerpo` no salía del `$(…)`, y la comprobación leía la respuesta anterior. Ahora `seguimiento` deja las filas en una variable, sin subshell.

Lo que sí alcanzó a correr de R13 ya pasaba: uno de los dos pedidos simultáneos dio 201 y el otro 409, con la misma fecha. La segunda corrida pasó **41 de 41**.

| Paso | Resultado |
|---|---|
| R1 | En EN_OCS, el acuse de `docente.demo` responde 409 `REPORTING_SIN_PUBLICACION`, sin fila ni entrada |
| R13 | El estado inicial `{"version":1}`. **Dos pedidos a la vez: `201` y `409 REPORTING_ACUSE_YA_REGISTRADO`, con el mismo instante, y una sola fila.** Un pedido más, 409 con la misma fecha. Una entrada `ACUSE_REGISTRADO` con la versión y la identificación. `update` y `delete` rechazados por el disparador, también al superusuario. `docente.coordinador.demo`, 409 `REPORTING_CUENTA_SIN_DOCENTE`; el Rector, 403 al acusar y al pedir el seguimiento; `docente.demo`, 403 en el seguimiento. El seguimiento de `vicerrectorado.demo` y de `datos.demo`: los mismos 46 docentes del reporte general, una vez cada uno, `0109990341` acusado y el resumen `{1, 45, 46}`. Consultar el estado y el seguimiento no deja entradas |
| R5 | Durante la reforma, el estado es `[1, 1]` (la versión 1, acusada), un nuevo pedido da 409, y el seguimiento es el de la versión 1 con 1 acusado |
| R6 | Con la versión 2 publicada: el estado `[2, null, 1]` (pendiente, con la 1 como anterior); en el seguimiento, `0109990341||1`; el acuse de la versión 2, 201; dos acuses de la docente, **el de la versión 1 con la misma fecha que antes**; dos entradas `ACUSE_REGISTRADO` |
| Los demás pasos | Sin cambios: OK |

Para comparar la fecha del 201 con la del detalle del 409, el script las pasa a nanosegundos: la respuesta (`OffsetDateTime`) y el detalle (`Instant.toString()`) pueden escribir la fracción con distinta cantidad de dígitos. El acuse guarda el momento truncado a microsegundos, como la base, para que la fecha que se responde al registrarlo sea la misma que se lee después.

Una tercera corrida con `MDD_CONSERVAR=PUBLICADO` dejó la versión 1 publicada, con el acuse de `docente.demo` de R13, para las mediciones y el recorrido.

## Las mediciones (T026)

| Qué | Resultado |
|---|---|
| SC-007: el seguimiento de 2026-I (46 docentes) por el API Gateway, `vicerrectorado.demo`, cinco pedidos (`curl -w '%{time_total}'`) | 29 a 32 ms (meta: menos de 2 s) |
| SC-001: el acuse en dos acciones | El botón y la confirmación, con el teclado, en Playwright con la API simulada. En el perfil real no se pudo cronometrar: `docente.demo`, la única cuenta de docente con identificación, ya acusó en R13 (ver el recorrido) |

## El recorrido (T027)

Lo hizo Claude, a pedido del autor, el 2026-12-02, sobre el perfil local con la versión 1 de 2026-I publicada, **sin API simulada**: Playwright (Chromium, 1366 px) contra la SPA del perfil (`localhost:8081`), con un archivo temporal que no se versiona. La clave de demostración pasó solo por una variable de entorno.

| Qué | Resultado |
|---|---|
| `docente.demo` en «Mi distributivo» | «Acusaste recibo de la versión 1 el 1/12/26, 20:30.», sin el botón; no ve «Acuses»; axe-core sin fallas |
| `vicerrectorado.demo` y `datos.demo`, con el teclado | «Acuses» desde el menú con Enter; «1 de 46 docentes acusaron recibo; faltan 45.»; «Acusados» deja una fila (AGUIRRE TAPIA ANDREA VERONICA) y «Pendientes», 45; axe-core sin fallas con los dos filtros |
| `rectorado.demo` | Ve «Reportes» y no «Acuses» |
| El botón y la confirmación | **No en el perfil real:** `docente.demo` ya acusó en R13 y el acuse no se deshace. Cubiertos por Playwright con la API simulada (con el teclado y axe-core) y, de punta a punta, por la API en R13 y R6 |
| El lector de pantalla | **No se hizo:** necesita a una persona. Queda para el autor, con el de «Mi distributivo» (F21-H01) y el de «Exportación a SIGA» (F19) |

## Las desviaciones

- **Pruebas que no se vieron fallar:** las de dominio (`AcuseTest`, `SeguimientoDeAcusesTest`) y las de aplicación se escribieron antes que el código, pero sin las clases nuevas no compilaban; no se vieron fallar por una aserción. Las de la matriz de Roles sí (3 fallas antes de V10).
- **El hash del contenido:** el acuse comprueba que el docente tenga carga con el contenido de la versión, sin verificar el hash del contenido como el reporte individual (`LecturaDelAcuse`). Si no coincidiera, «Mi distributivo» ya muestra el error y no ofrece el acuse (analyze I2).
- **FR-021** se cumple por diseño: Reporting no escribe en otros servicios; ArchUnit y Spring Modulith lo verifican (analyze E1).
- **El nombre de la funcionalidad:** «Acuses», para que su permiso se lea «Acuses: lectura» como en la spec (analyze I1).
- **Los detalles del 409:** `version` y `registradoEn`, como texto, en `detalles` del modelo común de errores; la pantalla no los lee: vuelve a pedir el estado.
- **El orden de los periodos del seguimiento:** el mismo de «Reportes» y «Mi distributivo», por fecha de publicación.
- **La campana (encontrado por el CI del PR #298):** `acuses.spec.ts` falló en el CI, y no en local, con `label-content-name-mismatch` en la campana: con `sinLeer: 0` simulado, el botón se llama «Notificaciones» pero el globo invisible conserva el texto «0». Las demás pruebas no simulaban la bandeja, por eso no había salido. Se corrigió en `Campana.tsx`: el globo solo se dibuja con notificaciones sin leer. Después, Playwright 143 de 143 y Vitest de navegación 75 de 75.
- **La animación del diálogo (CI del PR #298):** la segunda corrida del CI marcó `color-contrast` en el diálogo del acuse: axe-core midió mientras aparecía. La prueba espera ahora a que el diálogo termine de aparecer (`opacity` 1), como las demás pruebas del repositorio con diálogos.
- **El glosario (T003):** el `.md` y el `.docx` tienen «Seguimiento de los acuses» y «Acuses»; los originales quedan como `*.antes-F21-H02`.

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| SC-002 a SC-006 y SC-008 | Cumplidos: pruebas automáticas, R1, R5, R6, R13 y el recorrido |
| SC-007 | Cumplido: 29 a 32 ms |
| SC-001 | Dos acciones, probado en Playwright; sin cronometrar en el perfil real (ver el recorrido) |
| El recorrido (`quickstart.md` §1 a §4) | Hecho por Claude en el perfil real, salvo el botón (ya acusado). El lector de pantalla queda para el autor |
| El equipo de demostración | Pendiente: después de fusionar, que Roles migró (V10) y Reporting (V4), y que `vicerrectorado.demo` ve «Acuses» |
