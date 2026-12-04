# Research: Confirmar las horas de los participantes de los proyectos de la unidad

Las tres aclaraciones del 2026-12-02 fijaron el alcance. Aquí se resuelven las preguntas de diseño. Cada sección trae la decisión, el porqué y las alternativas. Lo que cambia la spec aprobada está en §10.

## 1. La planificación de la unidad dentro de la versión

- **Decisión:** `VersionDistributivo` suma `planificaciones`, una lista de `PlanificacionDeUnidad(unidad)`, al lado de `parciales`. Una planificación no tiene estado: no se envía ni se devuelve, y la etapa es lo que la abre o la cierra (§2).
- **Cuándo existe:** se crea con la primera confirmación de la unidad, como `agregarParcial` crea el parcial de una carrera que todavía no lo tiene (F06-H04).
- **Por qué:** es el término del glosario y lo que D-89 decía que faltaba para activar la etapa (aclaración 1).
  - Las actividades siguen siendo del mismo agregado (MD-01), así que las reglas, los totales y el bloqueo de la versión (D-83) las ven sin cambios.
  - Crearla al confirmar no exige saber, al crear el distributivo, qué unidades existen. Esas son de Académico.
- **Alternativas:**
  - **Crear una planificación por unidad activa al crear el distributivo:** obliga a consultar Académico para un dato que solo importa si hay confirmaciones.
  - **Un agregado aparte para la unidad:** rompe MD-01 y obliga a validar las reglas entre dos agregados.

## 2. Las horas confirmadas son actividades no lectivas con dueño «unidad»

- **Decisión:** `ActividadNoLectiva` suma `unidad`. Exactamente uno de `carrera` y `unidad` tiene valor, y ese es el dueño de la actividad.
  - **La tabla:** `actividad_no_lectiva` deja `carrera` opcional y suma `unidad`, con la llave foránea a `planificacion_unidad` y una restricción que exige uno de los dos. El índice único pasa a `(version_id, coalesce(carrera, ''), coalesce(unidad, ''), docente, actividad, coalesce(proyecto, ''))`.
  - **Los que filtran por carrera** (el contenido del parcial, el consolidado por carrera, las horas «en otras carreras») comparan con `Objects.equals`. Una actividad de la unidad cuenta como de «otra» en la vista de cualquier carrera.
  - **La bitácora:** las mismas acciones `ACTIVIDAD_GUARDADA` y `ACTIVIDAD_QUITADA`, con `unidad` en lugar de `carrera` en el detalle (FR-011).
- **Por qué:** una confirmación es una actividad no lectiva con proyecto (el glosario, `ActividadNoLectiva`). Así las reglas duras, los totales (FR-012), el contenido congelado y los reportes la cuentan sin otro camino.
- **Alternativas:**
  - **Un tipo `ConfirmacionDeHoras` aparte:** cada lugar que lee las actividades (más de una docena) tendría que sumarlo, y sería fácil olvidar uno.
  - **Guardar el código de la unidad en `carrera`:** confunde los dos términos (principio III), y el contenido del parcial de esa «carrera» lo tomaría como propio.

## 3. Solo en la etapa de unidades

- **Decisión:** el puerto requerido `EtapaDelConsolidado` suma `enPlanificacionDeUnidades(periodo, distributivoCreadoEn)`. Lo implementa Aprobación (`EtapaParaGeneracion`), con el mismo bloqueo compartido que `admiteCambios`, dentro de la transacción de Generación (D-99). Así, un avance simultáneo a `EN_CONSOLIDACION` espera.
  - **Fuera de la etapa:** `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES` (409), con la etapa actual en los detalles. Sin proceso de aprobación, el distributivo está en `BORRADOR_CARRERA`: es falso.
  - **Consultar** dice si la etapa está abierta, para que la pantalla ofrezca o no la acción (FR-013).
- **Por qué:** Aprobación es la dueña de la etapa (MD-04), y Generación ya le pregunta así si el consolidado admite cambios.
- **Alternativas:** copiar la etapa en Generación, con un evento. Descartada en D-99 por la carrera entre el evento y el guardado.

## 4. La configuración por defecto, con la etapa activa

- **Decisión:** `flujo-por-defecto.yaml` cambia `BORRADOR_UNIDADES` a `activa: true` (aclaración 3). El comentario «Desactivada: las unidades no tienen parcial propio» se reemplaza.
- **Qué no cambia:**
  - **Los procesos que ya existen:** el proceso de aprobación guarda la copia de la configuración que regía al crearse (F12-H02), así que el cambio vale para los procesos nuevos.
  - **El avance:** `siguienteActiva` ya pasa por la etapa si está activa. El envío del último parcial de carrera lleva a `BORRADOR_UNIDADES`, y la notificación va al rol `GESTOR_UNIDAD` (D-108).
- **Lo que hay que ajustar:**
  - **Siete scripts** esperan `EN_CONSOLIDACION` después de enviar el último parcial: `probar_avance`, `probar_aprobacion`, `probar_consolidado_en_revision`, `probar_devolucion`, `probar_documento_firmable`, `probar_rechazo_en_firma` y `probar_revision`. Cada uno suma un paso: `gestion.demo` avanza `BORRADOR_UNIDADES`.
  - **Tres pruebas de Validación OCS** leen la configuración por defecto: `ConfiguracionContratoTest`, `MensajesDeTransicionTest` y `ProcesoAprobacionTest`.
- **La reforma no cambia (D-113):** vuelve a `EN_CONSOLIDACION`, saltando las etapas de borrador. Las confirmaciones de la versión anterior se copian a la nueva con las demás actividades (§6).

## 5. El tope común de las horas aprobadas

- **Decisión:** `ProyectoDelDocente` suma `horasAprobadas`, que son las del participante, y `unidad`, que es la del proyecto. Las trae la operación interna de Docentes `consultarProyectosYCargosDelDocente`.
  - **Docentes calcula la unidad:** es la unidad activa cuya gestión es la del tipo (D-124). Es nula si no hay una sola.
  - **Una regla del dominio:** `VersionDistributivo.horasContraProyecto(docente, proyecto)` suma las horas de las actividades del docente con ese proyecto en toda la versión, en carreras y unidades. Al guardar, la versión nueva no puede pasar `horasAprobadas`: si las pasa, `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS` (409), con las aprobadas y las ya asignadas en los detalles.
  - **Vale para las dos vías,** la del Gestor y la del Coordinador (aclaración 2, FR-016).
- **Por qué:** el issue pide el rechazo «indicando las horas aprobadas», y la aclaración 2 pide un tope común. La regla vive en el agregado, que es el único lugar donde están las dos vías juntas (MD-01).
- **Alternativas:**
  - **Un tope solo para el Gestor:** deja contar dos veces.
  - **Una regla parametrizada de Normativa:** es un dato del proyecto, no una regla de la política (principio VI). No hay nada que parametrizar.

## 6. La reforma, el contenido congelado y el hash

- **La reforma:** `VersionNuevaEnGeneracion` ya copia los parciales y las actividades a la versión nueva (D-113). Copia también las planificaciones.
- **El hash de la versión:** `hashDeLaVersion` suma el de cada planificación, con la clave `UNIDAD:<código>`, solo si la versión tiene alguna. Así, las versiones ya congeladas o publicadas, que no tienen planificaciones, conservan su hash.
  - `ContenidoDelParcial.deLaUnidad(periodo, unidad, version)` usa la misma forma canónica, con `unidad` en lugar de `carrera`.
- **El contenido congelado:** `ActividadCongelada` suma `unidad` y deja `carrera` opcional (uno de los dos).
  - El JSON de `carga_congelada.contenido` lo admite sin migración: es `jsonb`.
  - Lo congelado antes no cambia (disparador de D-115).
- **Reporting:**
  - **Reportes:** una actividad de la unidad muestra su proyecto, como ya hace con cualquier actividad con proyecto.
  - **El CSV para SIGA:** la columna `carrera` lleva el código de la unidad. Los códigos de carrera ya salen con el código interno, y el layout admite traducirlos (D-119). Esta decisión la aprueba el autor en D-125.

## 7. La API

| Operación | Ruta | Permiso |
|---|---|---|
| `confirmarHorasDeUnidad` (PUT) | `/api/generacion/periodos/{periodo}/unidades/{unidad}/docentes/{docente}/actividades/{actividad}` | `PROYECTOS:ESCRITURA` |
| `quitarHorasDeUnidad` (DELETE) | la misma, con `?proyecto=` | `PROYECTOS:ESCRITURA` |
| `consultarPlanificacionDeUnidad` (GET) | `/api/generacion/periodos/{periodo}/unidades/{unidad}/planificacion` | `PROYECTOS:LECTURA` y las lecturas del distributivo |
| `consultarActividadesPosibles` (cambia) | la que ya existe | suma `PROYECTOS:ESCRITURA` como alternativa |

- **El cuerpo de la confirmación** es `ActividadNueva` (`horas` y `proyecto`), como el del Coordinador. El proyecto es obligatorio.
- **La unidad:** con `AlcanceDeUnidad` (D-124), la unidad de la ruta tiene que ser la del Gestor; si no, el 403 común, como `OtraCarrera`. Sin unidad, `COMUN_UNIDAD_SIN_INDICAR`.
- **El proyecto:** tiene que ser uno de los proyectos asignables del docente con `unidad` igual a la de la ruta. Si no, `GENERACION_PROYECTO_NO_VALIDO`, el de F06-H04. Así un proyecto de otra unidad no se distingue de uno que no existe.
- **`consultarPlanificacionDeUnidad` devuelve:**
  - si la etapa está abierta;
  - las confirmaciones de la unidad;
  - por docente y proyecto, las horas asignadas por las carreras contra un proyecto, sin otros datos del parcial: solo el código de la carrera y las horas (D-82).

  La pantalla las cruza con la lista de F08-H01, que trae los participantes y sus horas aprobadas.
- **Errores nuevos:**

| Código | HTTP | Cuándo |
|---|---|---|
| `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES` | 409 | El distributivo no está en `BORRADOR_UNIDADES` |
| `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS` | 409 | La suma pasa las horas aprobadas del participante |

- **Alternativas:**
  - **Reutilizar la ruta del parcial con el código de la unidad en `{carrera}`:** confunde los dueños y el permiso (`OFERTA:ESCRITURA`).
  - **Un cuerpo propio con la actividad:** la actividad ya va en la ruta, como en la del Coordinador.

## 8. Las reglas de la asignación

- **Decisión:** `ReglasDeLaAsignacion.exigir(actual, actual.conActividad(confirmacion))`, igual que el Coordinador. Aplican las reglas duras de F07-H02: las horas excedidas y el tope de 16 h de clase con proyecto (RN-13). A eso se suma el tope del proyecto (§5).
- **Sin justificación al guardar:** las actividades no lectivas no tienen reglas blandas al guardarse; la justificación de F07-H03 es de las propuestas. Las blandas que vea el panel al consolidar se justifican ahí (D-85). La spec se ajusta (§10).
- **Sin horas suficientes:** se guarda con el aviso (D-78), como la actividad del Coordinador.

## 9. La pantalla

- **Dónde:** en «Proyectos», en el detalle de cada proyecto (F08-H01). Cada participante muestra:
  - sus horas aprobadas;
  - las confirmadas en la unidad;
  - las de las carreras contra ese proyecto, con su carrera;
  - lo que queda.

  Con la etapa abierta, trae «Confirmar horas», «Corregir» y «Quitar».
- **El diálogo de confirmar:**
  - la actividad, de `consultarActividadesPosibles` filtrada por el tipo del proyecto; en prácticas preprofesionales solo hay una, que viene elegida;
  - las horas, con la validación del principio XIV y un tope visible en lo que queda;
  - el resultado o el rechazo, anunciado (FR-017).
- **Fuera de la etapa:** el aviso de la etapa en que está el distributivo, con `EstadoDelFlujoDelPeriodo`, y sin acciones (FR-013).

## 10. Lo que cambia la spec aprobada

- **El caso límite de la reforma:** decía que la versión nueva vuelve a pasar por la etapa de unidades. En realidad vuelve a `EN_CONSOLIDACION` (D-113, §4), y las confirmaciones se copian.
- **US3, escenario 2, y FR-009:** decían que una blanda pide justificación al confirmar. Las actividades no tienen blandas al guardarse (§8): solo aplican las duras y el tope del proyecto.

## 11. El glosario y la decisión

Antes del código y con la aprobación del autor (principio III), en `sdd/modelo_dominio.md` §7 y en su `.docx`:
- **«Planificación de la unidad»** (cambia): se precisa como «la parte de una versión del distributivo con las horas que confirma el Gestor de una unidad, como actividades no lectivas con proyecto. No tiene estado: la abre y la cierra la etapa `BORRADOR_UNIDADES`». Código `PlanificacionDeUnidad`.
- **«Actividad no lectiva»** (se amplía): «Es de un parcial de carrera o de la planificación de una unidad».

**D-125** recoge:
- la planificación y el dueño de la actividad (§1 y §2);
- la etapa activa por defecto y los scripts (§4);
- el tope común (§5);
- el hash, lo congelado y el CSV para SIGA (§6);
- la API (§7).

## 12. La demo y la prueba punta a punta

- **`deploy/probar_horas_unidad.sh`**, nuevo, con las cargas 01 a 09 de prueba. Cubre:
  - crear el distributivo y enviar los parciales de todas las carreras, que llevan a `BORRADOR_UNIDADES`;
  - confirmar con `gestion.demo` en `G-INV` y ver los totales del docente (FR-012);
  - pasar el tope y ver el rechazo con las horas aprobadas;
  - el tope común con una carrera;
  - una regla dura;
  - un proyecto de otra unidad;
  - avanzar a `EN_CONSOLIDACION` y ver el rechazo fuera de la etapa;
  - la bitácora;
  - limpiar lo creado.
- **La demo:** el proceso de 2026-I todavía no existe si ningún parcial se envió, así que tomará la configuración nueva. La comprobación del autor envía los parciales y confirma con `gestion.demo`.
