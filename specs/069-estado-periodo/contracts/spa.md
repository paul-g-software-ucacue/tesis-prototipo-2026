# Contrato de la SPA: «Estado del periodo»

## Ruta y menú

- **La ruta:** `/estado-del-periodo`, con `RutaConPermiso` y `{ funcionalidad: 'DISTRIBUTIVO', tipo: 'LECTURA', sobreTodo: true }`. Sin el permiso, muestra el aviso de siempre de que no tienes permiso.
- **El menú:** una entrada «Estado del periodo», con el mismo permiso, después de «Periodos».
- **`sesion/permisos.ts`:**
  - `PermisoRequerido` suma `sobreTodo?: boolean`;
  - `tienePermiso` y `tieneAlguno`, con `sobreTodo`, no aceptan un permiso con `:PROPIO`;
  - la constante `ESTADO_DEL_PERIODO` va en `sesion/funcionalidades.ts`.

## Pantalla `pantallas/estado-del-periodo/EstadoDelPeriodo.tsx`

**Título:** «Estado del periodo» (`useTitulo`), en un `h1`.

**Selector de periodo:**
- un `TextField select` con la etiqueta «Periodo» y las opciones de `listarPeriodos`: «2026-I · Planificación»;
- la elección por omisión y `?periodo=` con `usePeriodoElegido` (FR-001, research §6);
- sin periodos: «Todavía no hay periodos académicos.» y no hay selector.

**Barra de la consulta:**
- «Consultado a las 16:40»;
- un botón «Actualizar» que vuelve a pedir la vista y queda deshabilitado mientras pide;
- un `aria-live="polite"` que anuncia «Estado actualizado».

**Sin distributivo:**
- el estado académico del periodo;
- «Este periodo todavía no tiene distributivo.»

**Con distributivo, tres secciones con `h2`:**

1. **«Distributivo»**
   - **La etapa:** «Etapa: {nombreDeEtapa} · versión {n}».
   - **El plazo:** «Vence el 12/12/2026 · A tiempo», «Vence hoy» o «Vencido». El texto dice la situación, no solo el color (FR-011).
   - **El estado académico del periodo,** de la lista.
   - **Publicado:** «Publicado el {fecha} · versión {n}».
   - **En reforma:** «En reforma desde el {fecha}: la versión {versionPublicada} sigue publicada mientras se prepara la versión {version}.»
   - **Los parciales:** «Parciales de las carreras: 2 enviados · 1 devuelto · 0 en elaboración», y una lista por estado con el nombre de cada carrera.
2. **«Firmas»**, según la tabla de data-model:
   - **Con la cadena:** una lista con un elemento por paso, «F1 · Elaborado por · Nombre · Firmado el 03/12/2026», y el resumen «Faltan 2 firmas» antes de la lista.
   - **Con un rechazo:** «Rechazado en el paso {orden} ({rol}) por {por} el {fecha}. El distributivo volvió a la revisión.»
3. **«Inconsistencias abiertas»**
   - «5 abiertas: 2 duras y 3 blandas sin justificar», o «No hay inconsistencias abiertas».
   - El enlace «Ver el panel de inconsistencias» va a `/inconsistencias?periodo=…`, solo con `tieneAlguno(permisos, LECTURA_DEL_PANEL)`.

**Una sección en `seccionesSinCargar`:** su `h2` se muestra con un `AvisoDeError`: «No se pudo cargar esta sección. Intenta actualizar.»

**Un error de la consulta entera** (401, 403 o 500): el `AvisoDeError` de siempre, con `traducirError`.

**Sin acciones** (FR-010): solo enlaces.

## Pruebas

**Vitest** (`EstadoDelPeriodo.test.tsx`, con `msw` o el `fetch` simulado de las otras pantallas):
- el periodo por omisión;
- el escenario del issue (F1 firmada, «Faltan 2 firmas»);
- sin distributivo;
- el rechazo;
- FALLIDA;
- cero inconsistencias;
- el enlace con y sin `LECTURA_DEL_PANEL`;
- una sección sin cargar;
- «Actualizar».

**Otras pruebas de Vitest:**
- `permisos.test.ts`: `sobreTodo` con un `:PROPIO` y sin él;
- `Marco.test.tsx`: la entrada con y sin el permiso.

**Playwright** (`e2e/estado-del-periodo.spec.ts`, con rutas simuladas como las otras pruebas e2e):
- la pantalla con teclado (el selector, «Actualizar» y el enlace);
- axe sin fallas WCAG 2.1 AA (SC-006);
- el Coordinador sin la entrada.
