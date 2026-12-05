# Contrato: la SPA del ajuste del Vicerrector

El modo de ajuste se activa cuando las acciones del flujo del periodo traen `AJUSTAR` (validacionocs). La SPA no deduce la etapa ni el rol.

## «Oferta y propuesta de docentes» (`pantallas/oferta`)

- Con `AJUSTAR`, cada paralelo de **todas** las carreras ofrece:
  - **«Ajustar docente»:** el diálogo de proponer de hoy, con la sugerencia, la advertencia de RN-19 y su justificación;
  - **«Quitar»:** el diálogo de confirmar de hoy.
- Los dos diálogos suman el campo **«Motivo del ajuste»**:
  - con su ayuda: «De 10 a 500 caracteres. Queda en el consolidado y en la bitácora.»;
  - validado al escribir, con el mismo criterio que el servidor;
  - el error del servidor se muestra en el campo.
- Al guardar, el anuncio (`role="status"`) dice qué cambió y en qué versión quedó: por ejemplo, «Ajuste guardado en la versión 2».
- Un aviso arriba de la pantalla dice: «Estás ajustando el distributivo en la revisión. Cada cambio pide un motivo.»

## «Actividades no lectivas» (`pantallas/actividades`)

- Con `AJUSTAR`, «Asignar» y «Quitar» en todas las carreras, con el mismo campo de motivo.
- **«Planificación de las unidades»:** una sección nueva con las actividades de las unidades (`ActividadesDelPeriodo.unidades`), con su unidad, su docente, su proyecto y sus horas.
  - Fuera del modo de ajuste es de solo lectura.
  - En el modo de ajuste ofrece «Asignar» y «Quitar», con las operaciones de unidad.

## «Panel de inconsistencias» (`pantallas/inconsistencias`)

- Con `AJUSTAR`, «Justificar» en las blandas abiertas llama a `justificarEnAjuste`.
- El diálogo dice que la justificación queda como un ajuste de la revisión.

## «Consolidado del periodo» (`pantallas/consolidado`)

- **«Versión N»**, con su motivo si lo tiene: por ejemplo, «Versión 2 · ajuste del Vicerrector».
- **«Ajustes de la revisión»:** una tabla con su `caption`. Columnas: cuándo, quién, carrera o unidad, docente, qué cambió (anterior → nuevo) y motivo. Sin ajustes, no se muestra.
- Con `AJUSTAR`: enlaces «Ajustar propuestas», «Ajustar actividades» y «Justificar inconsistencias».

## La tarjeta del flujo (`pantallas/comun/EstadoDelFlujo`)

- Aprobar con `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS` muestra el mensaje con las cuentas y el enlace al panel, el mismo que el envío a revisión.

## Accesibilidad (WCAG 2.1 AA)

- El motivo tiene su etiqueta visible, su ayuda (`aria-describedby`) y su error (`aria-invalid` y el texto en la ayuda).
- Los errores del servidor se anuncian con `role="alert"`, y los guardados con `role="status"`.
- Todo se usa con el teclado. El foco vuelve al botón que abrió el diálogo.
- axe-core sin fallas en los diálogos con el motivo, la sección de unidades y el consolidado con ajustes.

## Mensajes del catálogo (`src/errores/mensajes`)

Los dos códigos nuevos, `GENERACION_FUERA_DE_LA_REVISION` y `GENERACION_MOTIVO_INVALIDO`, con el título y la descripción del catálogo. `mensajes.test.ts` lo comprueba contra `contratos/comun/errores.md`.
