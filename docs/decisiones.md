# Registro de decisiones del MDD

Este archivo es la **fuente única** de las decisiones que se toman durante el desarrollo, desde D-28 y ADR-012. Vive en el repositorio para que las especificaciones, los planes y la constitución no dependan de documentos externos (la matriz SCD en `lean_inception/Matriz_decisiones_SCD_MDD.xlsx` y los ADR de `lean_inception/adr/`).

## Cómo se usa

- **Decisión (D-NN):** una elección que cambia el alcance, una regla del proyecto o un documento ya aprobado (constitución, sección 7). Se registra **antes** de aplicarla.
- **ADR-NNN:** una decisión de arquitectura que afecta a más de una feature (constitución, sección 6, paso 4). Se registra **antes** de implementarla.
- Los números no se reutilizan. Una decisión que reemplaza a otra la cita en «Modifica a» y la otra cambia su estado.
- Cada entrada dice quién decidió, de dónde salió, qué cambia y qué documentos hay que poner al día.
- **Siguiente número libre:** D-131 · ADR-025.

## Índice

| ID | Fecha | Tema | Estado | Modifica a |
|---|---|---|---|---|
| D-28 | 2026-10-11 | JUnit Jupiter 6 en lugar de JUnit 5 | Aceptada | Constitución §3 (1.0.1), ADR-008, ADR-011 |
| D-29 | 2026-10-11 | Jobs de frontend condicionados; ESLint pasa a B00-H06 | Aceptada | Issue #18 (escenario de CI), issue #23 |
| D-30 | 2026-10-11 | Repositorio en la cuenta `paul-g-software-ucacue` con GitHub Pro | Aceptada | — (D-24 se mantiene) |
| D-31 | 2026-10-11 | Regla de la rama principal: 10 checks, estricta, solo *squash*, sin excepciones | Aceptada | — (aplica `pipeline_cicd.md` §8) |
| D-32 | 2026-10-11 | Cobertura única del 60 % por módulo, también en el dominio central | Aceptada | Constitución principio VIII y §3 (2.0.0), RNF-MAN-02, D-27, ADR-011 punto 3, issue #18 (escenario 4) |
| ADR-012 | 2026-10-11 | Plantilla de servicio: paquete base, API publicada y plugins de convención | Aceptada, modificada por D-35 (los 12 servicios se crean en B00-H02) | ADR-011 punto 2 |
| D-33 | 2026-10-11 | google-java-format (estilo AOSP) en lugar de palantir-java-format | Aceptada | Constitución §8 (2.0.1), ADR-011 punto 4 (Spotless) |
| D-34 | 2026-10-12 | Medición de R-19 en dos pasos: en B00-H02 tras un calentamiento y en B00-H03 tras iniciar sesión | Aceptada | Issue #19 (escenario de memoria), issue #20 |
| D-35 | 2026-10-12 | B00-H02 crea los 12 servicios vacíos, cada uno con su esquema y una migración mínima | Aceptada | Issue #19 (alcance), ADR-012 (cuándo se crean los servicios) |
| ADR-013 | 2026-10-12 | Persistencia por servicio y construcción de imágenes desde el código | Aceptada, modificada por ADR-015 (contexto de construcción) | `deploy/docker/java.Dockerfile` (B00-H08) |
| D-36 | 2026-10-12 | El despliegue pasa a un servidor o PC de 4 núcleos y 8 GiB de RAM | Aceptada | Constitución principio V, §3 y §8 (2.1.0), RNF-POR-02, R-19, ADR-006, ADR-008, issues #19 y #20 |
| D-37 | 2026-10-13 | B00-H03 incluye un inicio de sesión mínimo para usuarios de prueba | Aceptada | Alcance de los issues #20 y #43 (F05-H01) |
| D-38 | 2026-10-13 | El 401 de B00-H03 usa el modelo de error del principio XIII antes de B00-H04 | Aceptada | Alcance de los issues #20 y #21 (B00-H04) |
| D-39 | 2026-10-13 | «Sesión actual» en un servicio de cada proceso para la prueba de punta a punta | Aceptada | Alcance del issue #20 |
| ADR-014 | 2026-10-13 | Autenticación con JWT RS256 emitido por Usuarios | Aceptada | ADR-008 (detalle de la autenticación) |
| ADR-015 | 2026-10-13 | Contratos OpenAPI en `contratos/` y generación por servicio | Aceptada | ADR-013 punto 3 (contexto de construcción de las imágenes) |
| D-40 | 2026-10-13 | El API Gateway responde sus propios errores con el modelo común | Aceptada | Alcance del issue #21 |
| D-41 | 2026-10-13 | El escenario «Error reconocido» se demuestra con un error de dominio de prueba y con credenciales inválidas | Aceptada | Alcance del issue #21 |
| D-42 | 2026-10-13 | El inicio de sesión con datos vacíos responde 400 con detalles | Aceptada | B00-H03 (research §5), contrato de Usuarios |
| ADR-016 | 2026-10-13 | Traducción de errores con catálogo por servicio | Aceptada | ADR-009 (detalle de la traducción de errores) |
| D-43 | 2026-10-13 | Si FirmaEC no acepta la CA de prueba, el spike sigue con el certificado real solo en local | Aceptada | Alcance del issue #26 |
| D-44 | 2026-10-13 | La validación del spike queda como prueba automática del servicio Firma | Aceptada | Alcance del issue #26 |
| D-45 | 2026-10-13 | El spike B00-S01 dura 2 días de trabajo | Aceptada | Alcance del issue #26 |
| D-46 | 2026-10-13 | Comprobación de la sección 8: PDFBox y Bouncy Castle validan las firmas de FirmaEC | Aceptada | Constitución, sección 8 (2.1.0 → 2.1.1) |
| ADR-017 | 2026-10-13 | Firmantes y confianza por entorno: un solo firmante real en las pruebas del autor | Aceptada | D-23 (detalle de la configuración); ADR-004 (árbol de firmas, sin cambios en producción) |
| D-47 | 2026-10-14 | Los eventos persistentes se demuestran con un receptor de prueba en Usuarios | Aceptada | Alcance del issue #22 |
| D-48 | 2026-10-14 | El evento de prueba se publica con un endpoint de prueba apagado por defecto y un script de punta a punta | Aceptada | Alcance del issue #22 |
| D-49 | 2026-10-14 | Las entregas entre procesos se autentican con un token de proceso que emite Usuarios | Aceptada | ADR-014 (agrega el token de proceso), alcance del issue #22 |
| ADR-018 | 2026-10-14 | Eventos entre procesos: registro por proceso, sobre común, rutas internas y token de proceso | Aceptada | ADR-014 (agrega el token de proceso), ADR-009 (detalle de los fallos entre procesos) |
| D-50 | 2026-10-15 | La SPA base protege las rutas internas | Aceptada | Alcance de los issues #23 (B00-H06) y #43 (F05-H01) |
| D-51 | 2026-10-15 | La SPA guarda el token solo en memoria | Aceptada | Alcance del issue #23 |
| D-52 | 2026-10-15 | La SPA entra al perfil consolidado en B00-H06 | Aceptada | Alcance de los issues #23 y #25 (B00-H08) |
| D-53 | 2026-10-15 | Node 24 LTS en la CI y en la imagen; se cierra el PR #73 | Aceptada | PR #73 de Dependabot, `.github/dependabot.yml` |
| ADR-019 | 2026-10-15 | Base del frontend: cliente generado, errores, sesión en memoria y mismo origen | Aceptada | ADR-008 (detalle del frontend) |
| D-54 | 2026-10-15 | Excepciones de Grype solo temporales, con motivo y vencimiento | Aceptada | Constitución principio IX (2.1.2), alcance del issue #24 (B00-H07) |
| D-55 | 2026-10-17 | El despliegue automático va al PC de demostración del autor, por extracción desde Docker Hub | Aceptada | Constitución principio IX y §3 (2.1.3 y 2.1.4), alcance del issue #25 (B00-H08), `cierre-ola.yml` |
| D-56 | 2026-10-17 | Cada despliegue del equipo de demostración se informa a GitHub Deployments | Aceptada | Alcance del issue #25 (B00-H08) |
| D-57 | 2026-10-17 | El usuario de prueba `autor.prueba` se habilita en el equipo de demostración, con clave propia | Aceptada | Alcance de los issues #25 (B00-H08) y #43 (F05-H01), D-37 |
| D-58 | 2026-10-17 | Los archivos del despliegue viajan en una imagen más, el paquete de despliegue | Aceptada | Alcance del issue #25 (B00-H08: «las 6 imágenes») |
| D-59 | 2026-10-17 | Los usuarios de la demo salen de un archivo versionado; sus contraseñas, de cada entorno | Aceptada | Alcance del issue #43 (F05-H01), D-37, D-57 |
| D-60 | 2026-10-17 | F05-H01 incluye RNF-SEG-07: bloqueo tras 5 intentos e inactividad de 30 minutos | Aceptada | Alcance del issue #43, vigencia del token de B00-H03 (ADR-014) |
| D-61 | 2026-10-17 | «Tokens y secretos cifrados en reposo» (RNF-SEG-02) se cumple por diseño | Aceptada | — |
| D-62 | 2026-10-17 | Un cambio de permisos vale para una sesión abierta en su próxima renovación | Aceptada | ADR-014 (los permisos viajan con la sesión), ADR-020 |
| D-63 | 2026-10-17 | Los 10 roles de D-16 son fijos: se asignan, pero no se editan ni se borran | Aceptada | D-16 |
| D-64 | 2026-10-17 | F05-H02 marca qué permisos son «solo lo propio»; el filtro lo aplica cada historia con esos datos | Aceptada | D-16 |
| D-65 | 2026-10-18 | La matriz D-16 en permisos: 16 funcionalidades y los permisos de los 10 roles | Aceptada | D-16 (interpreta la prosa de la matriz) |
| ADR-021 | 2026-10-18 | Permisos efectivos en el token y cada operación declara su permiso en el contrato | Aceptada | ADR-014 (claim `permisos`), ADR-015 (`x-mdd-permiso`), ADR-016 (403 común) |
| D-66 | 2026-10-18 | El Vicerrector académico lee «Parámetros y normativa» | Aceptada | D-65 (un permiso más en la fila del Vicerrector) |
| D-67 | 2026-10-18 | El Vicerrector académico escribe «Parámetros y normativa» | Aceptada | D-65, D-66 (la escritura además de la lectura) |
| D-68 | 2026-10-20 | Las reglas del motor y la afinidad por defecto completan las versiones existentes por migración | Aceptada | — (excepción acotada al principio VII para V4 de Normativa) |
| D-69 | 2026-10-21 | Los periodos académicos se escriben con «Distributivo del periodo» y se abren solo desde Académico | Aceptada | D-65 (interpreta a qué funcionalidad pertenece el periodo), F04-H02 (quita el diálogo «Asociar a un periodo» de «Normativa») |
| D-70 | 2026-10-21 | Una operación puede declarar varios permisos alternativos; la estructura orgánica la leen quienes leen el distributivo o los catálogos | Aceptada | ADR-021 (`x-mdd-permiso` admite una lista), RF-12 (interpreta «sin permiso de administrador») |
| D-71 | 2026-10-23 | El Responsable de consolidación y el Vicerrector académico ejecutan las cargas | Aceptada | D-65 (matriz D-16) |
| D-72 | 2026-10-24 | Cada campo de entrada se valida por su tipo y su largo, y cada error del catálogo dice su clasificación, su causa, su descripción técnica y la acción para el usuario | Aceptada | Constitución 2.2.0 (principio XIV nuevo; amplía el XIII y la definición de terminado) |
| D-73 | 2026-10-25 | Los 16 cargos de gestor tienen código propio, del G06 al G21 | Aceptada | Diccionario de la carga 8 (catálogo CARGOS) |
| ADR-022 | 2026-10-26 | El lenguaje publicado de las cargas y el motor del lote, en `:plataforma:lenguaje-cargas` | Aceptada | MD-13 y ADR-009 (cómo llega el lote al dueño) |
| D-74 | 2026-10-26 | Los mensajes al usuario lo tratan de «tú» | Aceptada | Principio XIII (mensajes consistentes); motivos y pantalla de F01-H03 |
| ADR-023 | 2026-10-30 | Consultas entre procesos por rutas internas con token de proceso | Aceptada | ADR-018 (extiende las rutas internas a las consultas), ADR-010 (precisa cómo se pide la ficha), ADR-009 (fija los errores 502 y 504) |
| ADR-024 | 2026-11-05 | Entrega local de eventos dentro de un proceso | Aceptada | ADR-018 |
| D-75 | 2026-10-31 | Las horas disponibles de un docente salen de sus horas contratadas | Aceptada | Glosario «Horas disponibles», RF-25 |
| D-76 | 2026-10-31 | Roles no consulta a Académico al guardar la carrera del coordinador | Aceptada | D-64, F06-H05 |
| D-77 | 2026-10-31 | Las horas semanales admiten hasta dos decimales | Aceptada | RN-18, F03-H03, modelo táctico |
| D-78 | 2026-10-31 | F06-H03 va antes que F07-H02, y mientras tanto una propuesta sin horas suficientes se guarda con un aviso | Aceptada | Issues #48 y #51 |
| D-79 | 2026-11-01 | El catálogo de actividades vive en Normativa, por versión, y lo que exige cada actividad es un dato | Aceptada | RF-21, RN-22, RN-25, F06-H04 |
| D-80 | 2026-11-01 | PostgreSQL y Caddy se publican como imágenes propias, derivadas de las oficiales | Aceptada | D-54, D-58 |
| D-81 | 2026-11-01 | `cloudflared` sube a una versión con menos de dos semanas, como excepción | Aceptada | D-55, D-80 |
| D-82 | 2026-11-01 | La carga horaria de un docente se lee sin filtro de carrera, solo con sumas | Aceptada | D-01, D-64, F07-H01 |
| D-83 | 2026-11-01 | El agregado de MD-01 se protege bloqueando la versión al guardar | Aceptada | MD-01, D-78, F07-H02 |
| D-84 | 2026-11-01 | La JVM no recuerda los nombres que no resolvieron | Aceptada | F07-H02 |
| D-85 | 2026-11-01 | La proporción 60/40 se justifica al consolidar, no al asignar | Aceptada | RN-05, F07-H01, F07-H03 |
| D-86 | 2026-11-02 | El margen de 60/40 es un dato de la normativa, y RN-05 revisa la planificación y la evaluación | Aceptada | RN-05, D-85 |
| D-87 | 2026-11-02 | RN-18 se mide por paralelo en el panel, y la matriz D-16 no cambia | Aceptada | RN-18, F03-H03, D-16 |
| D-88 | 2026-11-02 | Los archivos del negocio van en un volumen, detrás de un puerto de Generación | Aceptada | RNF-POR-01, F10-H02 |
| D-89 | 2026-11-02 | La configuración del flujo es un YAML: el mismo archivo es plantilla y configuración por defecto | Aceptada | ADR-007, RF-34, RF-58 |
| D-90 | 2026-11-05 | La bitácora de F17-H01 recibe todos los cambios que ya registra cada servicio | Aceptada | Alcance del issue #69 (F17-H01) |
| D-91 | 2026-11-05 | La bitácora no guarda los valores de los datos personales de un docente | Aceptada | Alcance del issue #69 (F17-H01), RF-44 |
| D-92 | 2026-11-06 | Las palabras clave de una asignatura no se tratan como un secreto en la bitácora | Aceptada | FR-011 de F17-H01 |
| D-93 | 2026-11-07 | `golang.org/x/net` de Caddy sube a una versión con menos de dos semanas, como excepción | Aceptada | D-54, D-80, D-81 |
| D-94 | 2026-11-07 | Un guardado que no cambia nada no deja entrada en el registro de cambios ni en la bitácora | Aceptada | Supuesto «Mismo valor» de F17-H01 |
| D-95 | 2026-11-07 | Una transición del flujo la registra Aprobación; Generación no duplica el cambio de estado del parcial | Aceptada | D-90, MD-04 |
| D-96 | 2026-11-08 | `zlib1g` de `cloudflared` espera con una excepción de Grype hasta que Cloudflare reconstruya la imagen | Aceptada | D-54, D-81 |
| D-97 | 2026-11-08 | Enviar a revisión exige el consolidado al día, su informe y cero inconsistencias abiertas; no notifica todavía | Aceptada | RF-29, RF-32, MD-07, D-95 |
| D-98 | 2026-11-08 | Devolver desde EN_CONSOLIDACION: varias carreras, cada una con su observación, y el distributivo vuelve a BORRADOR_CARRERA; no notifica todavía | Aceptada | RF-34, RF-36, D-95, D-97 |
| D-99 | 2026-11-08 | Generación pregunta a Aprobación por un puerto propio si el consolidado admite cambios; desde EN_REVISION_VRA no cambia | Aceptada | RF-32, RF-34, D-97, MD-04 |
| D-100 | 2026-11-10 | Aprobar el contenido congela la versión: Generación congela por orden de Aprobación y Aprobación registra el paso a CONGELADO_EN_FIRMA; no notifica todavía | Aceptada | RF-38, RF-40, RF-59, MD-04, D-95, D-99 |
| D-101 | 2026-11-11 | El documento firmable se genera al entrar en firma: Aprobación le entrega la cadena a Firma después de confirmar; Firma genera el PDF/A, lo guarda por su hash y reintenta a pedido | Aceptada | RF-38, RF-58, RNF-POR-01, MD-05, ADR-018, D-46, D-88, D-100 |
| D-102 | 2026-11-14 | El firmante esperado de cada paso se fija al generar el documento; la cuenta de usuario guarda la identificación de la persona | Aceptada | RF-38, RF-58, ADR-003, ADR-007, ADR-023, D-101 |
| D-103 | 2026-11-14 | La validación del PDF firmado: cuatro comprobaciones en orden, la firma es la validación aceptada y la lista de confianza va en la imagen como configuración de demostración; constitución 2.2.1 | Aceptada | RF-39, D-23, D-46, ADR-017, ADR-007, D-101, D-102 |
| D-104 | 2026-11-14 | El firmante se reconoce por el CN igual al nombre impreso, que se guarda al generar; la última firma avisa a Aprobación, que pasa a EN_OCS; la CA de prueba con los nombres de los datos de prueba | Aceptada | RF-38, RF-39, RF-58, D-23, D-102, D-103, ADR-017, MD-05 |
| D-105 | 2026-11-15 | El rechazo en firma lo registra Firma y cierra el documento; Aprobación vuelve a la etapa activa anterior como el sistema, y aprobar otra vez espera la versión nueva | Aceptada | RF-36, RF-59, D-98, D-101, D-102, D-103, D-104, ADR-018, MD-05 |
| D-106 | 2026-11-15 | El rechazo en firma crea la versión nueva y anula las firmas: Aprobación ordena a Generación y, después de confirmar, a Firma; la transición VERSION_NUEVA levanta el bloqueo de D-105 | Aceptada | RF-34, RF-59, MD-01, MD-04, MD-05, D-83, D-95, D-99, D-100, D-101, D-105, ADR-018 |
| D-107 | 2026-11-15 | La resolución del OCS la registra Aprobación con su PDF en el volumen, y registrarla pasa el distributivo a APROBADO; leerla exige RESOLUCION_OCS:LECTURA, que se suma a Vicerrector, Rector y OCS | Aceptada | RF-37, D-16, D-19, D-88, D-95, D-104, ADR-007 |
| D-108 | 2026-11-15 | Las notificaciones de cada transición: Aprobación decide el rol y arma el mensaje, Notificaciones resuelve los usuarios con Roles en su proceso y la bandeja solo pide sesión | Aceptada | RF-41, V-09, MD-03, MD-09, ADR-018, ADR-024, D-97, D-98, D-100 |
| D-109 | 2026-11-17 | identidad sube a 768 MiB, con el heap al 40 % y las arenas de malloc acotadas | Aceptada | R-19, ADR-008, D-34, D-36, issue #224 |
| D-110 | 2026-11-18 | La notificación de firma pendiente: Firma la publica al aceptar una firma, con el firmante esperado como destino, y Notificaciones lo resuelve a su cuenta; la cadena con su estado va en la consulta del documento firmable | Aceptada | RF-41, D-17, MD-05, ADR-018, D-102, D-104, D-105, D-106, D-108 |
| D-111 | 2026-11-18 | Publicar: Aprobación pasa de APROBADO a PUBLICADO con su operación propia; la versión publicada es la congelada; notifica a docentes, Talento Humano y coordinaciones por rol | Aceptada | RF-40, RF-41, MD-11, ADR-007, D-100, D-107, D-108 |
| D-112 | 2026-11-19 | El frontend usa la rama mainline de nginx.org: la stable todavía no trae los arreglos de cinco vulnerabilidades críticas de nginx 1.30.6 | Aceptada | D-52, D-54, ADR-019 |
| D-113 | 2026-11-20 | La reforma: el Vicerrector la inicia desde PUBLICADO con un motivo; Generación crea la versión nueva sin anular la publicada, que sigue vigente hasta que se publique la reforma; el distributivo vuelve a EN_CONSOLIDACION | Aceptada | RF-40, RF-41, MD-01, MD-04, D-100, D-101, D-106, D-107, D-108, D-111 |
| D-114 | 2026-11-20 | Los plazos de cada etapa: se reconstruyen de la configuración que regía al crear el distributivo; una revisión diaria y al arrancar avisa una vez por llegada al rol de la etapa y al de EN_REVISION_VRA, sin bloquear; RN-23 advierte al cargar la configuración, con la cifra de Normativa | Aceptada | RF-34, RN-23, RF-41, MD-03, ADR-007, ADR-023, D-86, D-89, D-108, D-113 |
| D-115 | 2026-11-21 | El reporte individual: Reporting lee la publicación vigente de Aprobación y el contenido congelado de Generación por rutas internas; Generación guarda el contenido por docente al congelar; PDF/A-2b sin campos y CSV con `;`, coma decimal y fórmulas neutralizadas; cada descarga queda en la bitácora antes de responder | Aceptada | RF-45, RF-48, RNF-SEG-04, MD-04, MD-11, ADR-006, ADR-018, ADR-023, D-101, D-111, D-113 |
| D-116 | 2026-11-21 | El API Gateway guarda las respuestas del DNS un segundo como mucho y la JVM cinco: si un contenedor cambia de IP y otro se queda con la vieja, el tráfico no va al proceso equivocado | Aceptada | ADR-006, D-84, #274 |
| D-117 | 2026-11-21 | El reporte general: la ruta interna de los docentes de una versión congelada suma su dedicación y sus horas; Reporting suma los totales institucionales en su dominio; PDF/A-2b horizontal y CSV con una fila por docente y una de totales; cada descarga queda en la bitácora como `REPORTE_GENERAL_DESCARGADO` | Aceptada | RF-46, RF-48, RNF-SEG-04, D-101, D-115 |
| D-118 | 2026-11-22 | `libc6` de `cloudflared` espera con una excepción de Grype hasta que Cloudflare reconstruya la imagen | Aceptada | D-54, D-81, D-96 |
| D-119 | 2026-11-22 | El CSV para SIGA: Reporting arma las filas de la versión publicada desde el contenido congelado completo y las comprueba contra el reporte general; las escribe el puerto `ExportadorSiga` con el layout de exportación, un YAML versionado que carga la Secretaría; el contenido congelado guarda el tipo de identificación | Aceptada | RF-52, RNF-COM-02, RNF-SEG-04, ADR-002, ADR-007, D-04, D-16, D-113, D-115, D-117 |
| D-120 | 2026-11-28 | La exportación a SIGA: Reporting valida las firmas (ruta interna de Firma por versión) y las inconsistencias abiertas que Generación fija al congelar, rechaza con todos los motivos y lo anota en la bitácora; cada CSV entregado es una `ExportacionSiga` con su SHA-256, guardada con su entrada `CSV_SIGA_GENERADO` antes de entregar | Aceptada | RF-44, RF-53, RNF-INT-01, MD-07, MD-11, D-113, D-115, D-119 |
| D-121 | 2026-11-28 | Tomcat sube a 11.0.29 y CVE-2026-133325 espera con una excepción de Grype hasta que se publique la 11.0.30 | Aceptada | D-54, D-118 |
| D-122 | 2026-12-01 | «Mi distributivo»: Reporting resuelve la identificación de la cuenta del docente en Usuarios y muestra su reporte individual de la versión publicada vigente; la publicación y la reforma llevan al docente a esa pantalla; `docente.demo` recibe la identificación de una docente ficticia con carga | Aceptada | RF-41, RF-45, RF-51, C-06, D-16, D-102, D-111, D-113, D-115 |
| D-123 | 2026-12-01 | El acuse de recibo: Reporting lo guarda en una tabla propia, uno por docente, periodo y versión, sin cambios ni borrado y con su entrada en la bitácora en la misma transacción; el seguimiento de la versión vigente con el permiso nuevo «Acuses: lectura» para el Vicerrector, Talento Humano y el Administrador | Aceptada | RF-44, RF-51, C-06, D-16, D-63, D-113, D-115, D-117, D-120, D-122 |
| D-124 | 2026-12-02 | La unidad del Gestor de investigación o de vinculación: Roles la guarda y el token la lleva; la unidad de un proyecto sale de su tipo (G07 investigación; G06 los demás); Docentes filtra los proyectos con «Proyectos: lectura» de alcance propio | Aceptada | D-16, D-62, D-64, D-73, D-76 |
| D-125 | 2026-12-02 | La planificación de la unidad: las horas que confirma el Gestor son actividades no lectivas con dueño «unidad» en la versión; `BORRADOR_UNIDADES` activa por defecto; tope común de las horas aprobadas del participante; el hash suma las planificaciones solo si existen | Aceptada | D-89, D-99, D-113, D-119, D-124 |
| D-126 | 2026-12-04 | El PDF del parcial: lo genera Firma, sin firma, uno por envío; Validación OCS lo pide con un evento en la transacción del envío; se genera solo si la versión y el hash actuales son los del envío; `transicion.con_pdf` marca los envíos con PDF | Aceptada | D-19, D-88, D-95, D-101 |
| D-127 | 2026-12-05 | El ajuste del Vicerrector: en EN_REVISION_VRA, el rol de la etapa ajusta propuestas, actividades y justificaciones con un motivo; Generación lo guarda en una transacción después de preguntar a Aprobación; el primer ajuste de cada revisión crea una versión `AJUSTE` y la anterior queda como estaba; aprobar exige 0 inconsistencias abiertas (MD-07) | Aceptada | D-99, D-100, D-106 |
| D-128 | 2026-12-05 | `cloudflared` sube a 2026.12.0 (con menos de dos semanas, como excepción), que resuelve las excepciones de D-96 y D-118; `libssl3t64` espera con una excepción de Grype hasta que Cloudflare reconstruya la imagen | Aceptada | D-54, D-80, D-81, D-96, D-118 |
| D-129 | 2026-12-05 | La devolución desde la revisión: el rol de EN_REVISION_VRA devuelve el distributivo solo a EN_CONSOLIDACION con una observación sobre el consolidado, en una transición `DEVOLUCION_DE_REVISION` propia; sin versión nueva y con los parciales enviados; se rechaza si la copia de la configuración no la admite o EN_CONSOLIDACION está desactivada; notifica al rol de EN_CONSOLIDACION | Aceptada | D-98, D-108 |
| D-130 | 2026-12-05 | El estado del periodo: el Dashboard arma la vista de un periodo en el momento, sin guardar nada, con rutas internas nuevas de Aprobación (el flujo), Firma (el documento y su cadena) y Generación (la cuenta de inconsistencias abiertas) y los nombres de carreras de Académico; la abre quien tiene «Distributivo: lectura» sobre toda la institución, que ve los totales de inconsistencias sin su detalle; una sección que falla se marca sin cargar y las demás se responden; consultar no deja entrada en la bitácora | Aceptada | D-17 |
| D-131 | 2026-12-05 | El tablero visual (RF-49) pasa de W a Must para el prototipo en dos historias, con 26 h de la holgura: la pestaña «Tablero» con sus filtros y «Etapas y aprobaciones», y «Avance por carrera»; «Carga docente» y «Comparación entre periodos» (20 h) quedan condicionadas a la holgura que quede, con el visto bueno del autor; RF-50 sigue en W | Aceptada | D-01, D-17, D-130 |
| D-132 | 2026-12-05 | El recorrido del periodo en el tablero: Validación OCS calcula los tramos de cada etapa con su plazo y los eventos con su rol en una ruta interna nueva; Usuarios da los nombres de las cuentas en otra; las rutas internas de firmas por versión y de carreras suman campos opcionales; el Dashboard lo arma en `GET /api/dashboard/periodos/{periodo}/recorrido`; la unidad y la carrera filtran en la SPA, que suma `@mui/x-charts` 9.18.1 y `@mui/x-tree-view` 9.18.0 en una ruta diferida | Aceptada | D-130, D-131 |
| D-133 | 2026-12-05 | El avance por carrera en el tablero (historia 2 de D-131) entra en el mismo PR que la 1: Generación da las inconsistencias abiertas por carrera en una ruta interna nueva; el Dashboard las junta con los parciales en `GET /api/dashboard/periodos/{periodo}/avance`; la SPA suma los envíos en el tiempo, la puntualidad y las devoluciones por carrera, calculados del recorrido, y el estilo macOS; 8 h más 4 h de la holgura | Aceptada | D-131, D-132 |
| D-134 | 2026-12-06 | La carga docente en el tablero (historia 3 de D-131) entra con 12 h de la holgura: Generación calcula la carga de cada docente con su carrera base y su límite; el Dashboard la expone en `GET /api/dashboard/periodos/{periodo}/carga`; la SPA la muestra en una tercera pestaña; «fuera de la política» es tener horas asignadas distintas del límite (RN-02, D-75) | Aceptada | D-131, D-133 |
| D-135 | 2026-12-06 | El escenario de carga del cierre de ola: uno solo (`pruebas/k6/escenario.js`), con k6 2.4.0 en Docker antes que ZAP; puebla el sistema vacío, mide la importación de 1.000 docentes ficticios y 50 usuarios con el sistema en 2 CPU; una meta no cumplida no falla el cierre | Aceptada | D-15, D-19, D-27, D-55 |
| D-136 | 2026-12-06 | El escenario de carga mide con las 4 CPU del equipo de despliegue (D-36), no con 2; datos y distributivo suben a 768 MiB con el heap al 40 %, como identidad (D-109) | Aceptada | D-15, D-36, D-109, D-135 |
| ADR-020 | 2026-10-17 | Sesión por inactividad sin estado: token corto que la SPA renueva mientras hay actividad | Aceptada | ADR-014 (claims `nombre` e `inicio`, operación de renovación) |

---

## D-28. JUnit Jupiter 6 en lugar de JUnit 5

- **Estado:** Aceptada · **Fecha:** 2026-10-11 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H01 (`specs/001-repo-plantilla-ci/research.md` §6)
- **Modifica a:** constitución §3 (versión 1.0.1), ADR-008 punto 10 y ADR-011 punto 3, que decían «JUnit 5»

**Decisión.** Las pruebas usan JUnit Jupiter 6, la versión que fija el BOM de Spring Boot (6.0.3 con Spring Boot 4.1.1). No se fija una versión propia.

**Por qué.** El BOM de `spring-boot-dependencies:4.1.1` gestiona `junit-jupiter.version = 6.0.3`, y la constitución y `pipeline_cicd.md` piden usar las versiones de pruebas del BOM. Forzar JUnit 5 contra el BOM podría romper `spring-boot-starter-test` y Spring Modulith 2.1.1 sin ningún beneficio.

**Consecuencias.** Enmienda de parche de la constitución (1.0 → 1.0.1). ADR-008 y ADR-011, fuera del repositorio, quedan desactualizados en ese punto; este registro prevalece.

---

## D-29. Jobs de frontend condicionados; ESLint pasa a B00-H06

- **Estado:** Aceptada · **Fecha:** 2026-10-11 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de B00-H01 (`specs/001-repo-plantilla-ci/spec.md`, Clarifications)
- **Modifica a:** issue #18 (el escenario de CI ya no nombra ESLint) e issue #23, B00-H06 (recibe el escenario «Lint del frontend en cada pull request»)

**Decisión.** Los jobs de frontend de `ci.yml` (`lint-frontend`, `test-frontend` y `sbom-frontend`) corren solo si existe `frontend/package.json`. ESLint deja de ser criterio de B00-H01 y pasa a B00-H06, que crea la SPA.

**Por qué.** La SPA llega con B00-H06. Sin `frontend/`, los jobs de frontend fallarían en cada pull request, y crear un esqueleto de frontend en B00-H01 adelantaría trabajo de otra historia.

**Alternativas.** Crear un esqueleto mínimo de `frontend/` en B00-H01; quitar los jobs de frontend hasta B00-H06.

**Consecuencias.** Un job `0 · deteccion` decide si existe el frontend, y el job `sca` deja de depender de que corra `sbom-frontend` (research §7). Los issues #18 y #23 se editaron el 2026-10-11.

---

## D-30. Repositorio en la cuenta `paul-g-software-ucacue` con GitHub Pro

- **Estado:** Aceptada · **Fecha:** 2026-10-11 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q2 de la especificación de B00-H01
- **Modifica a:** — (D-24 se mantiene: repositorio privado en GitHub con GitHub Projects)

**Decisión.** El repositorio se transfirió a `paul-g-software-ucacue/tesis-prototipo-2026`, una cuenta con GitHub Pro. Sigue siendo privado.

**Por qué.** En la cuenta anterior, GitHub no permitía reglas ni protección de rama en repositorios privados («Upgrade to GitHub Pro or make this repository public»), y la historia exige que un pull request con un check en rojo no se pueda fusionar.

**Alternativas.** Hacer público el repositorio (lo impide el contrato de confidencialidad, D-24); mantenerlo privado sin regla y fusionar por disciplina.

**Consecuencias.** Con GitHub Pro hay 3 000 minutos de Actions al mes para repositorios privados, en lugar de los 2 000 que suponía `pipeline_cicd.md` §9.

---

## D-31. Regla de la rama principal: 10 checks, estricta, solo *squash*, sin excepciones

- **Estado:** Aceptada · **Fecha:** 2026-10-11 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H01 (research §8; `contracts/ci-y-regla-main.md`), que aplica `pipeline_cicd.md` §8
- **Modifica a:** — (completa la regla que ya pedían D-24 y ADR-011)

**Decisión.** El ruleset `main` (id 24901935) exige:
- los checks `0 · deteccion`, `1 · lint-backend`, `1 · lint-frontend`, `2 · test-backend`, `2 · test-integracion`, `2 · test-frontend`, `3 · secretos`, `4 · sbom-backend`, `4 · sbom-frontend` y `4 · sca`, publicados por GitHub Actions;
- el pull request al día con `main` (política estricta);
- solo fusión *squash*;
- sin actores que puedan saltarse la regla, tampoco el dueño del repositorio.

Se conservan las reglas que ya tenía: prohibido borrar `main` o reescribir su historial, pull request obligatorio y aprobación adicional para cambios sin autor atribuido.

**Por qué.** Así, el commit de `main` es el mismo código que pasó las etapas 1 a 4, que es lo que supone `cd.yml`, y ningún pull request en rojo entra a `main`.

**Consecuencias.** Excepción transitoria: si `3 · secretos`, `4 · sbom-backend` o `4 · sca` fallan en el pull request de B00-H01 por algo que corresponde a B00-H07, se quitan de la lista, se anota en la evidencia de B00-H01 y B00-H07 los vuelve a agregar.

---

## D-32. Cobertura única del 60 % por módulo, también en el dominio central

- **Estado:** Aceptada · **Fecha:** 2026-10-11 · **Decidido por:** autor de la tesis
- **Origen:** revisión del plan de B00-H01 (`/speckit-analyze`)
- **Modifica a:**
  - constitución, principio VIII y §3 (versión 2.0.0);
  - RNF-MAN-02 de la ERS v2.1 («≥ 80 % de cobertura del motor de reglas» pasa a «≥ 60 % de líneas por módulo»);
  - D-27 y ADR-011 punto 3 («JaCoCo 60 % por módulo y 80 % en el dominio central» pasa a «60 % por módulo»);
  - `pipeline_cicd.md` (etapa 2);
  - issue #18, escenario «Cobertura mínima».

**Decisión.** JaCoCo exige al menos 60 % de líneas cubiertas en cada módulo, sin un umbral mayor para los paquetes `dominio` de los servicios 5, 6, 10 y 12. Se elimina el plugin de convención `mdd.servicio-central`, que solo agregaba ese umbral.

**Por qué.** El autor quiere un solo umbral para todo el código, y no exigir más pruebas en el dominio central que en el resto.

**Lo que no cambia.** El dominio central se sigue desarrollando guiado por pruebas (principio VIII), y sus reglas de negocio se prueban sin infraestructura ni dobles. Un umbral más bajo no reduce el código de pruebas que se escribe: solo acepta dejar más líneas sin ejecutar.

**Alternativas.** Mantener el 80 % en el dominio central, que es lo que recomendó el agente para conservar RNF-MAN-02 tal como lo declara la tesis.

**Consecuencias.** Enmienda mayor de la constitución (2.0.0), porque cambia un principio. Los documentos externos (ERS, matriz SCD, ADR-011 y `pipeline_cicd.md`) quedan desactualizados en este punto; este registro prevalece.

---

## ADR-012. Plantilla de servicio: paquete base, API publicada y plugins de convención

- **Estado:** Aceptada · **Fecha:** 2026-10-11 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H01 (`specs/001-repo-plantilla-ci/research.md` §10 a §13)
- **Modifica a:** ADR-011 punto 2 (dos plugins de convención en `buildSrc`)
- **Relacionadas:** ADR-006, ADR-008, ADR-009, D-32; principios I, V y XI

**Contexto.** ADR-011 fija dos plugins de convención, `mdd.java-conventions` y `mdd.servicio-central`. Al planificar B00-H01 hicieron falta reglas de arquitectura compartidas y una forma de publicar la API de un servicio dentro de su proceso: Spring Modulith trata como internos los subpaquetes de cada módulo, y las cinco capas son subpaquetes. Con D-32, `mdd.servicio-central` deja de tener sentido.

**Decisión.**
1. **Paquete base `ec.mdd`.** Cada servicio usa `ec.mdd.<servicio>`, sin número ni guiones (`ec.mdd.normativa`, `ec.mdd.validacionocs`). La clase de arranque de cada proceso vive en `ec.mdd`. Las rutas son `backend/servicios/<servicio>` y `backend/apps/<proceso>`.
2. **API publicada en el proceso.** Es el paquete `puertos.entrada` de cada servicio, marcado con `@NamedInterface("api")`. Todo lo demás es interno, y `ApplicationModules.verify()` lo hace cumplir.
3. **Reglas compartidas.** El subproyecto `plataforma:arquitectura` contiene las reglas ArchUnit de las cinco capas. No es un servicio, no tiene contrato OpenAPI y solo se usa en las pruebas.
4. **Plugins de convención.** Son tres: `mdd.java-conventions` (todos), `mdd.servicio` (los 12 servicios) y `mdd.aplicacion` (los 4 procesos). Se elimina `mdd.servicio-central` (D-32).
5. **Esqueletos.** Hay un esqueleto de servicio y otro de proceso en `backend/plantillas/`. Se copian cuando una historia crea un servicio o un proceso; no forman parte del build.

**Por qué.** Un servicio nuevo recibe las reglas, la cobertura, Spotless y SpotBugs con solo aplicar su plugin, sin copiar configuración (FR-002, SC-006). El puerto de entrada es por definición «lo que ofrece el servicio» (principio I). `ec.mdd` no revela la institución.

**Alternativas.** Un paquete `api` como sexta capa; copiar las reglas en cada servicio; un servicio de ejemplo compilado; un generador de andamiaje; el dominio invertido de la institución como paquete.

**Consecuencias.** Los eventos de dominio que se escuchen dentro del mismo proceso necesitarán su propio `@NamedInterface` cuando una historia los pida. Un servicio de soporte que otro servicio del mismo proceso necesite llamar tendrá que declarar su `puertos.entrada`.

---

## D-33. google-java-format (estilo AOSP) en lugar de palantir-java-format

- **Estado:** Aceptada · **Fecha:** 2026-10-11 · **Decidido por:** autor de la tesis
- **Origen:** comprobación de la sección 8 de la constitución en B00-H01 (`specs/001-repo-plantilla-ci/evidencia.md`, fila `palantir-java25`)
- **Modifica a:** constitución §8 (versión 2.0.1); ADR-011 y `pipeline_cicd.md`, que nombraban palantir-java-format en Spotless

**Decisión.** Spotless formatea el código Java con **google-java-format 1.36.1 en estilo AOSP**: sangría de 4 espacios y líneas de 100 caracteres. La versión queda fijada en `mdd.java-conventions`.

**Por qué.**
- palantir-java-format 2.102.0 no soporta dos construcciones de Java 25: la importación de módulos (JEP 511) y los archivos fuente compactos (JEP 512). Son los issues abiertos [#1506](https://github.com/palantir/palantir-java-format/issues/1506) y [#1701](https://github.com/palantir/palantir-java-format/issues/1701).
- google-java-format usa el analizador de javac y soporta toda la sintaxis de Java 25.
- Cambiar ahora, con muy poco código, cuesta mucho menos que reformatear los 12 servicios más adelante.

**Detalle técnico.** Se usa la 1.36.1 y no la 1.37.0, la última disponible, porque Spotless 8.10.4 trae por defecto la 1.36.1 y falla con la 1.37.0 (`InvocationTargetException` en todos los archivos). Usada directamente desde la línea de comandos, la 1.37.0 sí funciona con Java 25. Cuando Dependabot proponga una versión nueva de Spotless, se revisa si ya acepta la 1.37 o una posterior.

**Alternativas.** Mantener palantir y prohibir esas dos construcciones (la CI ya las rechazaba); usar google-java-format con el estilo de Google por defecto (sangría de 2 espacios).

**Consecuencias.** El código existente se reformateó una vez (6 archivos de `plataforma:arquitectura` y los esqueletos de `backend/plantillas/`). Las líneas pasan de un máximo de 120 a 100 caracteres. Los esqueletos se formatearon con el mismo Spotless que usa la CI; el JAR de la línea de comandos en modo `--aosp` agrupa los `import` de otra forma (agrega una línea en blanco entre grupos).

---

## D-34. Medición de R-19 en dos pasos

- **Estado:** Aceptada · **Fecha:** 2026-10-12 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de B00-H02 (`specs/002-compose-cuatro-procesos/spec.md`)
- **Modifica a:** issue #19 (escenario «Cabe en la memoria de la VM») e issue #20, B00-H03 (recibe el escenario de la medición después de iniciar sesión)

**Decisión.** B00-H02 mide la memoria con `docker stats` con todo levantado y sano, después de un calentamiento que llama a la salud de cada proceso. La medición «después de iniciar sesión» pasa a B00-H03, que es la historia que crea el inicio de sesión.

**Por qué.** El escenario original de B00-H02 pedía medir después de iniciar sesión, pero el inicio de sesión llega con B00-H03, que depende de B00-H02. Así R-19 se conoce desde la ola 0 y se vuelve a medir con una sesión real.

**Alternativas.** Medir solo en reposo, sin repetir; dejar la medición pendiente hasta B00-H03 (B00-H02 no podría cerrarse).

**Consecuencias.** Los issues #19 y #20 se editaron el 2026-10-12. La evidencia de R-19 tiene dos mediciones.

---

## D-35. B00-H02 crea los 12 servicios vacíos

- **Estado:** Aceptada · **Fecha:** 2026-10-12 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q2 de la especificación de B00-H02
- **Modifica a:** ADR-012 (decía que los servicios llegan con sus historias) y el alcance del issue #19

**Decisión.** B00-H02 crea los 12 servicios desde `backend/plantillas/servicio`, sin lógica de negocio. Cada uno tiene su esquema en PostgreSQL y una primera migración de Flyway mínima, sin tablas de negocio. Los 4 procesos los ensamblan según ADR-006. Las tablas y la lógica de cada servicio llegan con sus historias.

**Por qué.** El escenario «Un esquema por servicio» necesita servicios que apliquen migraciones, y la medición de R-19 es más realista si cada proceso carga sus módulos. Sin servicios, los procesos arrancarían vacíos.

**Alternativas.** Demostrar la regla con un servicio de prueba y dejar los procesos vacíos; pasar el escenario de esquemas a la primera historia con datos (F04-H01).

**Consecuencias.** La primera historia de cada servicio parte de un servicio ya creado y ensamblado en su proceso, en lugar de copiar la plantilla.

---

## ADR-013. Persistencia por servicio y construcción de imágenes desde el código

- **Estado:** Aceptada · **Fecha:** 2026-10-12 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H02 (`specs/002-compose-cuatro-procesos/research.md` §1, §3 y §4)
- **Modifica a:** `deploy/docker/java.Dockerfile` y el `cd.yml` pendiente de B00-H08, que suponían un JAR compilado antes de construir la imagen
- **Relacionadas:** ADR-006, ADR-012, D-35; principios V, IX y XI; constitución §3

**Contexto.** B00-H02 levanta el perfil consolidado con un solo `docker compose up` desde un clon limpio, y crea los 12 servicios con su esquema (D-35). Esto obliga a fijar cómo migra cada servicio, con qué permisos se conecta cada proceso y cómo se construyen las imágenes, y esas tres cosas afectan a todas las features que tengan datos y al despliegue.

**Decisión.**
1. **Un Flyway por servicio.** Cada servicio tiene en su capa de infraestructura una configuración `<Servicio>FlywayConfig`, con un bean `Flyway` limitado a su esquema (`schemas=<servicio>`) y a su carpeta `db/migration/<servicio>`, que migra al arrancar el proceso. El nombre de la clase es único en el proyecto.
2. **Un rol de base por proceso.** Hay una base `mdd`, un rol por proceso (identidad, datos, distributivo y salida) y 12 esquemas, cada uno a nombre del rol de su proceso. Cada proceso usa un solo `DataSource` con su rol. Un proceso no puede tocar los esquemas de otro; dentro de un proceso, el aislamiento entre servicios lo verifica la prueba de integración de cada servicio, `<Servicio>EsquemaIntegrationTest`.
3. **Imágenes construidas desde el código.** `java.Dockerfile` compila el módulo en una etapa con JDK 25 y una caché de Gradle compartida, y la imagen final usa el JRE 25. B00-H08 construye con la misma imagen o reutiliza su etapa de extracción.

**Por qué.** Cumple el principio V a nivel de base sin un `DataSource` por servicio (12 *pools* de conexiones irían contra R-19) y con el mínimo privilegio del principio IX. Mantiene la configuración explícita y corta (principio XI). Permite el «un solo comando» de RNF-POR-01.

**Alternativas.** Un rol único para todo; un rol y un `DataSource` por servicio; un Flyway por proceso con varios esquemas; compilar los JAR antes de `docker compose up`.

**Consecuencias.** Las historias que agreguen tablas escriben `V2__…` y siguientes en la carpeta de su servicio. B00-H08 adapta `cd.yml` a la nueva etapa de compilación.

---

## D-36. El despliegue pasa a un servidor o PC de 4 núcleos y 8 GiB de RAM

- **Estado:** Aceptada · **Fecha:** 2026-10-12 · **Decidido por:** autor de la tesis
- **Origen:** análisis de B00-H02 (`/speckit-analyze`, hallazgo I2: la especificación decía «4 GB» y los contratos «4 GiB»). Al revisarlo, el autor decidió duplicar las limitaciones del hardware de despliegue.
- **Modifica a:** constitución, principio V, §3 (Infraestructura y Memoria) y §8 (versión 2.1.0); RNF-POR-02 y R-19 de la ERS; ADR-006 y ADR-008 (tamaño de la VM); issue #19 (historia y escenario de memoria); issue #20 (escenario de memoria de B00-H03); especificación, plan y tareas de B00-H02

**Decisión.**
1. El perfil consolidado se despliega en un **servidor o PC de 4 núcleos y 8 GiB de RAM**, en lugar de una VM de 2 vCPU y 4 GB. La demostración usa un equipo del mismo tamaño.
2. **R-19:** el perfil consolidado debe consumir menos de 8 GiB después del calentamiento (D-34). La alerta pasa de 3,5 GiB a **7 GiB**. Se mide en GiB porque es la unidad de `docker stats`.
3. **Los límites por contenedor no cambian:** PostgreSQL y cada proceso, 512 MiB; el gateway, 384 MiB. En total son 2 944 MiB. El resto de la memoria queda para el sistema operativo y para lo que llegue en las olas siguientes. Si una medición lo pide, los límites se suben sin una decisión nueva, mientras el total quede por debajo del umbral de R-19.
4. **Se mantienen los 4 procesos de ADR-006:** el principio V pide no distribuir sin una razón técnica, y con 12 JVM la medición de R-19 tendría mucho menos margen.

**Por qué.** Lo decidió el autor: el equipo de despliegue tendrá 8 GB de RAM y 4 núcleos.

**Alternativas.** Mantener 4 GB y medir en GiB (propuesta del análisis); mantener 4 GB con el umbral más estricto de 4 000 MB; duplicar también los límites por contenedor (se aplicó un momento y se revirtió al aclarar el autor que se refería al equipo).

**Consecuencias.**
- La constitución pasa de 2.0.1 a 2.1.0. Se sube la versión menor porque cambia una restricción de la sección 3: no es una aclaración, aunque no cambie la regla de ningún principio.
- La alternativa de R-19 (Nginx en lugar de Spring Cloud Gateway) queda para un consumo de 8 GiB o más.
- La ERS (RNF-POR-02, R-19), ADR-006 y ADR-008, fuera del repositorio, quedan desactualizados en este punto; este registro prevalece.
- El runner estándar de GitHub Actions de un repositorio privado tiene menos RAM que el equipo de despliegue. La medición de referencia sigue siendo válida mientras el consumo quede por debajo de la RAM del runner.
- El issue #19 se editó el 2026-10-12. El issue #20 se editó el 2026-10-13.

---

## D-37. B00-H03 incluye un inicio de sesión mínimo para usuarios de prueba

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de B00-H03 (`specs/003-autenticacion-jwt/spec.md`)
- **Modifica a:** alcance del issue #20 (B00-H03) y del issue #43 (F05-H01, Iniciar sesión)

**Decisión.** Usuarios expone en B00-H03 un inicio de sesión mínimo: recibe usuario y contraseña de un usuario de prueba ficticio, con la contraseña guardada con Argon2id, y devuelve el token JWT firmado con RS256. La pantalla de inicio de sesión, la redirección, la gestión de usuarios y los mensajes para el usuario final siguen en F05-H01.

**Por qué.** La historia dice que el token lo «emite Usuarios» y su escenario parte de «un usuario de prueba que inició sesión»; D-34 pide medir R-19 después de un inicio de sesión real. F05-H01 depende de B00-H03 y es de la ola 1.

**Alternativas.** Generar tokens solo en las pruebas, con una llave de prueba (Usuarios no emitiría nada y la medición no tendría inicio de sesión); adelantar todo F05-H01 a la ola 0.

**Consecuencias.** F05-H01 parte de un inicio de sesión que ya emite tokens y agrega la pantalla, los usuarios reales de la demo y los mensajes.

---

## D-38. El 401 de B00-H03 usa el modelo de error del principio XIII antes de B00-H04

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q2 de la especificación de B00-H03
- **Modifica a:** alcance del issue #20 (B00-H03) y del issue #21 (B00-H04, que recibe los códigos ya creados)

**Decisión.** B00-H03 responde los 401 con el formato del principio XIII (`titulo`, `descripcion` y `codigo`) y registra los primeros códigos del catálogo, como el de «sin sesión o token inválido». B00-H04 arma después el catálogo completo y el `@RestControllerAdvice` de cada aplicación, y absorbe esos códigos sin cambiarlos.

**Por qué.** El escenario «Petición sin token» pide el modelo de error común, que ya está fijado en la constitución. El 401 lo produce la capa de seguridad antes de llegar a un controlador, así que no depende del advice. Se mantiene el orden de las historias de la ola 0.

**Alternativas.** Hacer primero B00-H04 y que B00-H03 dependa de ella; un formato provisional que B00-H04 corrija (va contra el escenario).

**Consecuencias.** Los códigos son estables desde B00-H03: B00-H04 no puede renombrarlos.

---

## D-39. «Sesión actual» en un servicio de cada proceso para la prueba de punta a punta

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q3 de la especificación de B00-H03
- **Modifica a:** alcance del issue #20 (B00-H03)

**Decisión.** Un servicio de cada uno de los 4 procesos ofrece la consulta «sesión actual», que solo responde a peticiones autenticadas y devuelve el usuario y los roles obtenidos del token. Cada una tiene su contrato OpenAPI mínimo, escrito antes de implementarla (principio IV). En identidad, el servicio es Usuarios; el plan elige el de datos, distributivo y salida.

**Por qué.** El escenario «Token válido» pide llamar a «un servicio de cualquier proceso», y los procesos todavía no tienen endpoints de negocio. Así la prueba recorre el API Gateway y los 4 procesos.

**Alternativas.** Solo Usuarios con endpoint y pruebas internas en los demás procesos; un endpoint técnico sin contrato (va contra el principio IV).

**Consecuencias.** Hay 4 contratos pequeños desde la ola 0. Las historias de cada servicio pueden reutilizar o retirar su «sesión actual».

---

## ADR-014. Autenticación con JWT RS256 emitido por Usuarios

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H03 (`specs/003-autenticacion-jwt/research.md` §1 a §6)
- **Modifica a:** ADR-008, que fija JWT RS256 y Argon2id sin el detalle de llaves y validación
- **Relacionadas:** D-37, D-38, D-39; principios V, IX, XI y XIII; constitución §3

**Contexto.** Todas las historias con endpoints parten de un usuario autenticado. Hay que fijar qué lleva el token, quién lo firma, cómo validan el API Gateway y los procesos, y cómo se responde cuando falla, de forma que sirva igual en local, en la CI y en el VPS.

**Decisión.**
1. **Token:** JWT RS256 con `iss` (`mdd-usuarios`), `sub` (nombre de usuario), `roles`, `iat` y `exp` (30 min por defecto), y `kid` en el encabezado.
2. **Llaves:** solo Usuarios tiene la llave privada (RSA de 2048 bits). Viene de un archivo PEM configurado (`mdd.usuarios.llave-privada`) o, si no hay, es efímera y se genera al arrancar. La pública se publica como JWKS en `GET /api/usuarios/jwks`.
3. **Doble validación:** el API Gateway valida toda `/api/**` y reenvía el token; cada proceso lo vuelve a validar (solo RS256, firma por `kid`, emisor y vencimiento) con el JWKS en caché.
4. **401 uniforme:** estado, `WWW-Authenticate: Bearer` sin detalles y el cuerpo del principio XIII con `SEGURIDAD_NO_AUTENTICADO`, idénticos para todas las causas. La causa solo va al registro, en DEBUG y sin el token.
5. **`plataforma/seguridad`:** la configuración servlet del servidor de recursos y el 401, compartidos por los 4 procesos; el API Gateway tiene su versión reactiva.

**Por qué.** La llave que firma no sale de un proceso ni entra al repositorio (principio IX), y el «un solo comando» sigue funcionando sin generar archivos. Un proceso no depende del API Gateway para su seguridad, y validar no cuesta una llamada de red por petición. El 401 uniforme cumple el escenario «Token alterado o vencido».

**Alternativas.** HS256 con un secreto compartido; token opaco con introspección; llave pública repartida a mano o par de llaves en volúmenes; configuración copiada en cada proceso.

**Consecuencias.** Con la llave efímera, reiniciar identidad invalida los tokens (en local basta con volver a iniciar sesión). B00-H08 configura la llave persistente del VPS. F05-H01 y F05-H02 construyen sobre el inicio de sesión y los roles del token.

---

## ADR-015. Contratos OpenAPI en `contratos/` y generación por servicio

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H03 (`specs/003-autenticacion-jwt/research.md` §11)
- **Modifica a:** ADR-013 punto 3, que construía las imágenes con `backend/` como contexto
- **Relacionadas:** principios IV, V y XIII; ADR-008, ADR-012; constitución §3

**Contexto.** B00-H03 trae los primeros endpoints. El principio IV pide contratos OpenAPI 3.0.3 en `contratos/` antes del código, interfaces generadas y pruebas de contrato, y eso hay que organizarlo para todas las historias con API y para la SPA.

**Decisión.**
1. **Organización:** `contratos/comun/` (esquema `Error`, catálogo de códigos y piezas de seguridad) y un `contratos/<servicio>/openapi.yaml` por servicio con API, que referencia a `comun/`.
2. **Generación:** el plugin de convención `mdd.contrato` aplica openapi-generator 7.25.0 (generador `spring`, `interfaceOnly`, `useSpringBoot4`, `useJackson3`, sin validación de beans hasta B00-H04). Las interfaces y los modelos van a `ec.mdd.<servicio>.adaptadores.entrada.api`, en `build/generated`, fuera de Spotless, SpotBugs y JaCoCo.
3. **Pruebas de contrato:** el núcleo de openapi-request-validator 3.0.0 (antes swagger-request-validator), con un adaptador propio para MockMvc en `plataforma/pruebas`, un módulo solo para pruebas, porque su módulo MockMvc no funciona con Spring 7.
4. **Imágenes:** el contexto de construcción pasa a la raíz del repositorio, con un `.dockerignore` que solo deja `backend/` y `contratos/`.

**Por qué.** Cumple el principio IV con un contrato por módulo. Cada servicio genera sus propios modelos (principio V), y la SPA de B00-H06 lee los mismos archivos.

**Alternativas.** Controladores sin generación; un solo contrato para todo el sistema; `contratos/` dentro de `backend/`; el módulo MockMvc del validador (incompatible).

**Consecuencias.** Cada historia con API escribe o cambia su `openapi.yaml` antes del código. B00-H04 completa `comun/` (catálogo y validación de entrada) y B00-H08 adapta `cd.yml` al nuevo contexto de construcción.

---

## D-40. El API Gateway responde sus propios errores con el modelo común

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de B00-H04 (`specs/004-modelo-errores/spec.md`)
- **Modifica a:** alcance del issue #21 (B00-H04)

**Decisión.** El API Gateway también responde con el esquema `Error` sus propios errores: ruta inexistente (404), proceso que no responde (503) y fallo técnico (500 con `idIncidente`). Como es WebFlux y no tiene controladores, lo hace con un manejador de errores reactivo y no con un `@RestControllerAdvice`. El 401 por token no cambia (ADR-014).

**Por qué.** La historia pide que «todos los errores lleguen con el mismo formato». Sin esto, la SPA (B00-H06) vería el formato por defecto de Spring Cloud Gateway cuando falla la puerta de entrada, y ese formato incluye la ruta y detalles internos.

**Alternativas.** Dejar el API Gateway para otra historia.

**Consecuencias.** Los procesos detenidos o lentos detrás del API Gateway responden 503 con un código común; los errores entre procesos (502 y 504) se agregan cuando haya llamadas por HTTP entre procesos.

---

## D-41. El escenario «Error reconocido» se demuestra con un error de dominio de prueba y con credenciales inválidas

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q2 de la especificación de B00-H04
- **Modifica a:** alcance del issue #21 (B00-H04)

**Decisión.** Como los servicios todavía no tienen errores de dominio, el escenario se demuestra con un error de dominio de prueba que se registra en un catálogo de prueba y pasa por el mecanismo real de traducción. Además, las credenciales inválidas de Usuarios, que hoy traduce su controlador, pasan al mecanismo común como primer error real (D-38).

**Por qué.** Así no se inventan reglas de negocio, y el mecanismo queda probado de punta a punta con un error real de aplicación. Es el mismo enfoque de B00-H01, que probó las reglas de capas con *fixtures*.

**Alternativas.** Crear el primer error de dominio real en un servicio (sería inventar un requisito).

**Consecuencias.** La primera historia con reglas de negocio registra sus errores de dominio en el catálogo con el mecanismo ya probado.

---

## D-42. El inicio de sesión con datos vacíos responde 400 con detalles

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q3 de la especificación de B00-H04
- **Modifica a:** B00-H03 (`specs/003-autenticacion-jwt/research.md` §5: datos vacíos → 401) y el contrato de Usuarios (agrega la respuesta 400)

**Decisión.** Al activar la validación de entrada, un inicio de sesión con usuario o contraseña vacíos responde 400 con `detalles`, como cualquier otro campo obligatorio vacío. Un usuario inexistente, inactivo o una contraseña incorrecta siguen respondiendo el mismo 401 `USUARIOS_CREDENCIALES_INVALIDAS`.

**Por qué.** Es coherente con el escenario «Error de entrada», y decir que un campo vino vacío no revela qué usuarios existen ni qué dato falló entre usuario y contraseña.

**Alternativas.** Mantener el 401 como excepción a la validación de entrada.

**Consecuencias.** El research de B00-H03 queda modificado en ese punto; las pruebas de contrato de Usuarios cubren el 400.

---

## ADR-016. Traducción de errores con catálogo por servicio

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H04 (`specs/004-modelo-errores/research.md`)
- **Modifica a:** ADR-009, que fija el modelo de errores sin el detalle de cómo se traduce
- **Relacionadas:** D-38, D-40 a D-42, ADR-014, ADR-015; principios I, IV, V, IX y XIII

**Contexto.** El principio XIII fija el esquema `Error`, la clasificación, los estados y lo que nunca se expone. Falta decidir cómo se traduce cada error en las 4 aplicaciones y en el API Gateway sin que el dominio conozca HTTP, y cómo se mantiene el catálogo, para todas las historias con errores de negocio.

**Decisión.**
1. **Un solo `@RestControllerAdvice` por proceso**, en `plataforma:errores`, que extiende `ResponseEntityExceptionHandler` (errores del framework con el modelo común), más una página `/error` propia. No captura las excepciones de seguridad.
2. **Catálogo por servicio:** cada servicio registra sus excepciones de dominio y de aplicación en un `CatalogoDeErrores` de sus adaptadores de entrada (excepción, código, estado, título y descripción). El dominio y la aplicación siguen siendo Java sin HTTP. Un código o una excepción repetidos impiden arrancar.
3. **`contratos/comun/errores.md` es el catálogo normativo.** `VerificadorDeCatalogo` comprueba en las pruebas que cada entrada del código coincide con su fila.
4. **Códigos comunes con el prefijo `COMUN_`** para los errores técnicos, de entrada y del framework.
5. **Error técnico:** 500 `COMUN_ERROR_INTERNO` con un `idIncidente` aleatorio (UUID v4). El registro guarda la traza saneada (sin JWT, `Bearer`, `clave=` ni `password=`) con el mismo `idIncidente`. Una excepción de dominio o aplicación sin registrar se trata como técnica y se avisa en el registro.
6. **Validación de entrada:** la generación de los contratos valida los cuerpos (`useBeanValidation`), y los errores responden 400 `COMUN_SOLICITUD_INVALIDA` con un `detalle` por campo, con descripciones propias en español.
7. **API Gateway:** un `ErrorWebExceptionHandler` propio (404, 405, 503 sin conexión con el proceso, 500 con `idIncidente`). Lo común vive en `plataforma:errores-nucleo`, sin servlet ni WebFlux, que también usan los servicios para registrar su catálogo.

**Por qué.** Cumple la traducción centralizada del principio XIII con un solo punto por aplicación, deja a cada servicio dueño de sus códigos (principio V), y el catálogo documentado no se desalinea del código. Las respuestas no filtran detalles (RNF-SEG-04) y el registro permite diagnosticar sin guardar secretos.

**Alternativas.** Una superclase o anotación de la plataforma en las excepciones del dominio; un advice por servicio; un catálogo YAML leído al arrancar; registrar las excepciones sin sanear; duplicar el saneo en el API Gateway.

**Consecuencias.** Cada historia con errores de negocio agrega su fila en `errores.md`, su entrada en `Errores<Servicio>` y la respuesta en su contrato. F05-H02 agrega el 403 en la seguridad; los errores entre procesos (502 y 504) llegan con la primera llamada HTTP entre servicios.

---

## D-43. Si FirmaEC no acepta la CA de prueba, el spike sigue con el certificado real solo en local

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de B00-S01 (`specs/005-spike-firmaec/spec.md`)
- **Modifica a:** alcance del issue #26 (B00-S01)

**Decisión.** Si FirmaEC no firma con los certificados de la CA de prueba, se registra el hallazgo y los escenarios «Firma incremental» y «Validación» se hacen con el certificado real del autor, solo en su equipo. Al repositorio no entran el certificado real ni los PDF firmados con él; solo el resultado y los datos públicos de la comprobación (bytes comparados, resultado de cada validación).

**Por qué.** La pregunta del *spike* es si la validación de D-23 funciona con lo que FirmaEC escribe de verdad. Sin firmas reales de FirmaEC no hay respuesta. El principio IX prohíbe el certificado real en el repositorio, no usarlo en el equipo del autor.

**Alternativas.** Cerrar el *spike* con el hallazgo; firmar con las librerías en lugar de FirmaEC (no prueba lo que FirmaEC escribe).

**Consecuencias.** Si se usa este camino, la demo necesita otra salida para los certificados (por ejemplo, otra forma de confiar en la CA de prueba), que se registra como ADR al cerrar el *spike*.

---

## D-44. La validación del spike queda como prueba automática del servicio Firma

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q2 de la especificación de B00-S01
- **Modifica a:** alcance del issue #26 (B00-S01)

**Decisión.** La validación con PDFBox y Bouncy Castle es una prueba automática del servicio `firma` (servicio 10), en su suite `test`: no necesita Docker y usa la carpeta que ya permite Gitleaks. La CA de prueba, sus certificados y los PDF firmados con ellos viven en `backend/servicios/firma/src/test/resources/ca-prueba/`. El código de producción del servicio no cambia.

**Por qué.** F14 (ola 3) parte de una prueba que ya funciona con firmas reales de FirmaEC, y la CI la sigue corriendo, sin adelantar el diseño del servicio (contratos, puertos y errores).

**Alternativas.** Código desechable fuera del build; un adaptador de producción adelantado.

**Consecuencias.** Las dependencias de PDFBox y Bouncy Castle entran solo en las pruebas del servicio `firma`.

---

## D-45. El spike B00-S01 dura 2 días de trabajo

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q3 de la especificación de B00-S01
- **Modifica a:** alcance del issue #26 (B00-S01)

**Decisión.** El tiempo fijo del *spike* es de 2 días de trabajo. Al cumplirse, se cierra con lo que se sabe y lo pendiente queda en el resultado.

**Por qué.** Alcanza para la CA, el PDF/A, las dos firmas manuales y la validación, y evita que el *spike* se convierta en desarrollo.

**Alternativas.** 1 día (muy justo si hay que instalar FirmaEC); una semana.

**Consecuencias.** Ninguna sobre otras historias.

---

## D-46. Comprobación de la sección 8: PDFBox y Bouncy Castle validan las firmas de FirmaEC

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** resultado del spike B00-S01 (`specs/005-spike-firmaec/evidencia.md`, issue #26)
- **Modifica a:** constitución, sección 8 (enmienda de parche 2.1.0 → 2.1.1)
- **Relacionadas:** D-23, D-43 a D-45, ADR-007, ADR-017

**Decisión.** La comprobación «PDFBox y Bouncy Castle validan un PDF/A firmado con FirmaEC» queda **confirmada**. D-23 se mantiene sin cambios.

**Por qué.** Con FirmaEC 5.3.0 y el certificado real del autor (BCE), por el camino de D-43, se firmó tres veces de forma incremental el PDF/A-2b de prueba. Un validador de prueba hecho con PDFBox 3.0.8 y Bouncy Castle 1.86 comprobó:
- el prefijo de bytes;
- que hay una firma más en cada revisión y que la revisión anterior queda cerrada;
- la integridad sobre cada ByteRange;
- la cadena hasta la raíz del BCE, tomada de un archivo;
- la vigencia.

Con otra raíz, la cadena se rechaza, y los casos negativos (byte alterado, otra raíz, certificado vencido) se detectan.

**Hallazgos que pasan a F14:**
1. FirmaEC solo firma con certificados de entidades acreditadas que conoce: rechaza la CA de prueba con «Entidad Certificadora no reconocida».
2. FirmaEC usa `adbe.pkcs7.detached`, con un `/Contents` de 16 384 bytes y la cadena completa dentro del CMS.
3. Bouncy Castle 1.86 rechaza el relleno de ceros que queda después del CMS en `/Contents`: hay que leer un solo objeto ASN.1.
4. La integridad se verifica con la llave pública. Si se verifica con el certificado, Bouncy Castle también exige que esté vigente y mezcla las dos comprobaciones.
5. veraPDF necesita JAXB 2.3, y el BOM de Spring Boot 4.1 trae la 4.x.

**Alternativas.** Registrar la comprobación como fallida y cambiar D-23, que no hizo falta.

**Consecuencias.**
- La sección 8 de la constitución marca la fila como confirmada.
- El validador y las pruebas de `ec.mdd.firma.spike` quedan como punto de partida de F14 (D-44).
- Cómo firman la demo y las pruebas lo decide ADR-017.

---

## ADR-017. Firmantes y confianza por entorno: un solo firmante real en las pruebas del autor

- **Estado:** Aceptada · **Fecha:** 2026-10-13 · **Decidido por:** autor de la tesis
- **Origen:** resultado del spike B00-S01 (escenario 1, issue #26)
- **Modifica a:** D-23 y ADR-004 solo en el detalle de su configuración; las reglas no cambian
- **Relacionadas:** D-19, D-23, D-43, D-46, ADR-004, ADR-007; principios VI y IX; constitución, sección 3

**Contexto.**
- FirmaEC rechaza la CA de prueba, así que los firmantes ficticios de la demo no pueden firmar con FirmaEC.
- El autor tiene un solo certificado real, y el flujo pide tres roles de firma (F1, F2 y F3).
- Una prueba automática de punta a punta no puede manejar FirmaEC, que es una aplicación de escritorio.

Hay que poder probar el flujo completo de creación del distributivo sin debilitar la validación de D-23.

**Decisión.**
1. **La validación de D-23 no cambia en ningún entorno:** prefijo de bytes, una sola firma nueva, orden, rol, integridad, vigencia, cadena contra raíces en un archivo e identidad por el CN. No se agrega ningún interruptor para apagarla.
2. **Una misma persona puede ocupar F1, F2 y F3.** Ni D-19, ni D-23, ni la constitución exigen personas distintas. Exigen los roles, el orden y que el CN del certificado coincida con el usuario asignado al rol. En la instalación de pruebas del autor, el árbol de firmas asigna los tres roles al autor, y él firma tres veces con su certificado real con FirmaEC. El spike comprobó que FirmaEC firma tres veces seguidas con el mismo certificado y que la validación acepta las tres firmas.
3. **Esa asignación no se versiona.** El CN real es un dato personal (principio IX), así que los usuarios reales y su asignación a los roles se cargan desde un archivo local fuera del repositorio, como los secretos. En el repositorio solo hay usuarios y certificados ficticios.
4. **La confianza depende del entorno**, a través del archivo de raíces de D-23:
   - en la instalación de pruebas del autor y en la demo con FirmaEC, las raíces de las entidades acreditadas que se usen (por ejemplo, la del BCE);
   - en la CI y en las pruebas automáticas de punta a punta, la CA de prueba (`ca-prueba.crt`). En ese caso firma el código de prueba (`FirmadorDePrueba`) con los certificados ficticios F1, F2 y F3, cuyos CN coinciden con los usuarios de prueba;
   - en producción, las raíces de las entidades acreditadas, y el árbol con las personas reales de cada rol.

**Por qué.** Permite probar a mano el flujo completo con un solo certificado real y deja las pruebas automáticas sin depender de FirmaEC, sin ninguna excepción en la validación: lo que cambia por entorno son datos (principio VI). No guarda datos personales en el repositorio (principio IX).

**Alternativas.**
- Un interruptor que apague la validación del firmante en demo y en pruebas: descartado, porque las pruebas dejarían de cubrir la identidad y el interruptor podría quedar encendido en producción.
- Conseguir tres certificados reales de personas distintas: depende de terceros, y las pruebas automáticas seguirían sin poder manejar FirmaEC.
- Darle a la CA de prueba el nombre de una entidad acreditada: descartado, porque sería suplantar a una organización real.

**Consecuencias.**
- F14 lee el archivo de raíces y el árbol de firmas de la configuración de cada entorno, y carga desde un archivo local no versionado los usuarios reales de la instalación del autor.
- Las pruebas de punta a punta firman con `FirmadorDePrueba` y la CA de prueba.
- La guía de instalación de la demo explica cómo asignar los tres roles al certificado del autor.

---

## D-47. Los eventos persistentes se demuestran con un receptor de prueba en Usuarios

- **Estado:** Aceptada · **Fecha:** 2026-10-14 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de B00-H05
- **Modifica a:** alcance del issue #22 (B00-H05)

**Decisión.** Los escenarios de B00-H05 se demuestran con un evento de prueba y un receptor de prueba en Usuarios, el servicio dueño de la bitácora, declarado en su contrato (principio IV) y con sus eventos recibidos en el esquema de Usuarios. La publicación, la entrega y el reenvío quedan como mecanismo común, y la recepción idempotente como una forma común documentada (ADR-018, punto 4).

**Por qué.** La bitácora (F17-H01) y las notificaciones (F16-H01) son de la ola 3 y tienen sus propias reglas. Así no se inventan requisitos, y el mecanismo queda probado de punta a punta. Es el mismo enfoque de D-41.

**Alternativas.** Un receptor mínimo real de la bitácora (adelanta F17-H01 y su tabla que no se puede borrar); receptores de prueba en Usuarios y en Notificaciones (demuestra lo mismo dos veces).

**Consecuencias.** F17-H01 y F16-H01 agregan sus receptores reales sobre el mecanismo común y pueden retirar el receptor de prueba.

---

## D-48. El evento de prueba se publica con un endpoint de prueba apagado por defecto y un script de punta a punta

- **Estado:** Aceptada · **Fecha:** 2026-10-14 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q2 de la especificación de B00-H05
- **Modifica a:** alcance del issue #22 (B00-H05)

**Decisión.** Un servicio del proceso distributivo ofrece un endpoint de prueba, declarado en su contrato, que publica el evento de prueba en su transacción. Está apagado por defecto y solo se enciende en el entorno de prueba; apagado, responde como una ruta inexistente. Además de las pruebas automáticas, un script en `deploy/` recorre los tres escenarios con los procesos levantados, deteniendo y volviendo a arrancar el proceso de identidad.

**Por qué.** El escenario «Receptor caído» habla de detener el proceso de identidad, y eso se demuestra mejor con los procesos reales, como en `probar_autenticacion.sh` y `probar_errores.sh`. Apagado por defecto, no queda una ruta de prueba abierta en producción. Es el mismo enfoque de D-39.

**Alternativas.** Solo pruebas automáticas que simulan el proceso de identidad (sin demostración con los procesos reales); un endpoint siempre activo protegido por un rol (ruta de prueba abierta en producción).

**Consecuencias.** El plan elige el servicio de distributivo y la forma de encender el endpoint. B00-H08 no lo enciende en el VPS.

---

## D-49. Las entregas entre procesos se autentican con un token de proceso que emite Usuarios

- **Estado:** Aceptada · **Fecha:** 2026-10-14 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q3 de la especificación de B00-H05
- **Modifica a:** ADR-014, que solo emite tokens de usuarios; alcance del issue #22 (B00-H05)

**Decisión.** Las entregas y los reenvíos de eventos ocurren fuera de la petición de un usuario, así que el proceso que entrega se autentica con un token de proceso que emite Usuarios. Cada proceso tiene su credencial, guardada fuera del repositorio. El token tiene un rol que solo permite entregar eventos al receptor y una vida corta. El receptor valida el token como cualquier otro (ADR-014) y su ruta no pasa por el API Gateway.

**Por qué.** Reutiliza la firma RS256 y la validación de ADR-014 sin un segundo mecanismo de autenticación, y respeta el mínimo privilegio (principio IX): un contenedor cualquiera de la red no puede escribir en la bitácora, y un token de proceso no sirve para otras rutas.

**Alternativas.** Una ruta interna sin token que el API Gateway no expone (confía solo en la red de Docker); un secreto compartido en una cabecera (segundo mecanismo de autenticación).

**Consecuencias.** El plan detalla cómo se emite el token de proceso y cómo se guardan las credenciales, con un ADR si cambia ADR-014 más allá de este punto. B00-H08 configura las credenciales en el VPS.

---

## ADR-018. Eventos entre procesos: registro por proceso, sobre común, rutas internas y token de proceso

- **Estado:** Aceptada · **Fecha:** 2026-10-14 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H05 (`specs/006-eventos-persistentes/research.md` §1 a §7)
- **Modifica a:**
  - ADR-014, que solo emite tokens de usuarios: agrega el token de proceso;
  - ADR-009, que fija los fallos entre procesos sin el detalle de cómo se entregan los eventos.
- **Relacionadas:** D-47, D-48, D-49, ADR-006, ADR-013, ADR-016; principios V, IX, X y XIII; constitución §3

**Contexto.**
- La constitución pide que lo que no puede perderse (la bitácora y las notificaciones) se publique como evento en la transacción del servicio.
- Ese evento lo guarda el registro de Spring Modulith, lo entrega un oyente del mismo proceso, una tarea programada lo reenvía si falla, y el receptor lo registra una sola vez por su identificador.
- F16, F17 y cualquier evento futuro van a usar el mismo camino, así que hay que fijar dónde vive el registro, qué viaja, por dónde entra y cómo se autentica una entrega que no tiene un usuario detrás.

**Decisión.**
1. **Registro por proceso.**
   - Usa los módulos `spring-modulith-events-api`, `-events-jdbc` y `-events-jackson`, sin el *starter*.
   - Vive en el esquema `eventos_<proceso>`, con el rol del proceso como dueño. `deploy/postgres/01-esquemas.sh` crea los cuatro.
   - Lo migra el Flyway de `plataforma:eventos`.
   - Las publicaciones completadas se conservan (`completion-mode: update`).
2. **Sobre común.**
   - Un servicio publica un `EventoEntreProcesos` (`idEvento`, `tipo`, `origen`, `momento` y `contenido`) por su puerto de salida.
   - El esquema público está en `contratos/comun/eventos.yaml`.
   - `idEvento` lo genera quien publica, no cambia en los reenvíos y es la clave de idempotencia.
   - El contenido nunca lleva contraseñas ni tokens.
3. **Entrega y reenvío.**
   - Un oyente común (`@ApplicationModuleListener`) entrega por HTTP con plazo de espera. Con 2xx, la publicación queda completada; con cualquier otra cosa, `FAILED`.
   - Una tarea programada reenvía las `FAILED` cada 30 s (configurable), sin máximo de intentos.
   - El monitor de publicaciones atascadas de Spring Modulith pasa a `FAILED` las que quedaron a medias por una caída del emisor.
4. **Recepción idempotente.**
   - Cada servicio receptor tiene `evento_recibido` en su esquema, con `id_evento` como clave primaria.
   - Registra con `INSERT … ON CONFLICT DO NOTHING` en la misma transacción que el efecto del evento.
   - Responde 204 también a un evento repetido. Un tipo sin manejador responde 400 `COMUN_EVENTO_NO_RECONOCIDO`.
5. **Rutas internas.**
   - Las operaciones entre procesos usan `/interno/<servicio>/…`.
   - El API Gateway no las enruta, y su seguridad ya niega todo lo que no es `/api/**`.
6. **Token de proceso.**
   - Usuarios emite, en `POST /interno/usuarios/token-proceso`, un JWT RS256 con la misma llave de ADR-014: `sub` = `proceso:<proceso>`, `roles` = `[PROCESO]` y 5 minutos de vigencia.
   - Lo emite contra la clave de cada proceso, que viene del entorno (`MDD_CLAVE_PROCESO_<PROCESO>`) y se compara en tiempo constante.
   - `plataforma:seguridad` solo admite `PROCESO` en `/interno/**` y lo rechaza (403) en cualquier otra ruta. Un token de usuario en `/interno/**` también responde 403.
   - El emisor guarda el token en memoria. Ante un 401, pide otro y reintenta una sola vez.

**Por qué.**
- Es el mecanismo de la constitución sin colas ni broker (principio X).
- Cada proceso guarda su registro en un esquema propio, como pide ADR-013.
- El receptor es idempotente sin bloqueos.
- El token de proceso reutiliza la firma y la validación de ADR-014 con el mínimo privilegio (principio IX): un contenedor cualquiera de la red no puede escribir en la bitácora, y un token de proceso no sirve para otras rutas.

**Alternativas.**
- El *starter* de Spring Modulith: suma `spring-modulith-core` y ArchUnit en producción.
- El registro en el esquema de un servicio: rompe el principio V.
- Una tabla de salida propia: repite Spring Modulith.
- Reintentos dentro del oyente: no sobreviven a un reinicio.
- Una ruta interna sin token: confía solo en la red.
- Un secreto compartido en una cabecera: es un segundo mecanismo de autenticación.
- OAuth2 *client credentials* con un servidor de autorización: es un servidor nuevo para un solo caso.
- Usuarios técnicos en la tabla de usuarios: mezcla cuentas técnicas con personas.

**Consecuencias.**
- Los volúmenes locales de PostgreSQL se recrean una vez (`docker compose down -v`).
- Cada proceso que publique agrega `plataforma:eventos` y su clave de proceso.
- Cada receptor agrega su tabla `evento_recibido` y su ruta `/interno/<servicio>/eventos`.
- F17-H01 y F16-H01 agregan sus tipos de evento y sus receptores sobre este mecanismo. Pueden retirar el receptor y el evento de prueba (D-47).
- B00-H08 configura las claves de proceso en el VPS y no enciende el endpoint de prueba.
- Las publicaciones completadas crecen sin purga; si hace falta, una historia futura la agrega.

---

## D-50. La SPA base protege las rutas internas

- **Estado:** Aceptada · **Fecha:** 2026-10-15 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de B00-H06
- **Modifica a:** alcance de los issues #23 (B00-H06) y #43 (F05-H01)

**Decisión.** La base de la SPA protege las rutas internas: quien abre una sin sesión, o recibe un 401 durante la navegación, vuelve al inicio de sesión, y después de iniciarla, a la ruta que pidió. F05-H01 comprueba su escenario «Acceso sin sesión» sobre esta protección y agrega lo suyo (usuarios reales y permisos por rol).

**Por qué.** Las pantallas de F01-H01, F03-H01 y las siguientes nacen protegidas, sin que cada historia repita la protección. Es parte de la navegación común que pide la historia.

**Alternativas.** Dejar la protección para F05-H01: las pantallas de las historias anteriores quedarían abiertas hasta entonces.

**Consecuencias.** F05-H01 no construye la redirección; la verifica y agrega los permisos.

---

## D-51. La SPA guarda el token solo en memoria

- **Estado:** Aceptada · **Fecha:** 2026-10-15 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q2 de la especificación de B00-H06
- **Modifica a:** alcance del issue #23 (B00-H06); detalla ADR-014 en el frontend

**Decisión.** La SPA guarda el token del usuario solo en memoria. No lo escribe en `localStorage`, `sessionStorage`, cookies ni en la URL. Al recargar la página, el usuario vuelve a iniciar sesión.

**Por qué.** Es lo que recomienda OWASP para un token *bearer*: no queda en el navegador para un ataque XSS persistente ni para otra pestaña. El token dura 30 minutos (ADR-014), así que volver a iniciar sesión tras una recarga cuesta poco.

**Alternativas.** `sessionStorage` (sobrevive a una recarga, pero un XSS puede leerlo); una cookie `HttpOnly` (cambia el backend y ADR-014, y pide protección CSRF).

**Consecuencias.** Una recarga o una pestaña nueva piden iniciar sesión. Si hace falta renovar el token sin volver a iniciar sesión, lo decide una historia futura.

---

## D-52. La SPA entra al perfil consolidado en B00-H06

- **Estado:** Aceptada · **Fecha:** 2026-10-15 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q3 de la especificación de B00-H06
- **Modifica a:** alcance de los issues #23 (B00-H06) y #25 (B00-H08, que solo publica la imagen)

**Decisión.** La SPA entra a `compose.yaml` como un contenedor más, con Nginx sirviendo la SPA y enviando `/api` al API Gateway en el mismo origen. Queda accesible en local con el mismo comando que levanta el perfil, y su memoria entra en la medición de R-19.

**Por qué.** Así la SPA se prueba de punta a punta con el perfil real desde la ola 0, y B00-H08 solo publica y despliega su imagen, igual que las de los procesos.

**Alternativas.** Construir solo la imagen en la CI y usar el servidor de desarrollo en local, con la SPA en el perfil desde B00-H08.

**Consecuencias.** El perfil pasa a 7 contenedores. El API Gateway sigue siendo el único destino de `/api`; en el VPS, Caddy hace la misma división (`deploy/Caddyfile`).

---

## D-53. Node 24 LTS en la CI y en la imagen; se cierra el PR #73

- **Estado:** Aceptada · **Fecha:** 2026-10-15 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H06 (`specs/007-spa-base/research.md` §12)
- **Modifica a:** el PR #73 de Dependabot (Node 24 → 26 en `deploy/docker/frontend.Dockerfile`) y `.github/dependabot.yml`

**Decisión.** El frontend usa Node 24, la LTS activa, en la CI (`NODE_VERSION`), en `frontend.Dockerfile` y en `frontend/.nvmrc`. El PR #73 se cierra con un comentario. En `.github/dependabot.yml`, el ecosistema `docker` ignora los cambios de versión mayor de `node`; el paso a la próxima LTS se hace a mano, en la CI y en la imagen a la vez.

**Por qué.** Node 26 todavía es «Current», no LTS. La CI y la imagen deben usar la misma versión, y fusionar el #73 dejaría Node 26 en la imagen y Node 24 en la CI. Vite 8, Vitest 5 y React Router 8 funcionan con Node 24.

**Alternativas.** Fusionar el #73 y subir la CI a Node 26 (sale de LTS); dejar el #73 abierto (Dependabot lo seguiría reabriendo).

**Consecuencias.** Las versiones menores y de parche de Node 24 siguen llegando por Dependabot.

---

## ADR-019. Base del frontend: cliente generado, errores, sesión en memoria y mismo origen

- **Estado:** Aceptada · **Fecha:** 2026-10-15 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H06 (`specs/007-spa-base/research.md` §2 a §11)
- **Modifica a:** ADR-008, que fija el stack del frontend sin el detalle de su base
- **Relacionadas:** D-29, D-31, D-50, D-51, D-52, ADR-014, ADR-015, ADR-016; principios IV, VIII, IX y XIII; constitución §3

**Contexto.** Todas las historias con pantallas parten de la misma SPA. Hay que fijar cómo llama a la API, cómo muestra los errores, dónde guarda la sesión, por dónde llega al backend y cómo se prueba la accesibilidad, para que cada pantalla no lo resuelva a su manera.

**Decisión.**
1. **Estructura:** `frontend/` con `src/api` (cliente), `src/sesion`, `src/errores`, `src/navegacion` y `src/pantallas`. Cada historia agrega sus pantallas y sus entradas del menú.
2. **Cliente generado:**
   - los tipos salen de `contratos/<servicio>/openapi.yaml` con openapi-typescript, antes de cada compilación, y no se versionan;
   - el cliente es openapi-fetch con esos tipos, sin código generado;
   - `npm run verificar:ruptura` demuestra en cada pull request que un cambio de contrato rompe la compilación.
3. **Errores:**
   - un solo traductor muestra `titulo` y `descripcion`, los `detalles` junto a su campo y el `idIncidente`, y nunca el `codigo`, el estado HTTP ni texto técnico;
   - sin el esquema `Error`, o sin conexión, usa los textos de `COMUN_ERROR_INTERNO` y `COMUN_SERVICIO_NO_DISPONIBLE` del catálogo.
4. **Sesión:**
   - el token vive solo en memoria y una regla de ESLint prohíbe `localStorage`, `sessionStorage` y `document.cookie`;
   - las rutas internas están protegidas, con vuelta al destino solo si es una ruta interna;
   - un 401 o el vencimiento cierran la sesión.
5. **Mismo origen:** la SPA llama a `/api` en su mismo origen. Nginx (en el perfil) o Caddy (en el VPS) envían `/api` al API Gateway. Nginx agrega una CSP sin `unsafe-inline` en los scripts.
6. **Pruebas:**
   - Vitest con Testing Library (60 % de líneas);
   - Playwright con axe-core en Chromium, con las reglas WCAG 2.1 AA, para las pantallas principales;
   - ESLint con jsx-a11y.

**Por qué.**
- Repite en el frontend lo que ya hace el backend: contrato primero (ADR-015) y errores traducidos en un solo lugar (ADR-016).
- Sigue lo que recomienda OWASP para el token (D-51).
- Con el mismo origen no hace falta CORS.
- axe-core en un navegador real cubre el contraste, que jsdom no calcula.

**Alternativas.**
- openapi-generator `typescript-fetch`, que genera código de runtime.
- Traducir los errores en cada pantalla.
- El token en `sessionStorage` o en una cookie (D-51).
- CORS entre la SPA y el API Gateway.
- axe-core solo en jsdom.

**Consecuencias.**
- Cada historia con pantallas agrega su contrato a `generar:api`, sus rutas protegidas y su prueba de accesibilidad con Playwright.
- F05-H01 construye sobre la sesión y las rutas protegidas (D-50).
- B00-H08 publica la imagen de Nginx y Caddy mantiene la división de `/api`.

---

## D-54. Excepciones de Grype solo temporales, con motivo y vencimiento

- **Estado:** Aceptada · **Fecha:** 2026-10-15 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de B00-H07
- **Modifica a:** principio IX de la constitución (2.1.1 → 2.1.2: la entrega admite la excepción temporal); alcance del issue #24 (B00-H07)

**Decisión.** Si Grype encuentra una vulnerabilidad alta o crítica con versión corregida que todavía no se puede aplicar (por ejemplo, el arreglo exige una versión mayor que rompe el proyecto), se acepta una excepción temporal. Cada excepción es una entrada versionada en la configuración de Grype del repositorio, con el identificador de la vulnerabilidad, el paquete, el motivo y la fecha en que vence, como máximo 30 días después de agregarla. La entrada se agrega en un pull request que la explica. Al vencer, el check `4 · sca` vuelve a fallar por esa vulnerabilidad.

**Por qué.** Sin excepciones, una sola dependencia sin arreglo aplicable bloquearía todas las historias. Sin vencimiento, una excepción quedaría olvidada.

**Alternativas.** Excepción sin vencimiento, revisada al cerrar cada ola; ninguna excepción, con el check fallando hasta corregir la dependencia.

**Consecuencias.** El plan de B00-H07 define dónde viven las excepciones y cómo se comprueba el vencimiento. Renovar una excepción vencida es un pull request nuevo con su motivo.

---

## D-55. El despliegue automático va al PC de demostración del autor, por extracción desde Docker Hub

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** preparación de B00-H08 (issue #25): el crédito de DigitalOcean del GitHub Student Developer Pack, con el que se iba a pagar el VPS, terminó el 31/07/2026
- **Modifica a:** principio IX de la constitución, *Operación*, y la fila «Repositorio y CI/CD» de §3 (2.1.2 → 2.1.3); la fila «Infraestructura» de §3, para aclarar que el equipo de demostración puede usar otra distribución (2.1.3 → 2.1.4, análisis de B00-H08); alcance del issue #25 (B00-H08); `cierre-ola.yml`, que suponía una URL pública

**Decisión.**
1. **Destino.** El despliegue automático va al PC del autor, que hace de equipo de demostración. La constitución ya decía que «la demostración corre en un equipo del autor del mismo tamaño» (§3). El PC tiene más recursos que los 4 núcleos y 8 GiB de D-36, pero los límites de memoria por contenedor (R-19) se mantienen, y el presupuesto de la demostración sigue siendo el de D-36.
2. **Despliegue por extracción.** La CI no entra al equipo. Publica las imágenes en Docker Hub (etapa 5, sin cambios) y un servicio del propio equipo consulta Docker Hub cada pocos minutos; si hay una versión nueva de `main`, corre `deploy/desplegar.sh`, con *healthchecks* y vuelta atrás. El equipo baja las imágenes con un token de solo lectura.
3. **Acceso restringido.** Caddy sigue pidiendo usuario y contraseña antes de mostrar el MDD. El acceso desde fuera de la red del autor es opcional: si hace falta, un túnel de salida (por ejemplo, Cloudflare Tunnel) lo publica por HTTPS sin abrir puertos.
4. **Cierre de ola.** ZAP y k6 dejan de apuntar a una URL pública: corren contra el sistema que levanta el propio runner, como `perfil-consolidado`. El plan de B00-H08 detalla cómo.
5. **Portabilidad.** Nada del despliegue depende del PC: el mismo `compose.demo.yml`, `desplegar.sh` y el servicio de extracción funcionan igual en un VPS o en la VM del IST, si más adelante hay uno.

**Por qué.** Sin el crédito, un VPS de 4 vCPU y 8 GiB cuesta unos 6 a 7 € al mes (Hetzner CX33), y las opciones gratuitas no alcanzan: Oracle Always Free redujo su cupo ARM a 2 OCPU y 12 GB y exige imágenes multiarquitectura, y el crédito de Azure for Students se agota en pocos meses con una VM de ese tamaño. El destino real del sistema es la VM del IST, a la que el pipeline no despliega (§3); el VPS era una comodidad para la demostración. La extracción evita dar a GitHub acceso de red o SSH a un equipo personal.

**Alternativas.** Un VPS de pago (Hetzner CX33): no cambia ninguna decisión, pero tiene un costo mensual. Oracle Always Free: cupo menor que D-36 y arquitectura ARM. Despliegue por SSH desde la CI al PC: obliga a exponer el equipo o a usar un runner propio.

**Consecuencias.**
- La demostración está disponible mientras el PC del autor está encendido.
- El entorno de GitHub del despliegue solo guarda las credenciales de publicación en Docker Hub; no hay llave SSH ni dirección del equipo en GitHub.
- B00-H08 ajusta sus escenarios: «Despliegue sano» y «Vuelta atrás» se cumplen en el PC; «Acceso restringido», con Caddy y, si se usa, con el túnel.
- `cierre-ola.yml` deja de depender de `vars.DOMINIO`.
- El PC del autor usa Fedora con SELinux; el despliegue no debe depender de la distribución, porque la VM del IST usa Ubuntu Server (§3).

---

## D-56. Cada despliegue del equipo de demostración se informa a GitHub Deployments

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de B00-H08 (`specs/009-publicacion-despliegue/spec.md`)
- **Modifica a:** alcance del issue #25 (B00-H08); completa D-55 (la CI ya no ve el resultado del despliegue)

**Decisión.** El servicio de despliegue del equipo de demostración informa cada intento a GitHub como un *deployment* del entorno del despliegue, con el commit, el estado (en curso, sano o fallido) y un resumen (vuelta atrás, error de Docker Hub, etc.). Usa un token de GitHub de grano fino, guardado solo en el equipo, con permiso únicamente sobre los *deployments* de este repositorio. Si GitHub no responde, el despliegue sigue igual y el informe queda en el registro local del equipo.

**Por qué.** Con D-55, el resultado del despliegue nace en el equipo. En la pestaña *Deployments* del repositorio queda, junto a cada commit, la evidencia de que se desplegó solo o de que volvió atrás, que es lo que piden los escenarios «Despliegue sano» y «Vuelta atrás».

**Alternativas.** Solo el registro del equipo (hay que entrar al equipo para saber si falló); el registro del equipo y una notificación de escritorio (sin evidencia en GitHub).

**Consecuencias.** El equipo guarda dos credenciales: Docker Hub de solo lectura y este token. GitHub sigue sin credenciales ni direcciones del equipo (D-55): la conexión siempre sale del equipo.

---

## D-57. El usuario de prueba `autor.prueba` se habilita en el equipo de demostración, con clave propia

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q2 de la especificación de B00-H08 (`specs/009-publicacion-despliegue/spec.md`)
- **Modifica a:** alcance del issue #25 (B00-H08); amplía el uso del usuario de prueba de D-37, que B00-H03 limitó a local y a la CI (`specs/003-autenticacion-jwt/research.md` §8)

**Decisión.** En el equipo de demostración, `autor.prueba` se habilita hasta que F05-H01 traiga los usuarios reales de la demo. Su contraseña se genera en el equipo, nunca es la de `.env.ejemplo` y vive solo ahí, como las demás credenciales del equipo. El usuario sigue detrás del acceso restringido del proxy.

**Por qué.** Sin un usuario, la demostración solo muestra la pantalla de inicio de sesión y no se puede comprobar de punta a punta, ni recorrer la SPA ni escanear la API con un token en el cierre de ola.

**Alternativas.** No habilitarlo hasta F05-H01: la demostración queda en la pantalla de inicio de sesión.

**Consecuencias.** F05-H01 lo deshabilita en el equipo de demostración cuando existan los usuarios reales.

---

## D-58. Los archivos del despliegue viajan en una imagen más, el paquete de despliegue

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** plan de B00-H08 (`specs/009-publicacion-despliegue/research.md` §5)
- **Modifica a:** alcance del issue #25 (B00-H08), que habla de publicar «las 6 imágenes»

**Decisión.** Además de las 6 imágenes de los procesos, el API Gateway y la SPA, cada fusión a `main` publica en el mismo repositorio privado una imagen `FROM scratch` con los archivos del despliegue de ese commit (`compose.demo.yml`, `Caddyfile`, `01-esquemas.sh`, `desplegar.sh`, `probar_humo.sh` y `VERSION`), con la etiqueta `despliegue-<commit>`. La etiqueta móvil `despliegue-main` se mueve al final, cuando las 7 imágenes del commit ya están publicadas, y es lo único que consulta el equipo de demostración.

**Por qué.** Un cambio en el despliegue viaja con las imágenes del mismo commit, y la vuelta atrás también vuelve a los archivos anteriores. El equipo usa la misma credencial de solo lectura de Docker Hub y no necesita acceso al repositorio privado de GitHub (D-55). La imagen no tiene paquetes del sistema, así que no agrega nada que revisar con Grype.

**Alternativas.** Clonar el repositorio en el equipo (necesita un token con lectura de código); instalar los archivos a mano una vez (un cambio de `compose.demo.yml` obligaría a desplegar a mano y la vuelta atrás no volvería a la configuración anterior); un artefacto OCI con ORAS (otra herramienta en el equipo).

**Consecuencias.** El repositorio tiene 7 etiquetas por commit. «Las 6 imágenes» del issue siguen siendo las que se construyen desde el código y Grype revisa.

---

## D-59. Los usuarios de la demo salen de un archivo versionado; sus contraseñas, de cada entorno

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de F05-H01 (`specs/010-iniciar-sesion/spec.md`)
- **Modifica a:** alcance del issue #43 (F05-H01); completa D-37 y D-57

**Decisión.** Los usuarios de la demo (uno por cada rol de la matriz de D-16 y uno con Docente y Coordinador de carrera) se definen en un archivo versionado del repositorio, con su nombre de usuario, su nombre para mostrar y sus roles, **sin contraseñas**. Usuarios los crea al arrancar si no existen. La contraseña de cada uno se fija en cada entorno: en local y en la CI, con valores ficticios documentados; en el equipo de demostración, generadas por `preparar.sh` y guardadas solo ahí. En la base solo queda el hash Argon2id.

**Por qué.** No hay pantalla de gestión de usuarios en esta historia, y un archivo versionado hace la demo repetible en cualquier entorno sin poner contraseñas en el repositorio.

**Alternativas.** Un comando de administración en el equipo (manual y sin registro en el repositorio); una pantalla de administración de usuarios (adelanta trabajo y lleva la historia a tamaño L).

**Consecuencias.** Cambiar los usuarios de la demo es un cambio en el repositorio, revisado en un pull request. La gestión de usuarios desde la SPA, si llega, la hará otra historia.

---

## D-60. F05-H01 incluye RNF-SEG-07: bloqueo tras 5 intentos e inactividad de 30 minutos

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q2 de la especificación de F05-H01
- **Modifica a:** alcance del issue #43 (F05-H01); la vigencia fija de 30 minutos del token de B00-H03 (ADR-014)

**Decisión.** Después de 5 intentos fallidos seguidos con el mismo nombre de usuario, el inicio de sesión con ese nombre queda bloqueado por un tiempo (15 minutos por defecto); los intentos se cuentan por nombre intentado, exista o no, para no revelar qué usuarios existen. La sesión vence tras 30 minutos sin actividad y se renueva mientras el usuario trabaja, con un máximo de 8 horas desde el inicio de sesión. Los tres valores son parámetros.

**Por qué.** RNF-SEG-07 (prioridad *Should*) está en el servicio de Usuarios y encaja con el inicio de sesión. Hoy el token dura 30 minutos fijos, así que un usuario activo sería expulsado en medio de su trabajo.

**Alternativas.** Solo el bloqueo por intentos; dejar RNF-SEG-07 para otra historia.

**Consecuencias.** El plan de F05-H01 decide cómo se renueva la sesión sin guardar el token fuera de la memoria (D-51) y dónde se cuentan los intentos.

---

## D-61. «Tokens y secretos cifrados en reposo» (RNF-SEG-02) se cumple por diseño

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q3 de la especificación de F05-H01
- **Modifica a:** — (interpreta RNF-SEG-02 para el prototipo)

**Decisión.** RNF-SEG-02 se da por cumplido así, con la evidencia de F05-H01: las contraseñas se guardan solo como hash Argon2id; el MDD no guarda tokens (son JWT sin estado y la SPA los tiene solo en memoria, D-51); los secretos del equipo de demostración viven solo en `/opt/mdd`, con permisos de su dueño (0600 y 0400), fuera del repositorio, de GitHub y de las imágenes (D-55, B00-H08). No se agrega cifrado de disco a esos archivos.

**Por qué.** No hay tokens en reposo que cifrar, y para un prototipo en un equipo personal los permisos del sistema de archivos protegen los secretos sin complicar el despliegue.

**Alternativas.** Cifrar `.env` y `configuracion.env` del equipo (por ejemplo, con `systemd-creds`): más seguridad, más complejidad en el despliegue.

**Consecuencias.** Si el MDD llega a guardar tokens o secretos en la base, o se despliega en la VM del IST, se revisa esta decisión.

---

## ADR-020. Sesión por inactividad sin estado: token corto que la SPA renueva mientras hay actividad

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** plan de F05-H01 (`specs/010-iniciar-sesion/research.md` §6), para cumplir D-60
- **Modifica a:** ADR-014 (agrega los claims `nombre` e `inicio` y la operación de renovación)

**Decisión.**
1. El token de sesión dura 30 minutos, como hoy, y lleva dos claims nuevos: `nombre` (nombre para mostrar) e `inicio` (instante del inicio de sesión).
2. Usuarios expone `POST /api/usuarios/sesion/renovacion`: con un token de sesión vigente, emite uno nuevo con el mismo `inicio` y otros 30 minutos, salvo que hayan pasado 8 horas desde `inicio`.
3. La SPA registra la actividad del usuario (navegación, teclado, ratón y peticiones a la API) y renueva el token una vez cuando hubo actividad desde la última renovación y le quedan menos de 20 minutos. Sin actividad, el token vence a los 30 minutos y la SPA cierra la sesión.
4. El token sigue solo en memoria (D-51) y los procesos siguen validando sin estado con el JWKS. `SesionActual` gana `nombre` opcional.

**Por qué.** Cumple «expira por inactividad» (RNF-SEG-07) sin guardar estado de sesión en el servidor ni el token fuera de la memoria, y sin que los procesos consulten a Usuarios en cada petición.

**Alternativas.** *Refresh token* en una cookie `HttpOnly` (rompe D-51 y obliga a protegerse de CSRF); tabla de sesiones con la última actividad (estado en el servidor y una consulta por petición); token largo sin inactividad (no cumple RNF-SEG-07).

**Consecuencias.**
- Un token robado podría renovarse hasta 8 horas: no hay revocación en el prototipo; se anota como limitación.
- Las historias con pantallas no hacen nada: la renovación vive en la base de la SPA.
- Los procesos ignoran los claims nuevos; solo el «sesión actual» de Usuarios devuelve `nombre`.

---

## D-62. Un cambio de permisos vale para una sesión abierta en su próxima renovación

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de F05-H02
- **Modifica a:** ADR-014 (los permisos efectivos viajan con la sesión), en la línea de ADR-020

**Decisión.** Si el administrador cambia los roles de un usuario, o los permisos de un rol, mientras ese usuario tiene la sesión abierta, el cambio vale desde la próxima renovación de su sesión: como máximo 30 minutos después (ADR-020), o al volver a entrar. Los procesos siguen validando sin estado, sin consultar al servicio Roles en cada petición.

**Por qué.** Mantiene el diseño sin estado de ADR-014 y ADR-020 y no acopla los 4 procesos a Roles. Para un prototipo, una demora de hasta 30 minutos en quitar un permiso es aceptable.

**Alternativas.** De inmediato, con una consulta a Roles en cada petición (acopla los procesos y suma latencia); recién al volver a entrar (hasta 8 horas de demora).

**Consecuencias.** La renovación recalcula los permisos y los roles vigentes. Un usuario desactivado ya no renueva (F05-H01). El plan define cómo llegan los permisos a los procesos.

---

## D-63. Los 10 roles de D-16 son fijos: se asignan, pero no se editan ni se borran

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q2 de la especificación de F05-H02
- **Modifica a:** —

**Decisión.** Los 10 roles de la matriz D-16 existen desde el principio, con sus permisos. El administrador los ve y los asigna, pero no puede cambiar sus permisos ni borrarlos. Para otra combinación de permisos, crea un rol nuevo, que sí puede editar y, si no está asignado, borrar.

**Por qué.** La matriz del ERS y el sistema nunca se separan sin una decisión registrada.

**Alternativas.** Roles de D-16 editables, pero no borrables; o editables y borrables como cualquier otro.

**Consecuencias.** Cambiar la matriz D-16 exige una decisión nueva y un cambio en el sistema, no un ajuste en la pantalla.

---

## D-64. F05-H02 marca qué permisos son «solo lo propio»; el filtro lo aplica cada historia con esos datos

- **Estado:** Aceptada · **Fecha:** 2026-10-17 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q3 de la especificación de F05-H02
- **Modifica a:** —

**Decisión.** Cada permiso tiene un alcance: **todo** o **solo lo propio** (su carrera, unidad o persona, D-16). F05-H02 registra y muestra ese alcance, pero no filtra datos, porque todavía no existen carreras, unidades ni docentes. Cada historia que trae esos datos (F03 y siguientes) aplica el filtro de «lo propio» a sus operaciones.

**Por qué.** El alcance queda en el modelo desde el principio, sin inventar datos que todavía no existen.

**Alternativas.** Ignorar el alcance hasta que lleguen los datos: más simple hoy, pero obliga a cambiar el modelo después.

**Consecuencias.** Las historias de F03 en adelante deben probar que un permiso «solo lo propio» no deja ver ni cambiar lo de otra carrera, unidad o persona.

---

## D-65. La matriz D-16 en permisos: 16 funcionalidades y los permisos de los 10 roles

- **Estado:** Aceptada · **Fecha:** 2026-10-18 · **Decidido por:** autor de la tesis
- **Origen:** plan de F05-H02 (`specs/011-roles-permisos/research.md` §6 y `data-model.md`, «Matriz D-16»)
- **Modifica a:** — (interpreta D-16)

**Decisión.** La matriz D-16 del ERS, escrita en prosa, se traduce a 16 funcionalidades (Usuarios y roles, Parámetros y normativa, Catálogos y datos maestros, Flujo y árbol de firmas, Bitácora, Cargas, Docentes, Oferta y propuesta, Proyectos, Consolidación, Distributivo, Reportes, Votación del OCS, Resolución del OCS, Publicación y Mi distributivo). Cada una admite algunos de los tipos lectura, escritura, aprobación y firma. Los permisos de los 10 roles son los de la tabla «Matriz D-16» de `data-model.md`, con la celda del ERS que origina cada uno.

**Por qué.** Sin una traducción explícita, cada historia interpretaría la matriz a su manera, y SC-002 no se podría comprobar.

**Alternativas.** Funcionalidades más finas, una por pantalla: más permisos que mantener y una matriz que el autor no podría revisar de un vistazo. Más gruesas, una por módulo: no distinguen, por ejemplo, la oferta de la consolidación.

**Consecuencias.** Cambiar un permiso de un rol de D-16 exige revisar esta decisión y escribir una migración nueva (D-63). Las historias siguientes agregan funcionalidades con su propia migración.

---

## ADR-021. Permisos efectivos en el token y cada operación declara su permiso en el contrato

- **Estado:** Aceptada · **Fecha:** 2026-10-18 · **Decidido por:** autor de la tesis
- **Origen:** plan de F05-H02 (`specs/011-roles-permisos/research.md` §1 a §5), para cumplir RNF-SEG-03 y D-62
- **Modifica a:** ADR-014 (claim `permisos`; los roles salen de Roles), ADR-015 (extensión `x-mdd-permiso`), ADR-016 (403 con cuerpo)

**Decisión.**
1. Roles es dueño de los roles, sus permisos y las asignaciones de roles. Usuarios deja de guardar roles, aunque `usuario_rol` se conserva para poder volver a una versión anterior.
2. Al iniciar sesión y al renovar, Usuarios pide a Roles los roles y permisos efectivos, por su interfaz publicada dentro del proceso, y los pone en el token: `roles` y `permisos` (`FUNCIONALIDAD:TIPO[:PROPIO]`).
3. Cada proceso convierte los permisos en autoridades `PERMISO_FUNCIONALIDAD:TIPO`. Cada operación protegida declara `x-mdd-permiso` en su contrato y `@PreAuthorize` en su controlador. `VerificadorDePermisos` (`plataforma:pruebas`) comprueba, operación por operación, que sin ese permiso se recibe 403.
4. El 403 es `SEGURIDAD_ACCESO_NO_AUTORIZADO`, con el modelo de errores común, en los 4 procesos y en el API Gateway.

**Por qué.** La validación sigue sin estado (ADR-014, ADR-020), el permiso queda en el contrato, que es la fuente de verdad, y una prueba impide que el contrato y el código se separen.

**Alternativas.** Consultar a Roles en cada petición (acopla los procesos); reglas por ruta en la cadena de filtros (se separan del contrato); un servidor de autorización externo (desproporcionado para el prototipo).

**Consecuencias.**
- Un cambio de permisos tarda hasta 30 minutos en valer (D-62).
- El token crece unos 500 bytes en el peor caso.
- Cada historia nueva declara el permiso de sus operaciones y su prueba de autorización viene sola.

---

## Anexo A. Decisiones anteriores (D-01 a D-27)

Copia de la tabla de la ERS v2.1, sección 8.6, al 2026-10-11. El registro original es `lean_inception/Matriz_decisiones_SCD_MDD.xlsx`; las de arquitectura, integración y flujo tienen además un ADR (anexo B).

| ID | Tema | Decisión | Registro |
|---|---|---|---|
| D-01 | Alcance del prototipo | Ciclo completo con flujo y árbol de firmas configurables por pantalla; reportería básica. Must pasa de 48 a 43 (más RF-37 mixto) y 14 RF quedan W | Matriz, ADR-005 (reemplazada por ADR-007) |
| D-02 | Capacidad de la nocturna | Nueva RN-26 y ventanas como parámetro | Matriz |
| D-03 | Despliegue de los 12 servicios | Dos perfiles de Docker Compose y medición con k6 (reemplazada por D-18) | ADR-001 |
| D-04 | CSV para SIGA | Layout propio con convenciones SENESCYT y mapeo configurable | ADR-002 |
| D-05 | Mallas | Desarrollo de Software como carrera de referencia | Matriz |
| D-06 | Nómina | 47 docentes más escenarios ±15 % | Matriz |
| D-07 | Orgánico | 21 gestiones de POL y estructura de los datos de prueba | Matriz |
| D-08 | Comisiones | Fuera de alcance, en «No hace» | Matriz |
| D-09 | Ventanas de jornada | Las actuales, como parámetro | Matriz |
| D-10 | 30 h (C-02) | No es dedicación: es la condición de cuidador sustituto | Matriz |
| D-11 | Medio tiempo (C-03) | 12 + 8 como parámetro | Matriz |
| D-12 | Institución (C-18) | IST público SENESCYT Tipo 2 como referencia | Matriz |
| D-13 | Coordinador académico (C-22) | Rol «Responsable de consolidación» | ADR-003 |
| D-14 | Firmantes (V-07) | Árbol de 9.1 definitivo y configurable; Quipux solo remite | ADR-004 |
| D-15 | Métricas (V-08) | Medir y fijar la meta con lo medido | Matriz |
| D-16 | Permisos (V-10) | Matriz rol × permiso de la sección 3 | Matriz |
| D-17 | Servicio Dashboard | Versión mínima: estado del periodo | Matriz |
| D-18 | Ajuste al plazo de 5 meses | Solo el perfil consolidado: 12 módulos en 4 procesos | ADR-006 |
| D-19 | Recorte para una sola persona | Configuración del flujo y firmas en archivo, firma con certificado solo en F1–F3, validación sin sello de tiempo, una propuesta por asignatura, franjas en Should, un escenario de k6 | ADR-007 |
| D-20 | Stack de desarrollo | Java 21 y Spring Boot (Maven multimódulo: 12 módulos en 4 aplicaciones, Spring Modulith y ArchUnit), React con TypeScript, contratos OpenAPI 3.0.3. Modificada por D-27. | ADR-008 |
| D-21 | Trazabilidad de la implementación | GitLab: issues como historias, milestones como olas, etiquetas por RF y merge requests con GitLab CI. Reemplazada por D-24 | Matriz |
| D-22 | Metodología de desarrollo | Kanban personal con prácticas XP y SDD, cadencia semanal y olas como hitos (`sdd/metodologia_desarrollo.md`) | Matriz |
| D-23 | Validación de la firma subida (Día 3 del Lean Inception) | Validación básica: prefijo de bytes y una firma nueva, integridad, vigencia y orden; confianza contra raíces en archivo; identidad por CN | Matriz |
| D-24 | Trazabilidad de la implementación (reemplaza a D-21) | GitHub: GitHub Projects con features como issues épicos e historias como sub-issues, milestones como olas, pull requests y GitHub Actions | Matriz |
| D-25 | Estándares de ingeniería backend | 12 microservicios desplegados en los 4 procesos de ADR-006, cinco capas, modelo de errores propio (titulo, descripcion y codigo), eventos persistentes con reintento entre procesos, cada transacción dentro de un servicio y JavaDoc en español | ADR-009 |
| D-26 | Cálculo del puntaje de afinidad | En el servicio 5 (Generación), con la ficha de Docentes y los pesos de Normativa; Docentes conserva la ficha académica | ADR-010 |
| D-27 | Plataforma y pipeline de DevSecOps | Java 25, Spring Boot 4.1.1 y Gradle con Groovy DSL. Pipeline de seis etapas: lint (Spotless, SpotBugs con FindSecBugs), pruebas (Mockito, JaCoCo 60 % por módulo y 80 % en el dominio central), Gitleaks, SCA (CycloneDX y Grype), publicación en Docker Hub privado y despliegue en un VPS de demostración. ZAP y k6 al cerrar cada ola. | ADR-011 |

**Cambios posteriores a esta tabla:**
- D-20 quedó modificada por D-25 (cinco capas y estándares de backend) y por D-27 (Java 25, Spring Boot 4.1.1 y Gradle).
- D-21 quedó reemplazada por D-24.
- D-27 quedó modificada por D-28 (JUnit Jupiter 6) y por D-32 (cobertura única del 60 %).

## Anexo B. ADR anteriores (ADR-001 a ADR-011)

Estado al 2026-10-11. El texto completo está en `lean_inception/adr/`.

| ADR | Título | Estado |
|---|---|---|
| ADR-001 | Despliegue de los 12 servicios en dos perfiles de Docker Compose | Reemplazada por ADR-006 |
| ADR-002 | Layout propio del CSV para SIGA con mapeo configurable | Aceptada |
| ADR-003 | Rol «Responsable de consolidación» designado por el Vicerrectorado | Aceptada |
| ADR-004 | Árbol de firmas definitivo del prototipo y Quipux como canal de remisión | Aceptada, modificada por ADR-007 |
| ADR-005 | Flujo de estados configurable por pantalla, con esqueleto fijo | Reemplazada por ADR-007 |
| ADR-006 | Solo el perfil consolidado para el prototipo (12 módulos en 4 procesos) | Aceptada |
| ADR-007 | Recorte del prototipo para una sola persona: configuración en archivo y firma acotada | Aceptada |
| ADR-008 | Stack de desarrollo: Java con Spring Boot en el backend y React en el frontend | Aceptada, modificada por ADR-009, ADR-011 y D-28 |
| ADR-009 | Estándares de ingeniería backend: microservicios en el perfil consolidado, cinco capas, errores y fallos entre procesos | Aceptada |
| ADR-010 | El puntaje de afinidad se calcula en el servicio de Generación (contexto Distributivo) | Aceptada |
| ADR-011 | Plataforma Java 25 con Spring Boot 4.1.1 y Gradle, y pipeline de DevSecOps | Aceptada, modificada por ADR-012 (punto 2), D-28, D-32 (punto 3), D-33 (formateador de Spotless) y ADR-013 (construcción de imágenes) |

---

## D-66. El Vicerrector académico lee «Parámetros y normativa»

- **Estado:** Aceptada · **Fecha:** 2026-10-18 · **Decidido por:** autor de la tesis (propuesta en el plan de F04-H01)
- **Origen:** aclaración de la especificación de F04-H01 (`specs/012-politica-normativa/spec.md`, Clarifications) y `research.md` §6
- **Modifica a:** D-65 (fila del Vicerrector académico en la matriz D-16)

**Decisión.** El rol Vicerrector académico (`VICERRECTOR`) gana el permiso `PARAMETROS:LECTURA` con alcance todo. La escritura de «Parámetros y normativa» sigue solo en el Administrador del sistema. Se aplica con la migración `V4__vicerrector_lee_normativa.sql` de Roles, y `MatrizD16IntegrationTest` actualiza su fila esperada.

**Por qué.** La historia F04-H01 la pide el Vicerrector académico, y es él quien abre el periodo y elige su versión de normativa (F02-H01). D-16 le da «todo el distributivo», y las reglas que lo gobiernan son parte de leerlo. Sin este permiso, no vería la normativa que elige.

**Alternativas.** Dejar la normativa solo para el Administrador (el Vicerrector elegiría a ciegas la versión de su periodo); abrirla a todos los usuarios con sesión (contradice el mínimo privilegio de D-16).

**Consecuencias.** La fila del Vicerrector en la matriz queda con lectura de `DISTRIBUTIVO`, `REPORTES`, `BITACORA` y `PARAMETROS`. El permiso llega al token de una sesión abierta en su próxima renovación (D-62). Documentos a poner al día: `specs/012-politica-normativa/data-model.md` (ya lo dice) y la prueba de la matriz.

---

## D-67. El Vicerrector académico escribe «Parámetros y normativa»

- **Estado:** Aceptada · **Fecha:** 2026-10-18 · **Decidido por:** autor de la tesis (propuesta en el plan de F04-H02)
- **Origen:** aclaración de la especificación de F04-H02 (`specs/013-version-normativa-nueva/spec.md`, Clarifications) y `research.md` §7
- **Modifica a:** D-65 (fila del Vicerrector académico en la matriz D-16) y amplía D-66

**Decisión.** El rol Vicerrector académico (`VICERRECTOR`) gana el permiso `PARAMETROS:ESCRITURA`, con alcance todo: crea versiones de normativa, las edita mientras no rigen un periodo y las asocia a un periodo. Se aplica con la migración `V5__vicerrector_escribe_normativa.sql` de Roles, y `MatrizD16IntegrationTest` actualiza su fila esperada. El Administrador del sistema conserva la lectura y la escritura.

**Por qué.** La historia F04-H02 la pide el Vicerrector académico. D-16 le da los ajustes a la propuesta y aprobar y congelar el distributivo, y él abre el periodo y elige su versión (F02-H01). Sin este permiso, cada cambio de la norma dependería de sistemas.

**Alternativas.** Solo el Administrador (D-65 tal cual): el Vicerrector pediría cada cambio de la política. Una funcionalidad aparte para «versionar la normativa»: más permisos para un solo rol más.

**Consecuencias.** La fila del Vicerrector en la matriz queda con lectura de `DISTRIBUTIVO`, `REPORTES`, `BITACORA` y `PARAMETROS`, y escritura de `DISTRIBUTIVO` y `PARAMETROS`. Como `PARAMETROS` agrupa parámetros y normativa, también podrá escribir los demás parámetros cuando las historias que los traigan los protejan con esa funcionalidad. El permiso llega al token en la próxima renovación (D-62).

## D-68. Las reglas del motor y la afinidad por defecto completan las versiones existentes por migración

- **Estado:** Aceptada · **Fecha:** 2026-10-20 · **Decidido por:** autor de la tesis (propuesta en el plan de F04-H03)
- **Origen:** aclaración de la especificación de F04-H03 (`specs/014-afinidad-severidad/spec.md`, Clarifications) y `research.md` §5
- **Modifica a:** — (excepción acotada al principio VII de la constitución para una migración)

**Decisión.** La migración `V4__afinidad_y_reglas_del_motor.sql` de Normativa agrega a cada versión de normativa existente las reglas del motor que le faltan (RN-12, RN-16, RN-17, RN-18, RN-19, RN-22, RN-25 y RF-24, con la severidad por defecto de la tabla 5.2 del modelo de dominio) y la regla RN-24 con los pesos de afinidad por defecto, más el mínimo de afinidad en RN-19. Lo hace aunque la versión rija un periodo. Deja un `VERSION_EDITADA` de `sistema` por versión, con cada valor agregado. No cambia ningún valor que ya existía.

**Por qué.** Las reglas y los pesos agregados no existían en ninguna versión: completarlas no cambia cómo se validó un periodo. Sin ellos, la versión 1 y las creadas a mano quedarían sin pesos ni mínimo, y una versión en uso no podría completarse nunca (F06 y F07 los necesitan). Hoy ninguna versión rige un periodo en ningún entorno.

**Alternativas.** Agregarlos solo a las versiones nuevas: las existentes quedarían incompletas. Agregarlos solo a las versiones sin periodo: una versión en uso sin RN-19 rompería F07.

**Consecuencias.** Por la API, una versión en uso sigue sin cambiar (409). Cualquier otra migración que quiera completar versiones en uso necesita su propia decisión.

## D-69. Los periodos académicos se escriben con «Distributivo del periodo» y se abren solo desde Académico

- **Estado:** Aceptada · **Fecha:** 2026-10-21 · **Decidido por:** autor de la tesis (propuesta en el plan de F02-H01)
- **Origen:** aclaración de la especificación de F02-H01 (`specs/015-abrir-periodo/spec.md`, Clarifications) y `research.md` §7
- **Modifica a:** D-65 (interpreta a qué funcionalidad de la matriz pertenece el periodo académico) y F04-H02 (la pantalla «Normativa» pierde el diálogo «Asociar a un periodo»)

**Decisión.** Los periodos académicos del servicio Académico se leen con `DISTRIBUTIVO:LECTURA` y se escriben (registrar, corregir, abrir y cambiar el estado) con `DISTRIBUTIVO:ESCRITURA`, la funcionalidad «Distributivo del periodo» de D-65. La matriz no cambia: hoy escribe solo el Vicerrector académico. Abrir el periodo, es decir, asociarle su versión de normativa, se hace desde Académico, que se lo pide a Normativa por su interfaz publicada dentro del proceso `datos`. La pantalla «Normativa» deja de ofrecer «Asociar a un periodo». La operación HTTP `asociarPeriodo` de Normativa se queda, para las pruebas de punta a punta y la integración.

**Por qué.** La historia y la pregunta 4 del modelo de dominio dicen que el Vicerrectorado abre el periodo y cambia su estado, y el autor eligió no cambiar la matriz. «Catálogos y datos maestros» es del Administrador del sistema: dárselo al Vicerrector le daría también las carreras, las mallas y los demás datos maestros. Con el diálogo de «Normativa», un periodo podría quedar con versión sin existir en Académico, o saltarse sus reglas (cerrado, orden de los estados).

**Alternativas.** El Vicerrector gana `CATALOGOS:ESCRITURA`: más permisos de los que pide la historia. Una funcionalidad nueva «Periodos» en la matriz: cambia D-65 para un solo rol. Dejar el diálogo de «Normativa»: dos caminos para lo mismo.

**Consecuencias.** El Administrador del sistema no escribe periodos. La operación HTTP de Normativa no comprueba que el periodo exista en Académico, porque Normativa no puede depender de Académico sin un ciclo; solo la pueden llamar quienes tienen `PARAMETROS:ESCRITURA` (el Administrador y el Vicerrector). La llamada interna de Académico a Normativa no pasa por el `@PreAuthorize` del controlador de Normativa: la autorización es la de la operación de Académico.

## D-70. Una operación puede declarar varios permisos alternativos; la estructura orgánica la leen quienes leen el distributivo o los catálogos

- **Estado:** Aceptada · **Fecha:** 2026-10-21 · **Decidido por:** autor de la tesis (propuesta en el plan de F03-H01)
- **Origen:** aclaraciones de la especificación de F03-H01 (`specs/017-estructura-organica/spec.md`, Clarifications) y `research.md` §2 y §4
- **Modifica a:** ADR-021 (`x-mdd-permiso` admite una lista de permisos alternativos) e interpreta RF-12

**Decisión.** Una operación del contrato puede declarar en `x-mdd-permiso` una lista de permisos alternativos: basta con tener uno. El `@PreAuthorize` usa `hasAnyAuthority`, y `VerificadorDePermisos` comprueba que sin ninguno responde 403 y con cada uno por separado no. Las consultas de la estructura orgánica de Académico declaran `[DISTRIBUTIVO:LECTURA, CATALOGOS:LECTURA]`; mantenerla sigue exigiendo un solo permiso, `CATALOGOS:ESCRITURA`, que hoy tiene solo el Administrador del sistema. Además, el criterio de RF-12 («no se puede crear una gestión fuera del catálogo autorizado sin permiso de administrador») se interpreta como que nadie la crea: el catálogo de las 21 gestiones de POL 6 es un dato precargado y solo se amplía con una migración (V-02, D-07, RN-10).

**Por qué.** La estructura la usan quienes leen el distributivo (el Vicerrector académico, el Responsable de consolidación, el Rector y los demás de D-65) y la mantiene el Administrador, como dice la ERS §8.3. Sin permisos alternativos habría que dar «Catálogos y datos maestros: lectura» a siete roles, lo que también les daría los catálogos que lleguen después. RN-10 solo admite las 21 gestiones, así que dejar que el Administrador agregue otras la contradiría.

**Alternativas.** Dar `CATALOGOS:LECTURA` a los roles que leen el distributivo (cambia D-65 para siete roles). Leer solo con `DISTRIBUTIVO:LECTURA` (mezcla la funcionalidad de los catálogos con la del distributivo). Que el Administrador amplíe el catálogo de gestiones (literal a RF-12, contrario a RN-10).

**Consecuencias.** Cada operación sigue declarando sus permisos en el contrato, y la prueba de permisos de cada servicio los cubre todos. La SPA acepta varios permisos en una entrada del menú y en una ruta.

## D-71. El Responsable de consolidación y el Vicerrector académico ejecutan las cargas

- **Estado:** Aceptada · **Fecha:** 2026-10-23 · **Decidido por:** autor de la tesis (aclaración 1 de F01-H02; propuesta en su plan)
- **Origen:** `specs/019-subir-archivo-carga/spec.md` (Clarifications) y `research.md` §1
- **Modifica a:** D-65 (matriz D-16)

**Decisión.** El Responsable de consolidación y el Vicerrector académico reciben «Cargas de datos: lectura» y «Cargas de datos: escritura», con alcance «todo». Talento Humano las conserva. Una migración nueva de Roles (`V7__cargas_para_quien_inicia.sql`) las agrega (D-63).

**Por qué.** La ERS §8.3 dice que «el rol que inicia el proceso de construcción del distributivo (por defecto, el Vicerrectorado o el Responsable de consolidación) ejecuta las cargas» y delega en Talento Humano; la historia F01-H02 la pide el Responsable de consolidación. En D-65 solo Talento Humano tenía «Cargas: escritura», porque la matriz en prosa de D-16 lo nombraba a él («Cargas que se le deleguen»).

**Alternativas.** Permisos alternativos de D-70 (`[CARGAS:ESCRITURA, CONSOLIDACION:ESCRITURA, DISTRIBUTIVO:ESCRITURA]`): no cambia la matriz, pero autoriza la carga de datos con permisos de otras funcionalidades. Solo Talento Humano: la historia no se cumpliría.

**Consecuencias.** Los dos roles suben archivos de carga y ven «Plantillas de carga» también por «Cargas: lectura». Al desplegar, los usuarios con esos roles reciben los permisos en su próximo inicio de sesión. La prueba de la matriz (`MatrizD16IntegrationTest`) se pone al día; la tabla «Matriz D-16» de `specs/011-roles-permisos/data-model.md` queda como la interpretación original de D-65, como con D-67.

## D-72. Cada campo de entrada se valida por su tipo y su largo, y cada error del catálogo dice su clasificación, su causa, su descripción técnica y la acción para el usuario

- **Estado:** Aceptada · **Fecha:** 2026-10-24 · **Decidido por:** autor de la tesis
- **Origen:** primera comprobación del autor de F03-H04 en el equipo de demostración. El formulario de docentes aceptaba letras en la cédula y el teléfono, y el servidor respondía «No tiene el formato esperado» sin decir qué corregir. Se corrigió en el PR #145.
- **Modifica a:** la constitución, que pasa a la versión 2.2.0. Agrega el principio XIV, «Validación de las entradas», amplía el catálogo de códigos del principio XIII y suma criterios a la definición de terminado de la sección 6.

**Decisión.**
1. **Validación de las entradas.** Todo campo de entrada se valida según su tipo:
   - numérico: solo los valores y el formato definidos para el campo;
   - alfabético: solo letras, según las reglas del campo;
   - alfanumérico o mixto: letras, dígitos y solo los caracteres especiales autorizados expresamente.
   
   También se validan su largo mínimo y máximo, o el exacto. La regla de cada campo sale de una definición funcional: la ERS, el diccionario de datos, la especificación o el contrato. No se inventan formatos ni largos. El backend valida siempre. El frontend aplica las mismas reglas mientras se escribe y antes de enviar, para avisar a tiempo, pero no reemplaza al backend.
2. **Catálogo centralizado de errores.** El catálogo es `contratos/comun/errores.md` junto con su contraparte en el código, y toda implementación nueva lo usa o lo amplía. Cada código nuevo registra:
   - el código único;
   - la clasificación: validación, negocio, autenticación, autorización o sistema;
   - el estado HTTP;
   - el título y el mensaje para el usuario final;
   - la acción recomendada, cuando la hay;
   - la causa o condición que lo activa;
   - una descripción técnica para el diagnóstico, que nunca llega al usuario.
   
   El usuario nunca ve trazas, excepciones ni detalles internos. Los mensajes salen del catálogo y no se duplican. Los motivos por campo (`detalles`) también dicen qué hacer.
3. **Criterios de terminado.** Antes de cerrar una implementación se verifica:
   - que las validaciones de tipo y largo estén implementadas y probadas, con casos válidos e inválidos;
   - que cada error se mapee a su código del catálogo;
   - que los mensajes sean claros, consistentes y accionables;
   - que las pruebas se hayan ejecutado y sus resultados estén en la evidencia de la historia.

**Por qué.** Una validación que solo está en el servidor, con un mensaje genérico, obliga al usuario final a adivinar qué corregir (RNF-USA-01). Un catálogo con la causa y la descripción técnica separadas del mensaje permite diagnosticar un error sin mostrarle detalles internos al usuario (RNF-SEG-04, principio XIII).

**Alternativas.**
- Dejarlo como guía del plan de cada historia: no obliga y depende de que alguien lo recuerde.
- Validar solo en el frontend: un cliente de la API se lo saltaría.
- Completar ahora el catálogo existente con los campos nuevos: se hace aparte, porque la prueba que compara el catálogo con el código tiene que crecer con él.

**Consecuencias.**
- Las especificaciones nuevas fijan el tipo, los caracteres admitidos y el largo de cada campo de entrada. Los planes y las tareas los llevan al contrato (`pattern`, `minLength`, `maxLength`, `minimum`, `maximum`), al dominio y a la SPA.
- La evidencia de cada historia anota las validaciones y los errores probados.
- Los códigos que ya están en el catálogo se completan con la clasificación, la causa y la descripción técnica en un cambio aparte, que también pone al día la prueba que compara el catálogo con el código.

## D-73. Los 16 cargos de gestor tienen código propio, del G06 al G21

- **Estado:** Aceptada · **Fecha:** 2026-10-25 · **Decidido por:** autor de la tesis (propuesta en el plan de F03-H05)
- **Origen:** `specs/023-cargos-proyectos/research.md` §3
- **Modifica a:** el catálogo `CARGOS` del diccionario de datos de la carga 8, que daba los cargos de gestor solo como un rango.

**Decisión.** Cada gestión autorizada G06 a G21 de POL 6 tiene su cargo de gestor. Su código es el de la gestión con el núcleo de su nombre:

| Gestión | Código |
|---|---|
| G06 | `G06_GESTOR_VINCULACION` |
| G07 | `G07_GESTOR_INVESTIGACION` |
| G08 | `G08_GESTOR_IDIOMAS` |
| G09 | `G09_GESTOR_FORMACION_INTEGRAL` |
| G10 | `G10_COORDINADOR_CALIDAD` |
| G11 | `G11_SECRETARIO_GENERAL` |
| G12 | `G12_PROCURADOR` |
| G13 | `G13_GESTOR_BIENESTAR` |
| G14 | `G14_GESTOR_ADMINISTRATIVO_FINANCIERO` |
| G15 | `G15_GESTOR_PLANIFICACION` |
| G16 | `G16_GESTOR_TALENTO_HUMANO` |
| G17 | `G17_GESTOR_BIBLIOTECA` |
| G18 | `G18_GESTOR_COMUNICACION` |
| G19 | `G19_GESTOR_RELACIONES_INTERNACIONALES` |
| G20 | `G20_GESTOR_TIC` |
| G21 | `G21_GESTOR_ESTADISTICAS` |

El catálogo `CARGOS` de `diccionario-de-datos.yaml` cambia la fila del rango por estos 16 valores, así que la plantilla y el diccionario de la carga 8 los listan. La unidad de un cargo de gestor es la de su gestión autorizada en la estructura orgánica.

**Por qué.** El diccionario decía «G06_GESTOR_VINCULACION … G21_GESTOR_ESTADISTICAS, prefijo con el código de gestión autorizada». Los datos de prueba usan 9 de los 16 códigos, y el principio XIV no deja inventar los otros 7. Los 7 que faltaban se forman como los 9 conocidos y caben en los 40 caracteres de la columna.

**Alternativas.**
- Aceptar cualquier `Gxx_…` con el prefijo bien puesto: no sería un catálogo, y el mismo cargo podría escribirse de dos maneras.
- Formar el código con el nombre completo de la gestión: pasa de 40 caracteres y no coincide con los datos de prueba.

**Consecuencias.**
- La enumeración `TipoDeCargo` de Docentes tiene 22 valores, que `ValoresPermitidosTest` compara con el diccionario.
- La carga 8 por archivo (F01-H04) valida contra los mismos 22 valores.

## ADR-022. El lenguaje publicado de las cargas y el motor del lote, en `:plataforma:lenguaje-cargas`

- **Estado:** Aceptada · **Fecha:** 2026-10-26 · **Decidido por:** autor de la tesis (aprobado en el plan de F01-H04)
- **Origen:** `specs/025-confirmar-carga/research.md` §1
- **Modifica a:** MD-13 y ADR-009, que dicen que Cargas envía el lote completo al servicio dueño sin decir con qué tipos

**Decisión.**
1. Un módulo nuevo, `:plataforma:lenguaje-cargas` (paquete `ec.mdd.plataforma.cargas`, con `@NamedInterface("cargas")`) —no `:plataforma:cargas`, porque Gradle confunde dos proyectos con el mismo nombre que `:servicios:cargas`—, es el lenguaje común entre Cargas y los dueños de las cargas:
   - el lote (`LoteDeCarga` y `FilaDelLote`);
   - la vista previa (`VistaPreviaDelLote`, con su huella), el resultado y los rechazos;
   - el traductor que cada dueño escribe por carga (`TraductorDeCarga`);
   - el motor que compara, calcula la huella y aplica todo o nada (`MotorDelLote`);
   - el aplicador que ve Cargas (`AplicadorDeCargas`).
2. Cada dueño publica un `AplicadorDeCargas` con las cargas que atiende: Académico la 01 a la 05 y la 10, Docentes la 06, la 08 y la 09, y Normativa la 07. Cargas recibe la lista y, al arrancar, comprueba que cada una de las 10 tiene exactamente uno.
3. El motor aplica el lote dentro de la transacción del dueño y con sus casos de uso de siempre, así que se aplican sus reglas y su registro de cambios.

**Por qué.** La comparación, la huella y el «todo o nada» son iguales para las 10 cargas: escritos una vez, se prueban una vez. Cargas no conoce los tipos de los dueños (principio V). Es el mismo camino que `:plataforma:eventos`.

**Alternativas.**
- **Un puerto propio en cada dueño:** repite los mismos registros tres veces, y Cargas tendría tres adaptadores casi iguales.
- **El puerto en Cargas:** los dueños dependerían de Cargas, y `ModulosTest` solo permite los `puertos.entrada` de otro servicio.

**Consecuencias.**
- Académico, Docentes, Normativa y Cargas dependen de `:plataforma:lenguaje-cargas`.
- Una carga nueva, o un dueño nuevo, es un traductor más.
- El motor se prueba sin dobles en su módulo.

## D-74. Los mensajes al usuario lo tratan de «tú»

- **Estado:** Aceptada · **Fecha:** 2026-10-26 · **Decidido por:** autor de la tesis (aprobado en el plan de F01-H04)
- **Origen:** `specs/025-confirmar-carga/research.md` §10
- **Modifica a:** los motivos de las reglas de las filas y la pantalla «Plantillas de carga» de F01-H03, que trataban de «usted»

**Decisión.** Los mensajes que ve el usuario (el catálogo de errores, los motivos del informe por fila y los textos de la SPA) lo tratan de «tú», como ya lo hacía el catálogo: «Guárdalo como CSV UTF-8», «Corrígelo y vuelve a subirlo».

**Por qué.** El principio XIII pide mensajes consistentes, y en la misma pantalla convivían «Descarga la plantilla» y «Corríjalo y vuelva a subirlo».

**Alternativas.** Pasar todo a «usted»: cambia el catálogo entero y casi toda la SPA, sin ganar claridad.

**Consecuencias.** F01-H04 pasa a «tú» los motivos de Cargas y los textos de «Plantillas de carga»; una búsqueda comprueba que no queda ningún «usted» en ellos.

## ADR-023. Consultas entre procesos por rutas internas con token de proceso

- **Estado:** Aceptada · **Fecha:** 2026-10-30 · **Decidido por:** autor de la tesis
- **Origen:** plan de F06-H01 (`specs/028-puntaje-afinidad/research.md` §1 a §4)
- **Modifica a:**
  - ADR-018, que fija las rutas internas y el token de proceso solo para los eventos: los extiende a las consultas;
  - ADR-010, que dice que la ficha se pide «por la API de Docentes»: se pide por una ruta interna de esa API, no por la pública;
  - ADR-009, que dejó los errores 502 y 504 para la primera llamada entre procesos: los fija.
- **Relacionadas:** D-49, D-65, ADR-006, ADR-016; principios V, IX, X y XIII

**Contexto.**
- F06-H01 es la primera historia que necesita leer datos de otro proceso: Generación corre en `distributivo`, y Académico, Normativa y Docentes, en `datos`.
- Reenviar el token del usuario no sirve: leer Normativa exige `PARAMETROS:LECTURA`, y el Coordinador de carrera no lo tiene. Con su token, el cálculo fallaría justo para el actor de la historia.
- El resto de la Ola 2 va a necesitar el mismo camino.

**Decisión.**
1. **Rutas internas.** El dueño del dato publica cada consulta en `/interno/<servicio>/…`. El API Gateway no las enruta, y `plataforma:seguridad` solo admite ahí el rol `PROCESO`.
2. **Contrato.** Cada ruta se declara en el `openapi.yaml` de su dueño, sin `x-mdd-permiso`: la seguridad es por ruta y rol, no por permiso de usuario.
3. **Lo mínimo.** Cada ruta devuelve solo lo que su consumidor necesita, con un modelo propio y no el del dominio del dueño (principio IX). El consumidor recibe esos datos en sus propios tipos (principio V).
4. **El permiso es de la operación pública.** Quien decide si el usuario puede ver el resultado es la operación pública que inicia la consulta, no el dueño del dato.
5. **Cliente.** `ConsultasEntreProcesos`, en `:plataforma:eventos`, hace un GET con el token de proceso y el plazo de `mdd.eventos.plazo`. Ante un 401, pide otro token y reintenta una vez. Un 404 es un resultado vacío, y cada adaptador dice qué significa.
6. **Errores.**
   - Si el otro proceso falla, responde 5xx, no se puede conectar con él o Usuarios no emite el token: 502 `COMUN_PROCESO_CON_ERROR`.
   - Si no responde dentro del plazo: 504 `COMUN_PROCESO_SIN_RESPUESTA`.
   - Nunca se responde un resultado parcial. `ErroresEntreProcesos`, en el mismo módulo, los registra en cada proceso que lo incluye.

**Alternativas descartadas.**
- **Reenviar el token del usuario:** ata cada consulta a los permisos de cada dueño, y obligaría a cambiar la matriz D-65 por un detalle técnico.
- **Copiar los datos por eventos:** suma tablas de réplica y datos viejos.
- **Mover el cálculo a `datos`:** contradice ADR-010.
- **Un módulo de plataforma nuevo:** el token y el cliente HTTP ya están en `:plataforma:eventos` (principio X).

**Consecuencias.**
- Una ruta interna expone datos a cualquier proceso con token de proceso, así que debe devolver lo mínimo.
- Un proceso `datos` caído impide estas consultas en `distributivo`. El usuario ve el error del catálogo dentro del plazo.
- `plataforma:eventos` ya no es solo de eventos: su `package-info` lo dice.

**Documentos que hay que poner al día.** `contratos/comun/errores.md`, con los dos códigos comunes.

## D-75. Las horas disponibles de un docente salen de sus horas contratadas

- **Estado:** Aceptada · **Fecha:** 2026-10-31 · **Decidido por:** autor de la tesis (aclaración de F06-H02, aprobada en su plan)
- **Origen:** `specs/029-docentes-sugeridos/research.md` §9
- **Modifica a:** el glosario `sdd/modelo_dominio.md` §7, «Horas disponibles», que decía «Dedicación del docente menos sus horas ya asignadas»

**Decisión.** Las horas disponibles de un docente son sus horas contratadas menos sus horas ya asignadas en todas las carreras y unidades, y nunca menos de 0.

**Por qué.** El tiempo parcial llega «hasta 19 h»: la dedicación no da un número fijo. Las horas contratadas son el número exacto de cada docente, y el que se tiene en el registro.

**Alternativas.** Restar de la dedicación, como decía el glosario: un docente a tiempo parcial tomaría 19 h aunque tuviera menos contratadas, y uno a tiempo completo con 20 h contratadas tomaría 40.

**Consecuencias.** RF-25 no cambia: la sugerencia muestra la dedicación y las horas disponibles, y la dedicación no ordena por sí sola. Que las horas contratadas cuadren con la dedicación lo sigue revisando la validación del distributivo (F07).

**Documentos que hay que poner al día.** El glosario, ya actualizado, junto con el término nuevo «Candidato».

## D-76. Roles no consulta a Académico al guardar la carrera del coordinador

- **Estado:** Aceptada · **Fecha:** 2026-10-31 · **Decidido por:** autor de la tesis (aprobada en el plan de F06-H05)
- **Origen:** `specs/030-carrera-coordinador/research.md` §2
- **Modifica a:** —

**Decisión.** Roles valida el formato del código de la carrera del coordinador, pero no comprueba que exista en Académico. La pantalla «Roles de usuarios» solo ofrece las carreras vigentes.

**Por qué.** Roles corre en el proceso `identidad`, que no tiene `:plataforma:eventos`, ni clave de proceso, ni la URL de `datos`. El filtro falla cerrado: un código que no es de ninguna carrera no coincide con nada, y el coordinador no ve datos. Solo se llega ahí llamando a la API a mano, con permiso de Administrador.

**Alternativas.**
- **Una consulta de `identidad` a `datos`:** suma un secreto `MDD_CLAVE_PROCESO_IDENTIDAD` y obliga a correr `preparar.sh` en el equipo, para validar un dato que la pantalla ya ofrece bien.
- **Que Académico avise a Roles de sus carreras por eventos, como con los periodos:** las carreras que ya existen no tienen evento, así que haría falta una carga inicial.

**Consecuencias.** Roles guarda un código sin comprobar. Si llega una gestión real de usuarios, esta validación se puede revisar.

**Documentos que hay que poner al día.** Ninguno.

## D-77. Las horas semanales admiten hasta dos decimales

- **Estado:** Aceptada · **Fecha:** 2026-10-31 · **Decidido por:** autor de la tesis (aprobada en el plan de F06-H03)
- **Origen:** `specs/031-proponer-docente/research.md` §10
- **Modifica a:** `Horas` en el modelo táctico de `sdd/modelo_dominio.md`, que decía «Horas semanales enteras y no negativas»

**Decisión.** Las horas semanales son no negativas y admiten hasta dos decimales.

**Por qué.** La oferta ya las admite (F03-H03): un paralelo puede tener 2,5 h. Una propuesta las hereda, así que el modelo tenía que decir lo mismo.

**Alternativas.** Redondear las horas de la oferta: cambiaría un dato que el autor ya aprobó, y los totales dejarían de cuadrar.

**Consecuencias.** Las horas se comparan con `BigDecimal`, también las disponibles. Las horas contratadas siguen enteras.

**Documentos que hay que poner al día.** El modelo táctico, ya actualizado.

## D-78. F06-H03 va antes que F07-H02, y mientras tanto una propuesta sin horas suficientes se guarda con un aviso

- **Estado:** Aceptada · **Fecha:** 2026-10-31 · **Decidido por:** autor de la tesis
- **Origen:** especificación de F06-H03
- **Modifica a:** las dependencias de los issues #48 y #51, que eran circulares

**Decisión.** Primero se propone (F06-H03), y después se bloquea (F07-H02). Mientras tanto, proponer a un docente sin horas suficientes se guarda con un aviso.

**Por qué.** F07-H02 valida asignaciones, y sin F06-H03 no hay ninguna que validar.

**Alternativas.** Bloquear ya en F06-H03: adelanta parte de F07-H02, y habría que rehacerla con la normativa y el control de concurrencia.

**Consecuencias.** Entre las dos historias se puede pasar de las horas contratadas, solo con un aviso. F07-H02 lo convierte en bloqueo, con el caso de dos coordinadores a la vez.

**Documentos que hay que poner al día.** Ninguno.

## D-79. El catálogo de actividades vive en Normativa, por versión, y lo que exige cada actividad es un dato

- **Estado:** Aceptada · **Fecha:** 2026-11-01 · **Decidido por:** autor de la tesis
- **Origen:** plan de F06-H04
- **Precisa a:** RF-21, que lo declara fijo en el prototipo y sembrado con la versión de normativa

**Decisión.** El catálogo son 47 actividades, una por cada literal concreto de los arts. 140 a 143 del RCE. Vive en Normativa, con una copia por versión: una versión nueva copia las de la anterior. Cada actividad guarda los tipos de proyecto o los cargos que exige. Quedan fuera 140 a), que son las clases; 143 i), comisiones (C-12); y los literales «Las demás que defina…».

**Por qué.** El modelo de dominio lo pone dentro de las reglas del periodo, y el principio VI pide que las reglas sean datos. Así Generación no tiene escrito en su código qué literal pide qué.

**Alternativas.** Una tabla sin versión: es más simple, pero habría que migrarla cuando el catálogo cambie. Una lista en el código de Generación: rompe el principio VI.

**Consecuencias.** Guardar una versión nueva también copia su catálogo. RF-21 completo, habilitar actividades por periodo, parte de esta tabla.

## D-80. PostgreSQL y Caddy se publican como imágenes propias, derivadas de las oficiales

- **Estado:** Aceptada · **Fecha:** 2026-11-01 · **Decidido por:** autor de la tesis
- **Origen:** las 87 excepciones de Grype que vencían el 2026-11-16
- **Modifica a:** D-58, que publica 6 imágenes y el paquete; ahora son 8 y el paquete

**Decisión.** La imagen de PostgreSQL es la oficial con los paquetes de Alpine al día. La de Caddy también, y además lleva el binario 2.11.7 compilado con Go 1.26.9, x/net 0.60.0 y go-jose 4.1.6, fijados en `deploy/docker/caddy/go.mod`. Las dos se construyen, se revisan con Grype y se publican con cada commit, como las demás.

**Por qué.** Las imágenes oficiales más recientes siguen trayendo esas vulnerabilidades, también las reconstruidas la misma semana. Las 68 excepciones de estas dos imágenes solo se podían renovar, no resolver. Con las imágenes propias, Grype no encuentra ninguna alta o crítica con versión corregida en ellas.

**Alternativas.** Renovar las excepciones: se repite cada 30 días y Caddy es la puerta de entrada de la demo. Reemplazar Caddy por el Nginx del frontend: cambia el acceso restringido y el certificado. Esperar a las imágenes oficiales: no tiene fecha.

**Consecuencias.** Cada despliegue reinicia también PostgreSQL y Caddy, porque su etiqueta cambia con el commit; los datos siguen en sus volúmenes. La publicación tarda más, porque compila Caddy. Los paquetes de Alpine se actualizan solos en cada fusión; Go y las dependencias de Caddy, con Dependabot o a mano. `preparar.sh` sigue usando la imagen oficial, solo para calcular el hash de la contraseña. `compose.yaml` y las pruebas también siguen con la oficial, porque no se publican.

Las 19 excepciones de `cloudflared` no cambian: su imagen no corre con el túnel apagado, y las versiones limpias cumplen dos semanas el 2026-11-13. Ese día se sube de versión y se quitan.

**Documentos que hay que poner al día.** Ninguno: `specs/009-publicacion-despliegue` queda como el registro de esa historia.

## D-81. `cloudflared` sube a una versión con menos de dos semanas, como excepción

- **Estado:** Aceptada · **Fecha:** 2026-11-01 · **Decidido por:** autor de la tesis
- **Origen:** las 19 excepciones de Grype de `cloudflared` que quedaron después de D-80
- **Precisa a:** D-80, que dejaba este cambio para el 2026-11-13

**Decisión.** `cloudflared` pasa de 2026.9.3 a 2026.10.7, publicada el 2026-10-30, y `.grype.yaml` queda sin excepciones. Es una excepción puntual a la regla de usar versiones con al menos dos semanas; la regla sigue vigente.

**Por qué.** La regla protege de una versión recién salida que venga mala, y esta imagen no corre con el túnel apagado. Esperar dejaba solo tres días de margen antes del vencimiento del 2026-11-16.

**Alternativas.** Esperar al 2026-11-13: mantiene la regla, con 19 excepciones hasta entonces. Quitar `cloudflared` de la demo: pierde el túnel opcional de D-55.

**Consecuencias.** El túnel sigue apagado: encenderlo es una decisión aparte, y antes hay que probar esta versión con un túnel real, porque aquí no se pudo.

**Documentos que hay que poner al día.** Ninguno.

## D-82. La carga horaria de un docente se lee sin filtro de carrera, solo con sumas

- **Estado:** Aceptada · **Fecha:** 2026-11-01 · **Decidido por:** autor de la tesis
- **Origen:** plan de F07-H01
- **Excepción a:** D-64, que limita a su carrera las lecturas de quien tiene alcance propio

**Decisión.** `consultarCargaHoraria` se lee con los permisos de leer la oferta, el distributivo o los catálogos, y un coordinador puede pedirla de cualquier docente activo. Solo trae sumas por componente, las horas contratadas, asignadas y disponibles, y la proporción.

**Por qué.** Para saber si a un docente le caben horas hay que ver lo que tiene en todas las carreras (D-01), también antes de asignarle algo. La sugerencia ya muestra sus horas en otras carreras.

**Alternativas.** Limitarla a los docentes del parcial propio: el coordinador solo vería a un docente después de asignarle algo.

**Consecuencias.** Con esos permisos ven los totales el Administrador, el Coordinador de carrera, el Responsable de consolidación, el Vicerrector, el Rector, el OCS y la Secretaría General. Un coordinador sigue sin ver en qué asignaturas o actividades está un docente en otra carrera. RF-30 sigue fuera del prototipo.

**Documentos que hay que poner al día.** Ninguno.

## D-83. El agregado de MD-01 se protege bloqueando la versión al guardar

- **Estado:** Aceptada · **Fecha:** 2026-11-01 · **Decidido por:** autor de la tesis
- **Origen:** plan de F07-H02
- **Precisa a:** MD-01, que pide bloqueo optimista
- **Cierra:** el aviso de D-78: desde esta historia ya no se puede guardar sin horas

**Decisión.** Al guardar una propuesta o una actividad, la transacción bloquea la fila de la versión del distributivo, vuelve a leer sus asignaciones y recién ahí evalúa las reglas. Lo que viene de otros procesos se consulta antes, sin la transacción abierta. El agregado se mantiene: cambia cómo se protege.

**Por qué.** Con dos coordinadores a la vez, el segundo debe recibir el error de horas (issue #51). Con un bloqueo optimista recibiría un conflicto, y habría que reintentar para llegar a ese error.

**Alternativas.** Bloqueo optimista con reintentos: más código y una columna nueva. Un candado por docente: más preciso, con un concepto nuevo para un caso que no lo necesita.

**Consecuencias.** Dos guardados del mismo periodo van uno detrás del otro, también con docentes distintos. La espera son milisegundos y los dos se guardan. Quitar no bloquea, porque solo baja horas.

**Documentos que hay que poner al día.** Ninguno.

## D-84. La JVM no recuerda los nombres que no resolvieron

- **Estado:** Aceptada · **Fecha:** 2026-11-01 · **Decidido por:** propuesta del agente, que el autor aprueba al fusionar el PR
- **Origen:** el fallo intermitente de `perfil-consolidado` en el PR #180

**Decisión.** Las imágenes de Java fijan `networkaddress.cache.negative.ttl=0` en `deploy/docker/red.security`.

**Por qué.** Mientras un contenedor está detenido, Docker no resuelve su nombre, y Java recuerda ese fallo 10 s. Si el proceso vuelve antes, los demás siguen sin encontrarlo y responden 502 aunque ya esté sano. Se midió: sin el cambio, unos 2 s de 502 después de quedar sano en todos los intentos; con el cambio, ninguno en 3 de 3.

**Alternativas.** Reintentar en cada script: oculta el problema, que también pasa en un despliegue. `-Dsun.net.inetaddr.negative.ttl`: Java la ignora porque `java.security` ya define el valor.

**Consecuencias.** Un nombre que no resuelve se vuelve a consultar cada vez. Solo pasa con un proceso caído, y no cambia la caché de los nombres que sí resuelven.

**Documentos que hay que poner al día.** Ninguno.

## D-85. La proporción 60/40 se justifica al consolidar, no al asignar

- **Estado:** Aceptada · **Fecha:** 2026-11-01 · **Decidido por:** autor de la tesis
- **Origen:** especificación de F07-H03
- **Corrige a:** F07-H01, que decía que esa justificación llegaría con F07-H03

**Decisión.** RN-05 se justifica en F10-H01, con el panel de inconsistencias, y no al guardar cada asignación.

**Por qué.** El modelo la trata como una regla global. Mientras el coordinador arma la carga, casi todos los docentes se apartan de la meta, y se pediría un motivo que después se corrige solo.

**Alternativas.** Pedirla al guardar cada asignación: obliga a justificar una carga a medio armar.

**Consecuencias.** RN-19 es la única regla blanda que se evalúa al guardar. El panel de totales sigue mostrando la meta, sin marcar error.

**Documentos que hay que poner al día.** `specs/033-totales-del-docente/spec.md`, con una nota.

---

## D-86. El margen de 60/40 es un dato de la normativa, y RN-05 revisa la planificación y la evaluación

- **Estado:** Aceptada · **Fecha:** 2026-11-02 · **Decidido por:** autor de la tesis
- **Origen:** especificación de F10-H01
- **Completa a:** D-85

**Decisión.** Un docente incumple la proporción si su porcentaje de clase se aparta de la meta más que un margen, con el límite incluido. El margen es el parámetro `margen_puntos` de RN-05, con 5 puntos por omisión, en cada versión de normativa. Además, a un docente con horas de clase le tienen que constar las actividades marcadas como obligatorias en el catálogo de la versión: 140 b) y 140 g).

**Por qué.** La normativa fija la meta, pero no una tolerancia. Comparando exacto, un 61/39 sería una inconsistencia y casi todos los docentes tendrían que justificarse. La planificación y la evaluación son parte de RN-05 en la ERS.

**Alternativas.** Exacto: un panel lleno de avisos de poco valor. Solo el total institucional: no dice qué docente corregir. Solo los porcentajes: el panel podría salir vacío con docentes sin planificación ni evaluación.

**Consecuencias.** Una migración completa las versiones existentes, también las que rigen un periodo, porque no cambia un valor (D-68). El margen se edita con los demás parámetros de la versión.

**Documentos que hay que poner al día.** Ninguno: el glosario ya tiene el término.

---

## D-87. RN-18 se mide por paralelo en el panel, y la matriz D-16 no cambia

- **Estado:** Aceptada · **Fecha:** 2026-11-02 · **Decidido por:** autor de la tesis
- **Origen:** especificación y plan de F10-H01

**Decisión.**

1. RN-18 sale cuando un paralelo no retirado tiene horas por encima de las de su asignatura en la malla, como en F03-H03. Hay una inconsistencia por carrera, que lista esos paralelos.
2. Leen el panel `CONSOLIDACION:LECTURA` o `DISTRIBUTIVO:ESCRITURA`, y justifica `CONSOLIDACION:ESCRITURA`. El Administrador lee el panel, porque D-16 le da la lectura de la consolidación.

**Por qué.** Sumar todo y compararlo con el total de la malla marcaría a cualquier carrera con varios paralelos. El Vicerrector no tiene `CONSOLIDACION:LECTURA`, y `DISTRIBUTIVO:LECTURA` lo tienen también el Rector, el OCS y la Secretaría.

**Alternativas.** Cambiar la matriz para que solo entren Consolidación y el Vicerrectorado: toca una decisión aprobada a cambio de ocultar una lectura al Administrador.

**Consecuencias.** RN-18 solo se dispara si la asignatura se corrige después de ofertarla, y el panel lo avisa.

**Documentos que hay que poner al día.** Ninguno.

---

## D-88. Los archivos del negocio van en un volumen, detrás de un puerto de Generación

- **Estado:** Aceptada · **Fecha:** 2026-11-02 · **Decidido por:** autor de la tesis
- **Origen:** especificación y plan de F10-H02

**Decisión.** El informe sustentado se guarda en un volumen con nombre, `archivos`, montado solo en `distributivo`, detrás del puerto `AlmacenDeArchivos`. El sistema genera la clave de cada archivo, y la base guarda la huella SHA-256. El nombre recibido solo se muestra. Si el puerto sube a la plataforma se decide cuando llegue Firma.

**Por qué.** RNF-POR-01 pide guardar los archivos separados de la base, y este es el primero que el sistema conserva. Un volumen con nombre sobrevive a las actualizaciones y no toca carpetas del usuario.

**Alternativas.** En la base: contradice RNF-POR-01 y la hace crecer. Un servicio de objetos: agrega un contenedor a un equipo de 4 GB. Subir el puerto a la plataforma ahora: diseña para un uso que no existe.

**Consecuencias.** `java.Dockerfile` crea la carpeta con dueño 10001, y `nginx.conf` y el formulario de `distributivo` admiten 11 MB, para que un PDF de 10 MB pase con su envoltura. Las copias de seguridad, si las hay, deben incluir el volumen.

**Documentos que hay que poner al día.** `deploy/equipo/README.md`.

---

## D-89. La configuración del flujo es un YAML: el mismo archivo es plantilla y configuración por defecto

- **Estado:** Aceptada · **Fecha:** 2026-11-02 · **Decidido por:** autor de la tesis
- **Origen:** especificación y plan de F12-H01
- **Completa a:** ADR-007, que pedía un archivo versionado sin definir su formato

**Decisión.**

1. La configuración del flujo y del árbol de firmas es un YAML. Se lee sin anclas, alias ni etiquetas.
2. `flujo-por-defecto.yaml`, un recurso de `validacionocs`, es la plantilla que se descarga y la configuración que rige si no se cargó otra.
3. Se guarda el texto subido, una fila por carga, solo por inserción. La vigente es la última.
4. El plazo son días corridos desde que el distributivo llega a la etapa.

**Por qué.** El administrador edita el archivo a mano, y YAML admite comentarios. Un solo archivo no se puede desincronizar. Guardar el texto conserva esos comentarios y evita tablas que repetirían lo mismo.

**Alternativas.** JSON: sin comentarios. CSV: las etapas y las firmas son dos estructuras. Fechas fijas: un archivo nuevo por periodo.

**Consecuencias.** `BORRADOR_UNIDADES` queda desactivada por defecto, porque las unidades no tienen parcial, aunque la ERS la lista. Los plazos por defecto son valores iniciales, porque la ERS no los fija.

**Documentos que hay que poner al día.** Ninguno.

---

## D-90. La bitácora de F17-H01 recibe todos los cambios que ya registra cada servicio

- **Estado:** Aceptada · **Fecha:** 2026-11-05 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de F17-H01, revisada al planificar
- **Modifica a:** alcance del issue #69 (F17-H01)

**Decisión.** F17-H01 lleva a la bitácora todos los cambios que cada servicio ya guarda en su propio registro de cambios (Generación, Académico, Docentes, Normativa y Roles), también los que aplica una carga confirmada, más la carga de la configuración del flujo de Validación OCS. Cada entrada lleva el valor anterior y el nuevo.

**Por qué.** El issue pide «cada cambio» y RF-44, «toda acción relevante». Los cinco servicios ya registran cada cambio por un solo puerto, en la misma transacción, así que la bitácora se alimenta desde ese puerto y no operación por operación. Registrar solo una parte costaría casi lo mismo y obligaría a filtrar.

**Alternativas.** Solo el distributivo y lo prometido «para la bitácora» en las especificaciones 011, 012, 013, 016 y 038: fue la primera respuesta, con la premisa equivocada de que el distributivo no tenía registro y de que había que tocar cada operación. Solo el distributivo: deja fuera esas promesas.

**Consecuencias.**
- Cada historia que agregue una acción (F12-H02, F13, F14, F15 y F18) publica su entrada por el mismo camino.
- Hay que completar el valor anterior en las acciones que hoy no lo guardan.
- El historial de archivos de carga (validados, rechazados o repetidos) no entra: subir un archivo no cambia datos.
- Los registros locales se conservan; los cambios anteriores a esta historia no se copian a la bitácora.

**Documentos que hay que poner al día.** Ninguno.

---

## ADR-024. Entrega local de eventos dentro de un proceso

- **Estado:** Aceptada · **Fecha:** 2026-11-05 · **Decidido por:** autor de la tesis
- **Origen:** plan de F17-H01 (`specs/039-bitacora-cambios/research.md` §4)
- **Modifica a:** ADR-018, que solo entrega por HTTP entre procesos
- **Relacionadas:** D-90; principios V y X

**Contexto.**
- La bitácora vive en Usuarios, en el proceso `identidad`. Roles, en el mismo proceso, también registra cambios que deben llegar a ella.
- El principio V dice que dentro de un proceso los servicios se llaman por la interfaz de aplicación, y que cada transacción queda dentro de un servicio.
- `identidad` no incluía `:plataforma:eventos`: hasta ahora solo recibía eventos.

**Decisión.**
1. `identidad` incluye `:plataforma:eventos`, con su registro de publicaciones en `eventos_identidad`.
2. `:plataforma:eventos` define `ReceptorLocal`, con su `destino()` y `recibir(EventoEntreProcesos)`.
3. `ClienteDeEventos` entrega a un `ReceptorLocal` del destino si lo hay; si no, por HTTP, como en ADR-018. Una excepción del receptor local es una `EntregaFallida` y se reintenta igual.
4. Usuarios publica su receptor como `ReceptorLocal` de `usuarios`. Roles publica sus cambios como cualquier otro servicio.
5. Un proceso que solo entrega localmente no necesita clave ni token de proceso.

**Por qué.**
- Respeta el principio V: sin HTTP dentro del proceso y con una transacción por servicio.
- Reutiliza el registro, el oyente y el reenvío: un cambio de Roles no se pierde si Usuarios falla.
- Es una bifurcación en un solo punto, sin un mecanismo nuevo (principio X).

**Alternativas.**
- Roles escribe en la tabla de Usuarios: rompe el principio V.
- Roles llama a Usuarios dentro de su transacción: una transacción entre dos servicios.
- HTTP hacia el mismo proceso: contradice el principio V y pide un token de proceso a sí mismo.
- Un oyente de Spring propio en Usuarios para los eventos de Roles: un segundo camino para lo mismo.

**Consecuencias.**
- `identidad` crea su registro de publicaciones al arrancar.
- Si Roles y Usuarios se separan algún día en procesos distintos, basta con configurar el destino HTTP y quitar el receptor local.

**Documentos que hay que poner al día.** Ninguno.

---

## D-91. La bitácora no guarda los valores de los datos personales de un docente

- **Estado:** Aceptada · **Fecha:** 2026-11-05 · **Decidido por:** autor de la tesis
- **Origen:** análisis de F17-H01 (hallazgo M3 de `/speckit-analyze`)
- **Modifica a:** RF-44 («valor anterior y valor nuevo»), solo para estos campos; alcance del issue #69

**Decisión.** Cuando cambian el `primerNombre`, `segundoNombre`, `primerApellido`, `segundoApellido`, `correoInstitucional`, `telefono` o la `condicionEspecial` de un docente, la entrada de la bitácora dice qué campos cambiaron, sin sus valores anterior y nuevo. La identificación del docente sí se guarda, porque dice a quién se refiere el cambio. Los demás campos (dedicación, horas, ficha académica, cargos, proyectos) se guardan con sus valores.

**Por qué.** RNF-SEG-06 pide minimizar los datos personales (LOPDP). La condición especial (maternidad o lactancia, cuidador sustituto) es un dato sensible. Copiar esos valores a una bitácora que no se puede borrar los dejaría para siempre fuera del servicio dueño, sin que la auditoría los necesite: basta con saber quién cambió qué campo y cuándo.

**Alternativas.** Guardar todos los valores: cumple RF-44 al pie de la letra, pero los datos sensibles no se podrían borrar nunca. Guardar un hash de cada valor: permite comparar, pero un dato con pocos valores posibles, como la condición especial, se revierte por fuerza bruta.

**Consecuencias.**
- El adaptador de Docentes arma la entrada sin esos valores; el registro local de Docentes no cambia en esta historia.
- El registro local (`docentes.registro_cambio`) ya guarda esos valores desde F03-H04. Revisarlo queda fuera de esta historia; si se decide minimizarlo, se registra otra decisión.

**Documentos que hay que poner al día.** Ninguno.

---

## D-92. Las palabras clave de una asignatura no se tratan como un secreto en la bitácora

- **Estado:** Aceptada · **Fecha:** 2026-11-06 · **Decidido por:** autor de la tesis
- **Origen:** implementación de F17-H01 (T025)
- **Modifica a:** la invariante de FR-011 en `specs/039-bitacora-cambios/data-model.md` («ninguna clave contiene `clave`…»)

**Decisión.** La regla de FR-011 sigue igual: una clave de `objeto`, `anterior` o `nuevo` que contiene `clave`, `contrasena`, `password`, `token`, `secreto` o `jwt`, sin importar mayúsculas, se rechaza. Se exceptúa una lista cerrada de claves escritas tal cual, que hoy tiene una sola: `palabrasClave`, el campo de la asignatura de Académico. La excepción vale en el receptor de Usuarios y en el registro de cambio de cada servicio emisor.

**Por qué.** Corregir las palabras clave de una asignatura publica `ASIGNATURA_CORREGIDA` con `palabrasClave` en `anterior` y `nuevo`. Con la regla sin excepción, el receptor la rechazaba con `USUARIOS_ENTRADA_BITACORA_INVALIDA` y la publicación quedaba pendiente para siempre; y con la misma regla en el emisor, la corrección misma fallaba. Las palabras clave no son un secreto.

**Alternativas.** Comparar palabras enteras (`palabras`, `clave`): `clave` sigue siendo una palabra y no lo resuelve. Cambiar el nombre del campo en la entrada (por ejemplo, `palabrasDeBusqueda`): la bitácora dejaría de usar el nombre del dominio (principio III).

**Consecuencias.**
- `EntradaBitacora.NO_SON_SECRETOS` en Usuarios y `NO_SON_SECRETOS` en cada registro de cambio, con sus pruebas.
- Un campo nuevo que parezca un secreto sin serlo se agrega a la lista con otra decisión; la regla no se afloja.

**Documentos que hay que poner al día.** `data-model.md`, `contracts/eventos.md` y `research.md` §5 de F17-H01, y la causa de `USUARIOS_ENTRADA_BITACORA_INVALIDA` en `contratos/comun/errores.md`. Hechos el 2026-11-06.

---

## D-93. `golang.org/x/net` de Caddy sube a una versión con menos de dos semanas, como excepción

- **Estado:** Aceptada · **Fecha:** 2026-11-07 · **Decidido por:** autor de la tesis
- **Origen:** el check «5 · imágenes» del PR #193 falla por GO-2026-6860 (alta) en la imagen de Caddy
- **Sigue a:** D-81, otra excepción puntual de la misma regla

**Decisión.** En `deploy/docker/caddy/go.mod`, `golang.org/x/net` pasa de v0.60.0 a v0.62.0, publicada el 2026-10-27. Es una excepción puntual a la regla de usar versiones con al menos dos semanas, y la regla sigue vigente. Con `go mod tidy` también suben `x/crypto` v0.58.0, `x/sync` v0.24.0, `x/sys` v0.49.0, `x/term` v0.47.0 y `x/text` v0.43.0, todas con más de dos semanas. En la misma revisión, Grype encontró GO-2026-6865 (alta) en `github.com/klauspost/compress` v1.20.1, y esa dependencia sube a v1.20.2, publicada el 2026-10-12. Esa subida cumple la regla y no necesita excepción.

**Por qué.** Caddy es el proxy que recibe todas las peticiones de la demo, y `x/net` es parte de su código HTTP. La regla protege de una versión recién salida que venga mala. Esta versión es una corrección de seguridad del equipo de Go, y mientras no se aplique bloquea «5 · imágenes» en `main` y en todos los PR que tocan el despliegue.

**Alternativas.** Una excepción de Grype según D-54 hasta el 2026-11-10, cuando v0.62.0 cumple dos semanas: mantiene la regla, pero deja abierta una vulnerabilidad alta en el componente expuesto, y la subida habría que hacerla igual.

Con la base de datos de Grype del 2026-11-07, la CI encontró además dos altas en paquetes del sistema, con corrección en los repositorios de la distribución. Se suben solo esos paquetes en la imagen final, como en B00-H08 y F05-H02: `apt` y `libapt-pkg7.0` 3.2.0 → 3.2.1ubuntu0.1 en las cinco imágenes Java (CVE-2026-109518), y `musl` y `musl-utils` 1.2.6-r2 → 1.2.6-r3 en la del frontend (CVE-2026-107891).

**Consecuencias.** La imagen de Caddy queda sin vulnerabilidades altas ni críticas con corrección, y `.grype.yaml` sigue sin excepciones. Quedan dos medias que no bloquean: GO-2026-6809 en la biblioteca estándar de Go 1.26.9 y GHSA-j6qf-3m9c-vwj3 en `go-chi/chi`. El binario sigue siendo Caddy v2.11.7 y valida `deploy/Caddyfile`.

**Documentos que hay que poner al día.** Ninguno.

---

## D-94. Un guardado que no cambia nada no deja entrada en el registro de cambios ni en la bitácora

- **Estado:** Aceptada · **Fecha:** 2026-11-07 · **Decidido por:** autor de la tesis
- **Origen:** aclaración Q1 de la especificación de F17-H02 (`specs/040-consultar-bitacora/spec.md`), por la nota «Para revisar en F17-H02» de la evidencia de F17-H01
- **Modifica a:** el supuesto «Mismo valor» de F17-H01 («la bitácora recibe lo que cada servicio ya considera un cambio, sin una regla nueva»)
- **Relacionadas:** D-90, D-91

**Decisión.** Un guardado que deja el elemento con los mismos datos que tenía no guarda nada ni deja entrada, ni en el registro de cambios del servicio ni en la bitácora, y responde con éxito, como hoy. Vale para los seis servicios del alcance de D-90. «Los mismos datos» son todos los datos del negocio del elemento, también los que la bitácora no guarda (el texto de una justificación, los datos personales de un docente), y no cuentan quién lo guardó ni cuándo. Las acciones que crean, que quitan o que son un acto (consolidar, adjuntar el informe sustentado, cargar la configuración del flujo) registran siempre.

**Por qué.** Es la regla que F17-H01 ya aplica a un intento rechazado: si nada cambió, no hay entrada. La mayoría de los servicios ya la cumplía (las correcciones de Académico, Docentes y Normativa, los cambios de estado, asignar roles y designar al Responsable). Faltaban seis acciones: `PROPUESTA_GUARDADA`, `ACTIVIDAD_GUARDADA` e `INCONSISTENCIA_JUSTIFICADA` (Generación), `MATRICULA_CORREGIDA` (Académico), y `EDITAR_ROL` e `INDICAR_CARRERA` (Roles). Sin ellas, la pantalla de la bitácora muestra entradas como una actividad de 4 a 4 horas.

**Alternativas.**
- Solo en Generación: corrige el caso visto, pero deja el ruido de Académico y Roles.
- Seguir registrando y ocultar en la consulta las entradas con el valor anterior igual al nuevo: la bitácora guarda lo que nadie ve, y oculta un cambio real que solo tocó un dato sin valor en la bitácora (el texto de una justificación).
- Un filtro único en el adaptador de cada registro de cambios que descarte `anterior = nuevo`: por la misma razón, perdería esos cambios reales.

**Consecuencias.**
- Cada una de las seis acciones compara el elemento antes y después, en su servicio, y no guarda ni registra si es igual. Cada una tiene su prueba.
- Un cambio en el texto de una justificación (de una propuesta o de una inconsistencia) deja su entrada con `objeto.textoCambiado = true`, porque `anterior` y `nuevo` no llevan el texto.
- Las entradas sin cambio que ya están en la bitácora se quedan: no se pueden borrar.

**Documentos que hay que poner al día.** El supuesto «Mismo valor» de `specs/039-bitacora-cambios/spec.md`, con una nota que remite a esta decisión.

---

## D-95. Una transición del flujo la registra Aprobación; Generación no duplica el cambio de estado del parcial

- **Estado:** Aceptada · **Fecha:** 2026-11-07 · **Decidido por:** autor de la tesis
- **Origen:** plan de F12-H02 (`specs/041-avanzar-etapas/research.md` §3)
- **Precisa a:** D-90 (la bitácora recibe todos los cambios que registra cada servicio)
- **Relacionadas:** MD-04, D-94

**Decisión.** Cuando un coordinador envía su parcial, la bitácora recibe **una** entrada: la transición que registra Aprobación (servicio Validación OCS), con quién, cuándo, desde qué estado, hacia cuál, la versión y el hash (RF-34, RF-44). Generación cambia el estado del parcial a enviado porque Aprobación se lo ordena (MD-04), pero no registra ese cambio aparte. Lo mismo vale para los cambios de estado que ordenen las historias siguientes (devolver, congelar, crear una versión nueva).

**Por qué.** Es un solo hecho del negocio. Dos entradas por el mismo envío, una de cada servicio, harían que la bitácora diga dos veces lo mismo con datos distintos y romperían «exactamente una entrada por transición» (SC-001 de F12-H02). El estado del parcial es consecuencia de la transición, no una decisión de Generación.

**Alternativas.** Que Generación registre el cambio del parcial y Aprobación no registre la transición: Generación no conoce las etapas ni el rol que la mueve. Las dos entradas: duplicado.

**Consecuencias.**
- La operación de Generación que marca el parcial no llama a su `RegistroDeCambios`. Su JavaDoc lo dice y una prueba lo comprueba.
- Las propuestas, las actividades y las justificaciones siguen registrándose en Generación como hasta ahora.

**Documentos que hay que poner al día.** Ninguno.

---

## D-96. `zlib1g` de `cloudflared` espera con una excepción de Grype hasta que Cloudflare reconstruya la imagen

- **Estado:** Aceptada · **Fecha:** 2026-11-08 · **Decidido por:** autor de la tesis
- **Origen:** el check «5 · imágenes» del PR #202 falla por CVE-2026-76844 y CVE-2026-85091 (altas) en `zlib1g` de la imagen de `cloudflared`
- **Sigue a:** D-81, que dejó `.grype.yaml` sin excepciones

**Decisión.** `.grype.yaml` agrega dos excepciones según D-54, una por CVE, solo para `zlib1g` 1:1.3.dfsg+really1.3.1-1+b1 de Debian, que es la versión de la imagen de `cloudflared`. Rigen desde el 2026-11-08 y vencen el 2026-12-08. Cuando Cloudflare publique una imagen con el arreglo (deb13u1), se sube su digest en `deploy/equipo/compose.demo.yml` y se quitan las excepciones.

**Por qué.** Las dos vulnerabilidades se publicaron después del último despliegue, y Debian ya tiene el arreglo. La imagen oficial más reciente sigue siendo la 2026.10.7, del 2026-10-30, y el MDD no la construye: solo Cloudflare puede reconstruirla. El binario `cloudflared` es Go enlazado estáticamente (comprobado con `file`), así que no carga la zlib del sistema. Además, el túnel sigue apagado (D-81): en el equipo de demostración corren 8 contenedores y ninguno es `cloudflared`. Mientras tanto, «5 · imágenes» bloquea `main` y todos los PR que tocan el despliegue.

**Alternativas.**
- Esperar a Cloudflare sin excepción: no se fusiona nada que toque el despliegue durante días.
- Construir una imagen propia de `cloudflared`, como D-80 hizo con PostgreSQL y Caddy: es otro componente que mantener, para un servicio que no corre.
- Quitar `cloudflared` de la demo: se pierde el túnel opcional de D-55.

**Consecuencias.**
- Las excepciones solo cubren esa versión de `zlib1g`. Si otra imagen la trae, Grype la sigue reportando.
- Al vencer, `deploy/sca/excepciones.sh` las quita y el check vuelve a fallar si la imagen no cambió.
- Antes de encender el túnel, la imagen tiene que estar sin esta excepción.

**Documentos que hay que poner al día.** Ninguno.

---

## D-97. Enviar a revisión exige el consolidado al día, su informe y cero inconsistencias abiertas; no notifica todavía

- **Estado:** Aceptada · **Fecha:** 2026-11-08 · **Decidido por:** autor de la tesis
- **Origen:** aclaraciones de F10-H03 (`specs/042-enviar-revision/spec.md`) y su plan (`research.md` §4, §7 y §8)
- **Precisa a:** MD-07 (enviar a revisión exige 0 duras y 0 blandas sin justificar)
- **Relacionadas:** RF-29, RF-32, RF-34, D-47, D-95; F10-H02 dejó para esta historia exigir el informe

**Decisión.**
- El Responsable de consolidación envía el distributivo de EN_CONSOLIDACION a la siguiente etapa activa (EN_REVISION_VRA por defecto) solo si se cumplen, en este orden:
  1. todos los parciales están enviados;
  2. la versión vigente está consolidada;
  3. el consolidado no está desactualizado;
  4. tiene informe sustentado;
  5. no quedan inconsistencias abiertas.
- Cada falta tiene su 409. El de las inconsistencias dice cuántas quedan, duras y blandas.
- La transición la registra Aprobación con la acción `CONSOLIDADO_ENVIADO_A_REVISION` (D-95).
- Esta historia no notifica al Vicerrector: lo hará F16-H01, a partir de las transiciones.
- Corregir una inconsistencia dura en EN_CONSOLIDACION exige devolver el parcial a su carrera, que es de F12-H05 (#211).

**Por qué.** RF-32 pide el consolidado con su informe sustentado. Enviar un consolidado viejo o sin sustento le daría al Vicerrector algo distinto de lo que se consolidó. Notificar ahora adelantaría parte de F16-H01 sin su bandeja. Como en D-47, no se inventa un requisito que tiene historia propia.

**Alternativas.**
- Exigir solo cero inconsistencias, como dice el issue: el informe y la consolidación quedarían opcionales.
- Una notificación mínima en esta historia: se rehace con F16-H01.
- Permitir que el Responsable edite en EN_CONSOLIDACION: choca con el parcial enviado sin cambios (F12-H02).

**Consecuencias.**
- Con los datos de prueba, el distributivo no puede pasar a revisión, porque tiene inconsistencias duras. El envío que pasa lo prueban las pruebas de integración hasta que llegue #211.
- El tercer «Entonces» del issue #55, que el Vicerrector recibe una notificación, se cumple con F16-H01.

**Documentos que hay que poner al día.** Ninguno.

---

## D-98. Devolver desde EN_CONSOLIDACION: varias carreras, cada una con su observación, y el distributivo vuelve a BORRADOR_CARRERA; no notifica todavía

- **Estado:** Aceptada · **Fecha:** 2026-11-08 · **Decidido por:** autor de la tesis
- **Origen:** aclaraciones de F12-H05 (`specs/043-devolver-parcial/spec.md`) y su plan (`research.md` §2, §4, §6 y §7)
- **Precisa a:** RF-34 («con devolución a cualquier etapa anterior y observaciones») y RF-36 («una devolución sin observación no se permite») para la etapa EN_CONSOLIDACION
- **Relacionadas:** MD-04, D-95, D-97; F12-H02 dejó la devolución a esta historia
- **Precisada por:** D-129 (la devolución desde EN_REVISION_VRA, que esta decisión dejó para F11-H02)

**Decisión.**
- El Responsable de consolidación devuelve, en una sola operación, el parcial de una o varias carreras, cada una con su observación de 10 a 500 caracteres. Es todo o nada.
- Los parciales devueltos quedan DEVUELTO y se editan como uno en elaboración; los demás siguen enviados. El distributivo vuelve a BORRADOR_CARRERA, y pasa otra vez a la siguiente etapa activa cuando la última carrera devuelta reenvía (F12-H02).
- Solo si EN_CONSOLIDACION admite devolución en la copia de la configuración del distributivo. Los procesos creados antes de esta decisión toman el valor de la plantilla.
- La devolución no crea una versión nueva (no hay firmas que anular, RF-59) ni deja el consolidado desactualizado: lo deja cualquier cambio posterior del coordinador, como antes.
- La transición es de un tipo propio, `DEVOLUCION`, con las observaciones. La registra Aprobación, con la acción `DISTRIBUTIVO_DEVUELTO` y una sola entrada (D-95).
- El coordinador ve la observación en el estado del flujo. No se le notifica: lo hará F16-H01, como en D-97.

**Por qué.** En EN_CONSOLIDACION todos los parciales están enviados y no se editan, así que una inconsistencia dura no se corrige sin devolver. Con una carrera por devolución, las demás esperarían a que la primera reenvíe. Volver a BORRADOR_CARRERA reutiliza el envío y el paso de etapa de F12-H02, y deja la regla «en EN_CONSOLIDACION nada se edita» intacta.

**Alternativas.**
- Que el distributivo siga en EN_CONSOLIDACION mientras la carrera corrige: hace falta un reenvío propio de esa etapa y aflojar la regla de que nada se edita en ella.
- Una carrera por devolución: más simple, pero lento con duras en varias carreras.
- Marcar el consolidado desactualizado al devolver: obliga a consolidar otra vez aunque nada cambie, y exige que Generación registre una transición de Aprobación.

**Consecuencias.**
- Devolver desde EN_REVISION_VRA, desde la firma o desde el OCS sigue siendo de sus historias (F13-H01, F12-H04, F14-H04).
- La migración `V4` de Validación OCS completa la copia de la configuración del proceso de 2026-I de la demo con la plantilla, que es la que usa.
- El primer «Entonces» del issue #211 se cumple sin notificación; el aviso al coordinador llega con F16-H01.

**Documentos que hay que poner al día.** Ninguno.

---

## D-99. Generación pregunta a Aprobación por un puerto propio si el consolidado admite cambios; desde EN_REVISION_VRA no cambia

- **Estado:** Aceptada · **Fecha:** 2026-11-08 · **Decidido por:** autor de la tesis
- **Origen:** el defecto #215, encontrado al comprobar F12-H05; aclaraciones de `specs/044-consolidado-en-revision/spec.md` y su plan (`research.md` §1 y §2)
- **Precisa a:** D-97 (lo que se envía a revisión es el consolidado con su informe y sus justificaciones)
- **Precisada por:** D-127 (en EN_REVISION_VRA, el rol de la etapa sí ajusta el consolidado, con un motivo)
- **Relacionadas:** MD-04, D-83, D-95, ADR-012 (interfaces publicadas en el proceso)

**Decisión.**
- Desde EN_REVISION_VRA en adelante no se puede consolidar, justificar una blanda ni adjuntar o reemplazar el informe. Se rechaza con `GENERACION_CONSOLIDADO_EN_REVISION` (409). Consultar y descargar siguen permitidos. Antes, todo como hasta ahora.
- Generación no copia la etapa: la pregunta en el momento de cada acción por un puerto propio, `EtapaDelConsolidado`, en una interfaz nombrada nueva (`requeridos`). Lo implementa Validación OCS, que ya depende de Generación. Así no hay ciclo entre los módulos.
- La lectura toma un bloqueo compartido de la fila del proceso dentro de la transacción de Generación, y el envío a revisión toma su momento dentro de su transacción bloqueada. Ninguna consolidación queda después de un envío.

**Por qué.** La confirmación de F10-H03 prometía que no se podría consolidar ni justificar durante la revisión, y no era cierto. Preguntar en el momento evita un estado copiado que se desincronice, y una devolución futura desde la revisión levanta el bloqueo sola.

**Alternativas.**
- Que Aprobación le ordene a Generación cerrar el consolidado al enviar: exige estado nuevo, una migración y compensar si la transacción de Aprobación falla.
- Un evento de cambio de etapa: es eventual y deja pasar una consolidación justo después del envío.
- Una interfaz publicada de Validación OCS que Generación use: crea un ciclo entre los módulos.

**Consecuencias.**
- Generación necesita una implementación del puerto para arrancar; en el proceso `distributivo` la da Validación OCS, y sus pruebas de Spring usan un doble.
- El patrón sirve para las historias de firma: Generación puede preguntar lo mismo antes de cualquier cambio.

**Documentos que hay que poner al día.** Ninguno.

---

## D-100. Aprobar el contenido congela la versión: Generación congela por orden de Aprobación y Aprobación registra el paso a CONGELADO_EN_FIRMA; no notifica todavía

- **Estado:** Aceptada · **Fecha:** 2026-11-10 · **Decidido por:** autor de la tesis
- **Origen:** F13-H01 (#60); aclaraciones de `specs/045-congelar-version/spec.md` y su plan (`research.md` §1 a §6)
- **Precisada por:** D-127 (aprobar exige 0 duras y 0 blandas sin justificar, MD-07)
- **Relacionadas:** RF-38, RF-40, RF-59, MD-04, D-95, D-99; diseño de firmas §2

**Decisión.**
- Aprobar el contenido es del rol de EN_REVISION_VRA en la copia de la configuración (VICERRECTOR), con el permiso `DISTRIBUTIVO:APROBACION`. Sin comentario.
- Son dos transacciones, como enviar o devolver un parcial: Generación congela la versión vigente con la versión bloqueada, de forma idempotente, y devuelve el número y el hash del distributivo; después Aprobación, con el proceso bloqueado, registra el `PASO_DE_ETAPA` de EN_REVISION_VRA a CONGELADO_EN_FIRMA con esa versión y ese hash. La bitácora recibe una entrada `CONTENIDO_APROBADO`. Generación no registra el cambio de estado de la versión (D-95).
- Todo paso hacia CONGELADO_EN_FIRMA congela antes la versión: también el envío a revisión cuando EN_REVISION_VRA está desactivada.
- Una versión CONGELADA rechaza toda edición (propuestas, actividades, consolidar, justificar e informe) con `GENERACION_VERSION_CONGELADA` (409). Es una regla de la versión, no de la etapa, y se comprueba antes que la del parcial enviado y la de la revisión (D-99).
- No notifica todavía (F16-H01).

**Por qué.** La versión es de Generación y la etapa es de Aprobación (MD-04). El paso idempotente permite completar una aprobación cortada a mitad volviendo a aprobar, sin compensaciones. El hash es el mismo que llevan las transiciones anteriores, así que la congelación se compara con el envío a revisión.

**Alternativas.**
- Congelar en Aprobación con una copia del contenido: duplica datos de Generación.
- Un tipo de transición nuevo, `CONGELACION`: exige migración y no dice nada que la etapa de llegada no diga.
- Reusar `GENERACION_PARCIAL_NO_EDITABLE`: no dice por qué ni qué hacer.

**Consecuencias.**
- Si falla la segunda transacción, la versión queda congelada y la etapa en EN_REVISION_VRA hasta que se vuelva a aprobar; la pantalla sigue ofreciendo aprobar.
- Sin migraciones: la columna `estado` de la versión ya admite `CONGELADA`.

**Documentos que hay que poner al día.** Ninguno.

---

## D-101. El documento firmable se genera al entrar en firma: Aprobación le entrega la cadena a Firma después de confirmar; Firma genera el PDF/A, lo guarda por su hash y reintenta a pedido

- **Estado:** Aceptada · **Fecha:** 2026-11-11 · **Decidido por:** autor de la tesis
- **Origen:** F13-H02 (#61); aclaraciones de `specs/046-pdfa-consolidado/spec.md` y su plan (`research.md` §1 a §9)
- **Relacionadas:** RF-38, RF-58, RNF-POR-01, MD-05, ADR-006, ADR-018, D-46, D-83, D-88, D-100; diseño de firmas §3 y §4

**Decisión.**
- **Cuándo.** Al pasar a CONGELADO_EN_FIRMA, por cualquiera de sus caminos, Validación OCS guarda en la transacción del paso un evento interno con la versión, el hash, la cadena de firmas de la copia de la configuración y el rol de la etapa. Después de confirmar, su oyente se los entrega a Firma por la API publicada `PrepararDocumentoFirmable` (MD-05). La aprobación no espera al PDF. Firma no conoce el flujo ni depende de Validación OCS.
- **Qué.** El PDF/A-2b del consolidado con OpenHTMLtoPDF y PDFBox, el camino de B00-S01:
  - el resumen por carrera, los totales y el detalle por docente;
  - el pie con la versión y el hash de contenido en cada página;
  - en la última página, el bloque de firmas con el cargo y el nombre de cada firmante y un campo de firma vacío por cada uno.
- **Verificación.** veraPDF en las pruebas y en el script de punta a punta, no en el proceso: necesita JAXB 2.3 y Spring Boot trae JAXB 4 (D-46).
- **Archivo.** Firma tiene su propio almacén en el volumen de D-88, en `documentos/`, nombrado por el SHA-256 del PDF y escrito con `CREATE_NEW`: nunca se sobrescribe ni se borra. El puerto de Generación no sube a la plataforma.
- **Una generación por versión**, con la fila de la generación bloqueada y el documento único por versión. Una entrada `DOCUMENTO_FIRMABLE_GENERADO` en la bitácora, del servicio `firma`.
- **Fallo.** Se registra con su motivo y no se relanza: si se relanzara, el reenvío de publicaciones regeneraría el PDF cada 30 s. El reintento lo pide el rol de la etapa con «Generar el PDF», de forma idempotente.
- **Firmantes.** El árbol de la copia de la configuración. El Rector y el Vicerrector académico, de sus cargos vigentes en Datos; el Responsable de consolidación, de su designación del periodo en Roles, con su nombre de Usuarios.

**Por qué.**
- MD-05 fija que Aprobación entrega la cadena y Firma informa por eventos. Así F14 puede publicar `CadenaDeFirmasCompleta` y `RechazoEnFirma` sin ciclo.
- Generar después de confirmar separa la aprobación del PDF, como pidió el autor.
- Nombrar por el hash hace el archivo verificable y sin colisiones.

**Alternativas.**
- Que Firma escuche un evento de Aprobación y le pregunte la etapa y el árbol: contra MD-05.
- Generar dentro de la aprobación: la ata a Firma.
- veraPDF en el proceso: JAXB 2.3 en el classpath de producción.
- `:plataforma:archivos`: un módulo para dos clases con reglas distintas.

**Consecuencias.**
- El PDF no es reproducible byte a byte (lleva su fecha de creación): el documento firmable es el primero que se registra.
- Los scripts que llegan a CONGELADO_EN_FIRMA limpian también `firma` y `documentos/`.
- La bitácora admite el servicio `firma`.

**Documentos que hay que poner al día.** Ninguno.

---

## D-102. El firmante esperado de cada paso se fija al generar el documento; la cuenta de usuario guarda la identificación de la persona

- **Estado:** Aceptada · **Fecha:** 2026-11-14 · **Decidido por:** autor de la tesis
- **Origen:** F14-H01 (#62); aclaraciones de `specs/047-firmas-pendientes/spec.md` y su plan (`research.md` §1 a §4)
- **Relacionadas:** RF-38, RF-58, ADR-003, ADR-007, ADR-023, D-101; diseño de firmas §5.1 y §9

**Decisión.**
- **Quién firma cada paso.** Al generar el documento firmable, Firma guarda el firmante esperado de cada paso. Es la misma persona cuyo nombre imprime el PDF:
  - el usuario designado Responsable del periodo, para «Elaborado por»;
  - la identificación del docente del cargo vigente de Vicerrector o de Rector, para «Revisado por» y «Aprobado por».
  
  No cambia si después cambian la designación o el cargo. Rehacer el documento es de F12-H04.
- **La persona, no el rol.** Está en turno quien es el firmante esperado del primer paso sin firma. Tener el rol del paso no basta.
- **La identificación de la cuenta.** La cuenta de usuario guarda la identificación de la persona, opcional y única, con el formato de Docentes. Firma la pide a Usuarios por una ruta interna con token de proceso. No viaja en el token ni en las respuestas públicas, porque es un dato personal (principio IX). Los usuarios de la demostración del Rectorado y del Vicerrectorado reciben la de los cargos vigentes de los datos de prueba.
- **El archivo vigente.** Es el resultante de la última firma, o el original. Solo lo descarga el firmante en turno, y Firma recalcula su SHA-256 antes de entregarlo.
- **El 403 común.** Lo recibe cualquier otro, sin saber si el documento existe ni de quién es el turno.

**Por qué.**
- El firmante debe ser quien figura en el PDF. Si el turno siguiera al cargo vigente, podría tocarle a alguien cuyo nombre no está impreso.
- Las cuentas no tenían cómo enlazarse con el docente de un cargo. La identificación es el dato que ya usan Docentes y la carga de autoridades.
- Una ruta interna, y no el token, para que la identificación no llegue al navegador.

**Alternativas.**
- Cualquiera con el rol del paso: lo vería alguien distinto de quien figura en el PDF.
- Calcular el firmante en cada consulta: sigue al cargo vigente, no al nombre impreso.
- La identificación en el token: la expone al navegador y a todos los servicios.
- Una entidad que enlace usuario y docente en Docentes: F03-H04 traerá la entidad docente; hoy basta el dato en la cuenta.

**Consecuencias.**
- Los documentos generados antes de F14-H01 no tienen firmante esperado y no aparecen como pendientes de nadie. En la demostración no hay ninguno.
- La identificación de las cuentas se carga con los usuarios de la demostración. No hay pantalla para editarla.
- `firmante_esperado` es inmutable para el rol del proceso. Su clave foránea apunta a la generación, cuyo dueño conserva UPDATE para la verificación con `FOR KEY SHARE`.

**Documentos que hay que poner al día.** El modelo de dominio (§6 y §7): `PasoCadena` y «Firmante en turno» hablan de un «usuario asignado». Para los pasos de autoridad, el asignado es una identificación que se resuelve a la cuenta al consultar.

---

## D-103. La validación del PDF firmado: cuatro comprobaciones en orden, la firma es la validación aceptada y la lista de confianza va en la imagen

- **Estado:** Aceptada · **Fecha:** 2026-11-14 · **Decidido por:** autor de la tesis
- **Origen:** F14-H02 (#63); aclaraciones de `specs/048-validar-firma/spec.md`, su plan (`research.md` §1 a §9) y su análisis (C1 y C2)
- **Relacionadas:** RF-39, D-23, D-46, ADR-017, ADR-007, D-101, D-102; diseño de firmas §5.1, §6 y §9
- **Modifica a:** constitución, principio IX (enmienda de parche 2.2.0 → 2.2.1)

**Decisión.**
- **Las comprobaciones de F14-H02**, en este orden:
  1. el mismo documento: el archivo subido empieza con todos los bytes del vigente (si es igual, la comprobación siguiente lo rechaza por no tener firma nueva);
  2. una sola firma nueva: un diccionario de firma más que el vigente, así que vale si el firmante llena el campo vacío del paso o agrega uno;
  3. la integridad: la firma nueva termina en el final del archivo, su CMS se lee sin el relleno de ceros y se verifica con la llave pública (D-46);
  4. la confianza: PKIX hasta una raíz de la lista, sin revocación, a la fecha del `signingTime` firmado.

  Una comprobación que depende de otra rechazada queda «no evaluada». La vigencia al subir, la persona por el CN y el orden por la persona son de F14-H03.
- **La firma es la validación aceptada.** Una sola tabla, `validacion_firma`, guarda cada subida del firmante en turno, aceptada o rechazada. La firma de un paso es su fila aceptada; un índice único parcial impide dos. El archivo vigente es el de la firma de mayor orden; sin firmas, el original.
- **Validar fuera de la transacción.** El turno, la lectura del vigente y la validación van fuera (D-83). Al registrar, se bloquea la generación y se vuelve a comprobar que nadie firmó entretanto; si alguien lo hizo, la subida se rechaza por «mismo documento».
- **La lista de confianza** son certificados PEM en `backend/servicios/firma/src/main/resources/firma/raices/`, cargados al arrancar según `mdd.firma.raices`:
  - por defecto, la CA de prueba y la raíz pública del BCE: es la **configuración de demostración**, la del perfil local, la CI de punta a punta y la demo;
  - las pruebas del servicio cargan solo la CA de prueba;
  - una instalación de producción reemplaza la lista por las raíces de las entidades acreditadas, sin la CA de prueba (principio IX, S-10);
  - sin raíces, o con un archivo ilegible, el proceso no arranca. No hay interruptor que apague la validación (ADR-017).
- **Gitleaks** admite `.crt` solo en esa carpeta, además de la CA de prueba. Un `.p12`, `.pem` o una llave siguen rechazados ahí. El principio IX se enmienda en parche (2.2.1) para decirlo.
- **La firma de los scripts** la hace `deploy/herramientas/FirmarDePrueba.java`, con los certificados ficticios de la CA de prueba y las bibliotecas del contenedor `distributivo`, sin dependencias nuevas.

**Las raíces versionadas** (una prueba de Firma comprueba sus huellas):

| Archivo | Sujeto | Vigencia | SHA-256 del certificado |
|---|---|---|---|
| `ca-prueba.crt` | CN=CA de Prueba MDD Demo, O=MDD Demo, C=EC (`ca-prueba/generar.sh`; regenerada en F14-H03, D-104, con los firmantes de los nombres impresos) | 2024-01-01 a 2036-12-31 | `06d4975906b5daab705a32c50822fdcfce2a473318bc91f0004c4ff66a04bf17` |
| `bce-raiz.crt` | CN=AUTORIDAD DE CERTIFICACION RAIZ DEL BANCO CENTRAL DEL ECUADOR, OU=ENTIDAD DE CERTIFICACION DE INFORMACION-ECIBCE, O=BANCO CENTRAL DEL ECUADOR, L=QUITO, C=EC | 2011-08-08 a 2031-08-08 | `11c7c59be9d21d216f0e8151378d53d03b314060559adc49da161ec4f7829bec` |

La raíz del BCE se sacó de la cadena que trae el certificado de firma del autor (`openssl pkcs12 -cacerts -nokeys`): solo el certificado público de la raíz, autofirmado, con `CA:TRUE` y sin llave. Ni el certificado del autor ni su intermedia entran al repositorio.

**Por qué.**
- La validación del spike ya funcionó con las firmas reales de FirmaEC (D-46). Contar firmas, no campos, no depende de cómo firma FirmaEC un PDF con campos vacíos, que el spike no vio.
- Separar la firma de su informe obligaría a una clave foránea entre dos tablas inmutables, que PostgreSQL rechaza para el dueño sin UPDATE (F13-H02).
- Poner las raíces en la imagen evita cambiar el `compose` de la demo, y la raíz del BCE es pública.

**Alternativas.**
- EU DSS para la validación y el informe: queda como trabajo futuro (ADR-007).
- La cadena a la fecha de la subida: mezclaría la vigencia (F14-H03) con la confianza.
- Montar las raíces con `compose`, o tenerlas en un archivo local fuera del repositorio.
- Guardar la raíz del BCE en la carpeta de la CA de prueba: evita la enmienda, pero mezcla una raíz real con la de prueba.

**Consecuencias.**
- `bcpkix-jdk18on` pasa al código de Firma, solo en sus adaptadores (ArchUnit).
- La bitácora suma `FIRMA_ACEPTADA` y `FIRMA_RECHAZADA` del servicio `firma`.
- La limpieza de los scripts borra `validacion_firma` antes que las otras tablas de Firma.

**Documentos que hay que poner al día.** El modelo de dominio (§5.4 y §7.5):
- `Firma` es una entidad de `PasoCadena`; aquí es la validación aceptada del paso;
- `ResultadoValidacion` incluye la vigencia, el paso en turno y la identidad, que llegan con F14-H03;
- faltan «Comprobación» (cada una de las de la validación básica, con su resultado: aprobada, rechazada o no evaluada) y «Firma nueva» (la firma que el archivo subido tiene de más sobre el vigente).

---

## D-104. El firmante se reconoce por el CN igual al nombre impreso; la última firma completa la cadena y el distributivo pasa a EN_OCS

- **Estado:** Aceptada · **Fecha:** 2026-11-14 · **Decidido por:** autor de la tesis
- **Origen:** F14-H03 (#64); aclaraciones de `specs/049-completar-cadena/spec.md` y su plan (`research.md` §1 a §8)
- **Relacionadas:** RF-38, RF-39, RF-58, D-23, D-102, D-103, ADR-017, ADR-007, MD-05; diseño de firmas §6 y §7

**Decisión.**
- **Tres comprobaciones más,** después de las cuatro de D-103, en este orden:
  1. **vigencia:** el certificado de la firma nueva está vigente al momento de subir;
  2. **orden:** si el CN es el nombre impreso de un paso posterior, y no el del paso en turno, la firma está fuera de orden;
  3. **firmante:** el CN es el nombre que el PDF imprime en el paso en turno.

  Se comparan normalizados (D-23): mayúsculas, sin tildes ni diéresis salvo la Ñ, y espacios unificados. El CN se busca por su tipo en el sujeto; el número de serie del sujeto no se usa. No distingue homónimos.
- **El nombre impreso se guarda** con cada firmante esperado al generar el documento (V5 de `firma`). Un paso sin nombre guardado, de un documento anterior, no acepta firmas.
- **La cadena completa.** Con la última firma aceptada, Firma publica `CadenaDeFirmasCompleta` (periodo y versión) en la misma transacción, en su API publicada. Aprobación lo escucha después de confirmar y pasa el distributivo de CONGELADO_EN_FIRMA a EN_OCS como `sistema`. Un aviso repetido no agrega otra transición; en otra etapa o con otra versión no hace nada.
- **La CA de prueba se regenera** con tres firmantes ficticios cuyo CN es el nombre que el PDF imprime en cada paso con los datos de prueba, y uno vencido. Cambia su huella en D-103.
- **El nombre local del autor** (ADR-017, punto 3): `MDD_FIRMA_NOMBRE_LOCAL` en su `.env`, que Git ignora. Si tiene valor, es el nombre impreso y esperado de todos los pasos; quién está en turno no cambia. La demo y la CI no la definen.

**Por qué.**
- D-23 ya decidía la identidad por el CN. Guardar el nombre al generar sigue a D-102: el que firma es el que figura en el PDF.
- El evento en la API de Firma deja la dependencia de Aprobación hacia Firma, sin ciclo (MD-05), y el registro de publicaciones lo reintenta (ADR-018).
- Las pruebas de punta a punta necesitan certificados con el CN de cada paso.

**Alternativas.**
- La cédula o el número de serie del sujeto: cambia D-23 y depende de qué pone cada entidad en ese campo.
- Releer el nombre del PDF o volver a pedirlo a Datos: frágil, o sigue al cargo vigente en vez del nombre impreso.
- Que Firma llame a Aprobación: crea el ciclo que MD-05 evita.
- Una CA en memoria en cada prueba: el perfil de la CI tendría que cambiar su lista de confianza.

**Consecuencias.**
- Los resultados de validación tienen siete comprobaciones; los anteriores, de cuatro, se leen con las tres nuevas como «no evaluadas».
- Cuatro códigos nuevos: `FIRMA_CERTIFICADO_NO_VIGENTE`, `FIRMA_FUERA_DE_ORDEN`, `FIRMA_FIRMANTE_EQUIVOCADO` y `FIRMA_PASO_SIN_NOMBRE`.
- El autor, con `MDD_FIRMA_NOMBRE_LOCAL`, deja su nombre en la base local; `down -v` lo borra.

**Documentos que hay que poner al día.** El modelo de dominio (§7.5): «Firmante en turno» dice «usuario asignado»; aquí es la persona cuyo nombre impreso coincide con el CN. No hay entrada para «Vigencia» del certificado.

---

## D-105. El rechazo en firma lo registra Firma y cierra el documento; el distributivo vuelve a revisión como el sistema y no se aprueba otra vez sin versión nueva

- **Estado:** Aceptada · **Fecha:** 2026-11-15 · **Decidido por:** autor de la tesis
- **Origen:** F14-H04 (#65); aclaraciones de `specs/050-rechazar-en-firma/spec.md` y su plan (`research.md` §1 a §9)
- **Relacionadas:** RF-36, RF-59, D-98, D-101, D-102, D-103, D-104, ADR-018, MD-05; diseño de firmas §2 y §7

**Decisión.**
- **Firma registra el rechazo** (`rechazarEnFirma()`), solo del firmante en turno de D-102; a los demás, el 403 común. La observación, de 10 a 500 caracteres recortada (como D-98), se valida después del turno.
- **Un rechazo por documento,** en `firma.rechazo_en_firma` (V6), solo de inserción. Con él nadie está en turno: el documento queda cerrado para la lista, la descarga, la subida y otro rechazo, que reciben el 403 común.
- **La carrera con la subida.** El rechazo bloquea la generación como la subida (D-103) y se registra solo si las firmas son las que vio; si no, quien rechaza ya no está en turno. Una subida aceptada que llega después del rechazo se registra como rechazada por «mismo documento», como la subida tardía.
- **El aviso.** En la misma transacción, Firma publica `RechazoEnFirma` (periodo, versión, paso, rol, quién, cuándo y la observación) en su API publicada. Aprobación lo escucha después de confirmar y pasa el distributivo de CONGELADO_EN_FIRMA a la etapa activa anterior, EN_REVISION_VRA con la configuración por defecto, como `sistema`, con una transición `RECHAZO_EN_FIRMA` y el rechazo en `validacionocs.rechazo_en_firma` (V5). Repetido, en otra etapa o con otra versión, no hace nada.
- **Aprobar otra vez se bloquea** con `VALIDACIONOCS_REQUIERE_VERSION_NUEVA` mientras la última transición sea el rechazo: al aprobar el contenido y al enviar a revisión cuando eso congela la versión. La versión nueva y la anulación de las firmas son de F12-H04.
- **Las firmas aceptadas** antes del rechazo y el archivo vigente se conservan.
- **La prueba de punta a punta** va en un script aparte, `probar_rechazo_en_firma.sh`.

**Por qué.**
- El turno ya es de Firma; cerrar el documento con su propia fila hace que la regla «nadie en turno» se cumpla en todas las operaciones sin tocarlas.
- El evento sigue el camino de `CadenaDeFirmasCompleta` (D-104): Firma no conoce el flujo y el registro de publicaciones lo reintenta (MD-05, ADR-018).
- Congelar otra vez la misma versión pediría a Firma el mismo documento, que devolvería el rechazado (D-101).

**Alternativas.**
- Una transición «rechazar» en Aprobación que pregunte el turno a Firma: Aprobación conocería al firmante esperado y Firma no sabría que el documento está cerrado.
- Generar un documento nuevo para la misma versión al aprobar otra vez: adelanta parte de F12-H04 sin una versión que lo justifique.
- Volver siempre a EN_REVISION_VRA: rompería el flujo si una copia de la configuración la desactiva.

**Consecuencias.**
- Dos códigos nuevos: `FIRMA_OBSERVACION_INVALIDA` y `VALIDACIONOCS_REQUIERE_VERSION_NUEVA`.
- Hasta F12-H04, un distributivo rechazado en firma no sale de la etapa a la que volvió. **Límite:** si una copia desactiva EN_CONSOLIDACION y EN_REVISION_VRA, vuelve a BORRADOR_CARRERA con todos los parciales enviados, y tampoco hay acciones hasta la versión nueva.
- La notificación del rechazo es de F16-H01.

**Documentos que hay que poner al día.** Ninguno: el glosario ya tiene «Rechazo en firma», `RechazoEnFirma` (§6), `rechazarEnFirma()` (§5) y `Observacion`, con los mismos nombres. Dice que vuelve «a EN_REVISION_VRA»; con la configuración por defecto es así.

## D-106. El rechazo en firma crea la versión nueva y anula las firmas; Aprobación lo ordena y la transición VERSION_NUEVA levanta el bloqueo

- **Estado:** Aceptada · **Fecha:** 2026-11-15 · **Decidido por:** autor de la tesis
- **Origen:** F12-H04 (#59); aclaraciones de `specs/051-version-nueva/spec.md` y su plan (`research.md` §1 a §9)
- **Relacionadas:** RF-34, RF-59, MD-01, MD-04, MD-05, D-83, D-95, D-99, D-100, D-101, D-105, ADR-018; diseño de firmas §2 y §7

**Decisión.**
- **Al recibir el rechazo en firma**, Aprobación hace tres pasos, como la aprobación de D-100:
  1. comprueba que el proceso sigue en CONGELADO_EN_FIRMA con esa versión; si no, no hace nada;
  2. ordena a Generación crear la versión nueva, en la transacción de Generación;
  3. con el proceso bloqueado, registra `RECHAZO_EN_FIRMA` y `VERSION_NUEVA` y guarda el aviso para Firma.

  Un reenvío repite el paso 2, que es idempotente, y completa el 3.
- **Generación** pasa la versión congelada a ANULADA y crea la siguiente, EDITABLE, con el motivo `RECHAZO_EN_FIRMA`, `sistema` y el momento (V8).
  - Copia, con la versión bloqueada y en una transacción, los parciales con su estado, las propuestas, las actividades, las justificaciones, las consolidaciones y los informes.
  - La consolidación conserva su momento, así que no queda desactualizada.
  - El informe comparte su archivo: el índice único de la clave pasa a `(version_id, clave)`.
  - Como D-95, Generación no anota el cambio en su registro.
- **Firma anula** por orden de Aprobación, con un oyente después de confirmar, como la preparación del documento de D-101.
  - Una fila en `firma.anulacion_de_firmas` (V7), solo de inserción, con el motivo y cuántas firmas.
  - Las firmas y sus archivos no cambian. Con la anulación, nadie está en turno.
  - Publica `FirmasAnuladas`; todavía no lo escucha nadie (F16).
- **La transición `VERSION_NUEVA`** (de la etapa a la que volvió a la misma, por `sistema`) deja atrás el rechazo, así que la regla de D-105 deja aprobar la versión nueva sin cambiar. Aprobarla congela la versión nueva y genera su documento con la cadena desde F1.
- **El estado del flujo** muestra el rechazo, la versión anulada y la nueva, desde el rechazo hasta la siguiente congelación.
- **Ningún código nuevo** en el catálogo: crear y anular no son operaciones de la API.

**Por qué.**
- MD-04 y MD-05: Aprobación ordena a Distributivo y a Firma; la dependencia sigue de Aprobación hacia los dos, y cada servicio guarda en su esquema y su transacción.
- La versión es el agregado de MD-01; copiarla entera con la versión bloqueada (D-83) evita estados intermedios. En EN_REVISION_VRA nadie la edita (D-99).
- Una transición deja en el flujo y en la bitácora quién y cuándo creó la versión (RF-34).

**Alternativas.**
- Una sola transacción para Generación y Aprobación: ataría los dos esquemas; D-100 ya eligió no hacerlo.
- Que Firma anule sola al registrar el rechazo: el autor eligió que lo ordene Aprobación, que sirve igual para una devolución desde EN_OCS.
- Marcar cada firma anulada en `validacion_firma`: exigiría `update` en una tabla solo de inserción.
- Copiar los bytes del informe a un archivo nuevo: duplica el archivo y escribe fuera de la transacción.
- Quitar el bloqueo de D-105: un rechazo sin versión nueva, por un fallo a medias, dejaría aprobar la versión anulada.

**Consecuencias.**
- El 409 `VALIDACIONOCS_REQUIERE_VERSION_NUEVA` se conserva, pero ya no se alcanza en el flujo normal.
- La rama «sigue congelada» del aviso de la versión congelada, de F14-H04, se quita: ya no se alcanza.
- `probar_rechazo_en_firma.sh` aprueba la versión nueva en lugar de esperar el 409.
- Una tabla nueva que dependa de la versión tendrá que copiarse al crear la versión nueva.

**Documentos que hay que poner al día.** El glosario (`sdd/modelo_dominio.md`, `VersionDistributivo`): sus motivos de una versión nueva suman «rechazo en firma», hecho el 2026-11-15 en el `.md`; falta el `.docx`. Los demás nombres ya estaban: `crearVersionNueva()`, `anularFirmas()`, `FirmasAnuladas` y ANULADA.

## D-107. La resolución del OCS la registra Aprobación con su PDF en el volumen, y registrarla pasa el distributivo a APROBADO

- **Estado:** Aceptada · **Fecha:** 2026-11-15 · **Decidido por:** autor de la tesis
- **Origen:** F15-H01 (#66); aclaraciones de `specs/052-resolucion-ocs/spec.md` y su plan (`research.md` §1 a §10)
- **Relacionadas:** RF-37, D-16, D-19, D-88, D-95, D-104, ADR-007; diseño de firmas §2

**Decisión.**
- **Registrar es aprobar.** `POST /api/validacionocs/periodos/{periodo}/resolucion` (número, fecha y PDF), con `RESOLUCION_OCS:ESCRITURA` y el rol de la etapa EN_OCS de la copia de la configuración. Con el proceso bloqueado, registra el paso de EN_OCS a APROBADO con la resolución y su entrada `RESOLUCION_REGISTRADA` en la bitácora. Después no se corrige: solo una reforma (F18-H02) cambia una versión aprobada.
- **Las reglas:**
  - el número, de 1 a 60 caracteres recortado, sin formato fijo;
  - la fecha, entre el día de la entrada en EN_OCS y hoy, en `America/Guayaquil`;
  - el PDF, comprobado por su inicio y su fin, de hasta 10 MB, como el informe sustentado. Sus firmas no se abren (D-19).
- **El archivo** va al volumen del proceso (D-88), en `resoluciones/<sha256>.pdf`, antes de la transacción; el nombre por hash hace la escritura idempotente.
- **Los datos.** La resolución va en `validacionocs.resolucion_ocs` (V7), con su transición y única por versión aprobada.
- **El avance genérico desde EN_OCS** responde 409 `VALIDACIONOCS_REQUIERE_RESOLUCION`.
- **La consulta.** El estado del flujo trae la acción `REGISTRAR_RESOLUCION` y, solo a quien tiene `RESOLUCION_OCS:LECTURA` (D-16), la resolución; el PDF se descarga con ese permiso. Roles V9 lo suma a VICERRECTOR, RECTOR y MIEMBRO_OCS; SECRETARIA_GENERAL y ADMINISTRADOR ya lo tenían. Los coordinadores y el Responsable de consolidación no la ven.
- **La pantalla.** La Secretaría general no abre «Consolidado del periodo»: no lee el consolidado (D-16). Registra en una pantalla propia, «Resolución del OCS» (`/resolucion-ocs`), para quien tiene `RESOLUCION_OCS` de lectura o de escritura, con el periodo y el estado del flujo (decisión del autor, durante la implementación).
- **Sin evento por ahora.** `ResolucionRegistrada` no se publica todavía: lo agregará la historia que lo escuche (F18-H01 o F16).
- **Ocho códigos nuevos** en el catálogo.

**Por qué.**
- La resolución es una entidad de `ProcesoAprobacion` (glosario), y el autor decidió que la guarde Aprobación y que registrar sea aprobar.
- El bloqueo del proceso resuelve dos registros a la vez, como en F12.
- La unicidad por versión deja lugar a la reforma.

**Alternativas.**
- Guardar el PDF en Firma como documento `RESOLUCION_OCS`: Firma no valida esa firma, y la resolución no es un documento de la cadena.
- Registrar y aprobar en dos pasos: permitiría corregir antes de aprobar, a cambio de una acción más.
- Admitir cualquier fecha hasta hoy: una resolución anterior a las firmas no aprueba la versión firmada.
- Mostrar la resolución con el permiso de leer el flujo: la verían los coordinadores y el Responsable de consolidación, contra la matriz D-16.

**Consecuencias.**
- `probar_documento_firmable.sh` suma tres pasos, y `MDD_CONSERVAR=EN_OCS` lo deja en EN_OCS para el recorrido a mano.
- La votación electrónica (C-15), la devolución desde EN_OCS, publicar y las notificaciones quedan para sus historias.

**Documentos que hay que poner al día.** Ninguno: el glosario ya tiene `ResolucionOcs`, `registrarResolucion()`, «Resolución del OCS» y SECRETARIA_GENERAL.

---

## D-108. Las notificaciones de cada transición: Aprobación decide el rol y arma el mensaje, Notificaciones resuelve los usuarios con Roles en su proceso y la bandeja solo pide sesión

- **Estado:** Aceptada · **Fecha:** 2026-11-15 · **Decidido por:** autor de la tesis
- **Origen:** aclaraciones de F16-H01 (`specs/053-notificaciones-internas/spec.md`) y su plan (`research.md` §1 a §8)
- **Cumple a:** D-97, D-98 y D-100, que dejaron sus notificaciones para F16-H01
- **Precisada por:** D-129 (la devolución desde la revisión notifica al rol de EN_CONSOLIDACION, sin carrera)
- **Relacionadas:** RF-41, V-09, MD-03, MD-09, ADR-018, ADR-024, D-16, D-90; principios V, VI, VII, IX y X

**Decisión.**
1. **Qué notifica.** Toda transición que registra Aprobación:
   - el envío de un parcial;
   - el paso de etapa;
   - la devolución;
   - el rechazo en firma;
   - la versión nueva.

   Las 8 operaciones que guardan transiciones llaman, en su transacción, al puerto `NotificacionDeTransiciones`. Este publica un `validacionocs.NotificacionesSolicitadas` por transición hacia `notificaciones` (ADR-018).
2. **A quién.** A los usuarios activos con el rol responsable de la etapa de llegada, según la copia de la configuración del proceso. Hay cuatro reglas:
   - en el envío de un parcial, el rol de la siguiente etapa activa;
   - en una devolución, los coordinadores de cada carrera devuelta, con su observación;
   - RESPONSABLE_CONSOLIDACION son quienes tienen el rol asignado y, además, el designado del periodo (el autor lo cambió durante la implementación: en la demo, quien consolida tiene el rol fijo, y el designado firma F1);
   - nunca el autor de la transición.
3. **Quién decide qué.** Se reparte así:
   - Aprobación decide el rol y arma el título, el detalle y el enlace de cada mensaje.
   - Una carrera se nombra por su nombre en Académico (el autor lo pidió en el recorrido a mano). Aprobación lo pide por la ruta interna del proceso `datos` (ADR-023), solo en el envío de un parcial y en la devolución. Esas dos operaciones ya piden a Académico el estado del periodo, así que no suman una dependencia. Si Académico no responde, el título lleva el código y la transición sigue.
   - Notificaciones, en el proceso `identidad`, resuelve el rol a usuarios con un caso de uso nuevo de Roles (`ConsultarDestinatarios`) y con `ListarUsuarios`, por sus puertos de entrada.
   - Los destinatarios se fijan al recibir.
4. **La bandeja.** Las notificaciones viven en `notificaciones.notificacion`, una por evento, destinatario y carrera.
   - Solo cambia `leida_en`, y una vez. No se borran: lo impiden un disparador y el `REVOKE`.
   - La bandeja, el número sin leer y marcar como leída solo piden sesión, sin `x-mdd-permiso`. Cada usuario ve lo suyo, por el `sub` del token. La de otro responde 404.
   - El mínimo privilegio (constitución, RNF-SEG-03) se valida en el servidor por el destinatario, como en `renovarSesion`: no hay nada que un rol pueda y otro no.
   - La matriz D-16 no cambia, y `PermisosNotificacionesTest` comprueba que las tres operaciones piden sesión.
5. **La SPA.** Una campana en la barra superior consulta el número cada 30 s y al volver el foco. Abrir una notificación la marca y lleva a su enlace con `?periodo=` de la notificación. «Oferta del periodo», «Consolidado del periodo» y «Resolución del OCS» toman ese periodo en vez del de por omisión (el recorrido a mano llegó a 2026-II con la notificación de 2026-I). El enlace del contrato no cambia.

**Por qué.**
- El glosario hace de Notificaciones un contexto genérico que recibe «notificar a estos roles o usuarios este hecho» y solo depende de Identidad.
- Aprobación ya conoce el rol de cada etapa.
- Roles, en el mismo proceso que Notificaciones, conoce las designaciones y las carreras.
- El evento persistente cumple MD-03: no se pierde si `identidad` está caída y llega una sola vez.
- Un permiso que tendrían los diez roles no protege nada (principio X): el límite real es el destinatario.

**Alternativas.**
- Aprobación resuelve los usuarios: consultaría a Roles por HTTP en la transacción del usuario.
- Notificaciones lee la configuración del flujo: dependería de Aprobación.
- Notificaciones arma los textos: tendría que conocer cada tipo de transición.
- El permiso `NOTIFICACIONES:LECTURA` para todos los roles.
- *Websockets* o *server-sent events*: un mecanismo nuevo para un aviso que tolera un minuto.

**Consecuencias.**
- `contratos/notificaciones/openapi.yaml` es nuevo, con 2 códigos del catálogo.
- `probar_documento_firmable.sh` revisa las bandejas y prueba la caída de `identidad` y la repetición.
- F16-H02 y F18-H01 publican el mismo contenido desde Firma y al publicar.
- El correo (V-09) queda fuera, detrás de un adaptador futuro.

**Documentos que hay que poner al día.** Ninguno: el glosario ya tiene `Notificacion` y el contexto Notificaciones.

---

## D-109. identidad sube a 768 MiB, con el heap al 40 % y las arenas de malloc acotadas

- **Estado:** Aceptada · **Fecha:** 2026-11-17 · **Decidido por:** autor de la tesis
- **Origen:** issue #224. `identidad` usaba el 93 % de su límite en la demo, y una corrida de `perfil-consolidado` lo perdió sin dejar error.
- **Precisa a:** D-36, punto 3, que permite subir un límite si una medición lo pide, y ADR-008, que fija la memoria de cada JVM con `JAVA_TOOL_OPTIONS`.

**Decisión.**
1. `identidad` pasa de 512 a 768 MiB en `compose.yaml` y en `deploy/equipo/compose.demo.yml`.
2. Su heap baja del 60 % al 40 % (`-XX:MaxRAMPercentage=40`). El heap máximo queda igual: unos 300 MiB.
3. `MALLOC_ARENA_MAX=2` acota la memoria que `malloc` reserva fuera de la JVM.
4. Los demás procesos siguen con 512 MiB y el heap al 60 %.
5. Los límites suman 3 264 MiB en el perfil consolidado y 3 328 MiB en la demo, sin el túnel. Quedan lejos de la alerta de 7 GiB de R-19.
6. Si un contenedor se cae en `perfil-consolidado`, el paso «Estado de los contenedores» muestra también los detenidos, con su código de salida y si los mató el kernel por memoria (`OOMKilled`).

**Por qué.** Se midió en el perfil local, con las opciones de la demo, en reposo y después de `probar_autenticacion.sh` (los inicios de sesión de #224):
- **El heap:** con 512 MiB y el heap al 60 %, el máximo es 308 MB. El recolector que la JVM elige con menos de 1,75 GB (Serial) lo agranda al arrancar y no lo devuelve. En reposo tenía 273 MB comprometidos y unos 50 MB vivos.
- **Lo que no es heap** ocupa unos 200 MB, según Native Memory Tracking: Metaspace, código, símbolos, hilos y `malloc`.
- **Después de autenticar,** el contenedor quedó en 511,9 de 512 MiB, con 505 MiB de memoria anónima y el límite tocado 82 veces. No lo mató el kernel porque el equipo tiene swap. Un equipo sin swap lo habría matado, lo que encaja con la caída de la CI, aunque no se comprobó allí.

| Configuración | En reposo | Después de autenticar | Límite tocado |
|---|---|---|---|
| 512 MiB, heap al 60 % (antes) | 478 MiB (93 %) | 512 MiB (100 %) | 82 veces |
| 512 MiB, heap al 40 % | 422 MiB (82 %) | 436 MiB (85 %) | 0, con el heap casi lleno |
| 512 MiB, al 60 %, devolviendo el heap libre (`MaxHeapFreeRatio=30`) | 478 MiB | 511 MiB | 154 veces |
| 768 MiB, heap al 40 % | 482 MiB (63 %) | 560 MiB (73 %) | 0 |
| **768 MiB, heap al 40 %, `MALLOC_ARENA_MAX=2`** | **452 MiB (59 %)** | **527 MiB (69 %)** | **0** |

**Alternativas.**
- **Dejar 512 MiB y achicar el heap al 35 %:** al 40 % el heap ya quedaba casi lleno, y recolectaría todo el tiempo.
- **Devolver el heap libre al sistema:** Serial solo lo devuelve en una recolección completa; no cambió nada.
- **Subir el límite sin bajar el porcentaje:** el heap crecería en proporción y se comería el margen.

**Consecuencias.**
- La JVM de `identidad` usa entre el 59 % y el 69 % de su límite. Las de los demás procesos no cambian.
- No se investigó por qué `identidad` necesita casi el doble que `datos` o `distributivo`, que con la misma configuración usan unos 240 MiB. Queda como pregunta abierta si vuelve a acercarse al límite.
- `compose.yaml` ya pasaba `JAVA_TOOL_OPTIONS` por `.env.ejemplo`, con el mismo valor que la demo: esa diferencia de #224 no existía.

**Documentos que hay que poner al día.** Ninguno fuera del repositorio: los límites por contenedor están en los dos compose.

---

## D-110. La notificación de firma pendiente: Firma la publica al aceptar una firma, con el firmante esperado como destino, y Notificaciones lo resuelve a su cuenta; la cadena con su estado va en la consulta del documento firmable

- **Estado:** Aceptada · **Fecha:** 2026-11-18 · **Decidido por:** autor de la tesis
- **Origen:** F16-H02 (#68), `specs/054-siguiente-firmante/research.md`
- **Extiende a:** D-108, que preveía que Firma publicara el mismo contenido

**Decisión.**
1. **Quién publica.** Firma publica `firma.NotificacionesSolicitadas` hacia Notificaciones (ADR-018) en la transacción en que registra una firma aceptada, si la cadena tiene un paso siguiente.
   - El firmante de F1 no recibe una notificación de firma pendiente: le basta «El distributivo llegó a «En firma»» de D-108.
   - Tras F3 no hay paso siguiente: la Secretaría recibe la del paso a EN_OCS de D-108.
2. **El destino es la persona.** El destino de un mensaje admite, además de `{rol, carrera?}`, `{usuario}` o `{identificacion}`, con exactamente una de las tres claves.
   - Firma manda el firmante esperado fijado al generar (D-102): el usuario del designado, o la identificación del docente del cargo.
   - Notificaciones lo resuelve en el proceso `identidad`: el usuario, si está activo; la identificación, con la cuenta activa que la tiene. Para eso, Usuarios publica `ConsultarCuentaPorIdentificacion`. La identificación es única entre las cuentas.
   - Si no hay cuenta activa, nadie recibe la notificación, sin respaldo por rol (aclaración del autor del 2026-11-18).
3. **El mensaje.**
   - Título: «Tienes una firma pendiente: «{rótulo}»».
   - Detalle: el periodo, la versión y quién firmó el paso anterior, con su nombre impreso.
   - Autor: quien subió la firma.
   - Momento: cuándo la aceptó el MDD.
   - Enlace: `/firmas-pendientes`.
4. **La cadena.** `GET /api/firma/periodos/{periodo}/documento` suma `cadena`: cada paso con su rótulo, el nombre impreso, su estado (`FIRMADO`, `EN_TURNO`, `PENDIENTE` o `RECHAZADO`) y, si está firmado, cuándo lo aceptó el MDD.
   - Solo con el documento generado y sin anulación.
   - Con el permiso de hoy.
   - La regla del turno es la de «Pendientes de firma».
   - «Consolidado del periodo» la muestra en la tarjeta del documento firmable.

**Por qué.**
- Firma es el dueño de la cadena y del turno; Aprobación solo se entera de la cadena completa (MD-05, D-104).
- El firmante esperado es una persona, no un rol (D-102). Firma conoce la identificación del cargo, pero no la cuenta.
- Resolver la cuenta en Firma exigiría una consulta síncrona a Usuarios dentro de la transacción de la firma, que D-108 ya descartó. Además, fallaría con `identidad` detenido.
- La cadena en la consulta que ya existe no cambia los permisos, ni suma rutas ni consultas.

**Alternativas.**
- **Un destino por rol** (VICERRECTOR, RECTOR): llegaría a quien tiene el rol sin ser la persona del paso.
- **Que Aprobación notifique** cada firma: tendría que conocer el turno y los firmantes de Firma.
- **Una ruta nueva para la cadena:** otro permiso y otra consulta para lo mismo.
- **Mostrar el paso rechazado** con su observación: la observación ya está en el estado del flujo (D-105).

**Consecuencias.**
- La identificación del firmante viaja en el evento y queda en el registro de publicaciones del proceso `distributivo` mientras se entrega. Ya estaba en Firma desde D-102. No se guarda en la notificación, no se muestra y no se repite en los errores.
- `contratos/notificaciones/openapi.yaml` y `contratos/firma/openapi.yaml` cambian de forma compatible: el destino por rol sigue igual, y la respuesta suma un campo.
- `probar_documento_firmable.sh` suma la cadena, las dos notificaciones, una caída de `identidad` durante F1 y `MDD_CONSERVAR=F2`.
- Con la versión nueva (D-106), la cadena de la versión anulada no se muestra, y la de la nueva empieza sin firmas.

**Documentos que hay que poner al día.** Ninguno: el glosario ya tiene `Notificacion`, la cadena de firmas y el firmante.

---

## D-111. Publicar: Aprobación pasa de APROBADO a PUBLICADO con su operación propia; la versión publicada es la congelada; notifica a docentes, Talento Humano y coordinaciones por rol

- **Estado:** Aceptada · **Fecha:** 2026-11-18 · **Decidido por:** autor de la tesis
- **Origen:** F18-H01 (#71), `specs/055-publicar-distributivo/research.md`
- **Precisa a:** D-108, que dejaba provisorio el enlace de PUBLICADO

**Decisión.**
1. **Publicar es de Aprobación** (MD-11). Una operación propia, `POST /api/validacionocs/periodos/{periodo}/publicacion`, con `PUBLICACION:APROBACION` y el rol de la etapa APROBADO de la configuración (por defecto, la Secretaría general académica).
   - El agregado exige APROBADO y registra un `PASO_DE_ETAPA` a PUBLICADO con la versión vigente.
   - Fuera de APROBADO: `VALIDACIONOCS_ETAPA_NO_ADMITE_PUBLICACION` (409).
   - Con el proceso bloqueado, dos publicaciones a la vez dejan una sola transición.
   - Deja `DISTRIBUTIVO_PUBLICADO` en la bitácora.
2. **La versión publicada es la congelada que llegó a APROBADO.** Generación no suma un estado: el contenido ya es inmutable (D-100). En PUBLICADO el flujo no ofrece acciones a nadie. La constancia (versión, quién y cuándo) va en el estado del flujo, para todo el que lo lee.
3. **A quién se notifica.** El paso a PUBLICADO va por rol a DOCENTE, OPERADOR_DATOS (Talento Humano) y COORDINADOR_CARRERA, sin carrera: una notificación por usuario, nunca a quien publicó (aclaración del autor del 2026-11-18). Título «El distributivo de {periodo} fue publicado». El enlace, por rol: las coordinaciones, a «Oferta y propuesta de docentes» (`/oferta`), cuya tarjeta del flujo muestra la constancia; los docentes y Talento Humano, al inicio (`/`), porque no pueden abrir otra pantalla del distributivo hasta F19. En el recorrido del autor (2026-11-19), un enlace al inicio para todos no se entendía: el clic no lleva a ninguna parte.
4. **La pantalla.** La Secretaría publica desde «Resolución del OCS», con una confirmación (aclaración del autor del 2026-11-18). «Consolidado del periodo» dice «publicada».
5. **El script.** La caída de `identidad` de `probar_documento_firmable.sh` pasa del envío a revisión a la publicación: las dos son transiciones de Validación OCS por el mismo camino.

**Por qué.**
- MD-11 y el glosario hacen de publicar una transición de Aprobación; Publicación y consulta solo lee.
- ADR-007 deja APROBADO y PUBLICADO en el esqueleto fijo, con su operación propia.
- RF-40 se cumple con la versión congelada y el flujo sin acciones.
- La regla de D-108 («el rol de la etapa de llegada») no sirve aquí: el rol de PUBLICADO es quien publica.

**Alternativas.**
- **El avance genérico desde APROBADO:** sin acción, error ni permiso propios.
- **Un estado PUBLICADA en Generación:** un aviso más en la transacción para algo que la versión congelada ya cumple. Se reconsidera en F18-H02.
- **Notificar por persona a los docentes del distributivo (D-110):** descartado por el autor.
- **Una tercera caída de `identidad` en el script:** alarga la corrida sin probar un camino distinto.

**Consecuencias.**
- `contratos/validacionocs/openapi.yaml` suma la operación, la acción `PUBLICAR` y `publicacion`; el catálogo, un código.
- El enlace de PUBLICADO pasa de `/resolucion-ocs` a `/`, y a `/oferta` para COORDINADOR_CARRERA.
- F18-H02 parte de la versión publicada que dice esta transición; F19 la lee para la consulta y el CSV.

**Documentos que hay que poner al día.** Ninguno: el glosario ya tiene «Publicar» y `DistributivoPublicado`.

---

## D-112. El frontend usa la rama mainline de nginx.org: la stable todavía no trae los arreglos de cinco vulnerabilidades críticas de nginx 1.30.6

- **Estado:** Aceptada · **Fecha:** 2026-11-19 · **Decidido por:** autor de la tesis
- **Origen:** el check «5 · imágenes» de los PR #248 y #249 falla por vulnerabilidades nuevas. Las de PostgreSQL 18.6 se resuelven con 18.7, y las de `openssl` del frontend, con `apk upgrade`. Quedan las de `nginx` 1.30.6-r1 del frontend: cinco críticas (CVE-2026-113425, CVE-2026-121810, CVE-2026-123007, CVE-2026-123633 y CVE-2026-123634) y una alta (CVE-2026-118899).
- **Cambia:** la base del frontend de specs/007-spa-base (research), `nginxinc/nginx-unprivileged:stable-alpine`

**Decisión.** `deploy/docker/frontend.Dockerfile` parte de `nginxinc/nginx-unprivileged:mainline-alpine` (nginx 1.31.7 el 2026-11-19), con la misma configuración, el mismo usuario sin privilegios y las mismas cabeceras.

**Por qué.**
- nginx viene del repositorio de nginx.org y está fijado en `/etc/apk/world`: `apk upgrade` no lo cambia. La 1.30.7-r0 que sugiere Grype es el paquete de Alpine, otra compilación con otra configuración y sin los módulos de la imagen.
- La imagen stable más reciente sigue con nginx 1.30.6, y no hay una con 1.30.7.
- La mainline la publica el mismo proyecto, recibe los arreglos primero, y nginx.org la recomienda para uso general. Con ella, Grype (v0.120.1) no encuentra nada alto ni crítico con arreglo, y la imagen sirve la SPA con la misma configuración (comprobado en local; en la CI, `perfil-consolidado` y Playwright).
- Este nginx sí corre en la demo y sirve la SPA: una excepción de Grype (D-54) dejaría cinco críticas en un servicio expuesto, a diferencia de D-96.

**Alternativas.**
- Una excepción temporal de Grype para las seis, hasta que stable traiga 1.30.7: más débil que D-96, porque este nginx corre.
- Cambiar al paquete `nginx` de Alpine: otra configuración, otro usuario y sin los módulos de la imagen.

**Consecuencias.** La mainline cambia de versión menor más seguido que stable; cada cambio llega al reconstruir la imagen y lo revisan Grype, `perfil-consolidado` y Playwright. Si stable vuelve a tener los arreglos a tiempo, se puede volver a ella con otra decisión.

---

## D-113. La reforma: el Vicerrector la inicia desde PUBLICADO con un motivo; Generación crea la versión nueva sin anular la publicada, que sigue vigente hasta que se publique la reforma; el distributivo vuelve a EN_CONSOLIDACION

- **Estado:** Aceptada · **Fecha:** 2026-11-20 · **Decidido por:** autor de la tesis
- **Origen:** F18-H02 (#72); aclaraciones de `specs/056-reforma-version-publicada/spec.md` y su plan (`research.md` §1 a §10)
- **Relacionadas:** RF-40, RF-41, MD-01, MD-04, D-63, D-100, D-101, D-106, D-107, D-108, D-111; diseño de firmas §2 y §7

**Decisión.**
- **Iniciar.** `POST /api/validacionocs/periodos/{periodo}/reforma`, con el motivo (de 10 a 500 caracteres), el permiso `DISTRIBUTIVO:APROBACION` y el rol de la etapa EN_REVISION_VRA de la copia de la configuración (por defecto, el Vicerrector). Solo desde PUBLICADO; si no, `VALIDACIONOCS_ETAPA_NO_ADMITE_REFORMA` (409). Un motivo inválido, `VALIDACIONOCS_MOTIVO_DE_REFORMA_INVALIDO` (400).
- **El orden, como D-100 y D-106:** el caso de uso comprueba sin cambiar nada, ordena a Generación la versión nueva y, con el proceso bloqueado, registra una transición nueva, `REFORMA`, de PUBLICADO a EN_CONSOLIDACION (o la siguiente etapa activa), con la versión nueva, el motivo y la versión publicada (tabla `validacionocs.reforma`, V8). Notifica y anota `REFORMA_INICIADA` en la bitácora en la misma transacción.
- **Generación** suma el motivo `REFORMA` (V9): la versión nueva copia todo, como en D-106, pero **la publicada sigue CONGELADA**; no se anula. Es idempotente: un reintento devuelve la versión ya creada.
- **La versión publicada vigente** es la de la última transición a PUBLICADO: durante la reforma, la anterior; al publicarse la de la reforma, la nueva, y la anterior queda histórica, con sus firmas, su documento y su resolución.
- **Desde EN_CONSOLIDACION, el ciclo de siempre:** devolver los parciales que cambian, consolidar, revisión, aprobación (la versión nueva se congela y tiene su documento con la cadena desde F1), la resolución (única por versión) y la publicación.
- **Notifica** al rol de la etapa de llegada y a DOCENTE, OPERADOR_DATOS y COORDINADOR_CARRERA, con un enlace por rol, una vez por usuario y nunca a quien la inició.
- **En PUBLICADO**, el Vicerrector tiene la acción `INICIAR_REFORMA`; nadie más tiene acciones.

**Por qué.**
- RF-40 y el diseño de firmas: cualquier cambio después de publicar es una reforma, una versión nueva con la cadena completa; la publicada queda histórica, no anulada, porque llegó a valer.
- MD-04: Aprobación ordena a Generación, y cada uno guarda en su esquema y su transacción.
- La publicada vigente se deduce de las transiciones, sin un estado nuevo en Generación, y el periodo nunca se queda sin un distributivo oficial (aclaración del autor).
- El rol que aprueba el contenido es el de EN_REVISION_VRA en la configuración (principio VI), no un nombre de rol fijo.

**Alternativas.**
- Anular la publicada, como el rechazo en firma: el diseño la deja histórica.
- Que el Vicerrector elija las carreras al iniciar, o volver a EN_REVISION_VRA: descartadas por el autor.
- Notificar solo al rol de la etapa de llegada (D-108): los que recibieron la publicación tienen que saber que va a cambiar.
- Un estado HISTORICA en Generación: un dato que ya dan las transiciones.

**Consecuencias.**
- F18-H01 decía «en PUBLICADO, ninguna acción para nadie»: ahora el Vicerrector puede iniciar la reforma. RF-40 habla de acciones de **edición**, y la reforma no edita la publicada.
- La resolución del estado del flujo se muestra solo si es de la versión de trabajo, como la congelación.
- `probar_documento_firmable.sh` suma la reforma con `identidad` detenido y el ciclo completo de la versión 2.

**Documentos que hay que poner al día.** Ninguno: el glosario ya tiene «Reforma», `iniciarReforma()` y el motivo «reforma» de `VersionDistributivo`.

---

## D-114. Los plazos de cada etapa: se reconstruyen de la configuración que regía al crear el distributivo; una revisión diaria y al arrancar avisa una vez por llegada al rol de la etapa y al de EN_REVISION_VRA, sin bloquear; RN-23 advierte al cargar la configuración, con la cifra de Normativa

- **Estado:** Aceptada · **Fecha:** 2026-11-20 · **Decidido por:** autor de la tesis
- **Origen:** F12-H03 (#58); aclaraciones de `specs/057-plazos-etapas/spec.md` y su plan (`research.md` §1 a §9)
- **Cumple a:** la pregunta 5 del modelo de dominio (§9.2), «el plazo vencido solo genera una notificación; no bloquea la etapa», que queda confirmada
- **Relacionadas:** RF-34, RN-23, RF-41, MD-03, ADR-007, ADR-023, D-86, D-89, D-108, D-113; principios VI, VII y X

**Decisión.**
- **El plazo se reconstruye.** La copia de la configuración del proceso (`EtapaDelProceso`) no guarda el plazo. `EtapasAlCrearse.plazos` lo saca de la carga que regía al crear el distributivo, o de la configuración por defecto, igual que la cadena de firmas (F13-H02). No hay migración que complete procesos anteriores.
- **La llegada** a la etapa actual es la última transición que cambia de etapa (`desde ≠ hacia`); sin ninguna, la creación del distributivo. Una devolución, un rechazo en firma, una reforma o un paso de etapa reinician el plazo; el envío de un parcial que no es el último y la `VERSION_NUEVA` no.
- **La fecha límite** es la fecha de la llegada en `America/Guayaquil` más los días corridos (D-89). La etapa vence al terminar ese día: `A_TIEMPO`, `VENCE_HOY` o `VENCIDO`.
- **La revisión** corre cada día a las 07:00 de Ecuador (`mdd.validacionocs.plazos.revision`, un *cron* configurable) y al arrancar el proceso. Para cada proceso en curso con el plazo vencido y el periodo no cerrado (si Académico no responde, por ejemplo sin `identidad` para el token de proceso, se trata como abierto, para que el aviso no espere al día siguiente), con el proceso bloqueado, vuelve a calcular y registra el vencimiento en `validacionocs.plazo_vencido`, con una clave única por `(periodo, etapa, llegada)`. Solo si lo registró, notifica y anota `PLAZO_VENCIDO` en la bitácora, por `sistema`, en la misma transacción.
- **A quién:** el rol de la etapa en la copia de la configuración (en BORRADOR_CARRERA, solo los coordinadores de las carreras sin enviar), y el rol de EN_REVISION_VRA, que por defecto es el Vicerrector, como en D-113. Usa el evento `validacionocs.NotificacionesSolicitadas` de D-108, sin cambiar su contrato.
- **No bloquea nada:** ninguna transición consulta el plazo.
- **A la vista:** el estado del flujo suma `plazo` y `etapas`, calculados en el servidor con el mismo reloj.
- **RN-23:** al cargar la configuración, el último plazo es la fecha de la carga más la suma de los plazos de las etapas activas hasta APROBADO. Si queda después del inicio del periodo menos los días de RN-23, la carga responde 200 con la advertencia `RN23_MARGEN_INSUFICIENTE`; sin versión de normativa, `RN23_SIN_NORMATIVA`. La advertencia se guarda con la carga (`configuracion_flujo.advertencia`) y no rechaza nada.
  - Los días son el parámetro `RN-23.dias_antes_del_inicio = 30` de cada versión de normativa (V7 de Normativa, como D-86), por la ruta interna nueva `/interno/normativa/periodos/{periodo}/remision`.
  - El inicio del periodo lo suma la ruta interna de estado de Académico (`inicio`).
  - Si Normativa no responde, la carga responde el 502 o el 504 común y no carga nada.
- **Las advertencias no son errores del catálogo:** llevan un código estable del contrato, como las de las cargas y los cargos.
- **Sin fecha simulada:** la prueba de punta a punta corre hacia atrás las transiciones de sus datos de prueba y reinicia `distributivo`; el sistema no tiene una opción para eso.

**Por qué.**
- Reconstruir es exacto: las cargas son solo de inserción. Completar la copia con una migración pondría los valores por defecto a un periodo cargado con otros.
- Un aviso por llegada (aclaración del autor) evita llenar la campana durante un atraso largo; la tarjeta sigue diciendo cuánto lleva vencido.
- La clave única y el bloqueo hacen idempotente la revisión, aunque corra al arrancar y por el *cron* el mismo día.
- El principio VI: los días por etapa son de la configuración, los de RN-23 son de la normativa, y el Vicerrector es un rol de la configuración.
- El principio X: sin colas ni un bloqueo distribuido; un solo proceso `distributivo` (ADR-006) programa la tarea.

**Alternativas.**
- Guardar el plazo en la copia del proceso, con una migración de valores por defecto.
- Revisar al consultar el estado del flujo, o cada hora.
- Repetir el aviso cada día mientras siga vencida: descartada por el autor.
- Contar desde otra fecha para RN-23, o rechazar la carga: descartadas por el autor y por el issue.
- Los 30 días en el YAML del flujo o fijos en el código.
- Un endpoint de demostración o un desfase del reloj para simular la fecha.

**Consecuencias.**
- **Un caso conocido:** la bandeja deduplica por evento, destinatario y carrera (D-108). Una cuenta con COORDINADOR_CARRERA y con el rol de EN_REVISION_VRA recibiría dos mensajes del mismo vencimiento en BORRADOR_CARRERA, uno por su carrera y otro sin carrera. Ninguna cuenta de la demo tiene los dos roles; se acepta así.
- En la demo, 2026-I lleva semanas en EN_CONSOLIDACION: el primer arranque después del despliegue registra su vencimiento real y avisa una vez.
- `probar_avance.sh` suma el vencimiento con `identidad` detenido; `probar_flujo.sh`, la advertencia.

**Documentos que hay que poner al día.**
- El modelo de dominio: la pregunta 5 de §9.2 queda decidida por esta decisión.
- La spec de F12-H03: FR-005 dice el rol de EN_REVISION_VRA, no `VICERRECTOR` fijo (se corrigió con esta decisión).

## D-115. El reporte individual: Reporting lee la publicación vigente de Aprobación y el contenido congelado de Generación por rutas internas; Generación guarda el contenido por docente al congelar; PDF/A-2b sin campos y CSV con `;`, coma decimal y fórmulas neutralizadas; cada descarga queda en la bitácora antes de responder

- **Estado:** Aceptada · **Fecha:** 2026-11-21 · **Decidido por:** autor de la tesis
- **Origen:** F20-H01 (#268); aclaraciones de `specs/058-reporte-individual-docente/spec.md` y su plan (`research.md` §1 a §10)
- **Relacionadas:** RF-45, RF-48, RNF-SEG-04, MD-04, MD-11, ADR-006, ADR-018, ADR-023, D-55, D-101, D-111, D-113; principios V, VII, IX, X y XIII

**Decisión.**
- **Qué versión:** el reporte sale solo de la versión publicada vigente del periodo: la última transición a PUBLICADO. Durante una reforma, la anterior (D-113). Un periodo sin publicación responde `REPORTING_SIN_PUBLICACION` (409).
- **Qué lee Reporting:** por dos rutas internas nuevas del proceso `distributivo`, con el token de proceso:
  - `/interno/validacionocs/publicaciones`, la publicación vigente de cada periodo;
  - `/interno/generacion/periodos/{periodo}/versiones/{numero}/cargas[/{identificacion}]`, el contenido congelado por docente.
  - Reporting no guarda nada del distributivo: su esquema sigue sin tablas.
- **El contenido congelado:** las horas de clase de una versión salen de la oferta actual de Académico, que se puede corregir después de publicar, y la dedicación sale de Docentes. Para que lo publicado no cambie:
  - **Qué guarda:** Generación guarda, una vez por versión, el contenido de cada docente: sus asignaturas con las horas de clase de ese momento, sus actividades, su carga por componente, su dedicación y sus horas contratadas. Va en `generacion.contenido_congelado` y `carga_congelada`, que son solo de inserción.
  - **Cuándo:** por orden de Aprobación, con el aviso `DistributivoEnFirma`, el mismo que prepara el documento firmable.
  - **Si falta:** se calcula al pedirlo, con la oferta de ese momento, y se marca `tardio`.
- **La comprobación del hash:** si el hash de la publicación no es el del contenido congelado, el reporte responde `REPORTING_CONTENIDO_INCONSISTENTE` (500) y no genera nada.
- **El PDF:** PDF/A-2b con openhtmltopdf y PDFBox, en un adaptador propio de Reporting, con el mismo camino de D-101:
  - sin campos de formulario, sin anotaciones ni JavaScript, y sin cifrado;
  - el periodo, la versión, el hash y la página en el pie de cada página;
  - verificado con veraPDF en las pruebas.
- **El CSV:**
  - **Formato:** UTF-8 con BOM, separador `;`, CRLF y horas con dos decimales y coma.
  - **Filas:** una por asignatura y por actividad, y seis de totales.
  - **Fórmulas:** una celda de texto que empieza con `=`, `+`, `-`, `@`, tabulación o retorno de carro lleva un apóstrofo delante.
  - **Sin generador ni fecha:** no lleva quién lo generó ni cuándo, así que dos CSV de la misma versión son idénticos.
  - **La cédula:** una hoja de cálculo le quita el cero inicial al leerla como número. El archivo la trae completa, entre comillas, y, al descargar el CSV, un modal avisa que la columna «Identificación» se importa como texto (opción del autor del 2026-11-21, después del recorrido). Ni fórmula (`="…"`) ni apóstrofo.
- **Las rutas públicas:** `/api/reporting/publicaciones`, los docentes del periodo, el reporte en JSON y las descargas `reporte.pdf` y `reporte.csv`, todas con `REPORTES:LECTURA`. La pantalla propone el periodo de la publicación más reciente.
- **La bitácora:** cada descarga publica `reporting.EntradaBitacora` (`REPORTE_INDIVIDUAL_DESCARGADO`, con el periodo, la versión, la identificación y el formato) por el registro de publicaciones de `salida`, en una transacción. Solo después de confirmarla se entrega el archivo. Ver el reporte en pantalla no se registra.
  - Para eso, `salida` tiene su clave de proceso (`MDD_CLAVE_PROCESO_SALIDA`) y Usuarios admite el origen `reporting`.

**Por qué.**
- El principio VII: un documento sobre la versión publicada tiene que decir siempre lo mismo y coincidir con lo firmado.
- El principio V: cada módulo lee al dueño por su API.
- El PDF/A es verificable de forma automática. El cifrado con permisos no es compatible con PDF/A y se quita fácilmente.
- El separador `;` y la coma decimal son la configuración regional de Ecuador.

**Alternativas.**
- Recalcular el contenido con la oferta actual: el reporte podría no coincidir con el PDF firmado.
- Una copia en Reporting al publicar: exige eventos de `distributivo` a `salida`, y la copia sería de la oferta al publicar, no al congelar.
- Guardar las horas en cada propuesta al congelar: cambia cada cálculo de la carga horaria.
- Un módulo `plataforma:pdfa` compartido con Firma: queda para cuando lo necesite una tercera historia.
- El CSV con coma y punto decimal.
- Registrar la descarga después de responder.

**Consecuencias.**
- **El caso aceptado:** una corrección de la oferta en los milisegundos entre la congelación y el guardado del contenido quedaría en el contenido guardado. El PDF firmable se calcula con el mismo aviso.
- **En la demo:** las versiones congeladas antes de esta decisión se guardan «tardías» la primera vez que se piden.
- **F20-H02 y F19** leen el mismo contenido congelado.
- **El despliegue:** exige la clave de proceso de `salida`.
- **La bitácora:** Usuarios suma V8, que agrega `reporting` al check de servicios de `usuarios.bitacora` (como V6 con Firma). Sin ella, cada entrada de una descarga quedaba rechazada y pendiente en el emisor.
- **El contenido congelado cuelga de la versión** (`version_id`, con borrado en cascada), no de (periodo, número): la limpieza de los scripts recrea el distributivo de un periodo, y un contenido guardado por número quedaría de otra versión.

**Documentos que hay que poner al día.**
- El modelo de dominio (§7): suma «Contenido congelado» (`CargaCongelada`, Generación), y «Reporte individual» pasa a decir que sale de la versión publicada vigente.
- La spec de F20-H01: FR-014 propone el periodo de la publicación más reciente (se corrigió con esta decisión).

## D-116. El API Gateway guarda las respuestas del DNS un segundo como mucho y la JVM cinco: si un contenedor cambia de IP y otro se queda con la vieja, el tráfico no va al proceso equivocado

- **Estado:** Aceptada · **Fecha:** 2026-11-21 · **Decidido por:** autor de la tesis
- **Origen:** el issue #274: el 401 intermitente del paso 14 de `probar_avance.sh` en la CI, visto al cerrar F20-H01 (#272, #273)
- **Relacionadas:** ADR-006, ADR-014, D-84; principios VIII y X

**Contexto.**
- **El síntoma:** en la CI, a veces, una sesión nueva se rechazaba con 401 después de que `probar_avance.sh` detenía `identidad` (paso 10), reiniciaba `distributivo` (paso 11) y levantaba `identidad` otra vez (paso 12).
- **La causa,** encontrada con el registro DEBUG de seguridad: `distributivo` recibió `POST /api/usuarios/sesion`. Al reiniciarse se había quedado con la IP que `identidad` acababa de liberar, y el API Gateway seguía resolviendo `identidad` a esa IP. El cliente de Reactor Netty usa su propio resolvedor y guarda cada respuesta lo que dice su TTL, y el DNS interno de Docker responde con 600 s. En `distributivo` el inicio de sesión no es público, así que respondía 401 sin token.
- **Por qué solo a veces:** depende del orden en que Docker asigna las IP. Esperar 60 s no alcanzaba, porque la respuesta del DNS seguía guardada.
- **No era de la llave de firma,** como se supuso primero: con una llave fija, el 401 seguía.
- **No es solo de la prueba:** puede pasar en la demo si un contenedor se reinicia y otro toma su IP.

**Decisión.**
- **El API Gateway** guarda las respuestas del DNS un segundo como mucho, el mínimo que admite Netty, tanto para enrutar (`HttpClientCustomizer`) como para pedir el JWKS a `identidad` (`ResolucionDeNombres`).
- **Las JVM de los procesos** guardan las respuestas cinco segundos como mucho (`networkaddress.cache.ttl=5` en `red.security`, junto a la negativa de D-84). Por defecto eran 30 s.
- **`deploy/probar_cambio_de_ip.sh`,** en `perfil-consolidado`, fuerza el caso: detiene `identidad` y `distributivo`, le da a `distributivo` la IP de `identidad` y los levanta, `identidad` con otra IP. La IP se cambia con el contenedor detenido, como en un reinicio real: sacarlo de la red en marcha deja sus conexiones medio abiertas en el pool del API Gateway. El inicio de sesión tiene que seguir llegando a `identidad`. Con el gateway anterior falla el paso 3; con este, pasa.
- **El paso 14 de `probar_avance.sh`** vuelve a su forma original, sin la espera de 60 s del #273.

**Por qué.**
- Resolver un nombre dentro de la red de Docker cuesta menos de un milisegundo. La caché larga no ahorra nada y deja una ventana de hasta diez minutos con el tráfico en el proceso equivocado.
- Es la corrección mínima, sin IP fijas ni cambios en compose.

**Alternativas.**
- IP fijas para cada contenedor en `compose.yaml` y `compose.demo.yml`: más configuración que mantener, y lo mismo podría pasar con otra red.
- Una llave de firma fija en la CI (el #277, cerrado): no era la causa.
- Reintentar en el script: escondía el error en vez de corregirlo.

**Consecuencias.**
- Cada conexión nueva del API Gateway hace una consulta al DNS de Docker, que es local y barata.
- Queda una ventana de un segundo en el gateway y de cinco en los procesos, si una petición llega justo mientras un contenedor cambia de IP.
- Cierra el #274.

## D-117. El reporte general: la ruta interna de los docentes de una versión congelada suma su dedicación y sus horas; Reporting suma los totales institucionales en su dominio; PDF/A-2b horizontal y CSV con una fila por docente y una de totales; cada descarga queda en la bitácora como `REPORTE_GENERAL_DESCARGADO`

- **Estado:** Aceptada · **Fecha:** 2026-11-21 · **Decidido por:** autor de la tesis
- **Origen:** F20-H02 (#269); aclaraciones de `specs/059-reporte-general-consolidado/spec.md` y su plan (`research.md` §1 a §10)
- **Relacionadas:** RF-46, RF-48, RNF-SEG-04, D-101, D-115; principios V, VII, VIII, IX, X y XIII

**Decisión.**
- **Qué docentes:** los de la versión publicada vigente, los que tienen al menos una asignatura o una actividad en ella (aclaración del 2026-11-21). Un docente activo sin asignaciones no aparece. Sin resumen por carrera: ese está en el PDF/A del consolidado (F13-H02).
- **De dónde salen las horas:** la ruta interna `consultarCargasCongeladas` de Generación suma, por docente, su dedicación (opcional) y sus horas por componente, leídas de `carga_congelada.contenido`. Sin migración ni cálculo nuevo. El reporte general y el individual leen las mismas horas guardadas, así que la fila de un docente es igual a su reporte individual.
- **El agregado `ReporteGeneral`** (dominio de Reporting) comprueba el hash, rechaza un docente repetido (`REPORTING_CONTENIDO_INCONSISTENTE`), ordena por nombre e identificación y suma los totales institucionales exactos, sin redondear.
- **El PDF:** PDF/A-2b con el mismo adaptador de D-115, en A4 horizontal. El encabezado de la tabla se repite en cada página. «Total institucional» es la última fila del cuerpo, no un `tfoot`, para que aparezca una sola vez.
- **El CSV:** el formato de archivo de D-115, con una fila por docente (`DOCENTE`), una columna por componente y el total, y una fila `TOTAL` al final.
- **Las rutas públicas:** `/api/reporting/periodos/{periodo}/reporte-general`, `.pdf` y `.csv`, con `REPORTES:LECTURA`. Sin errores nuevos.
- **La bitácora:** cada descarga publica `REPORTE_GENERAL_DESCARGADO` con el objeto `{periodo, version}` y el formato, antes de responder. Usuarios no cambia.
- **La pantalla «Reportes»:** el grupo «Tipo de reporte», con «General» propuesto y «Por docente».
- **Sin caché:** el reporte se arma en cada pedido.
- **Los datos de las pruebas de volumen:** los 300 docentes salen de los 47 de `06_docentes.csv` de los datos de prueba, repetidos con una identificación derivada en el mismo rango ficticio (`010999xxxx`) y un sufijo en el nombre (principio VIII).

**Por qué.**
- Una sola fuente para las horas de los dos reportes, y una sola llamada interna aunque haya 300 docentes.
- Los totales son una regla del reporte; en el dominio se prueban sin dobles, y el PDF y el CSV no se pueden desalinear.
- El CSV ancho tiene la misma forma que el PDF y facilita comparar con el CSV para SIGA (F19, RF-52).

**Alternativas.**
- Una ruta interna nueva, o una llamada por docente.
- Que Generación calcule los totales.
- El CSV largo del individual (una fila por docente y componente).
- Dos secciones en la pantalla, una debajo de la otra, o una pantalla aparte.

**Consecuencias.**
- `distributivo` y `salida` deben desplegarse de la misma versión: una `salida` nueva contra un `distributivo` viejo responde 502.
- Los totales del reporte general salen de las cargas de los docentes; los del PDF/A del consolidado, del resumen por carrera. Si alguna vez difieren, se registra como hallazgo.
- Con este reporte, F20 queda completa.

## D-118. `libc6` de `cloudflared` espera con una excepción de Grype hasta que Cloudflare reconstruya la imagen

- **Estado:** Aceptada · **Fecha:** 2026-11-22 · **Decidido por:** autor de la tesis
- **Origen:** el check «5 · imágenes» del PR #280 (F20-H02) falla por CVE-2026-19499 y CVE-2026-5435 (altas) en `libc6` de la imagen de `cloudflared`
- **Sigue a:** D-96, la misma situación con `zlib1g`

**Decisión.** `.grype.yaml` agrega dos excepciones según D-54, una por CVE, solo para `libc6` 2.41-12+deb13u4 de Debian, que es la versión de la imagen de `cloudflared`. Rigen desde el 2026-11-22 y vencen el 2026-12-22. Cuando Cloudflare publique una imagen con el arreglo (deb13u5), se sube su digest en `deploy/equipo/compose.demo.yml` y se quitan las excepciones, junto con las de D-96 si también las resuelve.

**Por qué.** Las dos vulnerabilidades se publicaron después del último despliegue, y Debian ya tiene el arreglo. Actualizar no alcanza: la imagen oficial más reciente, la 2026.11.1 del 2026-11-17, trae la misma `libc6` (Grype v0.120.1 reporta las mismas dos altas). El binario `cloudflared` es Go enlazado estáticamente, sin intérprete dinámico ni bibliotecas compartidas (comprobado con `file` y `readelf`), así que no carga la libc del sistema. Además, el túnel sigue apagado (D-81). Mientras tanto, «5 · imágenes» bloquea `main` y todos los PR.

**Alternativas.**
- Subir a `cloudflared` 2026.11.1: trae la misma `libc6`, no resuelve nada.
- Esperar a Cloudflare sin excepción: no se fusiona nada durante días.
- Construir una imagen propia de `cloudflared` o quitarla de la demo: las mismas razones de D-96.

**Consecuencias.**
- Las excepciones solo cubren esa versión de `libc6`. Si otra imagen la trae, Grype la sigue reportando.
- Al vencer, `deploy/sca/excepciones.sh` las quita y el check vuelve a fallar si la imagen no cambió.
- Antes de encender el túnel, la imagen tiene que estar sin esta excepción.

**Documentos que hay que poner al día.** Ninguno.

## D-119. El CSV para SIGA: Reporting arma las filas de la versión publicada desde el contenido congelado completo y las comprueba contra el reporte general; las escribe el puerto `ExportadorSiga` con el layout de exportación, un YAML versionado que carga la Secretaría; el contenido congelado guarda el tipo de identificación

- **Estado:** Aceptada · **Fecha:** 2026-11-22 · **Decidido por:** autor de la tesis
- **Origen:** F19-H01 (#266); aclaraciones del 2026-11-22 de `specs/060-csv-siga/spec.md` y su plan (`research.md` §1 a §14)
- **Relacionadas:** RF-52, RNF-COM-02, RNF-SEG-04, ADR-002, ADR-007, D-04, D-16, D-113, D-115, D-117; principios I, III, V, VI, VII, IX, X, XIII y XIV
- **Estimación:** 24 h para F19-H01, de las 37 h de la feature F19 en la planificación (`lean_inception/taller/dia3-features-revision.md`), por su tamaño M; las 13 h restantes quedan para F19-H02 (S). Las «Horas estimadas» no están en un campo del proyecto de GitHub: las confirmó el autor el 2026-11-22.

**Decisión.**
- **De dónde salen las filas:** una ruta interna nueva de Generación, `consultarContenidoCongelado` (`/interno/generacion/periodos/{periodo}/versiones/{numero}/contenido`), devuelve en una sola llamada el contenido congelado completo de todos los docentes de una versión, con el esquema `CargaCongeladaDelDocente` que ya existía.
- **El tipo de identificación:** Docentes lo suma a `DocenteActivo`; Generación lo guarda al congelar en la clave opcional `tipoIdentificacion` de `carga_congelada.contenido`, sin migración. Si falta (docente que no estaba activo al congelar, o contenido anterior a esta decisión), la columna sale «NA».
- **Los totales:** el caso de uso lee la publicación vigente una sola vez y, con su versión, arma el `ReporteGeneral` (D-117) y las filas (`FilasParaSiga`). Antes de entregar, la suma de las filas por docente y componente, y la de todas por componente, tienen que ser las del reporte general; si no, `REPORTING_CONTENIDO_INCONSISTENTE`, sin entregar nada.
- **El puerto (principio I):** el dominio solo arma y comprueba las filas. El puerto de salida `ExportadorSiga` (`exportar(filas, layout)`) escribe el archivo, y su adaptador del prototipo, `ExportadorSigaCsv`, aplica el layout y el formato. Una API de SIGA sería otro adaptador del mismo puerto.
- **El formato, fijo:** RFC 4180 con coma, CRLF también al final, UTF-8 sin BOM, comillas solo cuando hacen falta, todo el texto en mayúsculas con `Locale.ROOT` (también los códigos: «140-B»), «NA» para lo que no aplica o falta, horas con escala 2 y punto, la fecha de publicación `aaaa-mm-dd` en `America/Guayaquil`, y las fórmulas neutralizadas con `CeldaCsv`, extraída de `EscritorCsv`. Sin el momento de generación: dos archivos de la misma versión y el mismo layout son idénticos.
- **Las filas y su orden:** una por asignatura y paralelo (componente `CLASE`) y una por actividad; por docente (el comparador del reporte general), componente, código y, para desempatar, carrera, paralelo, proyecto y horas.
- **El layout de exportación:** un YAML; la plantilla comentada `layout-siga-por-defecto.yaml` es a la vez el layout por defecto (versión 0). El orden de la lista es la posición. Hay 15 campos, con `identificacion`, `componente` y `horas` obligatorios. La traducción de códigos solo se admite en `tipo_identificacion`, `dedicacion` y `componente`, cuyos códigos fija el sistema: es el alcance de «si corresponde» de FR-014 en esta historia; actividad y carrera salen con el código interno. Las reglas se reportan todas juntas (hasta 50), con la columna y la regla; límites: 256 KB, 4 niveles, 30 columnas, nombres `^[A-Za-z][A-Za-z0-9_]{0,63}$`.
- **El lector:** SnakeYAML en un adaptador propio de Reporting, sin anclas, alias ni etiquetas, y sin construir objetos, como el de F12-H01, sin usar sus clases (principio V).
- **Lo que se guarda:** cada carga válida en `reporting.layout_exportacion` (V2), con el texto, su SHA-256, quién y cuándo, sin `update` ni `delete`. Rige la última. Al generar, el layout vigente se lee una vez.
- **Los permisos:** las cuatro operaciones (`generarCsvSiga`, `consultarLayoutsSiga`, `descargarPlantillaLayoutSiga` y `cargarLayoutSiga`) exigen `PUBLICACION:APROBACION`: solo la Secretaría general académica genera el CSV y carga el mapeo (aclaración del 2026-11-22). La matriz D-16 no cambia.
- **La bitácora:** `CSV_SIGA_GENERADO` (objeto `{periodo, version}`, `nuevo` `{layout}`) antes de entregar, y `LAYOUT_SIGA_CARGADO` (objeto `{layout}`, `nuevo` `{columnas, sha256}`) en la transacción de la carga (aclaración del 2026-11-22). El puerto `RegistroDeDescargas` pasa a llamarse `RegistroEnBitacora`.
- **La validación en la SPA:** solo la presencia y el tamaño del archivo de mapeo; su contenido lo valida el backend, como en las cargas y en F12-H01 (principio XIV).
- **La pantalla:** «Exportación a SIGA» (`/exportacion-siga`), solo con `PUBLICACION:APROBACION`; «Reportes» no cambia.
- **El glosario:** entran «CSV para SIGA», «versión del layout de exportación» y «tipo de identificación».
- **La demostración:** los pasos R9 y R10, y R1, R4 y R5 ampliados.
- **Errores nuevos:** `REPORTING_LAYOUT_INVALIDO` (400), `REPORTING_ARCHIVO_ILEGIBLE` (400) y `REPORTING_ARCHIVO_DEMASIADO_GRANDE` (413).

**Por qué.**
- Una llamada interna para 300 docentes, y una sola foto de la versión.
- El CSV sale del contenido congelado, no de los datos de hoy (principio VII), y deducir el tipo de identificación del número sería una regla inventada.
- La tabla de puertos de la constitución pone la exportación a SIGA detrás de un puerto.
- Adaptar el CSV a SIGA es cargar otro archivo, sin tocar el código (ADR-002, principio VI).
- Traducir actividades y carreras exigiría leer los catálogos de Normativa y Académico al cargar el mapeo, para un formato que nadie conoce todavía.

**Alternativas.**
- Una llamada por docente, o ampliar el listado de docentes de D-117.
- Deducir el tipo de identificación del número, o preguntarlo a Docentes al generar.
- Escribir el CSV en el dominio, sin puerto.
- El formato del CSV de los reportes (`;`, BOM, coma decimal).
- JSON para el mapeo, o un campo `posicion` explícito; tablas de columnas y traducciones; un layout por periodo.
- Mover el lector YAML de Validación OCS a `plataforma`.
- Un botón en «Reportes».

**Consecuencias.**
- `datos`, `distributivo` y `salida` se despliegan de la misma versión.
- Una base de demostración congelada antes de esta decisión saca «NA» en el tipo de identificación; el script la regenera.
- La traducción de actividades y carreras queda como ampliación del mismo archivo de mapeo.
- F19-H02 suma la validación previa, la suma de verificación y el registro `ExportacionSiga` sobre este CSV.

**Documentos que hay que poner al día.** El glosario (`sdd/modelo_dominio.md` y su `.docx`), con los tres términos nuevos.

## D-120. La exportación a SIGA: Reporting valida las firmas (ruta interna de Firma por versión) y las inconsistencias abiertas que Generación fija al congelar, rechaza con todos los motivos y lo anota en la bitácora; cada CSV entregado es una `ExportacionSiga` con su SHA-256, guardada con su entrada `CSV_SIGA_GENERADO` antes de entregar

- **Estado:** Aceptada · **Fecha:** 2026-11-28 · **Decidido por:** autor de la tesis
- **Origen:** F19-H02 (#267); aclaraciones del 2026-11-22 de `specs/061-exportacion-siga/spec.md` y su plan (`research.md` §1 a §12)
- **Relacionadas:** RF-44, RF-53, RNF-INT-01, MD-07, MD-11, D-16, D-23, D-105, D-113, D-115, D-119, ADR-018, ADR-023; principios I, III, V, VII, VIII, IX, X y XIII
- **Estimación:** las 13 h restantes de la feature F19 (D-119), por su tamaño S.

**Decisión.**
- **«Firmada»:** Firma publica `consultarFirmasDeLaVersion` (`/interno/firma/periodos/{periodo}/versiones/{numero}/firmas`), con el token de proceso. Devuelve el `hashContenido` del documento CONSOLIDADO de esa versión, sus pasos (`FIRMADO`, `PENDIENTE` o `RECHAZADO`; el `EN_TURNO` público sale como `PENDIENTE`), y si sus firmas están anuladas o se rechazó en firma. Sin documento, 404. Firma solo informa; la regla es de Reporting: el `hashContenido` es el de la publicación, hay al menos un paso, todos están firmados y no está anulada ni rechazada.
- **«Sin inconsistencias»:** Generación guarda, al guardar el contenido congelado (D-115), las duras y las blandas sin justificar del panel, en dos columnas opcionales de `contenido_congelado` (V11), solo si el panel es de esa misma versión. `consultarContenidoCongelado` las devuelve como `inconsistenciasAbiertas`. Reporting exige 0 y 0. **Ajuste a FR-003:** sin el registro (contenido anterior a esta decisión, o tardío con una reforma en curso), la versión no se exporta (`INCONSISTENCIAS_SIN_REGISTRO`).
- **La validación:** `CondicionesDeExportacion`, en el dominio de Reporting, junta todos los motivos (`SIN_DOCUMENTO_FIRMADO`, `DOCUMENTO_DE_OTRA_VERSION`, `FIRMAS_ANULADAS_O_RECHAZADAS`, `FIRMAS_INCOMPLETAS`, `INCONSISTENCIAS_SIN_REGISTRO`, `INCONSISTENCIAS_ABIERTAS`) y rechaza con `ExportacionRechazada`, que sale como `REPORTING_VERSION_NO_EXPORTABLE` (409): la descripción es la fija del catálogo, y cada condición que falla va en un detalle (`firmas`, `inconsistencias`) con sus números, como `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS`; sin hashes. Va después de `SinPublicacion` y antes de las comprobaciones de D-119.
- **La suma de verificación:** `SumaDeVerificacion`, el SHA-256 de los bytes entregados en hexadecimal en minúsculas, con `MessageDigest` del JDK. Llega en el encabezado `X-Suma-Verificacion`, no en `Repr-Digest`, que usa base64. La operación sigue siendo GET.
- **El registro:** el agregado `ExportacionSiga` (id, quién, cuándo, periodo, versión y su hash, versión del layout, nombre, filas y suma) en `reporting.exportacion_siga` (V3), sin `update` ni `delete`. Se guarda en la misma transacción que su entrada, antes de entregar. El archivo no se guarda: la versión y el layout bastan para regenerarlo idéntico. `consultarExportacionesSiga` lista las del periodo, de la más reciente a la más antigua.
- **La bitácora:** `CSV_SIGA_GENERADO` se conserva y suma `{exportacion, filas, sha256}` a su `nuevo`: una sola entrada por exportación. `EXPORTACION_SIGA_RECHAZADA` (objeto `{periodo, version}`, `nuevo` `{motivos, firmados, pasos, duras, blandas}`) solo para el rechazo de `CondicionesDeExportacion`, en su propia transacción; si no se guarda, el 409 sale igual. `SinPublicacion`, un proceso caído y el contenido inconsistente no dejan entrada (aclaración del 2026-11-22).
- **Los permisos:** `PUBLICACION:APROBACION` en las dos operaciones públicas; la ruta de Firma, solo `PROCESO`. La matriz D-16 no cambia.
- **La pantalla:** «Exportación a SIGA» suma el aviso de la hoja de cálculo (`AVISO_DEL_CSV_SIGA`, aclaración del 2026-11-22), la suma con un botón para copiarla, la línea de `certutil` y `sha256sum`, y la tabla «Exportaciones del periodo». La validación corre solo al exportar.
- **El glosario:** entra «Suma de verificación».
- **La demostración:** R1, R4, R5 y R9 ampliados; R11, la tabla sin `update` ni `delete`.
- **Error nuevo:** `REPORTING_VERSION_NO_EXPORTABLE` (409, Negocio).

**Por qué.**
- RF-53 pide comprobar «firmado, sin inconsistencias», no darlo por hecho porque llegó a PUBLICADO.
- Firma es el dueño de la cadena, y la versión publicada vigente puede no ser la última del periodo (D-113): por eso la ruta es por versión.
- Las inconsistencias se calculan al abrir el panel, con la oferta y las reglas del día; fijarlas al congelar es la única forma de comprobarlas sobre lo que se firmó, y cubre los ajustes del Vicerrector posteriores a la revisión (RF-35).
- Solo se exporta lo que se pudo comprobar.
- Un solo nombre de acción por exportación en la bitácora.

**Alternativas.**
- Dar «firmada» por hecho; usar `consultarDocumentoFirmable`, que da el documento vigente; que Firma responda un booleano.
- Evaluar el panel al exportar; generalizar el motor para versiones que no son la vigente; guardar la lista completa; que Aprobación anote el número al pasar a revisión.
- `Repr-Digest`; guardar el CSV; un número correlativo por periodo; pasar a POST.
- Renombrar la acción a `EXPORTACION_SIGA_REGISTRADA`; fallar con 500 si no se guarda la entrada del rechazo.
- Un indicador previo en la pantalla; una pantalla para subir un archivo y verificarlo (aclaraciones del 2026-11-22).

**Consecuencias.**
- Una versión congelada antes de esta decisión no se exporta; el script recrea el distributivo, y en el equipo de demostración 2026-I todavía no se congeló.
- `datos`, `distributivo` y `salida` se despliegan de la misma versión.
- El rechazo por firmas o inconsistencias no se puede provocar por el flujo normal: lo cubren las pruebas, no el script.

**Documentos que hay que poner al día.** El glosario (`sdd/modelo_dominio.md` y su `.docx`), con «Suma de verificación».

## D-121. Tomcat sube a 11.0.29 y CVE-2026-133325 espera con una excepción de Grype hasta que se publique la 11.0.30

- **Estado:** Aceptada · **Fecha:** 2026-11-28 · **Decidido por:** autor de la tesis
- **Origen:** los checks «4 · sca» y «5 · imágenes» del PR #290 (F19-H02) fallan por vulnerabilidades nuevas de Tomcat embebido, que viene del BOM de Spring Boot
- **Sigue a:** D-54 y D-118

**Decisión.**
- `versionTomcat` pasa de 11.0.27 a 11.0.29 en `backend/gradle.properties`. Corrige CVE-2026-116561 y CVE-2026-118028 (críticas) y seis altas en `tomcat-embed-core` y `tomcat-embed-websocket`.
- `.grype.yaml` agrega una excepción según D-54 para CVE-2026-133325 (crítica), solo en `tomcat-embed-core` 11.0.29. Rige desde el 2026-11-28 y vence el 2026-12-28.
- Cuando la 11.0.30 esté en Maven Central, se sube `versionTomcat` y se quita la excepción.

**Por qué.** Las vulnerabilidades se publicaron el 2026-11-28, después del último despliegue. La 11.0.29 es la última versión publicada en Maven Central, y la 11.0.30, que Grype da como corregida, todavía no está: es una versión corregida que todavía no se puede aplicar, el caso de D-54. Mientras tanto, «4 · sca» y «5 · imágenes» bloquean `main` y todos los PR. Las altas de OpenSSL de las imágenes Alpine (`frontend`, `caddy` y `postgres`) y las de `cloudflared` no tienen arreglo todavía y no bloquean, así que no llevan excepción.

**Alternativas.**
- Esperar la 11.0.30 sin excepción: no se fusiona nada mientras tanto.
- Quedarse en 11.0.27: deja dos críticas y seis altas con arreglo.
- Bajar a Tomcat 10.1: no es compatible con Spring Boot 4.1.

**Consecuencias.**
- La excepción solo cubre esa CVE en la 11.0.29. Una subida de versión la deja sin efecto.
- Al vencer, `deploy/sca/excepciones.sh` la quita y los checks vuelven a fallar si Tomcat no cambió.
- `datos`, `distributivo`, `identidad` y `salida` se despliegan con Tomcat 11.0.29.

**Documentos que hay que poner al día.** Ninguno.

## D-122. «Mi distributivo»: Reporting resuelve la identificación de la cuenta del docente en Usuarios y muestra su reporte individual de la versión publicada vigente; la publicación y la reforma llevan al docente a esa pantalla; `docente.demo` recibe la identificación de una docente ficticia con carga

- **Estado:** Aceptada · **Fecha:** 2026-12-01 · **Decidido por:** autor de la tesis
- **Origen:** F21-H01 (#270); aclaraciones del 2026-11-28 de `specs/062-mi-distributivo/spec.md` y su plan (`research.md` §1 a §10)
- **Relacionadas:** RF-41, RF-45, RF-51, C-06, D-16, D-102, D-108, D-111, D-113, D-115; principios I, III, IV, V, VII, IX, X y XIII
- **Estimación:** unas 16 h de las 26 h de la feature F21 en la planificación (`lean_inception/taller/dia3-features-revision.md`); unas 10 h quedan para F21-H02. El reparto lo confirma el autor.

**Decisión.**
- **Quién es el docente:** Reporting pide la identificación de la cuenta de la sesión a Usuarios, por `consultarIdentificacion` (`/interno/usuarios/{usuario}/identificacion`, D-102), con el puerto `IdentificacionDeCuentas` y un adaptador propio, `IdentificacionDesdeUsuarios`. Nunca la toma del pedido ni del token. Sin identificación, `REPORTING_CUENTA_SIN_DOCENTE` (409).
- **El contenido:** `ConsultarMiDistributivoServicio` resuelve la identificación y delega en `ConsultarReportes` y `DescargarReporte` (D-115): el mismo reporte individual, los mismos errores y la misma entrada `REPORTE_INDIVIDUAL_DESCARGADO` por cada descarga, con el usuario del docente. Ver no se registra.
- **La API:** el tag `MiDistributivo`, con `listarMisPublicaciones`, `consultarMiDistributivo`, `descargarMiDistributivoPdf` y `descargarMiDistributivoCsv`, todas con `MI_DISTRIBUTIVO:LECTURA` y ninguna con una identificación. «Reportes» no cambia.
- **Los periodos:** todos los publicados; en los que el docente no tiene carga, el 404 de siempre (aclaración del 2026-11-28).
- **La notificación:** `MensajesDeTransicion` lleva al rol DOCENTE a `/mi-distributivo` en la publicación y en el inicio de la reforma. Talento Humano sigue en `/` y las coordinaciones en `/oferta` (aclaración del 2026-11-28). Las notificaciones ya enviadas no cambian.
- **La cuenta de la demo (ajuste fuera de la spec):** `docente.demo` recibe en `usuarios-demo.yaml` la identificación `0109990341`, una docente ficticia con carga que no ocupa un cargo firmante. `CargaUsuariosDemo` la actualiza al arrancar. `docente.coordinador.demo` queda sin identificación, para el caso de la cuenta sin docente.
- **La pantalla:** «Mi distributivo» (`/mi-distributivo`), con `MI_DISTRIBUTIVO:LECTURA`, con las piezas del reporte de «Reportes» exportadas y reutilizadas. Nada del acuse (aclaración del 2026-11-28).
- **El glosario:** entra «Mi distributivo».
- **La demostración:** R12 nuevo; R1 y R5 ampliados.
- **Error nuevo:** `REPORTING_CUENTA_SIN_DOCENTE` (409, Negocio).

**Por qué.**
- RF-51: el docente solo ve su propio distributivo; tomar la identificación del pedido permitiría pedir la de otro.
- La identificación es un dato personal que no va en el token (D-102), y Usuarios es su dueño (principio V).
- Un solo cálculo para el reporte individual y para «Mi distributivo» garantiza que digan lo mismo (FR-003).
- Sin la identificación de `docente.demo`, el escenario del issue no se puede mostrar en la demo.

**Alternativas.**
- La identificación en el token; que la SPA la mande; buscar al docente por su correo.
- Darle `REPORTES:LECTURA` al docente; ampliar el permiso de las operaciones de «Reportes».
- Un cálculo propio para el docente; una acción nueva en la bitácora para sus descargas.
- Una cuenta de demo nueva para «Mi distributivo».
- Que la SPA reescriba el enlace `/` de las notificaciones.

**Consecuencias.**
- `identidad`, `distributivo` y `salida` se despliegan de la misma versión.
- Una cuenta de docente sin identificación no ve «Mi distributivo»; asociarla es del administrador.
- Talento Humano sigue sin una pantalla del distributivo publicado.

**Documentos que hay que poner al día.** El glosario (`sdd/modelo_dominio.md` y su `.docx`), con «Mi distributivo».

## D-123. El acuse de recibo: Reporting lo guarda en una tabla propia, uno por docente, periodo y versión, sin cambios ni borrado y con su entrada en la bitácora en la misma transacción; el seguimiento de la versión vigente con el permiso nuevo «Acuses: lectura» para el Vicerrector, Talento Humano y el Administrador

- **Estado:** Aceptada · **Fecha:** 2026-12-01 · **Decidido por:** autor de la tesis
- **Origen:** F21-H02 (#271); aclaraciones del 2026-12-01 de `specs/063-acuse-recibo/spec.md` y su plan (`research.md` §1 a §10)
- **Relacionadas:** RF-44, RF-51, C-06, D-16, D-63, D-107, D-113, D-115, D-117, D-120, D-122; principios I, II, III, IV, V, VII, IX, X y XIII
- **Estimación:** unas 10 h, las que D-122 dejó para F21-H02. El reparto lo confirma el autor.

**Decisión.**
- **El acuse:** `reporting.acuse` (V4), con el periodo, la versión publicada vigente y su hash, la identificación de la cuenta (D-122), el usuario y el momento del servidor. Una restricción única por `(periodo, version, identificacion)`; el registro inserta con `on conflict do nothing`, así dos pedidos a la vez dejan uno. Un disparador rechaza `update` y `delete`.
- **El caso de uso:** `RegistrarAcuseServicio` resuelve la cuenta, la publicación vigente y la carga del docente en ella, con los mismos errores que «Mi distributivo»; en una transacción guarda el acuse y publica `ACUSE_REGISTRADO`. Si ya había uno, `REPORTING_ACUSE_YA_REGISTRADO` (409) con su versión y su fecha, sin entrada. El pedido no elige la versión ni el docente.
- **La reforma:** durante una reforma sin publicar, el acuse es de la versión vigente, la anterior (D-113), sin bloquearse; publicada la nueva, el docente la acusa y los acuses anteriores no cambian (aclaración del 2026-12-01).
- **En «Mi distributivo»:** `consultarMiAcuse` (`MI_DISTRIBUTIVO:LECTURA`) y `registrarMiAcuse` (`MI_DISTRIBUTIVO:ESCRITURA`); la sección «Acuse de recibo» con su confirmación («no es una aprobación y no se puede deshacer»).
- **El seguimiento:** el tag `Acuses`, con `listarPublicacionesDeAcuses` y `consultarAcuses`: cada docente con carga en la versión vigente (el contenido congelado, D-117), su acuse y, si no lo tiene, el último de una versión anterior con su fecha (aclaración del 2026-12-01), y el resumen. Se calcula; no se guarda. El filtro es de la pantalla «Acuses». Consultarlo no deja entrada.
- **El permiso:** `V10__acuses_lectura.sql` en Roles suma la funcionalidad `ACUSES` («Acuses», para que el permiso se lea «Acuses: lectura») con `LECTURA`, y `ACUSES:LECTURA` para `VICERRECTOR`, `OPERADOR_DATOS` y `ADMINISTRADOR` (aclaración del 2026-12-01; D-63).
- **El glosario:** entran «Seguimiento de los acuses» y la funcionalidad «Acuses».
- **La demostración:** R13 nuevo; R1, R5 y R6 ampliados.
- **Error nuevo:** `REPORTING_ACUSE_YA_REGISTRADO` (409, Negocio).

**Por qué.**
- RF-51: «el acuse queda registrado con fecha»; C-06: deja evidencia de que el docente conoció su carga, sin ser una aprobación.
- Solo la base garantiza «uno por versión» con pedidos simultáneos.
- El acuse y su entrada juntos, o ninguno, como la exportación a SIGA (D-120).
- El issue pide el seguimiento para el Vicerrector y Talento Humano, y Talento Humano no tiene «Reportes: lectura»: un permiso propio es el mínimo (principio IX).

**Alternativas.**
- Guardar el acuse solo en la bitácora, o en Aprobación.
- Una lectura antes de insertar, o la versión en el pedido.
- Responder 200 al segundo pedido.
- Para el seguimiento: «Reportes: lectura», dárselo a Talento Humano, o aceptar «Docentes: lectura».
- Bloquear el acuse durante una reforma en curso.

**Consecuencias.**
- `identidad` y `salida` se despliegan de la misma versión; Roles y Reporting migran al arrancar.
- Las sesiones abiertas antes del despliegue no traen «Acuses: lectura» hasta volver a iniciar sesión.
- Un docente de la versión sin cuenta con identificación queda pendiente en el seguimiento hasta que el administrador se la dé.
- El Rector, el OCS y la Secretaría no ven el seguimiento.

**Documentos que hay que poner al día.** El glosario (`sdd/modelo_dominio.md` y su `.docx`), con «Seguimiento de los acuses» y «Acuses».

## D-124. La unidad del Gestor de investigación o de vinculación: Roles la guarda y el token la lleva; la unidad de un proyecto sale de su tipo (G07 investigación; G06 los demás); Docentes filtra los proyectos con «Proyectos: lectura» de alcance propio

- **Estado:** Aceptada · **Fecha:** 2026-12-02 · **Decidido por:** autor de la tesis (aprobada al empezar la implementación de F08-H01)
- **Origen:** F08-H01 (#261); aclaraciones del 2026-12-02 de `specs/064-proyectos-unidad/spec.md` y su plan (`research.md` §1 a §10)
- **Relacionadas:** RF-03, RF-18, D-16, D-62, D-64, D-65, D-70, D-73, D-76, D-94; principios I, III, V, VII, IX y XIV

**Decisión.**
- **La unidad del Gestor:** el Administrador la indica en «Roles de usuarios». Roles la guarda en `unidad_de_gestor` (V11), una por usuario con el rol `GESTOR_UNIDAD`, con `indicarUnidad` y `quitarUnidad`; quitar el rol la borra. Cada cambio queda en `registro_cambio` (`INDICAR_UNIDAD`, `QUITAR_UNIDAD`) y en la bitácora; si no cambia nada, no hay entrada (D-94). No se deduce del cargo del docente de la cuenta.
- **La validación, como D-76:** Roles revisa el formato del código (`^[A-Z0-9_-]{1,20}$`), pero no consulta a Académico. La pantalla ofrece solo las unidades activas de G06 y G07. El filtro falla cerrado: una unidad que no existe, está inactiva o es de otra gestión no da acceso (`DOCENTES_UNIDAD_NO_VALIDA`, 409).
- **El token:** `consultarAutorizacion` suma `unidad`; `EmisorJwt` la pone en el reclamo `unidad`, y `AutoridadesDelToken`, en la autoridad `UNIDAD_<código>`. Vale desde la próxima renovación (D-62).
- **El alcance:** `AlcanceDeUnidad` (`:plataforma:errores-nucleo`) mira los cuatro permisos que leen proyectos (`DOCENTES`, `CATALOGOS`, `DISTRIBUTIVO` y `PROYECTOS` de lectura). Con alguno sobre todo, todos los proyectos; con todos solo sobre lo propio, los de su unidad; sin unidad, `COMUN_UNIDAD_SIN_INDICAR` (403).
- **La unidad de un proyecto:** sale de su tipo: `INVESTIGACION` es de la gestión G07; `VINCULACION`, `PRACTICAS_PREPROFESIONALES` y `SERVICIO_COMUNITARIO`, de la G06. El proyecto no tiene un campo de unidad y la carga 9 no cambia. Un proyecto de otra unidad responde 404.
- **Lo que lee el Gestor:** `listarProyectos`, `consultarProyecto` y `consultarReferenciasDeDocentes` suman `PROYECTOS:LECTURA` (las referencias son catálogos, sin datos personales). Registrar y corregir no cambian: el Gestor recibe 403.
- **Errores nuevos:** `COMUN_UNIDAD_SIN_INDICAR` (403), `DOCENTES_UNIDAD_NO_VALIDA` (409), `ROLES_UNIDAD_SIN_ROL` (409) y `ROLES_USUARIO_SIN_UNIDAD` (404).
- **El glosario:** entra «Unidad del gestor», y «Proyecto aprobado» dice de qué unidad es.
- **La demo:** `poblar_demo.sh` le indica `G-INV` a `gestion.demo`.

**Por qué.**
- D-16 da al Gestor «su unidad y sus proyectos», y D-64 pide no mostrar más que lo propio; sin la unidad, el Gestor no veía proyectos desde F03-H05.
- Es el mismo camino que la carrera del coordinador (F06-H05, D-76): el alcance es de Roles y cada servicio filtra sin llamar a Roles en cada pedido.
- La carga 9 no trae unidad, y en un IST la unidad de vinculación organiza también las prácticas y el servicio comunitario (aclaración del 2026-12-02).

**Alternativas.**
- Deducir la unidad del cargo vigente (G06 o G07) del docente de la cuenta (D-122).
- Un campo «unidad» en el proyecto, que cambia la carga 9 y F03-H05.
- Validar la unidad contra Académico desde `identidad` (descartado en D-76).
- Generalizar `AlcanceDeCarrera` o la tabla de la carrera.

**Consecuencias.**
- `identidad` y `datos` se despliegan de la misma versión; Roles migra al arrancar.
- Un Gestor sin unidad no ve proyectos hasta que el Administrador se la indique y su sesión se renueve.
- F08-H02 reutiliza `AlcanceDeUnidad` en Generación.

**Documentos que hay que poner al día.** El glosario (`sdd/modelo_dominio.md` y su `.docx`), con «Unidad del gestor» y «Proyecto aprobado».

## D-125. La planificación de la unidad: las horas que confirma el Gestor son actividades no lectivas con dueño «unidad» en la versión; `BORRADOR_UNIDADES` activa por defecto; tope común de las horas aprobadas del participante; el hash suma las planificaciones solo si existen

- **Estado:** Aceptada · **Fecha:** 2026-12-02 · **Decidido por:** autor de la tesis (aprobada al empezar la implementación de F08-H02)
- **Origen:** F08-H02 (#262); aclaraciones del 2026-12-02 de `specs/065-confirmar-horas-proyectos/spec.md` y su plan (`research.md` §1 a §11)
- **Relacionadas:** RF-26, RF-28, RN-25, MD-01, MD-04, D-01, D-16, D-78, D-82, D-83, D-85, D-89, D-94, D-99, D-108, D-113, D-115, D-119, D-124; principios I, II, III, V, VI, VII y IX
- **Modifica a:** D-89 en su consecuencia sobre `BORRADOR_UNIDADES`, que ahora queda activa por defecto

**Decisión.**
- **La planificación de la unidad:** `VersionDistributivo` suma una `PlanificacionDeUnidad(unidad)` por cada unidad que confirmó horas; existe desde la primera confirmación (`planificacion_unidad`, V12). No tiene estado: la abre y la cierra la etapa.
- **El dueño de la actividad:** una confirmación es una `ActividadNoLectiva` con `unidad` en lugar de `carrera` (exactamente uno de los dos), y siempre con proyecto. Las reglas, los totales, el consolidado y lo congelado la cuentan sin otro camino. La bitácora usa `ACTIVIDAD_GUARDADA` y `ACTIVIDAD_QUITADA`, con `unidad` en el detalle.
- **La etapa:** `flujo-por-defecto.yaml` activa `BORRADOR_UNIDADES`; vale para los procesos que se crean desde ahora. Generación pregunta a Aprobación `enPlanificacionDeUnidades` con el bloqueo compartido de D-99; fuera de ella, `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES` (409). La notificación de la etapa lleva al Gestor a `/proyectos`. La reforma sigue volviendo a `EN_CONSOLIDACION` (D-113) y copia las planificaciones.
- **El tope común:** Docentes suma a cada proyecto del docente las horas del participante y la unidad del proyecto (D-124). Lo confirmado por el Gestor más lo asignado por las carreras contra un proyecto no pasa las horas aprobadas del participante: `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS` (409), con las aprobadas y las asignadas. Vale también para el Coordinador.
- **El hash y lo congelado:** el hash de la versión suma el de cada planificación (`UNIDAD:<código>`) solo si existe, así que las versiones sin planificaciones conservan el suyo. `ActividadCongelada` suma `unidad`.
- **El CSV para SIGA:** la columna `carrera` de una actividad de la unidad lleva el código de la unidad; los códigos ya son internos y el layout los traduce (D-119).
- **La API:** `confirmarHorasDeUnidad`, `quitarHorasDeUnidad` (`PROYECTOS:ESCRITURA`) y `consultarPlanificacionDeUnidad` (`PROYECTOS:LECTURA` o `DISTRIBUTIVO:LECTURA`), con `AlcanceDeUnidad`. `consultarActividadesPosibles` suma `PROYECTOS:ESCRITURA`.
- **Los scripts:** los siete que envían todos los parciales suman el avance de `gestion.demo` en `BORRADOR_UNIDADES`.
- **El glosario:** se precisan «Planificación de la unidad» y «Actividad no lectiva».

**Por qué.**
- RF-28 y D-01 piden validar con el total del docente en todas las carreras y unidades: las confirmaciones tienen que ser asignaciones del mismo agregado (MD-01).
- D-89 dejó la etapa apagada porque las unidades no tenían parcial; la planificación es ese parcial.
- El issue pide rechazar «indicando las horas aprobadas», y un tope común evita contar dos veces las horas de un participante.
- Las versiones congeladas y publicadas no pueden cambiar de hash (D-115).

**Alternativas.**
- Guardar las horas en el parcial de la carrera base del docente, o en Docentes.
- Un tipo `ConfirmacionDeHoras` aparte.
- Que solo el Gestor asigne horas contra un proyecto, o topes separados.
- Dejar la etapa apagada por defecto.
- Para SIGA: la carrera base del docente o la primera carrera del proyecto.

**Consecuencias.**
- `datos`, `distributivo` y `salida` se despliegan de la misma versión; Generación migra al arrancar (V12).
- Un periodo cuyo proceso de aprobación ya existe conserva su configuración: la etapa solo vale en los procesos nuevos.
- Un periodo que quiera saltar la etapa carga una configuración que la desactive.

**Documentos que hay que poner al día.** El glosario (`sdd/modelo_dominio.md` y su `.docx`), con «Planificación de la unidad» y «Actividad no lectiva».

## D-126. El PDF del parcial: lo genera Firma, sin firma, uno por envío; Validación OCS lo pide con un evento en la transacción del envío; se genera solo si la versión y el hash actuales son los del envío; `transicion.con_pdf` marca los envíos con PDF

- **Estado:** Aceptada · **Fecha:** 2026-12-04 · **Decidido por:** autor de la tesis (aprobada al empezar la implementación de F09-H01)
- **Origen:** F09-H01 (#263); aclaraciones del 2026-12-04 de `specs/066-pdf-parcial/spec.md` y su plan (`research.md` §1 a §11)
- **Relacionadas:** RF-34, RF-36, MD-01, MD-04, MD-05, D-16, D-19, D-64, D-83, D-88, D-94, D-95, D-98, D-101, ADR-018; principios I, II, III, V, VII y IX

**Decisión.**
- **Quién:** el PDF del parcial lo genera Firma, en el proceso `distributivo`, con el mismo generador PDF/A-2b, el mismo almacén (`documentos/`, nombrado por SHA-256, sin sobrescribir; D-88) y los mismos tres pasos que el documento firmable (D-101). No lleva campos de firma: el parcial se aprueba en el sistema (D-19), y el pie de cada página dice la versión, el hash del parcial y la página.
- **Cuándo:** cada transición `ENVIO_PARCIAL` publica `ParcialEnviado` en su transacción (ADR-018). El oyente de Validación OCS llama a la API publicada `PrepararPdfDelParcial` con una `SolicitudDePdfDelParcial`. El envío no espera al PDF y un fallo no lo deshace.
- **Uno por envío:** la clave es el `id` de la transición, en dos tablas de Firma (`generacion_pdf_parcial` y `pdf_parcial`, de solo inserción; V8). Un reenvío tiene su propio PDF, aunque el contenido no cambie, y los anteriores se conservan. `preparar` no hace nada con `GENERADA`; con `EN_CURSO` o `FALLIDA` vuelve a generar, y si dos generaciones llegan a la vez, solo la primera registra.
- **El contenido:** Generación publica `ContenidoDeParcial`. Firma genera solo si la versión y el hash actuales del parcial son los del envío; si no, la generación queda `FALLIDA` y «Generar el PDF» responde `FIRMA_PARCIAL_CAMBIADO` (409).
- **Los envíos anteriores:** `transicion.con_pdf` (V10 de Validación OCS) es falso en los envíos registrados antes de esta decisión: no tienen PDF ni «Generar el PDF».
- **La API:** `consultarPdfsDeLosParciales` y `descargarPdfDelParcial` con «Oferta: lectura» o «Distributivo: lectura», y `generarPdfDelParcial` con «Oferta: aprobación», con el alcance de carrera (D-64). Consultar y descargar no dejan entradas en la bitácora; generar deja `PDF_DEL_PARCIAL_GENERADO`.
- **El glosario:** el término nuevo «PDF del parcial», y «Documento firmable» aclara que el PDF del parcial no lo es.

**Por qué.**
- El mapa de contextos del modelo de dominio ya le da a Firma «F09 (PDF del parcial)», y Firma tiene el generador, el almacén y el reintento.
- El envío es de Aprobación (D-95) y el contenido de Generación (MD-01, MD-04): ninguno de los dos debe saber de PDF.
- Comprobar el hash asegura que el pie siempre es el hash de lo impreso.

**Alternativas.**
- Generarlo en Generación, como dice el issue: duplicaría el generador, el almacén y el reintento, y sumaría PDFBox a otro módulo.
- Un tipo `PARCIAL_CARRERA` en `documento_firmable`: su clave es la versión y lleva la cadena y las firmas.
- Generar dentro de la transacción del envío, o guardar una copia del contenido al enviar.
- Distinguir los envíos viejos por la fecha del despliegue.

**Consecuencias.**
- Firma migra V8 y Validación OCS V10 al arrancar `distributivo`.
- Los scripts que envían parciales limpian también las dos tablas nuevas de Firma y sus archivos.
- El anexo del consolidado con los hashes de los PDF parciales (diseño de firmas §7) queda para después.

**Documentos que hay que poner al día.** El glosario (`sdd/modelo_dominio.md` y su `.docx`), con «PDF del parcial» y «Documento firmable».

---

## D-127. El ajuste del Vicerrector: en EN_REVISION_VRA, el rol de la etapa ajusta propuestas, actividades y justificaciones con un motivo; Generación lo guarda en una transacción después de preguntar a Aprobación; el primer ajuste de cada revisión crea una versión `AJUSTE` y la anterior queda como estaba; aprobar exige 0 inconsistencias abiertas (MD-07)

- **Estado:** Aceptada · **Fecha:** 2026-12-05 · **Decidido por:** autor de la tesis (aprobada al empezar la implementación de F11-H01)
- **Origen:** F11-H01 (#264); aclaraciones del 2026-12-05 de `specs/067-ajustar-consolidado/spec.md` y su plan (`research.md` §1 a §10)
- **Precisa a:** D-99 (en la revisión, el rol de la etapa sí cambia el consolidado) y D-100 (aprobar exige MD-07)
- **Relacionadas:** RF-28, RF-35, MD-01, MD-04, MD-07, D-16, D-83, D-94, D-105, D-106, D-113, D-125; principios I, II, III, V, VII y IX

**Decisión.**
- **Qué:** con el distributivo en EN_REVISION_VRA, el rol de esa etapa en la configuración del flujo propone, cambia o quita el docente de un paralelo, asigna o quita actividades de carreras y de unidades (D-125), y justifica blandas del panel. Cada ajuste lleva un motivo de 10 a 500 caracteres, sin los espacios de los extremos. Exige «Distributivo: escritura» y, además, el rol de la etapa.
- **Dónde:** Generación guarda el ajuste en una transacción, con la versión bloqueada (D-83). Antes pregunta a Aprobación por el puerto `EtapaDelConsolidado.revisionParaAjustar`, con el bloqueo compartido de D-99: responde el inicio de la revisión en curso, que está fuera de la revisión, o que el rol no es el de la etapa.
- **Las reglas:** las mismas que en las carreras (RF-28). Una violación dura no se guarda; una blanda de la propuesta pide su justificación. Un ajuste que no cambia nada no deja rastro (D-94).
- **La versión:** el primer ajuste de cada revisión llama a `crearVersionNueva` con el motivo `AJUSTE`. La anterior queda en su estado y deja de ser la vigente. Los demás ajustes de la revisión van a la misma versión. Es de la revisión en curso si la vigente es `AJUSTE` y se creó después de la última transición a EN_REVISION_VRA; un rechazo en firma (D-106) abre otra revisión.
- **El registro:** cada ajuste queda en `generacion.ajuste`, de solo inserción, que no se copia a otra versión, y en la bitácora como `DISTRIBUTIVO_AJUSTADO`. El consolidado muestra la versión y sus ajustes, y no se marca «desactualizado» en una versión `AJUSTE`.
- **Aprobar:** `aprobarContenido` exige 0 duras y 0 blandas sin justificar en la versión vigente (MD-07); si no, `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS` (409), sin congelar.
- **Creación de la versión (MD-04):** en un ajuste no la ordena Aprobación, sino Generación, después de que Aprobación dice que se puede.

**Por qué.**
- RF-35 pide que el Vicerrector corrija sin devolver, con constancia. La versión y sus asignaciones son de Generación (MD-01), y la etapa y su rol, de Aprobación (MD-04).
- Reutilizar los servicios de las carreras impide que un ajuste salte una regla.
- Con ajustes, el contenido cambia entre el envío a revisión y la aprobación, así que MD-07 debe exigirse otra vez.

**Alternativas.**
- Que Aprobación ordene crear la versión (como D-106): dos transacciones y una compensación.
- Una versión por ajuste: diez ajustes dejan diez versiones.
- Un estado nuevo `REEMPLAZADA`, o anular la anterior: ANULADA es de la versión rechazada en firma.
- Devolver el parcial, editarlo y reenviarlo automáticamente: deja transiciones y PDF del parcial que nadie envió.
- Un `motivo` opcional en las operaciones de las carreras: mezcla dos permisos y dos reglas.

**Consecuencias.**
- Generación migra V13: el motivo `AJUSTE`, la tabla `ajuste` y la acción `DISTRIBUTIVO_AJUSTADO`.
- El puerto `EtapaDelConsolidado` suma un método; sus dobles lo implementan.
- La SPA suma un modo de ajuste en «Oferta», «Actividades» (con las unidades) y el panel, guiado por la acción `AJUSTAR` del flujo.

**Documentos que hay que poner al día.** El glosario (`sdd/modelo_dominio.md` y su `.docx`): «Ajuste del Vicerrector» y la operación `crearVersionNueva()`.

## D-128. `cloudflared` sube a 2026.12.0, que resuelve las excepciones de D-96 y D-118; `libssl3t64` espera con una excepción de Grype hasta que Cloudflare reconstruya la imagen

- **Estado:** Aceptada · **Fecha:** 2026-12-05 · **Decidido por:** autor de la tesis
- **Origen:** el check «5 · imágenes» del PR #306 (F11-H01) falla por nueve CVE altos en `libssl3t64` 3.5.7-1~deb13u3 de la imagen de `cloudflared` 2026.10.7
- **Sigue a:** D-96 y D-118, la misma situación con `zlib1g` y `libc6`
- **Número:** D-127 es de F11-H01 (#306), que se fusionó después.

**Decisión.**
- `cloudflared` pasa de 2026.10.7 a 2026.12.0, publicada el 2026-12-03, fijada por su digest en `deploy/equipo/compose.demo.yml`. Como en D-81, es una excepción puntual a la regla de usar versiones con al menos dos semanas (D-80); la regla sigue vigente.
- La 2026.12.0 trae `libc6` 2.41-12+deb13u5 y `zlib1g` 1:1.3.dfsg+really1.3.1-1+deb13u1, con los arreglos. `.grype.yaml` quita las dos excepciones de D-96 y las dos de D-118.
- `.grype.yaml` agrega nueve excepciones según D-54, una por CVE, solo para `libssl3t64` 3.5.9-1~deb13u1 de Debian, que es la versión de la 2026.12.0: CVE-2026-124709, CVE-2026-107494, CVE-2026-95692, CVE-2026-107496, CVE-2026-121482, CVE-2026-84786, CVE-2026-95691, CVE-2026-88823 y CVE-2026-107493. Rigen desde el 2026-12-05 y vencen el 2027-01-04. Cuando Cloudflare publique una imagen con el arreglo (3.5.10-1~deb13u1), se sube su digest y se quitan.

**Por qué.** Las nueve vulnerabilidades se publicaron después del último despliegue, y Debian ya tiene el arreglo. Actualizar no alcanza: la imagen oficial más reciente, la 2026.12.0, trae `libssl3t64` 3.5.9, y Grype v0.120.1 reporta las mismas nueve altas. Sí resuelve las de `libc6` y `zlib1g`, así que subir deja menos excepciones que quedarse. El binario `cloudflared` es Go enlazado estáticamente, sin intérprete dinámico ni sección dinámica (comprobado con `file` y `readelf` en la 2026.12.0): usa el TLS de Go y no carga la libssl del sistema. Además, el túnel sigue apagado (D-81). Mientras tanto, «5 · imágenes» bloquea `main` y todos los PR.

**Alternativas.**
- Quedarse en 2026.10.7 con las nueve excepciones nuevas: quedan también las cuatro de D-96 y D-118, y las de `zlib1g` vencen el 2026-12-08.
- Esperar a Cloudflare sin excepción: no se fusiona nada durante días.
- Construir una imagen propia de `cloudflared` o quitarla de la demo: las mismas razones de D-96.

**Consecuencias.**
- Las excepciones solo cubren esa versión de `libssl3t64`. Si otra imagen la trae, Grype la sigue reportando.
- Queda sin arreglo, y no bloquea, CVE-2026-84243 (alta) de `libc6` 2.41-12+deb13u5.
- Al vencer, `deploy/sca/excepciones.sh` las quita y el check vuelve a fallar si la imagen no cambió.
- Antes de encender el túnel, la imagen tiene que estar sin esta excepción.
- El equipo de demostración no cambia mientras el túnel siga apagado: el perfil `tunel` no corre.

**Documentos que hay que poner al día.** Ninguno.

## D-129. La devolución desde la revisión: el rol de EN_REVISION_VRA devuelve el distributivo solo a EN_CONSOLIDACION con una observación sobre el consolidado, en una transición propia, sin versión nueva

- **Estado:** Aceptada · **Fecha:** 2026-12-05 · **Decidido por:** autor de la tesis
- **Origen:** F11-H02 (#265); aclaraciones de `specs/068-devolver-revision/spec.md` y su plan (`research.md` §1 a §11)
- **Precisa a:** D-98 (que dejó la devolución desde EN_REVISION_VRA para esta historia) y D-108 (su destino)
- **Relacionadas:** RF-34, RF-36, MD-01, MD-04, D-16, D-83, D-95, D-99, D-105, D-106, D-113, D-114, D-127

**Decisión.**
- **Quién y adónde.** En EN_REVISION_VRA, el rol de esa etapa en la copia de la configuración (por defecto el Vicerrector) devuelve el distributivo **solo a EN_CONSOLIDACION**. Devolver a BORRADOR_UNIDADES o a BORRADOR_CARRERA desde la revisión exige elegir unidades o carreras y queda fuera.
- **La observación.** Una sola, sobre el consolidado, de 10 a 500 caracteres recortada (`Observacion`, como D-98). El texto nombra la carrera, el docente o la asignatura que corresponda.
- **La transición.** Un tipo propio, `DEVOLUCION_DE_REVISION`, sin carrera, con la versión vigente y el hash. La observación va en `validacionocs.devolucion_de_revision` (V11), solo de inserción, como el rechazo en firma (V5) y la reforma (V8). Una entrada `DISTRIBUTIVO_DEVUELTO` en la bitácora, con la observación (D-95).
- **Las reglas, en orden:** el rol (403 común); el distributivo en EN_REVISION_VRA (409 `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION`); EN_REVISION_VRA con `admite_devolucion` y EN_CONSOLIDACION activa en la copia (409 `VALIDACIONOCS_REVISION_SIN_DEVOLUCION`); sin rechazo en firma pendiente (409 `VALIDACIONOCS_REQUIERE_VERSION_NUEVA`). Con el proceso bloqueado (D-83).
- **Lo que no cambia.** Sin versión nueva: en EN_REVISION_VRA no hay firmas. La versión vigente y los ajustes del Vicerrector se conservan, y los parciales siguen enviados. Generación no recibe ninguna orden: pregunta la etapa en el momento (D-99, D-127), así que ajustar y aprobar se rechazan y lo de EN_CONSOLIDACION vuelve a estar permitido. La siguiente revisión abre su propia versión con su primer ajuste (D-127).
- **La notificación.** Al rol de EN_CONSOLIDACION, sin carrera, con la observación y el enlace a «Consolidado del periodo» (D-108). No a los coordinadores.
- **A la vista.** El estado del flujo muestra la observación, quién y cuándo, desde la devolución hasta que el distributivo vuelve a EN_REVISION_VRA; después queda en el historial. La acción `DEVOLVER_CONSOLIDADO` se ofrece solo a quien puede devolver.
- **El plazo** de EN_CONSOLIDACION corre otra vez desde la devolución (D-114), sin cambios.

**Por qué.**
- El issue pide devolver «a consolidación», y la plantilla tiene esa etapa activa. El Responsable es quien corrige lo que el Vicerrector no puede ajustar (D-99, D-127), y si hace falta devuelve parciales con D-98.
- Un tipo propio hace que los `switch` sobre el tipo de transición no compilen hasta decidir qué hacer con él; la devolución de D-98 lleva una observación por carrera y sus usos leen la carrera.
- Es el patrón de la reforma (D-113): el Vicerrector, hacia EN_CONSOLIDACION, con su texto aparte.

**Alternativas.**
- Volver a la etapa activa anterior, sea cual sea, o dejar que el Vicerrector elija: obliga a elegir carreras o unidades y repite D-98 desde otra etapa.
- Una observación por carrera: va a una sola persona, el Responsable.
- Reusar `DEVOLUCION` y sus códigos: sus mensajes dicen «desde la consolidación» y cada uso tendría que distinguir por `hacia`.

**Consecuencias.**
- Dos códigos nuevos en el catálogo; `VALIDACIONOCS_OBSERVACION_INVALIDA` y `VALIDACIONOCS_REQUIERE_VERSION_NUEVA` amplían su «Cuándo».
- La prueba de punta a punta va en `deploy/probar_devolucion_revision.sh`.

**Documentos que hay que poner al día.** Ninguno: el glosario ya tiene «Devolución», `Observacion` y `ProcesoAprobacion` («Devolver exige observación y solo va a una etapa anterior activa»).

## D-130. El estado del periodo: el Dashboard arma la vista en el momento con rutas internas de los dueños; la abre quien lee el distributivo de toda la institución

- **Estado:** Aceptada · **Fecha:** 2026-12-05 · **Decidido por:** autor de la tesis
- **Origen:** F02-H03 (#34); aclaraciones de `specs/069-estado-periodo/spec.md` y su plan (`research.md` §1 a §10)
- **Precisa a:** D-17 (la versión mínima del Dashboard: distributivos por estado, firmas pendientes e inconsistencias abiertas)
- **Relacionadas:** ADR-006, ADR-023, MD-01, MD-04, MD-05, MD-07, D-16, D-64, D-106, D-110, D-114, D-124

**Decisión.**
- **Una vista de un periodo.** El Dashboard expone `GET /api/dashboard/periodos/{periodo}/estado`: la etapa del distributivo con su versión y su plazo, el estado del parcial de cada carrera (en elaboración, enviado o devuelto), el documento firmable con su cadena de firmas, el rechazo en firma mientras la versión nueva no llega a la firma, la publicación y la cuenta de inconsistencias abiertas (duras y blandas sin justificar). No hay tabla de todos los periodos.
- **Sin datos propios.** El Dashboard no guarda nada: consulta en el momento, con el token de proceso, tres rutas internas nuevas y una que ya existe (ADR-023):
  - Aprobación, `GET /interno/validacionocs/periodos/{periodo}/flujo`, con `ConsultarFlujo` y sin acciones;
  - Firma, `GET /interno/firma/periodos/{periodo}/documento`, con `ConsultarDocumentoFirmable` y sin acciones;
  - Generación, `GET /interno/generacion/periodos/{periodo}/inconsistencias/abiertas`, con `ConsultarPanel`, solo la cuenta;
  - Académico, `GET /interno/academico/carreras`, los nombres (F13-H02).

  Cada ruta reusa el caso de uso de su pantalla, así que los números son los de esas pantallas. Sus respuestas son mínimas: sin transiciones, observaciones, motivos técnicos ni el detalle de cada inconsistencia.
- **Quién la abre.** Quien tiene «Distributivo: lectura» sobre toda la institución en la matriz D-16: Administrador, Responsable de consolidación, Vicerrector, Rector, Miembro del OCS y Secretaría general. Con ese permiso solo sobre lo propio (el Coordinador de carrera), responde el 403 común. La regla es `AlcanceDeCarrera.sobreTodo`, en la plataforma (D-64, D-124), y en la SPA, `sobreTodo` en el permiso requerido. Sin permiso nuevo.
- **Las inconsistencias.** Los seis roles ven los totales, nunca el detalle. El enlace al panel solo se muestra a quien puede abrirlo.
- **Si un proceso falla.** Las consultas van en dos tandas en paralelo, cada una con el plazo de las consultas entre procesos: el flujo y los nombres; después, si hay distributivo, Firma y Generación. Una sección que falla va en `seccionesSinCargar` y las demás se responden: siempre un 200, nunca un cero que no venga de los datos. Si fallan los nombres, las carreras se muestran con su código.
- **Solo lectura.** Consultar no deja entrada en la bitácora, como las otras consultas de lectura.

**Por qué.**
- El Rector, el OCS y Secretaría leen el distributivo de toda la institución, pero no abren el panel ni el documento firmable; la vista no debe darles el detalle de las inconsistencias.
- D-17 pone la vista en el servicio Dashboard. Consultar a los dueños en el momento evita tablas, eventos y desfase para una vista que se consulta poco (principio X).
- Reusar los casos de uso de las pantallas hace que los números coincidan sin repetir reglas.

**Alternativas.**
- La SPA llama a las rutas públicas: obliga a ampliar los permisos del panel y del documento.
- Una foto que el Dashboard guarde con eventos: más piezas y datos que pueden quedar viejos.
- Un permiso nuevo «Dashboard: lectura»: cambia la matriz D-16 para un subconjunto que ya existe.
- Un 502 cuando falla un proceso: la vista dejaría de servir justo cuando algo se detiene (R-08).

**Consecuencias.**
- El Dashboard depende de `plataforma:eventos`, como Reporting, y el proceso `salida` conoce la dirección del proceso `datos` (`mdd.procesos.datos`).
- Sin códigos de error nuevos: las rutas internas reusan `VALIDACIONOCS_SIN_DISTRIBUTIVO`, `GENERACION_PERIODO_NO_ENCONTRADO` y `GENERACION_PERIODO_SIN_ABRIR`.
- La prueba de punta a punta va en `deploy/probar_estado_periodo.sh`.

**Documentos que hay que poner al día.** Ninguno: el glosario ya tiene «Estado del periodo» (D-17), «Firma pendiente» e «Inconsistencia abierta».

## D-131. El tablero visual (RF-49) entra al prototipo en dos historias, con 26 h de la holgura; las otras dos quedan condicionadas

- **Estado:** Aceptada · **Fecha:** 2026-12-05 · **Decidido por:** autor de la tesis
- **Origen:** pedido del autor del 2026-12-05, después de desplegar F02-H03 (#311); `specs/070-tablero-visual/spec.md` y sus aclaraciones
- **Modifica a:** D-01 (RF-49 deja de ser W) y D-17 (el Dashboard del prototipo es el estado del periodo más el tablero)
- **Relacionadas:** D-16, D-19, D-130, principio X de la constitución

**Decisión.**
- **RF-49 pasa de W a Must** para el prototipo: una pestaña «Tablero» en el Dashboard, de solo lectura, con gráficos y filtros por periodo, unidad y carrera que recalculan todo. La abren los mismos seis roles que «Estado del periodo» (D-130), y su disposición es fija, como un informe.
- **Entra en dos historias, con 26 h de la holgura:**
  1. la pestaña, los filtros, la lectura de cada gráfico como tabla y «Etapas y aprobaciones» (la línea de tiempo por etapas, con su plazo, y el árbol de cada etapa): 18 h;
  2. «Avance por carrera» (los parciales por estado y las inconsistencias por carrera): 8 h.
- **Quedan condicionadas** «Carga docente» (12 h) y «Comparación entre periodos» (8 h): cada una entra solo si queda holgura al terminar las anteriores, y con el visto bueno del autor en ese momento.
- **RF-50** (el mapa de calor) sigue en W.

**Por qué.** El estado del periodo (D-17, D-130) dice en qué va un periodo, pero no cómo llegó ni dónde se atrasó, y el Vicerrector lo pregunta en cada revisión. Las dos primeras historias responden eso con lo que ya calculan los dueños. Las cuatro suman unas 46 h, más que la holgura que queda (entre 32 y 45 h, estimación de la planilla, no una medición), que el principio X reserva primero a los Should y a las pruebas transversales de la semana 18.

**Alternativas.**
- Las cuatro historias ahora (46 h): supera la holgura y deja fuera los Should.
- Solo la primera (18 h): deja el tablero sin la comparación entre carreras, que es la mitad de lo pedido.
- Dejar RF-49 en W, como trabajo futuro: no responde al pedido.

**Consecuencias.**
- Las estimaciones son del agente, no una medición; la evidencia de cada historia registra las horas reales.
- Las historias 1 y 2 usan la holgura antes que los Should (RF-20, RF-60, RN-26, la votación de RF-37 y la interfaz de RF-57).
- El diseño de la historia 1 (rutas internas, bibliotecas de la SPA) va en su propia decisión, con el plan.

**Documentos que hay que poner al día.** El glosario: «Tablero» (la pestaña de RF-49). La matriz de trazabilidad: RF-49 pasa a Must, con estas historias.

## D-132. El recorrido del periodo en el tablero: Validación OCS calcula los tramos y sus plazos; el Dashboard lo arma con los nombres de Usuarios y las firmas de cada versión; la SPA usa `@mui/x-charts` y `@mui/x-tree-view`

- **Estado:** Aceptada · **Fecha:** 2026-12-05 · **Decidido por:** autor de la tesis
- **Origen:** historia 1 de D-131; `specs/070-tablero-visual/plan.md` y `research.md` §1 a §10
- **Precisa a:** D-131 (el diseño de su historia 1)
- **Relacionadas:** ADR-023, D-16, D-81, D-106, D-110, D-114, D-120, D-125, D-129, D-130

**Decisión.**
- **La operación:** `GET /api/dashboard/periodos/{periodo}/recorrido`, con el mismo permiso que el estado del periodo (D-130). Devuelve los tramos, los eventos, las carreras y las firmas de cada versión que llegó a firma. No guarda nada y no deja entradas en la bitácora.
- **Los tramos y sus plazos los calcula Validación OCS,** dueño del flujo, en una ruta interna nueva, `GET /interno/validacionocs/periodos/{periodo}/recorrido`: cada etapa por la que pasó el distributivo, con su llegada, su salida y su plazo evaluado con `Plazo` (D-114), al día de la salida o a hoy; y cada transición, con el rol con el que actuó quien la hizo, según la configuración del proceso.
- **Los nombres** salen de una ruta interna nueva de Usuarios, `GET /interno/usuarios/nombres`, que devuelve solo la cuenta y el nombre. «sistema» no se pregunta.
- **Dos rutas internas suman campos opcionales:** la de firmas por versión (D-120), el rótulo, el firmante y la fecha de cada paso; la de carreras de Académico, la sede y su nombre.
- **Los filtros:** el periodo consulta de nuevo; la unidad (la sede de la carrera) y la carrera filtran en la SPA; los tres quedan en la dirección.
- **Las fallas:** dos tandas en paralelo, como D-130. Si fallan el recorrido o las firmas, la sección va en `seccionesSinCargar`; si fallan los nombres o las carreras, se muestran la cuenta y el código. Siempre un 200.
- **La SPA:** «Estado del periodo» y «Tablero» comparten unas pestañas; el menú no cambia. Dos dependencias nuevas, de MUI y con licencia MIT: `@mui/x-charts` 9.18.1 y `@mui/x-tree-view` 9.18.0, las últimas con dos semanas o más de publicadas (D-81), en la ruta `/tablero` con carga diferida. Cada gráfico se puede leer como tabla.

**Por qué.**
- El plazo es una regla del flujo (principio VI): calcularlo fuera de Validación OCS podría dar números distintos de la tarjeta del flujo.
- Las transiciones guardan la cuenta, y la única ruta interna de Usuarios devuelve la identificación, que el tablero no debe mostrar.
- La respuesta de un periodo es chica: filtrar en la SPA es inmediato y evita una consulta por cada filtro.
- Las bibliotecas de MUI siguen el tema de la SPA y traen resuelto el patrón de árbol accesible y los ejes de los gráficos.

**Alternativas.**
- Ampliar `…/estado` con el recorrido: mezcla dos vistas y engorda la consulta del estado.
- Calcular los plazos en el Dashboard: la misma regla en dos lugares.
- Filtrar en el servidor: una consulta por cada cambio de filtro, para los mismos datos.
- Recharts, o dibujar con CSS y `List`: otro sistema de estilos, o escribir a mano la accesibilidad del árbol y de los gráficos.

**Consecuencias.**
- Sin tablas, eventos ni códigos de error nuevos.
- Grype y el SBOM de la SPA cubren las dos dependencias nuevas.
- La prueba de punta a punta suma pasos a `deploy/probar_estado_periodo.sh`.

**Documentos que hay que poner al día.** Ninguno además de los de D-131.

## D-133. El avance por carrera en el tablero: Generación da las inconsistencias por carrera; el Dashboard las junta con los parciales; la SPA suma tres métricas del recorrido y el estilo macOS; las historias 1 y 2 van en un PR

- **Estado:** Aceptada · **Fecha:** 2026-12-05 · **Decidido por:** autor de la tesis
- **Origen:** revisión del tablero de la historia 1 en el perfil local, el 2026-12-05: el autor pidió que el filtro de carrera cambie las métricas, más métricas y un aspecto más visual
- **Precisa a:** D-131 (el diseño de su historia 2, sus horas y la entrega) y D-132 (el aspecto de la pestaña)
- **Relacionadas:** D-16, D-113, D-125, D-127, D-130, MD-07, principio X de la constitución

**Decisión.**
- **Las inconsistencias por carrera las calcula Generación,** dueño del panel, en una ruta interna nueva, `GET /interno/generacion/periodos/{periodo}/inconsistencias/por-carrera`: de la versión vigente, evaluadas igual que el panel, las abiertas duras, las abiertas blandas y las justificadas de cada carrera. A qué carrera va cada una:
  - la de un paralelo, a la carrera del paralelo;
  - la de una carrera, a esa carrera;
  - la de un docente, a su carrera si sus clases propuestas son de una sola; si son de varias o de ninguna, a «Sin carrera»;
  - la del periodo, a «Sin carrera».
  Cada inconsistencia cuenta una vez, así que la suma es el total del panel.
- **La operación:** `GET /api/dashboard/periodos/{periodo}/avance`, con el mismo permiso que el estado del periodo (D-130). Junta el estado del parcial de cada carrera, de la ruta interna de Validación OCS que ya lee el estado del periodo, con las inconsistencias por carrera. Cada fuente que no responde va en `seccionesSinCargar` (PARCIALES o INCONSISTENCIAS), sin ceros que no son. No guarda nada ni deja entradas en la bitácora.
- **La SPA muestra:** los parciales por estado en una dona, con el número y el porcentaje; las inconsistencias por carrera en barras apiladas, de la que tiene más a la que tiene menos, con «Sin carrera» aparte y el porcentaje justificado; y, calculados del recorrido que ya llega (D-132), los envíos acumulados en el tiempo frente a la fecha límite del borrador, la puntualidad de cada carrera en un histograma y las devoluciones por carrera con su observación. Los indicadores y los gráficos se recalculan con la unidad y la carrera.
- **El aspecto, solo en la pestaña:** fondo blanco, tarjetas con sombra suave, la letra del sistema (San Francisco en Mac, Roboto en los demás, sin CDN), números grandes, filtros centrados y una paleta tipo Apple con contraste de 3:1 o más en los gráficos. Cada estado sigue dicho con texto y cada gráfico se lee como tabla (FR-009).
- **La entrega:** las historias 1 y 2 van en un solo PR. Cambia la aclaración de la spec del 2026-12-05 que pedía un PR por historia; las historias 3 y 4 siguen condicionadas.

**Por qué.** Con solo la historia 1, el filtro de carrera cambia poco: las etapas y las firmas son del distributivo entero. Las métricas por carrera son las que dicen a qué coordinación llamar. Cada número sale de su dueño, como en D-130 y D-132; las tres métricas del recorrido no piden rutas nuevas.

**Alternativas.**
- Solo lo que la spec pedía para la historia 2 (los parciales y las inconsistencias), con 8 h: deja sin responder cuándo envió cada carrera y quién se atrasó.
- Un PR por historia: el autor prefirió revisar el tablero completo una vez.
- Repartir en el Dashboard las inconsistencias del panel entero: el Dashboard tendría que saber las reglas de cada inconsistencia, que son de Generación.

**Consecuencias.**
- Las horas: las 8 h de la historia 2 más 4 h por las tres métricas y el rediseño, de la holgura, antes que los Should. La evidencia registra las reales.
- La prueba de punta a punta suma pasos a `deploy/probar_estado_periodo.sh`: los parciales iguales al flujo y las inconsistencias por carrera que suman el panel.
- Las otras pantallas no cambian de aspecto.
- **El tablero es el inicio** (a pedido del autor, el 2026-12-05): quien tiene el permiso del tablero («Distributivo: lectura» sobre toda la institución, D-130: Vicerrector, Rector, Secretaría General, Miembro del OCS, Responsable de consolidación y Administrador) abre el tablero en `/`, con «Inicio» marcado en el menú y la pestaña «Tablero» activa. Los demás roles siguen con el saludo, sus roles y sus funciones (FR-005). `/tablero` sigue igual. No cambia ningún permiso ni el menú.
- **Dos pestañas de métricas** (a pedido del autor, el mismo día): «Avance por carrera», por omisión, y «Etapas y aprobaciones», con la elegida en la dirección (`?vista=etapas`).
- **El periodo de omisión del Dashboard** (a pedido del autor, el mismo día): sin periodo en la dirección, «Estado del periodo» y «Tablero» abren el más reciente que tiene distributivo, para que el inicio no abra en un periodo vacío. La SPA lo busca con el estado del periodo, que sin distributivo responde enseguida; si ninguno tiene, o la búsqueda falla, la regla de siempre (D-108): el más reciente en Planificación. El periodo de la dirección, como el de una notificación, sigue ganando. Las demás pantallas con selector de periodo no cambian.

**Documentos que hay que poner al día.** Ninguno además de los de D-131.

## D-134. La carga docente en el tablero (historia 3 de D-131): Generación calcula la carga de cada docente; el Dashboard la expone en `/carga`; la SPA la muestra en una tercera pestaña

- **Estado:** Aceptada · **Fecha:** 2026-12-06 · **Decidido por:** autor de la tesis
- **Origen:** pedido del autor del 2026-12-06, después de desplegar las historias 1 y 2 del tablero (#314, #315)
- **Precisa a:** D-131 (la historia 3 entra, sus horas y qué es «fuera de la política») y D-133 (una tercera pestaña)
- **Relacionadas:** D-01, D-16, D-75, D-82, D-125, D-130, principio X de la constitución

**Decisión.**
- **Entra la historia 3 de D-131,** «Carga docente», con 12 h de la holgura. Las historias 1 y 2 tomaron unas 20 h de las 30 h estimadas; con la holgura de D-131 (entre 32 y 45 h), quedan entre 12 y 25 h.
- **Generación calcula la carga de cada docente** en `GET /interno/generacion/periodos/{periodo}/carga-docente`, de la versión vigente: sus horas de clase por carrera (la de cada asignatura-paralelo), sus actividades no lectivas (a su carrera base, también las de una unidad), su límite y lo que le falta o le sobra. Son las cifras de los totales del docente (RF-27, D-75). Un docente que ya no está activo pero tiene asignaciones cuenta sin dedicación ni límite, y sus actividades van a «Sin carrera».
- **«Fuera de la política»** es tener horas asignadas distintas del límite, el menor entre las horas contratadas y el tope de RN-02. No se usa la tabla de horas de clase por perfil de Normativa.
- **Docentes entrega la carrera base** en `GET /interno/docentes/activos`.
- **La operación:** `GET /api/dashboard/periodos/{periodo}/carga`, con el permiso de D-130, sin bitácora; si Generación no responde, `seccionesSinCargar: [CARGA]`. Sin números de identificación (principio IX).
- **La SPA:** una tercera pestaña, «Carga docente» (`?vista=carga`), entre «Avance por carrera» y «Etapas y aprobaciones», con cuatro indicadores, las horas por carrera en barras apiladas (clase y no lectivas), las horas por dedicación y la lista «Fuera de la política». Los filtros de unidad y de carrera recalculan sin consultar.
- **«Comparación entre periodos»** sigue condicionada.

**Por qué.** El autor la pidió al ver las dos primeras pestañas. Es la medida que más discute el OCS al aprobar, y casi todo ya está calculado en Generación.

**Alternativas.**
- Las horas de clase frente al mínimo y el máximo de la tabla de carga por perfil de Normativa: exige el perfil de cada docente por su cargo y el tipo de IST, y unas 6 a 8 h más.
- Las dos medidas juntas: unas 8 a 10 h más.
- Dejar la historia para después: el autor quiso hacerla ahora.

**Consecuencias.**
- La prueba de punta a punta suma los pasos 19 a 22 a `deploy/probar_estado_periodo.sh`.
- FR-015 de la spec del tablero (los bloques en orden fijo) ya había cambiado con las pestañas de D-133.
- La evidencia registra las horas reales frente a las 12 h.

**Documentos que hay que poner al día.** `specs/071-carga-docente`.

## D-135. El escenario de carga del cierre de ola: uno solo, en Docker y antes que ZAP; puebla, importa 1.000 docentes y simula 50 usuarios con el sistema en 2 CPU

- **Estado:** Aceptada · **Fecha:** 2026-12-06 · **Decidido por:** autor de la tesis
- **Origen:** pedido del autor del 2026-12-06, después del tag `ola-4` («empieza por el k6»), y las cuatro aclaraciones de `specs/072-escenario-k6/spec.md`
- **Precisa a:** D-15 (cómo se mide y qué metas se fijan), D-19 («un escenario de k6») y el contrato del cierre de B00-H08 (D-55), que dejaba k6 opcional
- **Relacionadas:** D-27, D-60, D-81, R-19, RNF-REN-01, RNF-REN-02, RNF-SEG-06, principio IX de la constitución

**Decisión.**
- **Un solo escenario** para todos los cierres: `pruebas/k6/escenario.js`. El cierre ya no busca `pruebas/k6/<tag>.js`: corre siempre.
- **k6 2.4.0 en Docker,** fijado por *digest*, con `pruebas/k6/medir.sh`. Se quitan las acciones de Grafana. Corre antes que ZAP, sobre la base recién levantada.
- **La población la hace el `setup()`** por la API, sin leer la base: comprueba que el sistema está vacío; sube y confirma las 10 cargas de prueba; importa los docentes; asigna la política de 2026-I y una carrera a cada coordinador; crea el distributivo. Si un paso falla, no mide.
- **La importación medida:** 1.000 docentes ficticios generados en cada corrida, copias de filas válidas de `06_docentes.csv` con pasaporte `K6NNNN` (no cédulas, que podrían ser de personas reales), desde la subida hasta la confirmación. El pico trabaja después con los 1.047 docentes.
- **El pico:** 50 usuarios con `ramping-vus` (1 min de subida, 5 min sostenidos, 30 s de bajada): 35 Coordinadores (sugerencia, propuesta y totales), 10 autoridades (estado, avance, carga, inconsistencias y consolidado) y 5 de Talento Humano (cargas y docentes), con pausas de 5 a 20 s.
- **Un error** es un 5xx o un tiempo agotado. Los 4xx esperados (un 409 de regla dura, una advertencia) no lo son.
- **Las metas:** la validación en línea con p95 < 1 s y la importación < 60 s (RNF-REN-01); al menos 50 usuarios simultáneos (RNF-REN-02); errores < 1 %. Además, los checks > 99 %, para que un escenario roto (por ejemplo, todo 403) no parezca cumplido.
- **Una meta no cumplida no falla el cierre:** el informe la marca y `medir.sh` deja un aviso. La población o Docker que fallan sí fallan el paso, y la release se publica igual (`evidencia` con `if: always()`).
- **Dos CPU para el sistema:** durante la medición los contenedores del perfil van en las CPU 0 y 1 (`docker update --cpuset-cpus`), y k6 en las demás. Los límites de memoria de R-19 no cambian. El informe dice la máquina y los límites.
- **El informe** queda en `k6/` (HTML del panel de k6, Markdown con las metas y JSON), en el artefacto del cierre y en el resumen del run.

**Por qué.** D-19 y D-27 ya comprometían el escenario, y desde la ola 4 el MVP está completo: un escenario por ola no tiene sentido. La población por la API mantiene los límites de los procesos y deja la corrida a mano en un comando. Las 2 CPU acercan la medición a la VM objetivo (RNF-POR-02) sin otra infraestructura.

**Alternativas.**
- Un script por ola (`ola-N.js`): duplica sin ganar nada.
- Las acciones de Grafana: sin control de CPU y no sirven para correr a mano.
- Fallar el cierre si una meta no se cumple: D-15 pide medir primero y fijar la meta con lo medido.
- Medir con el runner sin límites: más CPU que la VM objetivo.
- Dejar la importación fuera: RNF-REN-01 quedaría a medias.

**Consecuencias.**
- `cierre-ola.yml`: k6 siempre y antes que ZAP; ZAP corre aunque k6 falle; el artefacto sube `k6/`.
- `k6/` en `.gitignore`.
- Horas: 8 h de las 15 h que la planificación tiene para «Medición con k6 de un solo escenario (D-19)». No toma holgura.

**Documentos que hay que poner al día.** `specs/072-escenario-k6`; `specs/009-publicacion-despliegue/contracts/cierre-ola.md` (la fila de k6).

## D-136. El escenario de carga mide con las 4 CPU del equipo de despliegue; datos y distributivo suben a 768 MiB

- **Estado:** Aceptada · **Fecha:** 2026-12-06 · **Decidido por:** autor de la tesis
- **Origen:** las mediciones de `specs/072-escenario-k6/evidencia.md` y el visto bueno del autor del 2026-12-06 a las recomendaciones («hazlo»)
- **Corrige a:** D-135, que limitaba el sistema a 2 CPU «como la VM objetivo». Ese tamaño es el de RNF-POR-02 en la ERS, que D-36 reemplazó por un equipo de **4 núcleos y 8 GiB**. El registro prevalece sobre la ERS, pero la aclaración 4 de la spec y D-135 se escribieron con el dato viejo.
- **Precisa a:** D-36, punto 3 (los límites se suben si una medición lo pide), y D-109 (la misma receta que identidad)
- **Relacionadas:** D-15, R-19, ADR-008, RNF-REN-01, RNF-REN-02

**Decisión.**
1. **Las CPU de la medición:** `pruebas/k6/medir.sh` deja el sistema en **4 CPU** (`CPUS_SISTEMA=4`), como el equipo de D-36, y k6 en las demás.
   - Si la máquina no tiene más de 4, como el runner `ubuntu-latest` de 4 vCPU, el sistema y k6 comparten las CPU. El informe lo dice, y la medición queda algo pesimista.
   - Otro valor de `CPUS_SISTEMA` es un diagnóstico, y el informe lo marca como corrida de prueba.
2. **La memoria de datos y distributivo:** pasan de 512 a **768 MiB**, con el heap al **40 %** (el heap máximo queda en unos 300 MiB) y `MALLOC_ARENA_MAX=2`. Se aplica en `compose.yaml` y en `deploy/equipo/compose.demo.yml`.
   - Los límites suman 3 776 MiB en el perfil consolidado y 3 840 MiB en la demo, sin el túnel. Siguen lejos de la alerta de 7 GiB de R-19.
3. **Las metas de D-135 no cambian.** Con 4 CPU, la validación en línea cumple 1 s en el p95.

**Por qué.**
- **Las CPU:** con 2 CPU, la validación tuvo un p95 de 1 574 ms en el equipo del autor y de 1 633 ms en el runner. Con 4 CPU bajó a 236 ms: el cuello de botella era la CPU, no el código. Medir con 2 CPU subestimaba un equipo que D-36 ya fijó en 4.
- **La memoria:** en el pico, datos terminó en 490 de 512 MiB y distributivo en 501 de 512 MiB. El primer cierre en el runner dio un 79 % de 5xx en esos dos procesos, con fallas inmediatas que encajan con un proceso muerto por memoria. El perfil local no reinicia los contenedores. Es la misma situación que identidad en #224, resuelta con D-109.

**Alternativas.**
- Mantener 2 CPU y fijar la meta del p95 en 1,6 s: mediría un equipo más chico que el decidido.
- Un runner más grande de GitHub para separar a k6: tiene costo, y la diferencia se declara en el informe.
- Subir el heap al 60 % de 768 MiB: más heap no hacía falta. Lo que llenaba el contenedor era lo que no es heap, como en D-109.
- Agregar `restart: unless-stopped` al perfil local: ocultaría una caída que la medición debe mostrar. La demo ya lo tiene.

**Consecuencias.**
- `medir.sh` y `escenario.js`: `CPUS_SISTEMA` vale 4 por defecto y k6 comparte las CPU si no hay más.
- `compose.yaml` y `compose.demo.yml`: 768 MiB y el heap al 40 % para datos y distributivo. La demo los toma en el próximo despliegue.
- La evidencia de 072 conserva las mediciones con 2 CPU como historia. La medición válida es la de `specs/073-memoria-pico/evidencia.md`.

**Documentos que hay que poner al día.**
- `specs/072-escenario-k6/` (contrato, research §7 y la aclaración 4, con una nota);
- `specs/073-memoria-pico/`.
