# Data Model: Tablero · Carga docente

Nada se guarda: son modelos de lectura que se calculan en cada consulta. Ningún esquema de base cambia.

## Generación (dominio, sin Spring)

### `DocenteActivo` (ampliado)

Suma `carreraBase` (String, obligatoria): el código de la carrera a la que pertenece el docente, como la entrega Docentes.

### `CargaDocenteDelPeriodo` (nuevo, record)

- `version` (int ≥ 1): la versión vigente del distributivo.
- `docentes` (List<`CargaDeDocente`>): uno por docente activo y uno por docente con asignaciones en la versión que ya no está activo; por nombre.
- **Fábrica pura** `de(VersionDistributivo version, List<DocenteActivo> activos, List<AsignaturaParalelo> oferta, ReglasDelPeriodo reglas)`:
  - las horas de clase de cada propuesta con `HorasDelPeriodo.horasDe` (un paralelo retirado no cuenta), sumadas en la carrera de la propuesta;
  - las actividades no lectivas de cada docente, sumadas (todas sus componentes salvo la clase);
  - el límite con `reglas.limite(horasContratadas)`; `faltan` y `sobran` con `CargaHoraria.disponibles` y `CargaHoraria.exceso`;
  - un docente que ya no está activo: sin dedicación, horas contratadas, límite, faltan, sobran ni carrera base.
- **Invariante:** para cada docente, `asignadas` = la suma de `clase` + `noLectivas`, y es igual a `CargaHoraria.calcular(…).asignadas()` (SC-001).

### `CargaDeDocente` (nuevo, record)

| Campo | Tipo | Notas |
|---|---|---|
| `nombre` | String | apellidos y nombres |
| `dedicacion` | Optional<`Dedicacion`> | vacía si ya no está activo |
| `horasContratadas` | Optional<Integer> | |
| `limite` | Optional<BigDecimal> | el menor entre las contratadas y el tope de RN-02 |
| `asignadas` | BigDecimal ≥ 0 | |
| `faltan`, `sobran` | Optional<BigDecimal> ≥ 0 | a lo sumo una mayor que 0 |
| `carreraBase` | Optional<String> | |
| `clase` | List<`HorasEnCarrera`> | por código de carrera, sin ceros |
| `noLectivas` | BigDecimal ≥ 0 | van a la carrera base, o a «Sin carrera» |

`HorasEnCarrera`: `carrera` (String), `horas` (BigDecimal > 0).

## Dashboard (dominio, sin Spring)

### `CargaDocenteDelTablero` (nuevo, record)

- `periodo`, `consultadoEn`, `creado` (boolean), `seccionesSinCargar` (Set<`SeccionDeLaCarga`>: `CARGA`), `carga` (Optional<`CargaDocente`>).
- **Invariantes:** sin `creado`, ni sección sin cargar ni carga; con `CARGA` sin cargar, sin carga; `sinDistributivo()` como en `AvanceDelPeriodo`.
- `CargaDocente` y `CargaDeDocente` del Dashboard repiten los campos de Generación (los traduce el adaptador; principio V).

## SPA (`frontend/src/pantallas/tablero/carga.ts`, funciones puras)

- `docentesVisibles(carga, visibles, sinFiltros)`: sin filtros, todos; con filtros, los que tienen clase en una carrera visible o cuya carrera base es visible.
- `horasPorCarrera(carga, visibles, sinFiltros)`: por carrera visible, `{ clase, noLectivas }`, de más a menos; «Sin carrera» solo sin filtros.
- `horasPorDedicacion(docentes, visibles, sinFiltros)`: TC, MT, TP y «Sin dedicación vigente», con el número de docentes y sus horas en las carreras visibles.
- `fueraDeLaPolitica(docentes)`: primero los que tienen `sobran`, de más a menos; después los que tienen `faltan`, de más a menos.
- `indicadoresDeCarga(docentes)`: los docentes visibles; sus horas asignadas en el periodo (su carga total, como en la lista) frente a la suma de sus límites; a cuántos les faltan horas y a cuántos les sobran, con cuántas. Sin filtros, las horas asignadas son la suma de las barras por carrera (SC-002).
