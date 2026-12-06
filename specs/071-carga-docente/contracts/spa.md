# Contrato de la SPA: la pestaña «Carga docente»

**Dónde:** el tablero (`frontend/src/pantallas/tablero/`), como tercera pestaña de «Métricas del tablero», entre «Avance por carrera» y «Etapas y aprobaciones». Su dirección es `?vista=carga`; se conserva al filtrar, como las otras (D-133). La consulta (`useCarga`, `GET …/carga`) se pide con las demás, y «Actualizar» la pide también.

**Debajo de las pestañas**, el mismo alcance que en «Avance por carrera» («Todas las carreras · 7», «Solo X», «Unidad · N carreras»).

**Cuatro indicadores** (`Indicador`, como en el avance):
- «Docentes»: los visibles;
- «Horas asignadas»: la suma, con «de N h de sus límites» y una barra de progreso;
- «Les faltan horas»: cuántos docentes, con la suma de lo que falta;
- «Les sobran horas»: cuántos docentes, con la suma de lo que sobra.

**Tarjetas** (`TarjetaConTabla`, cada una con «Ver como tabla»):
- **«Horas por carrera»:** barras horizontales apiladas, clase y actividades no lectivas, de la carrera con más horas a la que tiene menos; «Sin carrera» al final y solo sin filtros. Subtítulo: el total y qué parte es de clase.
- **«Horas por dedicación»:** barras con las horas de clase y no lectivas de TC, MT, TP y, si hay, «Sin dedicación vigente», con el número de docentes en la etiqueta («Tiempo completo · 12 docentes»).
- **«Fuera de la política»:** una tabla con nombre, dedicación, horas, límite y diferencia («Faltan 4 h», «Sobran 2 h», con una etiqueta de color y su texto). Primero los que tienen horas de más; muestra 10 y un botón «Ver los N». Sin ninguno: «Todos los docentes tienen las horas de su límite.»

**Estados:**
- sin distributivo: el aviso de siempre;
- sin carga asignada (todas las horas en 0): «Todavía no hay carga asignada en este periodo.», sin gráficos;
- `CARGA` sin cargar o la consulta que falla: el aviso de sección sin cargar (`SIN_CARGAR`).

**Accesibilidad:** cada color con su texto; las diferencias dichas con palabras; axe sin fallas; las horas con hasta dos decimales y coma decimal.

**Pruebas:**
- `carga.test.ts`: las funciones de data-model (los filtros, «Sin carrera», el orden, los decimales).
- `Tablero.test.tsx` (+8): la pestaña y su dirección; los indicadores; las tablas de cada gráfico; la lista y su orden; el filtro de carrera que cambia todo sin consultar; sin carga asignada; sección sin cargar.
- `e2e/tablero.spec.ts`: el Vicerrector abre «Carga docente», filtra por carrera y abre la tabla, con axe.
