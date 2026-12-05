# Contrato: Demostración y punta a punta

## `deploy/probar_devolucion_revision.sh`

Sobre el perfil consolidado, con el arranque de `probar_ajuste_revision.sh` (el periodo de prueba en EN_REVISION_VRA, con el Responsable designado). Cada paso imprime lo que espera y lo que obtuvo:

1. Sin observación y con 9 caracteres: 400 `VALIDACIONOCS_OBSERVACION_INVALIDA`, sin transición nueva.
2. Con `consolidacion.demo` y `coordinacion.demo` (roles de otras etapas) y con `rectorado.demo` (tiene el permiso, no el rol): 403.
3. Un ajuste del Vicerrector, para que la versión tenga ajustes.
4. La devolución con `vicerrectorado.demo`: 200, `etapa` EN_CONSOLIDACION, `devolucionDeRevision` con la observación, la misma versión y sus ajustes.
5. Una transición `DEVOLUCION_DE_REVISION` y una entrada `DISTRIBUTIVO_DEVUELTO` en la bitácora con la observación.
6. Una notificación en la bandeja de `consolidacion.demo` con la observación y el enlace.
7. Ajustar y aprobar: 409. Devolver otra vez: 409 `VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION`.
8. El Responsable envía otra vez a revisión: 200, sin `devolucionDeRevision`; la transición sigue en el historial con su observación.
9. La limpieza deja el periodo de prueba como estaba.

`.github/workflows/perfil-consolidado.yml` suma el paso «Devolución desde la revisión» después de «Ajuste en la revisión».

## El equipo de demostración

- Solo lectura para el agente: consultas `select` y pedidos sin sesión.
- 2026-I está en EN_CONSOLIDACION. La comprobación del autor (quickstart) lo lleva a EN_REVISION_VRA, lo devuelve y mide SC-001.
