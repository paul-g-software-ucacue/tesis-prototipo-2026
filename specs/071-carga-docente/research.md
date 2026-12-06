# Research: Tablero · Carga docente

Las decisiones de diseño de la historia 3 del tablero (D-131), revisadas contra el código de `main` el 2026-12-06.

## 1. Quién calcula la carga

- **Decisión:** Generación, en una ruta interna nueva `GET /interno/generacion/periodos/{periodo}/carga-docente`, con un caso de uso propio.
- **Por qué:** Generación ya calcula los totales del docente (`CargaHoraria.calcular`, RF-27), su límite (`ReglasDelPeriodo.limite`, RN-02, D-75) y las horas de cada propuesta (`HorasDelPeriodo.horasDe`, que no cuenta los paralelos retirados). Así las cifras de la pestaña son las mismas que las de los totales del docente (SC-001), y el Dashboard no conoce ninguna regla.
- **Alternativas:** que el Dashboard sume las propuestas y las actividades: tendría que repetir la regla de los paralelos retirados y la del límite.

## 2. Qué es «fuera de la política»

- **Decisión (del autor, 2026-12-06):** las horas asignadas frente al límite del docente, el menor entre sus horas contratadas y el tope de RN-02 (`horasMaximasDocente`). `faltan = max(límite − asignadas, 0)` (es `CargaHoraria.disponibles`) y `sobran = max(asignadas − límite, 0)` (es `CargaHoraria.exceso`). Un docente con las dos en 0 no entra en la lista.
- **Alternativas descartadas:**
  - las horas de clase frente al mínimo y el máximo de la tabla de carga de Normativa (`FilaCargaHoraria`, TC 18 a 24, MT 8 a 12): exige saber el perfil de cada docente (coordinador, gestor, Rector, cuidador sustituto…) por su cargo y el tipo de IST, y una ruta nueva de Normativa; unas 6 a 8 h más;
  - las dos medidas juntas: unas 8 a 10 h más.

## 3. A qué carrera van las horas

- **Clase:** a la carrera de la propuesta, que es la de la asignatura-paralelo (`Propuesta.carrera()`).
- **Actividades no lectivas:** a la carrera base del docente (aclaración del 2026-12-05), también las de una unidad (D-125), que no tienen carrera.
- **La carrera base** está en Docentes (`DatosDelDocente.carreraBase`, obligatoria), pero `GET /interno/docentes/activos` no la entrega. **Decisión:** agregar `carreraBase` (obligatoria) al esquema `DocenteActivo` de esa ruta y al record `DocenteActivo` de Generación. Hay 14 archivos que construyen `DocenteActivo`; los de pruebas se actualizan.
- **Un docente que ya no está activo** pero tiene asignaciones: sus actividades no lectivas van a «Sin carrera», y él a «Sin dedicación vigente», sin límite ni lugar en la lista.

## 4. Qué viaja y quién agrega

- **Decisión:** Generación devuelve una fila por docente (activo, o con asignaciones en la versión): nombre, dedicación, horas contratadas, límite, asignadas, faltan, sobran, carrera base, clase por carrera y actividades no lectivas. Sin número de identificación (principio IX, FR-008). El Dashboard la pasa tal cual y la SPA agrega por los filtros, como en el avance (D-133): así cambiar la unidad o la carrera no consulta (SC-003).
- **Tamaño:** con la demo, unas decenas de docentes; con una institución grande, unos cientos de filas pequeñas: menos de 100 KB.
- **Alternativa:** que el Dashboard devuelva ya las barras por carrera: habría que consultar de nuevo con cada filtro.

## 5. La operación del Dashboard y sus fallas

- `GET /api/dashboard/periodos/{periodo}/carga`, en el tag `Tablero` (la implementa `RecorridoDelPeriodoControlador`, con un tercer puerto de entrada), con el permiso de D-130 (`DISTRIBUTIVO:LECTURA` sobre todo).
- Una sola fuente. Como la ruta de las inconsistencias por carrera (D-133), la interna responde 200 con `creado: false` si el periodo no tiene distributivo, y 404 `GENERACION_PERIODO_NO_ENCONTRADO` si el periodo no existe. Cualquier falla (sin respuesta, error, cuerpo inválido, un periodo sin reglas de normativa) da `seccionesSinCargar: [CARGA]` y un 200, con el plazo de 5 s de `ConsultasEntreProcesos`.
- Sin bitácora ni escrituras.

## 6. D-134 (aprobada por el autor el 2026-12-06 y registrada)

> **D-134. La carga docente en el tablero (historia 3 de D-131): Generación calcula la carga de cada docente; el Dashboard la expone en `/carga`; la SPA la muestra en una tercera pestaña.**
>
> - **Estado:** Aceptada · **Fecha:** 2026-12-06 · **Decide:** autor de la tesis
> - **Precisa a:** D-131 (la historia 3 entra, sus horas y qué es «fuera de la política») y D-133 (una tercera pestaña)
> - **Relacionadas:** D-01, D-16, D-75, D-82, D-125, D-130, principio X
>
> **Decisión.**
> - **Entra la historia 3 de D-131,** «Carga docente», con 12 h de la holgura. Las historias 1 y 2 tomaron unas 20 h de las 30 h estimadas; con la holgura de D-131 (entre 32 y 45 h), quedan entre 12 y 25 h.
> - **Generación calcula la carga de cada docente** en `GET /interno/generacion/periodos/{periodo}/carga-docente`, de la versión vigente: sus horas de clase por carrera (la de cada asignatura-paralelo), sus actividades no lectivas (a su carrera base), su límite y lo que le falta o le sobra. Son las cifras de los totales del docente (RF-27, D-75).
> - **«Fuera de la política»** es tener horas asignadas distintas del límite, el menor entre las horas contratadas y el tope de RN-02. No se usa la tabla de horas de clase por perfil de Normativa.
> - **Docentes entrega la carrera base** en `GET /interno/docentes/activos`.
> - **La operación:** `GET /api/dashboard/periodos/{periodo}/carga`, con el permiso de D-130, sin bitácora; si Generación no responde, `seccionesSinCargar: [CARGA]`.
> - **La SPA:** una tercera pestaña, «Carga docente» (`?vista=carga`), con cuatro indicadores, las horas por carrera en barras apiladas (clase y no lectivas), las horas por dedicación y la lista «Fuera de la política». Los filtros de unidad y de carrera recalculan sin consultar.
> - **«Comparación entre periodos»** sigue condicionada.
>
> **Por qué.** El autor la pidió al ver las dos primeras pestañas. Es la medida que más discute el OCS, y casi todo ya está calculado en Generación.
>
> **Alternativas.** Las horas de clase frente a la tabla por perfil de Normativa (6 a 8 h más), o las dos medidas (8 a 10 h más): el autor eligió la más simple. Dejar la historia para después: el autor quiso planificarla ahora.
>
> **Consecuencias.** La prueba de punta a punta suma pasos a `deploy/probar_estado_periodo.sh`. FR-015 de la spec del tablero (los cuatro bloques en orden fijo) ya cambió con las pestañas de D-133; esta pestaña va entre «Avance por carrera» y «Etapas y aprobaciones».
