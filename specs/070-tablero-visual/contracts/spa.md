# Contrato de la SPA: la pestaña «Tablero» (historia 1)

## Rutas y pestañas

**El tablero es el inicio (D-133):** en `/`, `InicioSegunPermisos` abre el tablero para quien tiene `ESTADO_DEL_PERIODO` (sobre toda la institución) y el saludo de siempre para los demás; mientras llega la sesión, o si falla, el saludo. En `/`, la pestaña activa es «Tablero» y el menú marca «Inicio».

- **`/tablero`**, con `RutaConPermiso cualquieraDe={ESTADO_DEL_PERIODO}` (el mismo permiso de D-130) y cargada con `React.lazy` (research §8). Sin permiso, el aviso de siempre.
- **`PestanasDelDashboard`** (`pantallas/estado-del-periodo/PestanasDelDashboard.tsx`): unas `Tabs` de MUI arriba de «Estado del periodo» y de «Tablero», cada pestaña un enlace a su ruta que conserva `?periodo=`. La pestaña activa es la de la ruta.
- **El menú no cambia:** sigue la entrada «Estado del periodo».

## Pantalla `pantallas/tablero/Tablero.tsx`

**Título:** «Tablero» (`useTitulo`), en un `h1`.

**Filtros** (una fila arriba; FR-001, FR-002, FR-012):
- «Periodo»: el selector de `usePeriodoElegido`, como en «Estado del periodo»;
- «Unidad» y «Carrera»: `TextField select` con «Todas» por omisión; la carrera se limita a las de la unidad elegida;
- los filtros aplicados como `Chip` con su botón para quitarlos; todo queda en `?periodo=&unidad=&carrera=`.

**Barra de la consulta:** «Consultado a las HH:MM», «Actualizar» y un `aria-live` «Tablero actualizado», como en «Estado del periodo».

**Sin distributivo:** «Este periodo todavía no tiene distributivo.», sin bloques.

**Bloque «Etapas y aprobaciones»** (`h2`), en tarjetas sobre un fondo gris claro, al estilo de los tableros de Grafana o de Google (ajuste del 2026-12-05, a pedido del autor). Cada tarjeta es una región (`section` con su `h3`):

- **Indicadores** (una fila de cuatro): «Etapa actual» (el nombre, la versión y su plazo como etiqueta: «Vence el 10/12», «Vencida por 2 días»); «Avance del recorrido» (el porcentaje de etapas activas pasadas, «Etapa 4 de 7» y una barra); «Firmas» (de la versión vigente, «1 de 3», «En turno: F2 · Revisado por», con un anillo decorativo); «Tiempo del proceso» (los días desde la creación y «N etapas fuera de plazo» o «Todas las etapas en plazo»).
- **«Etapas»:** la barra de progreso partida en las etapas activas (hechas, la actual rayada y las que faltan) y, debajo, cada etapa con su marca, sus días frente al plazo («2 de 10 días», «Plazo de 3 días», «Sin plazo») en una barra con `aria-label` y su estado en texto.
- **«Árbol de firmas»:** de cada versión que llegó a firma, la más reciente primero, su estado («En firma», «Firmada», «Rechazada», «Firmas anuladas») y la cadena F1, F2, F3 como lista conectada, con el firmante (o «Firmante por designar»), el estado y la fecha de la firma. Sin documento: «Todavía no hay documento en firma.»; con FIRMAS sin cargar, el aviso de siempre.
- **«Días en cada etapa»** y **«Recorrido»**, cada uno en su tarjeta, como se describe abajo.

Los colores acompañan al texto, nunca lo reemplazan (FR-009); los pares de texto y fondo de las etiquetas cumplen AA.

Detalle de los dos últimos:
1. **«Días en cada etapa»**: barras horizontales (`BarChart` de `@mui/x-charts`), una por tramo en orden, con los días que estuvo o lleva y su plazo como segunda serie. Debajo, «Ver como tabla» (un `Button` que alterna): una tabla con Etapa, Llegada, Salida, Días, Plazo y Situación.
2. **«Recorrido»**: un `SimpleTreeView` (`@mui/x-tree-view`) con `aria-label="Recorrido del distributivo"`. Cada tramo es una raíz:
   - el texto: «En consolidación · versión 1 · del 03/12 al 04/12 · 1 día · A tiempo» o «… · desde el 05/12 · en curso · Vence el 10/12»; vencido: «Vencida por 2 días». El estado va en texto, no solo en color (FR-009);
   - **en el borrador:** una rama por carrera (filtrada por unidad y carrera), con «Enviado por Nombre (Coordinador de carrera) el 02/12 10:00» y «Devuelto por … : «observación»»;
   - **en firma:** una rama por paso, «F1 · Elaborado por · Nombre · Firmado el 05/12», «F2 · Revisado por · En turno», «F3 · Aprobado por · Pendiente»; con una versión anulada, «Versión 1 · firmas anuladas»;
   - **en las demás:** sus eventos, con quién, su rol, cuándo y la observación;
   - el sistema: «Sistema».
3. **Sin cargar:** `RECORRIDO` → el aviso «No se pudo cargar esta sección. Intenta actualizar.» en el bloque; `FIRMAS` → el mismo aviso dentro de la rama de firma.
4. **Un filtro que no existe en el periodo** se ignora y se quita de la dirección (research §6). Como la carrera solo se elige entre las de la unidad, y una unidad solo aparece si tiene carreras, ningún filtro queda sin carreras: no hace falta el aviso «No hay carreras con estos filtros.» que se había previsto.

**Accesibilidad:** el árbol con el teclado (flechas, Inicio, Fin, Intro); la tabla de cada gráfico con `caption` y encabezados; axe-core sin fallas con el árbol abierto y con la tabla (SC-006).

## Pruebas

- **Vitest** (`Tablero.test.tsx`): los filtros y la dirección; el gráfico y su tabla con los mismos valores; el árbol del escenario del issue; la rama de una devolución con su observación; la versión anulada; sin distributivo; cada sección sin cargar; los nombres que faltan (la cuenta); la unidad y la carrera que filtran ramas; un filtro que no existe y se quita de la dirección.
- **`PestanasDelDashboard.test.tsx`:** la pestaña activa y el periodo que se conserva.
- **Playwright** (`e2e/tablero.spec.ts`): el Vicerrector cambia de pestaña, filtra por unidad, recorre el árbol con el teclado y abre la tabla, con axe; el Coordinador no ve las pestañas.

## Historia 2 y estilo (D-133)

**Estilo macOS, solo en la pestaña:** fondo blanco; la letra del sistema (`-apple-system, BlinkMacSystemFont, "SF Pro Text", "Segoe UI", Roboto, …`); tarjetas blancas con radio de 16 px y sombra suave; títulos de los indicadores en gris de 13 px y el número en 34 px seminegrita; los filtros en una barra redondeada al centro, con los chips, la hora y «Actualizar» debajo, también al centro; paleta azul `#0A84FF`, verde `#1E9E5A`, ámbar `#C77700`, coral `#E0453A`, lila `#8E5CF0` (3:1 o más sobre el blanco), con etiquetas de fondo pastel y texto oscuro (AA). Las marcas rellenas con texto blanco usan el tono oscuro.

**El periodo de omisión (D-133):** sin `?periodo=` válido, el tablero y «Estado del periodo» abren el más reciente con distributivo (`usePeriodoDelDashboard`, que prueba el estado de cada periodo, del más reciente al más antiguo, y se detiene en el primero con `creado`); mientras busca no pide nada más. Si ninguno tiene o la búsqueda falla, el de `usePeriodoElegido` (D-108).

**Dos pestañas de métricas** (a pedido del autor, el 2026-12-05, para que el inicio no sea tan largo): debajo de los filtros, un control segmentado al centro (`Tabs` con `aria-label="Métricas del tablero"`) con «Avance por carrera», por omisión, y «Etapas y aprobaciones». Cada una es un `tabpanel` con su `h2` para el lector de pantalla; solo se dibuja la elegida. La elegida queda en la dirección (`?vista=etapas`; la de omisión no se escribe) y se conserva al filtrar. Las dos consultas se piden igual, y «Actualizar» pide las dos.

**Pestaña «Avance por carrera»** (debajo de las pestañas, el alcance: «Todas las carreras · 7», «Unidad · N carreras», «Solo Carrera»). Todo se recalcula con la unidad y la carrera:
- **Indicadores:** «Parciales enviados» («2 de 3», barra y «67 % de las carreras»; con una sola carrera, su estado); «Inconsistencias abiertas» (el total, «N duras», «N blandas», «N justificadas»); «Envíos a tiempo» (porcentaje y «N de M carreras hasta el dd/mm»); «Devoluciones» (cuántas y «En N carreras»).
- **«Parciales por estado»:** dona con el porcentaje enviado al centro y la leyenda como botones que despliegan las carreras de cada estado.
- **«Envíos en el tiempo»:** línea de envíos acumulados por día, con la línea de las carreras y la de la fecha límite.
- **«Puntualidad de los envíos»:** histograma de seis rangos.
- **«Devoluciones por carrera»:** barras y la lista de observaciones.
- **«Inconsistencias por carrera»:** barras apiladas de duras, blandas y justificadas; «Sin carrera» solo sin filtros; el porcentaje de blandas justificadas.
- Cada gráfico con «Ver como tabla». `PARCIALES` o `INCONSISTENCIAS` sin cargar → el aviso en su tarjeta y «Sin cargar» en su indicador; `RECORRIDO` sin cargar → lo mismo en las que salen del recorrido. Un error de la consulta del avance se muestra en su bloque y el recorrido sigue. «Actualizar» pide los dos.
