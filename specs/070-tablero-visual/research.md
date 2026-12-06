# Research: Tablero visual del distributivo (historia 1)

Este plan es el de la **historia 1** de D-131: la pestaña «Tablero», sus filtros, la lectura de cada gráfico como tabla y el bloque «Etapas y aprobaciones» (User Stories 1 y 5 de la spec). La historia 2 («Avance por carrera») se planifica aparte, sobre lo que esta deje. Las 3 y 4 están condicionadas (D-131).

## §1. Dónde vive y qué expone

- **Decisión:** el servicio Dashboard (proceso `salida`), con una operación nueva, `GET /api/dashboard/periodos/{periodo}/recorrido`. Como en D-130, no guarda nada: consulta a los dueños en el momento, con el token de proceso.
- **Por qué:** D-17 y D-130 ponen la vista del periodo en el Dashboard; el recorrido es otra vista del mismo periodo. Una operación por bloque deja que cada historia agregue la suya sin tocar las anteriores (la historia 2 agregará la de avance).
- **Alternativas:** ampliar `GET …/estado` con el recorrido: cada consulta del estado traería transiciones que no usa y mezclaría dos vistas. Una sola operación «tablero» con todos los bloques: la historia 1 tendría que dejar campos vacíos para los bloques que todavía no existen.

## §2. Quién calcula los tramos y sus plazos

- **Decisión:** Validación OCS, el dueño del flujo y de los plazos (D-114), con una ruta interna nueva, `GET /interno/validacionocs/periodos/{periodo}/recorrido`. Devuelve:
  - los **tramos**: cada etapa por la que pasó el distributivo, con su llegada, su salida (o ninguna si es la actual), la versión, y su plazo evaluado con `Plazo.de(etapa, llegada, dias)` y `Plazo.en(día)`: al día de la salida para un tramo cerrado, y a hoy para el actual. Los días son los de la configuración guardada en el proceso, que no cambia;
  - los **eventos**: cada transición, con su tipo, desde y hacia, la carrera si la tiene, la versión, quién, el rol con el que actuó, cuándo y la observación si la tiene.
- **Por qué:** el principio VI dice que las reglas son de su dueño; si el Dashboard recalculara los plazos, una diferencia en la zona horaria o en los días corridos daría números distintos de la tarjeta del flujo. La configuración de cada proceso ya trae el rol de cada etapa, así que Validación OCS sabe con qué rol actuó cada quien:
  - un envío o una devolución de parcial: el rol de BORRADOR_CARRERA o de quien devuelve, según la configuración;
  - un paso de etapa, una devolución desde la revisión o una aprobación: el rol de la etapa de la que sale;
  - un rechazo en firma: el rol que guarda el rechazo (V5);
  - lo que hace el sistema (la versión nueva, la anulación): «sistema», sin rol.
- **Un tramo cerrado** dice si cumplió: con `Plazo.en(día de salida)`, A_TIEMPO o VENCE_HOY es «a tiempo», y VENCIDO es «vencida por N días». El tramo actual usa el estado de hoy, como la tarjeta del flujo. PUBLICADO no tiene plazo.
- **Alternativas:** usar la ruta pública del flujo: trae acciones y la decide el permiso del usuario, no del proceso. Ampliar la ruta interna de D-130: la del estado debe seguir mínima.

## §3. Los nombres de quién actuó

- **Decisión:** una ruta interna nueva en Usuarios (proceso `identidad`), `GET /interno/usuarios/nombres?usuario=a&usuario=b…`: el nombre de cada cuenta pedida, de 1 a 200. Una cuenta que no existe no viene en la respuesta. «sistema» no es una cuenta: el Dashboard lo muestra como «Sistema» sin preguntar.
- **Si falla**, el recorrido muestra el nombre de usuario en lugar del nombre, sin sección sin cargar, como el código de la carrera en D-130.
- **Por qué:** las transiciones guardan la cuenta (`quien`), no el nombre. La única ruta interna de Usuarios devuelve la identificación, que el tablero no debe mostrar (principio IX).
- **Alternativas:** mostrar solo la cuenta: «vicerrectorado.demo» no le dice nada a un miembro del OCS. Guardar el nombre en la transición: cambia el esquema de Validación OCS por una vista.

## §4. Las firmas de cada versión

- **Decisión:** ampliar la ruta interna que ya existe, `GET /interno/firma/periodos/{periodo}/versiones/{numero}/firmas` (D-120), con tres campos **opcionales** en cada paso: `rotulo`, `firmante` (el nombre impreso en el PDF) y `firmadoEn`. Reporting no los usa y no cambia. El Dashboard la pide por cada versión que llegó a CONGELADO_EN_FIRMA, según los eventos; un 404 (la versión no tiene documento) se omite.
- **Por qué:** el árbol de la etapa de firma muestra cada paso con su firmante y su fecha, también los de una versión anulada (D-106), que la ruta del documento vigente de D-130 no trae. La ruta por versión ya sabe si la versión está anulada o rechazada.
- **Alternativas:** una ruta nueva por versión: repite casi toda la que ya existe.

## §5. La unidad de cada carrera

- **Decisión:** ampliar `GET /interno/academico/carreras` (F13-H02) con dos campos **opcionales**: `sede` (el código de la unidad orgánica de la carrera) y `nombreDeSede`. Los que ya la usan no cambian. Con eso la SPA filtra por unidad.
- **Por qué:** «unidad» en los filtros es la unidad orgánica (la sede) de la carrera, la de `academico.carrera.sede`. No es la unidad de gestión del Gestor (D-124).

## §6. Los filtros

- **Decisión:**
  - el **periodo** pide de nuevo el recorrido;
  - la **unidad** y la **carrera** filtran en la SPA, sobre la respuesta: el árbol del borrador muestra solo las ramas de esas carreras, y los eventos de carrera se filtran igual. Los tramos y los eventos sin carrera no cambian;
  - los tres quedan en la dirección (`/tablero?periodo=…&unidad=…&carrera=…`, FR-012). Una unidad o carrera que no existe en el periodo se ignora y se quita de la dirección.
- **Por qué:** la respuesta de un periodo es chica (decenas de eventos), y filtrar en la SPA cumple SC-003 (menos de 2 s) sin otra consulta. El periodo sí cambia los datos.
- **Alternativas:** filtrar en el servidor con parámetros: una consulta por cada cambio de filtro, para los mismos datos.

## §7. Las fallas y el plazo

- **Decisión:** como D-130, dos tandas en paralelo, con hilos virtuales y el plazo de `ConsultasEntreProcesos` (5 s):
  1. el recorrido (Validación OCS) y las carreras (Académico);
  2. si hay distributivo: las firmas de cada versión (Firma) y los nombres (Usuarios).

  `seccionesSinCargar` puede traer `RECORRIDO` o `FIRMAS`. Sin el recorrido no hay nada más que mostrar; sin las firmas, el árbol de firma dice que no se pudo cargar. Los nombres y las carreras no marcan sección: se muestran la cuenta y el código. Siempre un 200; un 404 del recorrido es `creado: false`.
- **Peor caso:** 10 s, igual que el estado del periodo.

## §8. La SPA: la pestaña, los gráficos y el árbol

- **Decisión:**
  - **La pestaña:** «Estado del periodo» y «Tablero» comparten unas pestañas arriba (`PestanasDelDashboard`), que son enlaces a sus rutas (`/estado-del-periodo` y `/tablero`). El menú sigue teniendo una sola entrada, «Estado del periodo». Las dos rutas usan el mismo permiso (`ESTADO_DEL_PERIODO`, con `sobreTodo`).
  - **Los gráficos:** `@mui/x-charts` 9.18.1 (MIT, publicada el 2026-11-16): en esta historia, un gráfico de barras horizontales con los días de cada tramo junto a su plazo. Cada gráfico tiene «Ver como tabla», que muestra los mismos valores en una tabla con encabezados (FR-009).
  - **El árbol:** `@mui/x-tree-view` 9.18.0 (MIT, publicada el 2026-11-13), `SimpleTreeView`, con el patrón de árbol de WAI-ARIA (flechas, Inicio y Fin) ya resuelto. La raíz es la lista de tramos en orden (la línea de tiempo), cada uno con sus fechas, sus días y su plazo dicho con texto; al abrirlo, sus ramas: una por carrera en el borrador, una por paso en firma, y los eventos en las demás.
  - **Carga diferida:** la ruta `/tablero` se carga con `React.lazy`, para que los gráficos no pesen en el resto de la SPA.
- **Por qué:** las dos bibliotecas son de MUI, piden MUI 7.3 o 9 y React 17 a 19, que la SPA ya tiene, y siguen su tema. Cumplen la regla de usar versiones con al menos dos semanas (D-81): la 9.19.0 salió el 2026-12-03.
- **Alternativas:** Recharts: otro sistema de estilos y sin árbol. Dibujar las barras con CSS: hay que resolver a mano ejes, escalas y lectores de pantalla en cuatro bloques. Un `List` con `Collapse` como árbol: hay que escribir el patrón de árbol accesible.

## §9. La prueba de punta a punta

- **Decisión:** ampliar `deploy/probar_estado_periodo.sh` con pasos nuevos, sobre el mismo escenario (CONGELADO_EN_FIRMA con F1 firmada):
  - el recorrido como Vicerrector: los tramos BORRADOR_CARRERA, BORRADOR_UNIDADES (el script avanza la unidad, D-125), EN_CONSOLIDACION, EN_REVISION_VRA y CONGELADO_EN_FIRMA (actual), en orden; un envío por carrera; el paso de cada etapa con quién y su rol; las firmas de la versión 1 con F1 firmada por el nombre del firmante;
  - los eventos, iguales a las transiciones del flujo público;
  - el Coordinador, 403; sin token, 401; sin entradas nuevas en la bitácora.
- **Por qué:** el escenario cuesta minutos de preparar y ya existe. Otro script repetiría 800 líneas.

## §10. D-132 (aprobada el 2026-12-05)

Aprobada por el autor y registrada en `docs/decisiones.md`. Su resumen:

> **D-132. El recorrido del periodo en el tablero: Validación OCS calcula los tramos y sus plazos; el Dashboard lo arma con los nombres de Usuarios y las firmas de cada versión; la SPA usa `@mui/x-charts` y `@mui/x-tree-view`.**
> - `GET /api/dashboard/periodos/{periodo}/recorrido`, con el mismo permiso que el estado del periodo (D-130).
> - Rutas internas: nueva en Validación OCS (`…/recorrido`: tramos con su plazo evaluado y eventos con su rol) y en Usuarios (`/interno/usuarios/nombres`); ampliadas con campos opcionales la de firmas por versión (rótulo, firmante y fecha) y la de carreras de Académico (la sede).
> - La unidad y la carrera filtran en la SPA; el periodo consulta de nuevo. Los filtros quedan en la dirección.
> - Si fallan los nombres o las carreras, se muestran la cuenta y el código; si fallan el recorrido o las firmas, esa sección va en `seccionesSinCargar`.
> - Dos dependencias nuevas en la SPA, de MUI y con licencia MIT: `@mui/x-charts` 9.18.1 y `@mui/x-tree-view` 9.18.0, en una ruta con carga diferida.
> - Sin tablas, eventos ni códigos de error nuevos.

## §11. El avance por carrera (D-133, aprobada el 2026-12-05)

- **Los parciales** salen de la ruta interna del flujo que ya lee el estado del periodo: no hace falta otra.
- **Las inconsistencias por carrera** las reparte Generación, que es la dueña del panel (principio VI): calcularlas en el Dashboard repetiría la evaluación. La regla deja cada una en una sola fila, así que la suma es el panel; las de un docente de varias carreras y las del periodo van a «Sin carrera», que se muestra solo sin filtros.
- **Los envíos, la puntualidad y las devoluciones** se calculan en la SPA con los eventos del recorrido que ya llegan; no piden nada nuevo.
- **Gráficos:** `PieChart` (dona), `LineChart` con `ChartsReferenceLine`, `BarChart` con `colorMap` ordinal y con series apiladas, todos de `@mui/x-charts` 9.18.1, que ya está.
- Datos reales del perfil aislado (2026-I): siete parciales enviados, iguales al flujo; 0 duras y 0 blandas abiertas, igual que el panel; 92 justificadas, 62 de ellas «Sin carrera».
