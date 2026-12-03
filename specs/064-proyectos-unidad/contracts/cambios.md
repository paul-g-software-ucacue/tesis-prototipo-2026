# Contrato: cambios en `contratos/`

## `contratos/roles/openapi.yaml`

### `indicarUnidad` · `PUT /api/roles/usuarios/{usuario}/unidad`

- **Permiso**: `x-mdd-permiso: USUARIOS_ROLES:ESCRITURA`.
- **Cuerpo**: `UnidadDelGestor`, `{ unidad }`, con la regla de `CodigoDeUnidad` de Académico (`^[A-Z0-9_-]{1,20}$`).
- **Descripción**:
  - vale desde la próxima renovación de la sesión (D-62);
  - solo se revisa el formato, y la pantalla ofrece las unidades activas de G06 y G07 (D-124);
  - reemplaza la que tenga;
  - si es la misma, no registra nada (D-94).
- **200**: `RolesDeUsuario`.
- **400**: `COMUN_SOLICITUD_INVALIDA`.
- **409**: `ROLES_UNIDAD_SIN_ROL`.
- **401, 403, 500, 503**: los comunes.

### `quitarUnidad` · `DELETE /api/roles/usuarios/{usuario}/unidad`

- **Permiso**: `x-mdd-permiso: USUARIOS_ROLES:ESCRITURA`.
- **200**: `RolesDeUsuario`.
- **404**: `ROLES_USUARIO_SIN_UNIDAD`.
- **401, 403, 500, 503**: los comunes.

### Esquemas

- **`CodigoDeUnidad`** (nuevo): el patrón de Académico.
- **`UnidadDelGestor`** (nuevo): `{ unidad }`, obligatoria.
- **`RolesDeUsuario`** (cambia): suma `unidad`, opcional. Su descripción dice «y, si es gestor, su unidad».
- **`Autorizacion`** (cambia): suma `unidad`, opcional.
- **`asignarRoles`** (descripción): al quitar el rol Gestor de unidad, también se quita su unidad.

## `contratos/docentes/openapi.yaml`

### `listarProyectos` · `GET /api/docentes/proyectos`

- **Permiso**: `x-mdd-permiso: [DOCENTES:LECTURA, CATALOGOS:LECTURA, DISTRIBUTIVO:LECTURA, PROYECTOS:LECTURA]`.
- **Descripción**: quien solo tiene «lo propio» recibe los proyectos de su unidad. Su unidad es la de la gestión de investigación (G07) para los proyectos de investigación, y la de vinculación (G06) para los demás (D-124).
- **403** `COMUN_UNIDAD_SIN_INDICAR`: no tiene unidad.
- **409** `DOCENTES_UNIDAD_NO_VALIDA`: su unidad no existe, está inactiva o no es de G06 ni de G07.
- La respuesta no cambia: ya trae los participantes con su nombre, el nombre del director y la condición de asignable con sus motivos.

### `consultarProyecto` · `GET /api/docentes/proyectos/{codigo}`

- **Permiso**: los mismos cuatro.
- **404**: también para un proyecto de otra unidad, sin revelar que existe (FR-007).
- **403** y **409**: como en `listarProyectos`.

### `consultarReferenciasDeDocentes` · `GET /api/docentes/referencias`

- **Permiso**: suma `PROYECTOS:LECTURA` (research §6). La respuesta no cambia.

### Sin cambios

`registrarProyecto` y `corregirProyecto` mantienen sus permisos (FR-013). Tampoco cambian las rutas internas de proyectos que usa Generación.

## `contratos/comun/errores.md`

| Código | HTTP | Clasificación | Mensaje (en «tú», D-74) |
|---|---|---|---|
| `COMUN_UNIDAD_SIN_INDICAR` | 403 | Seguridad | «Todavía no tienes una unidad indicada. Pide al Administrador que la indique en "Roles de usuarios".» |
| `DOCENTES_UNIDAD_NO_VALIDA` | 409 | Negocio | «Tu unidad no está activa o no es de investigación ni de vinculación. Pide al Administrador que indique otra.» |
| `ROLES_UNIDAD_SIN_ROL` | 409 | Negocio | «Solo un Gestor de investigación o de vinculación tiene unidad. Dale primero ese rol.» |
| `ROLES_USUARIO_SIN_UNIDAD` | 404 | Negocio | «Este usuario no tiene una unidad que quitar.» |

Cada código lleva sus 8 columnas: código, HTTP, clasificación, causa, acción, mensaje, descripción técnica y servicio (principio XIII, D-72).

## Token

Suma un reclamo opcional, `unidad`, con el código de la unidad. Si el usuario no tiene unidad, el reclamo no va.

## Matriz D-16

No cambia: el Gestor de unidad ya tiene «Proyectos: lectura» sobre lo propio (V2).
