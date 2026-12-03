# Data Model: Ver los proyectos aprobados de mi unidad

## Esquema `roles`

### `unidad_de_gestor` (tabla nueva, `V11__unidad_del_gestor.sql`)

| Columna | Tipo | Regla |
|---|---|---|
| `nombre_usuario` | `varchar(64)` | Llave primaria: una unidad por Gestor. Normalizado, como en `asignacion_rol`. |
| `unidad` | `varchar(20)`, el largo del código de unidad de Académico | Sin llave foránea: es de otro servicio (principio V). Sin comprobar al guardar (research §2). |
| `indicada_en` | `timestamptz` | |
| `indicada_por` | `varchar(64)` | |

### `registro_cambio` (cambia)

La restricción de `accion` suma `INDICAR_UNIDAD` y `QUITAR_UNIDAD`.

## Roles

- **`AsignarUnidad`** (puerto de entrada, nuevo):
  - `indicar(usuario, unidad, quien)`: exige el rol `GESTOR_UNIDAD` (si no, `UnidadSinRol`); reemplaza la que tenga; si no cambia, no registra.
  - `quitar(usuario, quien)`: falla si no tiene (`UsuarioSinUnidad`).
  - `unidades()`: por usuario, para `listarRolesDeUsuarios`.
- **`RepositorioUnidadesDeGestores`** (puerto de salida, nuevo), con su adaptador JDBC.
- **`AsignarRolesServicio`** (cambia): al quitar el rol `GESTOR_UNIDAD`, borra la unidad y registra `QUITAR_UNIDAD` en la misma transacción.
- **`Autorizacion`** (cambia): suma `unidad`, opcional.
- **`CambioDeRoles.Accion`** (cambia): `INDICAR_UNIDAD` (`CREA_O_CAMBIA`) y `QUITAR_UNIDAD`.

## Usuarios

- **`AutorizacionDeUsuario`** (cambia): suma `unidad`, opcional.
- **`EmisorJwt`** (cambia): el reclamo `unidad`, solo si existe.

## `:plataforma:seguridad`

- **`AutoridadesDelToken`** (cambia): `UNIDAD_<código>` si el token trae `unidad`.

## `:plataforma:errores-nucleo` y `:plataforma:errores`

- **`AlcanceDeUnidad.propia(Collection<String> autoridades, List<String> permisos)`:** devuelve `Optional<String>`.
  - Vacío si alguno de los permisos que tiene es sobre todo, o si no tiene ninguno.
  - Su unidad si todos los que tiene son solo sobre lo propio.
  - Lanza `UnidadSinIndicar` si son solo sobre lo propio y no tiene unidad.
- **`UnidadSinIndicar`:** responde `COMUN_UNIDAD_SIN_INDICAR` (403). Entra en `CodigosComunes` y en el catálogo `ErroresDeAlcance`.

## Docentes

- **`TipoDeProyecto.gestion()`** (dominio, cambia): `INVESTIGACION` → `G07`; `VINCULACION`, `PRACTICAS_PREPROFESIONALES` y `SERVICIO_COMUNITARIO` → `G06`.
- **`Referencias.gestionDeUnidad(codigo)`** (dominio, nuevo): la gestión autorizada de una unidad activa de G06 o G07; si no, lanza `UnidadNoValida`.
- **`UnidadNoValida`** (dominio, nueva): responde `DOCENTES_UNIDAD_NO_VALIDA` (409).
- **`ConsultarProyectos`** (puerto de entrada, cambia):
  - `listar(periodo, tipo, estado, unidad)`: con `Optional<String> unidad`, solo los proyectos cuyo tipo es de la gestión de esa unidad.
  - `proyecto(codigo, periodo, unidad)`: un proyecto de otra unidad lanza `ProyectoNoEncontrado`.
  - Vacío significa todos, como hasta ahora.
- **`ProyectosControlador`** (cambia):
  - la lectura suma `PERMISO_PROYECTOS:LECTURA`;
  - calcula la unidad con `AlcanceDeUnidad` y los cuatro permisos (research §4);
  - la escritura no cambia.
- **`DocentesControlador.consultarReferenciasDeDocentes`** (cambia): suma `PERMISO_PROYECTOS:LECTURA`.

## SPA

- **`LECTURA_DE_LOS_PROYECTOS`** (`sesion/funcionalidades.ts`): `DOCENTES`, `DISTRIBUTIVO`, `CATALOGOS` y `PROYECTOS` de lectura. Abre la ruta y el enlace del menú.
- **`Proyectos.tsx`**:
  - participantes desplegables por fila;
  - el filtro de asignabilidad;
  - el aviso del Gestor sin unidad o con una unidad no válida;
  - `useDocentes` solo con escritura.
- **`RolesDeUsuarios.tsx`**: la columna «Unidad» y `DialogoDeUnidad`.

## Transiciones

- Sin unidad → con unidad, al indicarla.
- Con unidad → otra unidad, al cambiarla.
- Con unidad → sin unidad, al quitarla o al quitar el rol.

Cada cambio vale desde la próxima renovación de la sesión (D-62).
