# Contrato: los enlaces de las notificaciones para el docente

F21-H01 (#270). No cambia ningún OpenAPI: el enlace es un campo de texto de la notificación que Aprobación ya manda a Notificaciones (D-108). Cambia lo que Aprobación pone en él.

| Mensaje | Rol | Antes | Ahora |
|---|---|---|---|
| La publicación (`MensajesDeTransicion.de`) | `DOCENTE` | `/` | `/mi-distributivo` |
| La publicación | `COORDINADOR_CARRERA` | `/oferta` | sin cambio |
| La publicación | los demás (`OPERADOR_DATOS`) | `/` | sin cambio |
| El inicio de la reforma (`enlaceDeLaReforma`) | `DOCENTE` | `/` | `/mi-distributivo` |
| El inicio de la reforma | `OPERADOR_DATOS` | `/` | sin cambio |
| El inicio de la reforma | `COORDINADOR_CARRERA` y el rol de la etapa | `/oferta` y el de su etapa | sin cambio |

**Las notificaciones ya enviadas** no se tocan: guardan su enlace (FR-016).

**Las pruebas:** `MensajesDeTransicionTest` (dominio central, TDD), con un caso por cada fila que cambia y por cada fila que no.
