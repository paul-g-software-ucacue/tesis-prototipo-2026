# Contrato: «Acuses: lectura» en la matriz D-16

F21-H02 (#271), aclaración del 2026-12-01, D-123. La matriz cambia con una migración nueva, como D-107 (V9); `contratos/roles/openapi.yaml` no cambia: las funcionalidades y los permisos ya son datos.

## `V10__acuses_lectura.sql`

- **La funcionalidad:** `ACUSES`, «Acuses», orden 17 (el permiso se lee «Acuses: lectura», como en la spec), con el tipo `LECTURA`.
- **Los permisos:** `ACUSES:LECTURA` con alcance `TODO` para:
  - `VICERRECTOR` (el seguimiento que pide el issue);
  - `OPERADOR_DATOS`, Talento Humano (el seguimiento que pide el issue);
  - `ADMINISTRADOR` («lee todo», D-16).
- **El comentario** de la migración cita D-123 y que cambiar la matriz exige una migración nueva (D-63).

## Lo que se comprueba

- `MatrizD16IntegrationTest`: la funcionalidad con su tipo y los tres roles con el permiso; ningún otro rol lo tiene.
- La sesión de `vicerrectorado.demo` y la de `datos.demo` traen `ACUSES:LECTURA`; la de `rectorado.demo`, no (el script).

## Al desplegar

`identidad` (Roles) migra al arrancar. Las sesiones abiertas antes no traen el permiso nuevo hasta volver a iniciar sesión.
