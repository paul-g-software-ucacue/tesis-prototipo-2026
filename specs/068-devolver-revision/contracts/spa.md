# Contrato: SPA

## Tarjeta del estado del flujo (`pantallas/comun/EstadoDelFlujo.tsx`)

La usa «Consolidado del periodo», así que los cambios se ven ahí sin tocar `Consolidado.tsx`.

- **La acción.** Con `DEVOLVER_CONSOLIDADO` en `acciones`, un botón secundario «Devolver a consolidación» junto a «Aprobar el contenido». Sin la acción, no aparece (FR-013).
- **El diálogo** `DialogoDeDevolucionDeRevision` (`pantallas/comun`), con el patrón de `DialogoDeReforma` («Cancelar» enfocado al abrir):
  - El título «Devolver a consolidación» y un texto: el distributivo vuelve a EN_CONSOLIDACION, los ajustes se conservan y el Responsable recibe la observación.
  - Un campo «Observación», de 10 a 500 caracteres, con la ayuda, el contador y el error junto al campo (FR-014). Confirmar está deshabilitado mientras el texto recortado tenga menos de 10.
  - Confirmar llama a `devolverDesdeLaRevision`. Con 200, cierra y actualiza el flujo con la respuesta. Con 400, el error va junto al campo; con 409, en el diálogo, que queda abierto, como al aprobar.
- **La observación vigente.** Con `devolucionDeRevision`, un aviso (`role="note"`) en la tarjeta: «Devuelto desde la revisión por {por} el {en}» y la observación (FR-012, SC-007). Lo ve todo el que lee el flujo.
- **El historial.** La tarjeta no tiene una vista de las transiciones; el historial (FR-016) es `transiciones` en la respuesta del flujo, con `DEVOLUCION_DE_REVISION` y su `observacion`, y la entrada `DISTRIBUTIVO_DEVUELTO` de la bitácora. Esta historia no agrega una vista nueva.

## Pruebas

- **Vitest:** `EstadoDelFlujo.test.tsx` (el botón con y sin la acción, el aviso con y sin `devolucionDeRevision`) y `DialogoDeDevolucionDeRevision.test.tsx` (el largo, el envío, el 400 y el 409).
- **Playwright con axe:** `consolidado.spec.ts` suma el diálogo abierto, con error, y el aviso de la observación (SC-008).
- Los tipos se regeneran en `frontend/src/api/generado/validacionocs.d.ts` desde el contrato.
