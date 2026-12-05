# Evidencia: Generar el PDF del parcial al enviarlo

F09-H01 (#263). Cada sección dice qué se verificó, cómo y con qué resultado. Las comprobaciones son del 2026-12-04, sobre la rama `066-pdf-parcial`, antes del pull request.

## Pruebas y comprobaciones (T033)

| Comprobación | Resultado | Cómo |
|---|---|---|
| Backend completo | 4402 pruebas unitarias y de integración (4 omitidas), 0 fallas. Incluye la verificación de los módulos de Spring Modulith | `./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest` |
| Cobertura de líneas (60 %, D-32) | `jacocoTestCoverageVerification` en verde. Firma 82,9 %; Validación OCS 84,0 %; Generación 86,4 % | `jacocoTestReport` |
| Firma, dominio | `EnvioDelParcialTest` (4), `GeneracionDelPdfDelParcialTest` (7) y `PdfDelParcialTest` (3): los datos exigidos, el hash de 64 caracteres y las transiciones `EN_CURSO`, `FALLIDA` y `GENERADA` (`puedeEmpezar`, `puedeReintentar`) | `:servicios:firma:test` |
| Firma, aplicación | `PdfDelParcialServicioTest` (22, con un repositorio en memoria):<br>• preparar genera, registra y escribe la bitácora; otra vez con `GENERADA`, no cambia nada (FR-008);<br>• con `EN_CURSO` (una caída a mitad de camino), vuelve a generar;<br>• una falla deja `FALLIDA` con el motivo genérico, sin datos personales;<br>• el parcial cambiado deja `FALLIDA` con «El parcial cambió después de este envío.» y el reintento responde `ParcialCambiado`;<br>• la lista y la descarga con el alcance de carrera; otra carrera, `PdfDeOtraCarrera`; un envío sin generación, `EnvioSinPdf`;<br>• el nombre del archivo y la comprobación del SHA-256 al leerlo | `:servicios:firma:test` |
| Firma, el PDF/A | `GeneradorPdfaParcialTest` (6):<br>• veraPDF lo da conforme con PDF/A-2b, sin campos de firma;<br>• con 40 docentes, cada página tiene la versión, el hash y «Página n de m»;<br>• el encabezado, el aviso «No lleva firma (D-19).», el resumen y el detalle;<br>• sin asignaciones, «El parcial no tiene asignaciones.»;<br>• los símbolos se escapan;<br>• dos envíos con el mismo contenido tienen huellas distintas.<br>**Desvío de tasks.md:** la tarea nombraba `GeneradorPdfaTest`. Las pruebas del parcial van en una clase propia, para no mezclarlas con las del documento firmable, que tienen otra preparación | `:servicios:firma:test` |
| Firma, contrato y permisos | `PdfDelParcialContratoTest` (13): la lista, la descarga (ETag, `Cache-Control: no-store`, `Content-Disposition`) y «Generar el PDF»; 403 con otra carrera y sin permiso; 404 sin generación; 409 `FIRMA_PARCIAL_CAMBIADO`.<br>`ContenidoDeParcialDesdeGeneracionTest` (1).<br>`PermisosFirmaTest`: 9 operaciones. `ErroresFirmaTest`: `FIRMA_PARCIAL_CAMBIADO` en el catálogo | `:servicios:firma:test` |
| Firma, base (Testcontainers) | `PdfDelParcialEsquemaIntegrationTest` (6): las restricciones de V8 (estado y motivo, el hash, a lo sumo un PDF por envío y sin `update` ni `delete` en `pdf_parcial`).<br>`RepositorioPdfsDelParcialIntegrationTest` (4): crear dos veces deja la primera; la lista por carrera y del más reciente; **dos generaciones del mismo envío bloquean a la vez y solo una registra** | `:servicios:firma:integrationTest` |
| Generación | `ContenidoDeParcialServicioTest` (5): el hash es el del envío; solo los docentes de la carrera con sus asignaciones; la versión congelada por el último parcial responde igual; sin asignaciones, sin docentes y en cero; sin distributivo, `DistributivoNoEncontrado` | `:servicios:generacion:test` |
| Validación OCS | `FlujoDelDistributivoServicioTest` (56, +5): cada envío avisa con el `id` de su transición; el último parcial también; un envío pendiente de confirmar avisa al completarse con el `id` registrado; un envío repetido que se rechaza y un avance sin envíos no avisan.<br>`PreparacionDelPdfDelParcialTest` (1): el oyente traduce el aviso a la solicitud de Firma.<br>`FlujoContratoTest` (62): `ultimoEnvio` con `id` y `conPdf`.<br>`RepositorioProcesoIntegrationTest` (15, +1): `con_pdf` en los envíos y `ultimosEnvios` por carrera. Las pruebas de integración `Aprobacion`, `Devolucion`, `EnvioARevision` y `EtapaDelConsolidado` reciben el aviso nuevo | `:servicios:validacionocs:test`, `integrationTest` |
| SPA: tipos, ESLint y Prettier | En verde, con `npm ci` (las versiones del lockfile). Los tipos se regeneraron de los contratos | `mcr.microsoft.com/playwright:v1.65.1-noble` |
| SPA: Vitest | 772 de 772.<br>`PdfDelParcial.test.tsx` (9, nueva): los estados, la huella copiable, la descarga, «Generar el PDF» con `FALLIDA`, «Envíos anteriores» y un envío anterior a la historia («Este envío no tiene PDF.»).<br>`EstadoDelFlujo.test.tsx` (+describe «el PDF del parcial (F09-H01)») y `Consolidado.test.tsx` (+1): la fila del parcial propio y la de cada carrera.<br>`DocumentoFirmable.test.tsx` y `FirmasPendientes.test.tsx`: el texto de `FIRMA_ARCHIVO_NO_DISPONIBLE`, que ahora sirve a los dos PDF | `vitest run` |
| SPA: Playwright | 170 de 170, toda la suite.<br>`oferta.spec.ts` (+2): la Coordinadora descarga el PDF de su parcial y abre «Envíos anteriores»; con el PDF fallido, «Generar el PDF». `consolidado.spec.ts` (+1): el PDF de cada carrera desde la tarjeta del flujo. axe-core en los tres | `mcr.microsoft.com/playwright:v1.65.1-noble` |
| Shellcheck | Sin hallazgos en `probar_pdf_parcial.sh` ni nuevos en los ocho scripts tocados; quedan los avisos `SC2015` (info) que ya tenía `probar_documento_firmable.sh` | `koalaman/shellcheck:stable` |
| Gitleaks | Sin hallazgos en los 100 archivos de la rama, copiados aparte y escaneados con `.gitleaks.toml` | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |

## Los scripts de punta a punta (T031 y T032)

Todo corrió sobre un perfil construido desde la rama, en un proyecto de Compose aparte (`COMPOSE_PROJECT_NAME=mdd066prueba`) con volúmenes nuevos, que se bajó con `down -v` al terminar. Tu perfil local no estaba levantado y no se tocó. El despliegue de la demo (`/opt/mdd`) siguió corriendo; no publica el 8080 del host.

`deploy/probar_pdf_parcial.sh`:

```text
OK     0. La base no tiene estructura, distributivos, procesos de aprobación ni PDF del parcial
       SC-005: el PDF estuvo en 1 s
OK     1. coordinacion.demo envía el parcial de 550732E01-D-0301: el PDF está GENERADA en menos de 30 s y la transición, con_pdf
OK     2. La descarga: el SHA-256 de la lista y del ETag, su nombre y el archivo del volumen
       1 página(s) con el pie
OK     3. veraPDF lo da conforme con PDF/A-2b, sin campos de firma; cada página tiene la versión, el hash y «Página n de m»
OK     4. Una entrada PDF_DEL_PARCIAL_GENERADO con sus datos; consultar y descargar no suman
OK     5. «Generar el PDF» del mismo envío: GENERADA, sin otra fila ni otra entrada
OK     6. El coordinador de 551021B01-D-0301 no lo ve y recibe 403; consolidacion.demo lo ve y lo descarga
       motivo: No se pudo generar el PDF. Vuelve a intentarlo; si sigue fallando, revisa el registro del proceso.
OK     7. Sin escritura en los documentos, el envío de 551021B01-D-0301 queda y su PDF falla; «Generar el PDF» lo genera
OK     8. Las demás carreras envían; el último parcial mueve la etapa y tiene su PDF
OK     9. 550732E01-D-0301 devuelto y reenviado sin cambios: otro PDF; el primero se descarga con su huella
OK     10. Un PDF fallido de un parcial que después cambió: 409 FIRMA_PARCIAL_CAMBIADO
OK     11. Un PDF y una entrada por envío generado, y una generación por envío
El PDF del parcial de punta a punta: todos los pasos pasan.
```

- **La falla del paso 7 cambió respecto del contrato original.** El contrato decía «con Datos detenido», pero el envío le pide a Datos el estado del periodo (`exigirAbierto`): sin Datos, el envío mismo falla y no queda un PDF fallido que reintentar. El script deja sin escritura la carpeta `documentos/` del volumen (como root, dentro del contenedor `distributivo`) y la devuelve a su modo después, también en la limpieza. `contracts/demostracion.md` y `tasks.md` quedaron al día.
- **La primera corrida falló en el paso 3 y en la limpieza:**
  - **El paso 3** buscaba «No lleva firma» con `grep -q` al final de una tubería con `pipefail`. Ahora lee el texto en una variable y trata la ligadura «ﬁ» como «fi». No se guardó el PDF de esa corrida, así que no se sabe cuál de las dos causas fue.
  - **La limpieza** no podía borrar `firma.generacion_pdf_parcial`. El rol del proceso no puede cambiar `pdf_parcial` (V8 de firma), así que tampoco pasa la verificación de la llave foránea al borrar la generación. Ahora se borra con `session_replication_role = replica`, después de los PDF, como ya hacía `probar_documento_firmable.sh` con `generacion_documento`. El cambio va en los nueve scripts.
  - La segunda corrida empezó con un perfil nuevo y pasó entera, sin avisos de limpieza.
- **Los ocho scripts que envían parciales** (`probar_avance`, `probar_revision`, `probar_devolucion`, `probar_consolidado_en_revision`, `probar_aprobacion`, `probar_horas_unidad`, `probar_documento_firmable` y `probar_rechazo_en_firma`) borran y cuentan las dos tablas nuevas. Corrieron uno tras otro sobre el mismo perfil: pasan todos, sin avisos de limpieza.
- **El perfil consolidado entero:** los 40 scripts del workflow, en su orden, en un perfil nuevo, con el paso nuevo después de «Rechazo en firma». Pasan todos (`probar_equipo.sh` no se corrió: simula el equipo de demostración y va después de bajar el perfil). El paso del workflow instala `poppler-utils` si el runner no trae `pdftotext`.

## Los casos límite que cubre la lógica que ya existía

| Caso | Por qué queda cubierto |
|---|---|
| El periodo cerrado | Los PDF se leen de Firma, que no mira el estado del periodo: se descargan igual. Un envío nuevo no llega a pedir un PDF porque `exigirAbierto` lo rechaza antes, con `PeriodoCerrado` (pruebas del flujo que ya existían) |
| Un docente que dejó de estar activo o un proyecto que dejó de ser asignable después del envío | El PDF se genera una sola vez por envío y no se regenera (FR-008); muestra lo que se envió. Si la generación falló y el parcial cambió después, «Generar el PDF» responde 409 en lugar de generar otra cosa (paso 10 del script) |
| La planificación de la unidad (D-125) | `ContenidoDeParcialServicio` toma solo las actividades cuya carrera es la del parcial, el mismo filtro del hash del parcial (`ContenidoDelParcial`). Las que confirmó el Gestor son de la unidad, sin carrera, y no entran. No tiene una prueba propia |
| El último parcial lleva el distributivo a otra etapa | El aviso sale de cada transición `ENVIO_PARCIAL`, sin mirar la etapa siguiente (`FlujoDelDistributivoServicioTest` y paso 8 del script) |
| Una versión nueva por un rechazo en firma o una reforma | `pdf_parcial` es de solo inserción: los PDF de la versión anterior se quedan. Un envío en la versión nueva es otra transición, con su PDF y la versión nueva en el pie |
| Un envío anterior a la historia | Su transición tiene `con_pdf = false` (el valor por omisión de V10). La tarjeta dice «Este envío no tiene PDF.» sin «Generar el PDF» (`PdfDelParcial.test.tsx`), y Firma responde 404 porque no tiene generación |

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| SC-002 a SC-007 | Cumplidos: pruebas automáticas y los pasos 1 a 11 del script. SC-005: 1 s |
| SC-008 | Cumplido: axe-core sin fallas en la fila del parcial con la descarga, en «Envíos anteriores», con el PDF fallido y en la tarjeta del consolidado |
| SC-001 | Pendiente: lo mide el autor en la demo (T034) |
| D-126 y el glosario (T001, T002) | Escritos con la aprobación del autor. El `.md` y el `.docx` del glosario tienen «PDF del parcial»; los originales quedan como `*.antes-F09-H01` |

## El equipo de demostración

Verificado el 2026-12-05 en solo lectura, después de fusionar el #304 (`c904656`). Todo el CI del #304 pasó, también `perfil-consolidado`, que corre `probar_pdf_parcial.sh` en GitHub.

| Comprobación | Resultado |
|---|---|
| El despliegue | `mdd-actualizar` desplegó `c904656` a las 02:16 UTC: «Sano en 66 s» en GitHub Deployments (`demostracion`). Los ocho contenedores, en `*-c90465650dec` y sanos |
| Las migraciones | Firma aplicó V8 y Validación OCS, V10 («pdf del parcial»), con éxito. `firma.generacion_pdf_parcial` y `firma.pdf_parcial` existen y están vacías |
| 2026-I en la demo | Tiene 8 envíos de parciales, todos anteriores a la historia: ninguno tiene `con_pdf`. Por eso su tarjeta dirá «Este envío no tiene PDF.», sin «Generar el PDF», y Firma responderá 404 si se pide su archivo. Se deduce de la base y de las pruebas (`PdfDelParcial.test.tsx`, `PdfDelParcialServicioTest`); verlo en pantalla exige una sesión |
| Las rutas públicas | Por Caddy y sin token, la lista, la descarga y «Generar el PDF» responden 401 `SEGURIDAD_NO_AUTENTICADO`: llegan al gateway, como las rutas de Firma que ya existían |
| La SPA | El paquete desplegado trae «Este envío no tiene PDF.», «Generar el PDF», «Envíos anteriores» y «PDF del parcial: no se pudo generar» |
| SC-001 y la comprobación del autor | **Pendientes.** Exigen una sesión de la demo, cuyas claves están solo en el equipo, y un envío nuevo: como 2026-I ya está en `EN_CONSOLIDACION`, hay que abrir otro periodo y crear su distributivo, o devolver un parcial de 2026-I y reenviarlo. Después, con `coordinacion.demo`, enviar el parcial y descargar su PDF desde «Oferta y propuesta de docentes», midiendo el tiempo y las acciones |
