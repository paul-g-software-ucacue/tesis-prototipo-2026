---

description: "Tareas de F09-H01: generar el PDF del parcial al enviarlo"
---

# Tasks: Generar el PDF del parcial al enviarlo

**Input**: documentos de diseño en `specs/066-pdf-parcial/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contracts/](contracts/) y [quickstart.md](quickstart.md)

**Tests**: se incluyen. El principio VIII exige escribir primero las pruebas. Firma es dominio central: la prueba del dominio va antes y tiene que fallar primero.

**Decisiones**:
- las 5 aclaraciones del autor del 2026-12-04 (en la spec);
- D-126, por escribir en T001 con la aprobación del autor;
- D-16, D-19, D-64, D-83, D-88, D-94, D-95, D-98, D-101 y ADR-018;
- MD-01, MD-04 y MD-05 del modelo de dominio;
- el glosario §7: «PDF del parcial» y «Documento firmable», en T002, con la aprobación del autor.

**Organization**:
- **Fundacional:** los contratos, las migraciones, el dominio de Firma y la API publicada de Generación. Bloquea las historias.
- **US1:** el PDF se genera al enviar.
- **US2:** el contenido y el pie.
- **US3:** descargar, en «Oferta y propuesta de docentes» y en «Consolidado del periodo».
- **US4:** el reenvío.
- **US5:** la falla y el reintento.
- **Cierre.**

## Format: `[ID] [P?] [Story] Description`

- **[P]**: puede hacerse en cualquier orden respecto de las otras [P] de su fase.
- **Rutas:** relativas a la raíz. Abreviaturas:
  - `FIR` = `backend/servicios/firma/src`;
  - `OCS` = `backend/servicios/validacionocs/src`;
  - `GEN` = `backend/servicios/generacion/src`;
  - `SPA` = `frontend/src`.

## Convenciones

- **El envío:** el `id` de la transición `ENVIO_PARCIAL` es la clave del PDF en Firma. Un envío tiene a lo sumo un PDF.
- **Una transacción por módulo:** el contenido de Generación y el PDF se piden fuera de toda transacción (D-83), en el paso 2 de los tres de `DocumentoFirmableServicio`.
- **El hash:** Firma solo genera si la versión y el hash actuales del parcial son los del envío. Nunca se imprime otro contenido con el hash del envío.
- **El archivo:** `AlmacenDeDocumentos`, nombrado por su SHA-256, sin sobrescribir. `pdf_parcial` es de solo inserción.
- **El alcance:** `AlcanceDeCarrera.propia` en el adaptador de entrada. Otra carrera da `SEGURIDAD_ACCESO_NO_AUTORIZADO` (403); sin carrera, `COMUN_CARRERA_SIN_INDICAR`.
- **Mensajes:** en «tú» (D-74). Los errores, del catálogo con sus 8 columnas.
- **Pruebas:** Mockito solo en la aplicación. En el contrato, tokens con reclamos reales (`AutoridadesDelToken`).

---

## Phase 1: Setup

- [X] T001 Escribir D-126 en `docs/decisiones.md`, con su fila en el índice, según research §1 a §4 y §8: «El PDF del parcial lo genera Firma, sin firma, uno por envío; lo pide Aprobación por un evento en la transacción del envío; se genera solo si el hash actual es el del envío; `transicion.con_pdf` marca los envíos con PDF». Pasar «Siguiente número libre» a D-127.
- [X] T002 Con la aprobación del autor, poner al día el glosario §7 de `~/Downloads/MDD_artefactos_desarrollo/requerimientos_mdd/sdd/modelo_dominio.md` y su `.docx`, según research §11:
  - el término nuevo «PDF del parcial» (`PdfDelParcial` · Firma · RF-34, D-19, D-126);
  - «Documento firmable»: aclarar que el PDF del parcial no lo es.

  Antes, guardar las copias `*.antes-F09-H01`.

---

## Phase 2: Foundational

**Purpose**: los contratos, las migraciones, el dominio de Firma y el contenido del parcial en Generación. Bloquea las historias.

- [X] T003 Contratos, según [contracts/firma.md](contracts/firma.md) y [contracts/validacionocs.md](contracts/validacionocs.md):
  - `contratos/firma/openapi.yaml`:
    - `consultarPdfsDeLosParciales`, `descargarPdfDelParcial` y `generarPdfDelParcial`, en una etiqueta `PdfDelParcial`;
    - los esquemas `PdfsDeLosParciales`, `PdfDelParcial`, `EstadoDelPdfDelParcial` (`EN_CURSO`, `FALLIDA`, `GENERADA`) y `AccionDelPdfDelParcial` (`GENERAR`);
    - `hashParcial` y `sha256` con `^[0-9a-f]{64}$`; `carrera` con `^[0-9A-Z_-]{1,20}$`; `envio` con `format: uuid`; `motivo` con `maxLength: 200`;
    - en la descarga, los encabezados `Content-Disposition` (`parcial-<periodo>-<carrera>-v<version>-<aaaammddThhmmssZ>.pdf`), `ETag` y `Cache-Control: no-store`;
  - `contratos/validacionocs/openapi.yaml`: el esquema `UltimoEnvio` (`id` uuid y `conPdf`, los dos obligatorios, `additionalProperties: false`) y `ultimoEnvio`, opcional, en `ParcialDelFlujo`;
  - `contratos/comun/errores.md`: la fila de `FIRMA_PARCIAL_CAMBIADO` y la descripción ampliada de `FIRMA_GENERACION_FALLIDA`.

  Regenerar las interfaces con Gradle y los tipos de la SPA con `generar:api`.
- [X] T004 [P] Migraciones, según [data-model.md](data-model.md):
  - `FIR/main/resources/db/migration/firma/V8__pdf_del_parcial.sql`:
    - `generacion_pdf_parcial`, con la llave `envio`, `estado in ('EN_CURSO', 'FALLIDA', 'GENERADA')`, `motivo varchar(200)` y `check ((estado = 'FALLIDA') = (motivo is not null))`;
    - el índice `(periodo, carrera, enviado_en)`;
    - `pdf_parcial`, con la llave `envio` y la llave foránea a `generacion_pdf_parcial`, `sha256 char(64)`, `archivo varchar(80)`, `tamano > 0` y `paginas > 0`;
  - `OCS/main/resources/db/migration/validacionocs/V10__pdf_del_parcial.sql`: `transicion.con_pdf boolean not null default false` y `check (not con_pdf or tipo = 'ENVIO_PARCIAL')`.

  Sumar las comprobaciones de esquema a `FIR/integrationTest/java/ec/mdd/firma/FirmaEsquemaIntegrationTest.java`: el `check` del motivo, el del estado y la llave foránea.
- [X] T005 [P] Pruebas del dominio de Firma en `FIR/test/java/ec/mdd/firma/dominio/`, sin dobles:
  - **`EnvioDelParcialTest`:** exige todos los datos; el hash con 64 caracteres hexadecimales en minúsculas; la versión `>= 1`.
  - **`GeneracionDelPdfDelParcialTest`:**
    - `puedeEmpezar` sin generación, con `EN_CURSO` (una caída a mitad de camino) o con `FALLIDA`; no con `GENERADA`;
    - `puedeReintentar` solo con `FALLIDA`;
    - `EN_CURSO` a `GENERADA` y a `FALLIDA`;
    - `FALLIDA` exige motivo, y el motivo se corta en 200 caracteres;
    - `GENERADA` es final.
- [X] T006 Implementar el dominio en `FIR/main/java/ec/mdd/firma/dominio/`: `EnvioDelParcial` (solo del dominio: Validación OCS no lo importa), `GeneracionDelPdfDelParcial`, `PdfDelParcial` y `ParcialCambiado` (con el código `FIRMA_PARCIAL_CAMBIADO`). Reutilizar `EstadoDeGeneracion` si sus valores coinciden. Hace pasar T005.
- [X] T007 [P] `GEN/test/java/ec/mdd/generacion/aplicacion/ContenidoDeParcialServicioTest.java`, con el estilo de `ContenidoCongeladoServicioTest`:
  - el hash del record es el de `ContenidoDelParcial.de` para esa carrera, y el mismo que devuelve `marcarParcialEnviado`;
  - solo los docentes de la carrera, por apellidos y nombres, con sus asignaturas, la justificación (`tipo` y `texto`) si la propuesta la tiene, sus actividades con su proyecto y sus horas por componente con `CargaHoraria.calcular`;
  - el nombre de la carrera de Datos, o su código si no lo tiene;
  - un parcial sin asignaciones: `docentes` vacío y las horas en cero;
  - con la versión vigente ya `CONGELADA` (el último parcial congela) o con el distributivo en otra etapa, responde igual, con el mismo hash que `marcarParcialEnviado`;
  - sin distributivo: `DistributivoNoEncontrado`.
- [X] T008 Implementar en Generación, según [contracts/generacion.md](contracts/generacion.md):
  - `GEN/main/java/ec/mdd/generacion/puertos/entrada/ContenidoDeParcial.java` y `ParcialParaElPdf.java`, en la interfaz nombrada `api`;
  - `GEN/main/java/ec/mdd/generacion/aplicacion/ContenidoDeParcialServicio.java`.

  Hace pasar T007.

**Checkpoint**: `./gradlew :servicios:firma:test :servicios:generacion:test` en verde, y las migraciones aplicadas en las pruebas de integración.

---

## Phase 3: User Story 1 - El PDF se genera al enviar (Priority: P1) 🎯 MVP

**Goal**: cada envío del parcial deja su PDF registrado en Firma, sin otra acción, y la tarjeta muestra su estado.

**Independent Test**: enviar un parcial y ver, en menos de 30 s, una fila `GENERADA` en `consultarPdfsDeLosParciales`, el archivo en `documentos/` y la entrada `PDF_DEL_PARCIAL_GENERADO` en la bitácora.

### Tests for User Story 1

- [X] T009 [P] [US1] `FIR/test/java/ec/mdd/firma/aplicacion/PdfDelParcialServicioTest.java` (Mockito), para `preparar`:
  - los tres pasos en orden: bloquear y marcar `EN_CURSO`; fuera de la transacción, el contenido, el PDF y el archivo; en otra transacción, `registrar`, la bitácora y `GENERADA`;
  - con `GENERADA`, no hace nada: ni otra fila ni otra entrada (FR-008);
  - con `EN_CURSO` (un aviso repetido después de una caída), vuelve a generar y termina `GENERADA`;
  - dos generaciones del mismo envío que llegan al paso 3: la segunda ve `GENERADA` con la fila bloqueada y no registra nada, ni en `pdf_parcial` ni en la bitácora;
  - la bitácora con la acción `PDF_DEL_PARCIAL_GENERADO`, la entidad `pdf_parcial`, el envío y el detalle `periodo`, `carrera`, `version`, `hashParcial` y `sha256` (FR-010).
- [X] T010 [P] [US1] `FIR/integrationTest/java/ec/mdd/firma/RepositorioPdfsDelParcialIntegrationTest.java` (Testcontainers), con el estilo de `RepositorioDocumentosIntegrationTest`: `crearSiNoExiste` dos veces deja una fila; dos hilos que crean y bloquean el mismo envío a la vez no fallan y el segundo espera al primero; guardar y bloquear la generación, registrar el PDF, `delPeriodo` con y sin carrera, ordenado por carrera y del envío más reciente al más viejo, y un segundo `registrar` del mismo envío rechazado.
- [X] T011 [P] [US1] `OCS/test/java/ec/mdd/validacionocs/aplicacion/FlujoDelDistributivoServicioTest.java`:
  - cada envío registra la transición con `con_pdf` y publica `ParcialEnviado` con su `id`, la carrera, la versión, el hash, quién y cuándo;
  - lo mismo al completar un parcial `pendienteDeConfirmar`, y en el último parcial, que además publica `DistributivoEnFirma` si llega a firma;
  - un envío repetido que no registra otra transición no publica nada.
- [X] T012 [P] [US1] `OCS/test/java/ec/mdd/validacionocs/adaptadores/salida/PreparacionDelPdfDelParcialTest.java`, con el estilo de `PreparacionDelDocumentoTest`: el oyente traduce `ParcialEnviado` a `SolicitudDePdfDelParcial` y llama a `PrepararPdfDelParcial.preparar`.

### Implementation for User Story 1

- [X] T013 [US1] Puertos de Firma:
  - entrada, en la interfaz nombrada `api`: `FIR/main/java/ec/mdd/firma/puertos/entrada/PrepararPdfDelParcial.java`, `SolicitudDePdfDelParcial.java` (el record que recibe `preparar`; el servicio lo traduce a `EnvioDelParcial`), `PdfsDeLosParciales.java` y `EstadoDelPdfDelParcial.java`;
  - salida: `FIR/main/java/ec/mdd/firma/puertos/salida/ContenidoDelParcialParaPdf.java` y `RepositorioPdfsDelParcial.java` (`crearSiNoExiste` con `insert … on conflict (envio) do nothing`, `bloquear` con `select … for update`, `guardarGeneracion`, `registrar`, `delPeriodo` y `pdf`);
  - la acción `PDF_DEL_PARCIAL_GENERADO` en `FIR/main/java/ec/mdd/firma/puertos/salida/RegistroDeCambios.java`.
- [X] T014 [US1] Adaptadores de salida de Firma:
  - `FIR/main/java/ec/mdd/firma/adaptadores/salida/RepositorioPdfsDelParcialJdbc.java`. Hace pasar T010;
  - `FIR/main/java/ec/mdd/firma/adaptadores/salida/ContenidoDeParcialDesdeGeneracion.java`, que traduce `ParcialParaElPdf` a los tipos de Firma, con su prueba `FIR/test/java/ec/mdd/firma/adaptadores/salida/ContenidoDeParcialDesdeGeneracionTest.java`.
- [X] T015 [US1] Una primera versión de `generarParcial` en `FIR/main/java/ec/mdd/firma/adaptadores/salida/GeneradorPdfa.java` y en el puerto `GeneradorDePdf`: el encabezado y el detalle por docente, con el XHTML a PDF/A-2b, la fuente y el perfil de color en un ayudante compartido con el consolidado. El pie y el aviso son de US2.
- [X] T016 [US1] `FIR/main/java/ec/mdd/firma/aplicacion/PdfDelParcialServicio.java`, con `preparar` y `consultar`. La comprobación del hash va desde el inicio: con otra versión u otro hash, `FALLIDA` con «El parcial cambió después de este envío». Hace pasar T009.
- [X] T017 [US1] Validación OCS:
  - `OCS/main/java/ec/mdd/validacionocs/puertos/salida/AvisoDeParcialEnviado.java` y el record `ParcialEnviado`;
  - `OCS/main/java/ec/mdd/validacionocs/adaptadores/salida/AvisoDeParcialEnviadoSpring.java` (`ApplicationEventPublisher`) y `PreparacionDelPdfDelParcial.java` (`@ApplicationModuleListener`);
  - `con_pdf` en la transición y en su repositorio;
  - el aviso en `FlujoDelDistributivoServicio.enviar`.

  Hace pasar T011 y T012.
- [X] T018 [US1] El estado en la API:
  - `consultarPdfsDeLosParciales` en `FIR/main/java/ec/mdd/firma/adaptadores/entrada/PdfDelParcialControlador.java`, con `AlcanceDeCarrera.propia` y `acciones` vacías por ahora;
  - `ultimoEnvio` (`id` y `conPdf`) en `ParcialDelFlujo`, en `OCS/main/java/ec/mdd/validacionocs/adaptadores/entrada/FlujoControlador.java` y en el servicio que arma el parcial.

  Pruebas: `FIR/test/java/ec/mdd/firma/adaptadores/entrada/PdfDelParcialContratoTest.java` (nuevo; el coordinador propio ve su carrera, otro coordinador no la ve, `consolidacion` ve todas; sin carrera, `COMUN_CARRERA_SIN_INDICAR`) y `OCS/test/java/ec/mdd/validacionocs/adaptadores/entrada/FlujoContratoTest.java` con `ultimoEnvio`.
- [X] T019 [US1] La SPA, según [contracts/spa.md](contracts/spa.md):
  - `SPA/pantallas/comun/pdfDelParcial.ts`, con `usePdfsDeLosParciales` (vuelve a pedir cada 3 s mientras haya un `EN_CURSO` o un último envío con `conPdf` sin fila);
  - `SPA/pantallas/comun/PdfDelParcial.tsx`, en la fila del parcial propio de `SPA/pantallas/comun/EstadoDelFlujo.tsx`: «Este envío no tiene PDF.», «Se está generando el PDF del parcial.» y, con `GENERADA`, la versión, la fecha y el hash con `HuellaCopiable`;
  - el estado en un contenedor con `role="status"`;
  - las respuestas en `SPA/pantallas/comun/flujo.ts` o en los datos de prueba que use `EstadoDelFlujo.test.tsx`.

  Pruebas: `SPA/pantallas/comun/PdfDelParcial.test.tsx` (los tres estados y el sondeo) y `SPA/pantallas/comun/EstadoDelFlujo.test.tsx`.

**Checkpoint**: enviar por la API genera el PDF; la tarjeta muestra su estado.

---

## Phase 4: User Story 2 - El pie con la versión y el hash (Priority: P1)

**Goal**: el PDF muestra el contenido enviado, con la versión y el hash del envío en cada página, el aviso de que no lleva firma, y cumple PDF/A-2b.

**Independent Test**: veraPDF lo da conforme, y `pdftotext` encuentra en cada página «Versión N», el hash del envío y «Página n de m».

- [X] T020 [P] [US2] `FIR/test/java/ec/mdd/firma/adaptadores/salida/GeneradorPdfaTest.java`, para `generarParcial`:
  - pasa veraPDF 2b con `VerificadorPdfa`;
  - cada página tiene en el pie la versión, el hash y «Página n de m», también con un parcial de 40 docentes que ocupa varias páginas;
  - lleva el aviso «Parcial de la carrera, aprobado en el sistema. No lleva firma (D-19).» y ningún campo de firma;
  - el encabezado tiene el periodo, la carrera (nombre y código), la versión, quién envió y cuándo, y el resumen;
  - las justificaciones y los proyectos de las actividades;
  - un parcial sin asignaciones dice que no tiene asignaciones;
  - los textos con `<`, `&` y comillas se escapan.
- [X] T021 [US2] Completar `generarParcial` en `FIR/main/java/ec/mdd/firma/adaptadores/salida/GeneradorPdfa.java`: el pie con `running(pie)` y `counter(page)`/`counter(pages)`, el aviso y el resumen. Hace pasar T020.

**Checkpoint**: `./gradlew :servicios:firma:test` en verde con veraPDF.

---

## Phase 5: User Story 3 - Descargar el PDF (Priority: P1)

**Goal**: la Coordinadora descarga el PDF de su parcial desde «Oferta y propuesta de docentes», y quien lee todas las carreras desde «Consolidado del periodo».

**Independent Test**: descargar el PDF con la Coordinadora y con `consolidacion.demo`, con el SHA-256 registrado; el coordinador de otra carrera recibe 403.

- [X] T022 [P] [US3] Sumar a `PdfDelParcialServicioTest` y a `PdfDelParcialContratoTest`, para `archivo` y `descargarPdfDelParcial`:
  - 200 con `application/pdf`, el nombre, el `ETag` con el SHA-256 y `Cache-Control: no-store`;
  - otra carrera con lectura propia: 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO` (FR-016);
  - un envío de otro periodo, o sin PDF `GENERADA`: 404 `COMUN_RECURSO_NO_ENCONTRADO`;
  - el archivo que falta o cuyo SHA-256 no es el registrado: 500 `FIRMA_ARCHIVO_NO_DISPONIBLE` (FR-017);
  - con el periodo cerrado, la consulta y la descarga siguen respondiendo 200;
  - consultar y descargar no escriben en la bitácora (FR-018).
- [X] T023 [US3] Implementar `archivo` en `PdfDelParcialServicio` y `descargarPdfDelParcial` en `PdfDelParcialControlador`. Hace pasar T022.
- [X] T024 [US3] La SPA:
  - `descargarPdfDelParcial` en `SPA/pantallas/comun/pdfDelParcial.ts`, con `guardar` y `nombreDelServidor` de `SPA/pantallas/plantillas/consultas.ts`;
  - «Descargar el PDF» en `PdfDelParcial`;
  - «Envíos anteriores» (botón con `aria-expanded`), con la fecha, la versión, el hash, el estado y la descarga de cada envío;
  - en la fila de cada carrera de `SPA/pantallas/comun/EstadoDelFlujo.tsx` (no en `Consolidado.tsx`; aclaración 5), «Descargar el PDF del parcial de {carrera}», solo si la lista de Firma trae esa carrera con su último envío `GENERADA`; en otro estado, el estado en texto (FR-015). El coordinador solo recibe su carrera, así que no ve botones de otras;
  - nombres de botón que distinguen la carrera y el envío.

  Pruebas: `PdfDelParcial.test.tsx` (descarga, lista desplegable, teclado), `EstadoDelFlujo.test.tsx` (el botón por carrera con la lista de `consolidacion`, y ninguno de otras carreras con la del coordinador) y `SPA/pantallas/consolidado/Consolidado.test.tsx` (la tarjeta muestra los botones).
- [X] T025 [US3] Playwright con axe: `frontend/e2e/oferta.spec.ts` (la tarjeta con el PDF generado, la descarga y la lista abierta) y `frontend/e2e/consolidado.spec.ts` (la descarga por carrera), con las respuestas en `frontend/e2e/simulacion.ts`.

**Checkpoint**: la descarga funciona en las dos pantallas, sin fallas de axe.

---

## Phase 6: User Story 4 - El reenvío genera otro PDF y conserva el anterior (Priority: P1)

**Goal**: cada reenvío tiene su PDF, y los anteriores se descargan con la misma huella.

**Independent Test**: devolver y reenviar un parcial sin cambios: dos filas `GENERADA`, dos archivos distintos y el primero con su huella de antes.

- [X] T026 [P] [US4] Sumar a `PdfDelParcialServicioTest`: dos envíos de la misma versión con el mismo contenido dan dos generaciones y dos PDF; el segundo no toca el primero. Sumar a `GeneradorPdfaTest`: dos envíos con distinto momento dan PDF con distinto SHA-256.
- [X] T027 [US4] Hacer pasar T026. El momento del envío ya va en el encabezado desde T015 (FR-003); aquí solo se corrige lo que T026 encuentre en `PdfDelParcialServicio` o `GeneradorPdfa`, por ejemplo una fecha de creación del PDF que cambie el SHA-256 entre dos generaciones del mismo envío.

**Checkpoint**: los PDF de envíos anteriores no cambian.

---

## Phase 7: User Story 5 - Si falla, el envío queda y se reintenta (Priority: P2)

**Goal**: un fallo deja el envío hecho y el PDF `FALLIDA` con su motivo; la Coordinadora pide «Generar el PDF».

**Independent Test**: con Datos detenido, enviar: el envío queda y el PDF queda `FALLIDA`. Con Datos arriba, «Generar el PDF» lo deja `GENERADA`.

- [X] T028 [P] [US5] Sumar a `PdfDelParcialServicioTest`:
  - en `preparar`, una falla del contenido, del PDF o del disco queda `FALLIDA` con su motivo, sin relanzarse (FR-011);
  - `generar` de un `FALLIDA` genera en la misma petición; si vuelve a fallar, `GeneracionFallida` (409 `FIRMA_GENERACION_FALLIDA` con `detalles.motivo`);
  - con el hash cambiado, `ParcialCambiado`;
  - «Generar el PDF» con `EN_CURSO` o `GENERADA` devuelve el estado sin cambios (`puedeReintentar` solo con `FALLIDA`);
  - `acciones` trae `GENERAR` solo con `FALLIDA` y `OFERTA:APROBACION` sobre esa carrera.

  Sumar a `PdfDelParcialContratoTest`: el permiso `OFERTA:APROBACION`, otra carrera (403), un envío sin generación (404) y los dos 409. Sumar a `FIR/test/java/ec/mdd/firma/adaptadores/entrada/ErroresFirmaTest.java` `FIRMA_PARCIAL_CAMBIADO`.
- [X] T029 [US5] Implementar `generar` en `PdfDelParcialServicio`, `generarPdfDelParcial` en `PdfDelParcialControlador`, las `acciones` y la traducción de `ParcialCambiado` en `ErroresFirma`. Sumar la operación a `VerificadorDePermisos`. Hace pasar T028.
- [X] T030 [US5] La SPA: en `PdfDelParcial`, la alerta «El PDF no se pudo generar» con el motivo y, con la acción `GENERAR`, «Generar el PDF», con `generarPdfDelParcial` y `AvisoDeError`. Pruebas en `PdfDelParcial.test.tsx` y un caso de Playwright con axe en `frontend/e2e/oferta.spec.ts`.

**Checkpoint**: la historia completa por la API y la pantalla.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [X] T031 `deploy/probar_pdf_parcial.sh`, según [contracts/demostracion.md](contracts/demostracion.md), con su paso en `.github/workflows/perfil-consolidado.yml`. Incluye el envío del último parcial, que mueve la etapa, y comprueba que su PDF también se genera. Pasos 1 a 11: el envío, la descarga con su SHA-256, veraPDF y `pdftotext`, la bitácora, la idempotencia, otra carrera, la falla con la carpeta de documentos sin escritura (Datos detenido haría fallar el envío mismo) y el reintento, el reenvío, el parcial cambiado, el último parcial y la limpieza (también los archivos). Mide SC-005. Correr shellcheck y pasar todo en un perfil aislado.
- [X] T032 [P] Sumar `firma.generacion_pdf_parcial` y `firma.pdf_parcial` (y sus archivos) a la limpieza y a la cuenta final de `deploy/probar_avance.sh`, `probar_aprobacion.sh`, `probar_devolucion.sh`, `probar_revision.sh`, `probar_consolidado_en_revision.sh`, `probar_documento_firmable.sh`, `probar_rechazo_en_firma.sh` y `probar_horas_unidad.sh`.
- [X] T033 Crear `specs/066-pdf-parcial/evidencia.md`, con los casos límite que cubre la lógica existente sin prueba propia (el periodo cerrado, el docente inactivo, D-125 fuera del parcial), y verificar:
  - el backend completo con su cobertura (60 % por módulo);
  - la SPA: tipos, ESLint, Prettier, Vitest y Playwright con las versiones del lockfile;
  - los nueve scripts y el perfil consolidado entero en un perfil aislado;
  - shellcheck y Gitleaks.

  Commit, push y PR en borrador con `Refs #263`; marcarlo listo cuando el CI pase.
- [X] T034 Fusionar solo con la aprobación del autor (fusionado el #304). Después:
  - [X] verificar el despliegue en el equipo de demostración (2026-I muestra «Este envío no tiene PDF.»);
  - [ ] la comprobación del autor (enviar un parcial en un periodo nuevo, descargar el PDF y medir SC-001);
  - [X] el PR de evidencia con `Closes #263`.

---

## Dependencies & Execution Order

- **T001 y T002:** antes de todo el código.
- **Fundacional:** T003 antes del código. T004, T005 y T007 en paralelo. T005 antes de T006; T007 antes de T008.
- **US1:**
  - T009 a T012 en paralelo;
  - T013 antes de T014, T015 y T016;
  - T016 depende de T006, T008, T014 y T015;
  - T017 depende de T013 (`PrepararPdfDelParcial`);
  - T018 depende de T016 y T017; T019 de T018.
- **US2:** depende de T015. Puede ir en paralelo con T016 a T019.
- **US3:** depende de US1.
- **US4:** depende de US1 y US2 (el encabezado).
- **US5:** depende de US1. T030 depende de T024 (el mismo componente).
- **Cierre:** al final. T032 puede ir antes, en cuanto exista V8.

## Parallel Example

```text
Después de T003: T004 (migraciones), T005 (dominio de Firma) y T007 (contenido de Generación) a la vez.
En US1: T009, T010, T011 y T012 (las pruebas) a la vez.
Después de T015: T020 y T021 (el pie) a la par de T016 a T019.
T032 (la limpieza de los ocho scripts) en cuanto exista V8.
```

## Implementation Strategy

- **MVP:** las fases 1 a 3. Cada envío genera su PDF, visible por la API y en la tarjeta.
- **Después:** el pie (fase 4) y la descarga (fase 5): ahí la Coordinadora ya puede usarlo.
- **Luego:** el reenvío y el reintento (fases 6 y 7).
- **Al final:** los scripts y el cierre.
- Cada fase deja el sistema en verde. T032 va antes de que el perfil consolidado corra con V8: sin él, las cuentas finales de los scripts fallan.
