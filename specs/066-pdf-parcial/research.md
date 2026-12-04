# Research: Generar el PDF del parcial al enviarlo

F09-H01 (#263). Cada sección dice qué se decidió, por qué y qué se descartó. Las decisiones que el autor debe aprobar van en D-126 (§11).

## §1 Quién genera el PDF: Firma

**Decisión.** Lo genera Firma, en el proceso `distributivo`, como un documento sin firma: el PDF del parcial.

**Por qué.**
- El mapa de contextos de `sdd/modelo_dominio.md` le da a Firma «F13, F14, F09 (PDF del parcial)». El agregado `DocumentoFirmable` ya prevé un tipo de documento («en el MVP, CONSOLIDADO»).
- Firma ya tiene todo lo que hace falta:
  - el generador PDF/A-2b con la fuente y el perfil de color (`GeneradorPdfa`);
  - el almacén en disco, nombrado por SHA-256 y sin sobrescribir (`AlmacenDeDocumentosEnDisco`, D-88);
  - la generación en tres pasos, con su reintento (`DocumentoFirmableServicio`, D-101);
  - la bitácora.
- Generación, Validación OCS y Firma están en el mismo proceso. Firma ya lee el contenido de Generación por una interfaz publicada (`ContenidoCongelado`), y Aprobación ya le pide preparar el documento firmable (MD-05).

**Descartado.**
- **Generación** (el issue dice «05-generacion»): habría que sumarle PDFBox y openhtmltopdf, y duplicar el generador, el almacén y el reintento. Además, Generación no debe saber del flujo (MD-04): el envío lo registra Aprobación.
- **Reporting:** está en otro proceso (`salida`) y solo lee la versión publicada (D-115); el parcial se envía mucho antes de publicar.

## §2 Cuándo: después del envío, por un evento

**Decisión.** Cuando Validación OCS registra una transición `ENVIO_PARCIAL`, publica en la misma transacción el aviso `ParcialEnviado` (periodo, carrera, envío, versión, hash del parcial, quién y cuándo). Un oyente de Validación OCS (`@ApplicationModuleListener`, ADR-018) llama a la API publicada de Firma, `PrepararPdfDelParcial`.

**Por qué.**
- Es el mismo camino que el documento firmable (`AvisoDeFirma.DistributivoEnFirma` y `PreparacionDelDocumento`).
- El envío no espera al PDF (FR-011, SC-007).
- Si la transacción del envío no confirma, el aviso no sale.
- Si el oyente falla, el registro de publicaciones lo reintenta. Preparar es idempotente por el envío (FR-008).

**Descartado.**
- **Generar dentro del envío:** una transacción abierta mientras se llama a Datos (D-83), y un fallo del PDF desharía el envío.
- **Que Firma escuche un evento de Generación:** el envío es de Aprobación (D-95); Generación solo marca el parcial.

## §3 Uno por envío, en tablas propias

**Decisión.** Cada envío tiene a lo sumo un PDF, identificado por el `id` de su transición. Firma suma dos tablas (`V8__pdf_del_parcial.sql`):
- `generacion_pdf_parcial`: el estado de la generación de un envío;
- `pdf_parcial`: el PDF registrado.

**Por qué.**
- La aclaración 1 pide un PDF por envío. Un parcial devuelto y reenviado sigue en la misma versión (D-98), así que la clave no puede ser la versión.
- `documento_firmable` tiene la clave `(periodo, version, tipo)` y lleva la cadena, las firmas y la anulación. Meter ahí un documento que no se firma rompería esas invariantes o las llenaría de excepciones.

**Descartado.** Ampliar `generacion_documento` y `documento_firmable` con un tipo `PARCIAL_CARRERA` y una columna `envio`: cambia la clave primaria de un agregado central que ya funciona, por un documento que no comparte su ciclo de vida.

## §4 El contenido: de Generación, comprobado contra el envío

**Decisión.**
- Generación publica una interfaz nueva, `ContenidoDeParcial.contenido(periodo, carrera)`. Devuelve la versión vigente, el hash actual del parcial (`ContenidoDelParcial.de`), el nombre de la carrera, el resumen y cada docente: sus asignaturas, sus actividades, sus justificaciones y sus horas por componente.
- Firma genera solo si la versión y el hash coinciden con los del envío. Si no coinciden, la generación queda FALLIDA con el motivo «El parcial cambió después de este envío», y pedirla otra vez responde 409 `FIRMA_PARCIAL_CAMBIADO`.

**Por qué.**
- Mientras está enviado, el parcial no cambia: solo una devolución lo abre otra vez (F12-H05). La generación automática corre un instante después del envío, así que el contenido coincide.
- Comprobar el hash asegura FR-002: el PDF muestra lo mismo de lo que sale el hash del pie (SC-003). Nunca se imprime un contenido distinto con el hash del envío.
- Las horas por componente son las del parcial (`CargaHoraria.calcular` sobre sus asignaciones), no los totales del docente.
- Los nombres de los docentes son los que se guardaron con cada asignación. Los de las asignaturas, las actividades y la carrera se leen de Datos y de Normativa, como en `ContenidoCongeladoServicio`.

**Descartado.** Guardar el contenido del parcial al enviarlo, para poder generar siempre: más esquema en Generación para cubrir un caso que solo se da si un reintento llega después de una devolución con cambios. En ese caso, el envío nuevo tiene su propio PDF.

## §5 El PDF

**Decisión.**
- El adaptador `GeneradorPdfa` suma un método para el parcial. El paso de XHTML a PDF/A-2b, la fuente y el perfil de color quedan en un ayudante del paquete que usan los dos.
- **El PDF del parcial:**
  - encabezado: periodo, carrera (nombre y código), versión, quién envió y cuándo;
  - el aviso «Parcial de la carrera, aprobado en el sistema. No lleva firma (D-19).»;
  - el resumen: docentes, paralelos y horas por componente;
  - el detalle por docente: asignaturas con su paralelo y sus horas; actividades con su proyecto y sus horas; las justificaciones; las horas por componente;
  - el pie de cada página: «Versión N · Hash del parcial … · Página n de m», con el mismo elemento `running(pie)` que el consolidado.
- Sin campos de firma.
- Si el parcial no tiene asignaciones, el resumen queda en cero y el PDF dice que no tiene asignaciones.

**Por qué.** Es el mismo estándar que el documento firmable (FR-006, SC-006), y las pruebas reutilizan `VerificadorPdfa` (veraPDF, perfil 2b).

**Descartado.** Un generador aparte: duplicaría la fuente, el perfil de color y la configuración de PDF/A.

## §6 El archivo

**Decisión.** Se usa el mismo `AlmacenDeDocumentos`: la carpeta `documentos/` del volumen, el nombre por SHA-256, sin sobrescribir. La descarga comprueba que el SHA-256 del archivo leído es el registrado; si no, responde `FIRMA_ARCHIVO_NO_DISPONIBLE`.

**Por qué.** Dos PDF distintos no comparten nombre, porque el encabezado lleva el momento del envío. El almacén ya resuelve la escritura concurrente.

## §7 La API de Firma

**Decisión.** Hay tres operaciones nuevas, detalladas en [contracts/firma.md](contracts/firma.md):

| Operación | Ruta | Permiso |
|---|---|---|
| `consultarPdfsDeLosParciales` | `GET /api/firma/periodos/{periodo}/parciales/pdf` | «Oferta: lectura» o «Distributivo: lectura» |
| `descargarPdfDelParcial` | `GET /api/firma/periodos/{periodo}/parciales/pdf/{envio}/archivo` | los mismos |
| `generarPdfDelParcial` | `POST /api/firma/periodos/{periodo}/parciales/pdf/{envio}/generacion` | «Oferta: aprobación» |

- **El alcance de carrera** (`AlcanceDeCarrera`, D-64):
  - quien solo lee lo propio, ve únicamente su carrera en la lista;
  - si pide el archivo o el reintento del PDF de otra carrera, recibe 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO`, como con cualquier dato de otra carrera (FR-016).
- **Un envío que no existe en el periodo:** 404 `COMUN_RECURSO_NO_ENCONTRADO`.
- **El reintento:**
  - solo de un PDF FALLIDO;
  - con uno GENERADO o EN_CURSO, devuelve el estado sin cambiar nada (FR-008);
  - una generación que quedó EN_CURSO por una caída la retoma el aviso, que el registro de publicaciones repite (ADR-018): `preparar` solo no hace nada con GENERADA, como `DocumentoFirmableServicio`;
  - si vuelve a fallar: 409 `FIRMA_GENERACION_FALLIDA` (ya existe);
  - si el parcial cambió: 409 `FIRMA_PARCIAL_CAMBIADO` (nuevo).
- **La bitácora:** `PDF_DEL_PARCIAL_GENERADO`, con el periodo, la carrera, la versión, el hash del parcial y el SHA-256 del PDF (FR-010). Consultar y descargar no dejan entrada (FR-018).

**Por qué una lista por periodo.** «Consolidado del periodo» muestra todas las carreras con una sola consulta, y la Coordinadora ve la suya con la lista de envíos anteriores (FR-014, FR-015).

## §8 Un envío sin PDF

**Decisión.**
- Validación OCS suma a `transicion` la columna `con_pdf` (`V10__pdf_del_parcial.sql`): `false` para las que ya existen y `true` para los envíos nuevos.
- `ParcialDelFlujo` suma `ultimoEnvio` (esquema `UltimoEnvio`), con el `id` del último envío y `conPdf`.
- La SPA cruza ese `id` con la lista de Firma:
  - con `conPdf` en `false`: «Este envío no tiene PDF», sin acciones;
  - con `conPdf` en `true` y sin la generación en Firma todavía: «Se está generando el PDF».

**Por qué.** Sin la marca, un envío anterior a esta historia y uno cuyo PDF todavía no empezó se ven igual. En la demo, los parciales de 2026-I mostrarían «Se está generando» para siempre (aclaración 4).

**Descartado.**
- Comparar la fecha del envío con la del despliegue: frágil, y depende del reloj del equipo.
- Que Firma registre el envío dentro de la transacción de Aprobación: rompe el principio V (una transacción por servicio).

## §9 La SPA

**Decisión.**
- Un componente `PdfDelParcial` dentro de `EstadoDelFlujo`, con el mismo patrón que `DocumentoFirmable`. Consulta la lista del periodo y la vuelve a pedir cada 3 s mientras haya un PDF EN_CURSO o un envío con PDF sin generación todavía.
- **En «Oferta y propuesta de docentes»**, en la fila del parcial de la Coordinadora:
  - el estado del PDF del último envío;
  - «Descargar el PDF»;
  - «Envíos anteriores», una lista desplegable con la fecha, la versión, el hash y la descarga de cada uno;
  - con el PDF FALLIDO: el motivo y «Generar el PDF».
- **En «Consolidado del periodo»**, en la fila de cada carrera enviada: «Descargar el PDF del parcial de {carrera}» (FR-015).
- **La descarga** usa el `guardar` de `plantillas/consultas.ts`, con el nombre que da el servidor.
- **Accesibilidad:** el estado se anuncia con `role="status"`, y todo se opera con el teclado (FR-019).

## §10 Los scripts

**Decisión.**
- **Uno nuevo, `deploy/probar_pdf_parcial.sh`,** con su paso en `perfil-consolidado.yml`:
  - envía un parcial y espera el PDF;
  - lo descarga y compara su SHA-256;
  - comprueba con veraPDF que es PDF/A-2b, y el pie con `pdftotext`;
  - prueba otra carrera (403);
  - provoca un fallo con Datos detenido y lo reintenta;
  - devuelve el parcial y lo reenvía: dos PDF, el primero intacto;
  - revisa la bitácora y mide SC-005;
  - borra lo que creó.
- **Los ocho scripts que envían parciales** suman a su limpieza las dos tablas nuevas de Firma, para que su comprobación final no encuentre filas creadas por ellos.

## §11 D-126 y el glosario

**Decisión.** Hace falta la aprobación del autor antes del código:
- **D-126**, «El PDF del parcial lo genera Firma, sin firma, uno por envío». Resume §1 a §4 y §8.
- **Glosario §7:**
  - término nuevo, **«PDF del parcial»**: «PDF/A de un envío del parcial de una carrera, con la versión y el hash del parcial en el pie. Se aprueba en el sistema y no se firma (D-19). Uno por envío.» `PdfDelParcial` · Firma · RF-34, D-19, D-126;
  - **«Documento firmable»**: aclarar que el PDF del parcial no lo es.

## §12 Lo que no cambia

- El envío, la devolución y el avance de las etapas (F12-H02, F12-H05), salvo el aviso y la columna `con_pdf`.
- El documento firmable del consolidado y su cadena.
- Notificaciones: generar el PDF no notifica (fuera de alcance).
