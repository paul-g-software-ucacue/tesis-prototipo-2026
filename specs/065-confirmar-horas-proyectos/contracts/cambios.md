# Contrato: cambios en `contratos/`

## `contratos/generacion/openapi.yaml`

### `confirmarHorasDeUnidad` · `PUT /api/generacion/periodos/{periodo}/unidades/{unidad}/docentes/{docente}/actividades/{actividad}`

- **Permiso**: `x-mdd-permiso: PROYECTOS:ESCRITURA`. Con alcance propio, la `{unidad}` es la del Gestor (D-124); si no, el 403 común; sin unidad, `COMUN_UNIDAD_SIN_INDICAR`.
- **Parámetros de ruta**:
  - `unidad`: con el patrón `^[A-Z0-9_-]{1,20}$`;
  - `periodo`, `docente` y `actividad`: los de `asignarActividad`.
- **Cuerpo**: `ActividadNueva`. `proyecto` es obligatorio aquí: sin él, 400.
- **200**: `ActividadGuardada`, con el aviso de horas (D-78) y `unidad` en lugar de `carrera`.
- **400**: `COMUN_SOLICITUD_INVALIDA`.
- **404**: `GENERACION_ACTIVIDAD_FUERA_DEL_CATALOGO`.
- **409**:
  - `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES`, con la etapa en los detalles;
  - `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS`, con `aprobadas` y `asignadas` en los detalles;
  - los de `asignarActividad`: periodo cerrado o sin abrir, sin distributivo, docente no activo, proyecto no válido, versión congelada, `GENERACION_HORAS_EXCEDIDAS` y `GENERACION_TOPE_DE_CLASE`.
- **401, 403, 500, 502, 503 y 504**: los comunes.

### `quitarHorasDeUnidad` · `DELETE` en la misma ruta

- **Permiso**: el mismo.
- **Consulta**: `proyecto`, obligatorio.
- **204**: quitada.
- **404**: no existe esa confirmación.
- **409**: `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES` y periodo cerrado.

### `consultarPlanificacionDeUnidad` · `GET /api/generacion/periodos/{periodo}/unidades/{unidad}/planificacion`

- **Permiso**: `x-mdd-permiso: [PROYECTOS:LECTURA, DISTRIBUTIVO:LECTURA]`. Con alcance propio, como arriba.
- **200**: `PlanificacionDeUnidad`:
  - `creado`: si hay distributivo;
  - `etapaAbierta`: si está en `BORRADOR_UNIDADES`;
  - `confirmaciones[]`: `docente`, `nombreDocente`, `actividad`, `nombreActividad`, `componente`, `proyecto`, `nombreProyecto` y `horas`;
  - `deLasCarreras[]`: `docente`, `proyecto`, `carrera` y `horas`.
- **403 y 409**: los de la unidad del Gestor.

### `consultarActividadesPosibles` (cambia)

- **Permiso**: `x-mdd-permiso: [OFERTA:ESCRITURA, PROYECTOS:ESCRITURA]`.
- **`ProyectoPosible`**: suma `horasAprobadas` y `unidad`, opcional.

### Esquemas que cambian

- **`ActividadAsignada` y `ActividadGuardada`**: `carrera` pasa a opcional y se suma `unidad` (uno de los dos).
- **`ActividadCongelada`** (contenido congelado, ruta interna): `carrera` pasa a opcional y se suma `unidad`.
- **Descripción de `asignarActividad`**: suma el 409 `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS` (FR-016).

## `contratos/docentes/openapi.yaml`

### `consultarProyectosYCargosDelDocente` (interna)

- Cada proyecto suma `horasAprobadas` (las del participante) y `unidad`. `unidad` es opcional: es la unidad activa de la gestión del tipo (D-124) y no viene si no hay una sola.

### `Proyecto` (público, cambia)

- Suma `unidad`, opcional, con la misma regla. Lo agregó la implementación: «Proyectos» necesita la unidad del proyecto para pedir la planificación, y la sesión del Gestor no la trae.

## `contratos/comun/errores.md`

| Código | HTTP | Clasificación | Mensaje (en «tú», D-74) |
|---|---|---|---|
| `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES` | 409 | Negocio | «Las horas de los proyectos se confirman solo en la planificación de investigación y vinculación. El distributivo está en otra etapa.» |
| `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS` | 409 | Negocio | «Esas horas pasan las aprobadas para el participante en el proyecto. Revisa las aprobadas y las ya asignadas.» |

## La configuración del flujo

`backend/servicios/validacionocs/src/main/resources/flujo-por-defecto.yaml`: `BORRADOR_UNIDADES` con `activa: true`. La plantilla que se descarga es el mismo archivo (D-89).
