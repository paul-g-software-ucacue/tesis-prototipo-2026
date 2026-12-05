# Research: Ajustar el consolidado en la revisión del Vicerrectorado

F11-H01 (#264). Cada sección dice qué se decidió, por qué y qué se descartó. Las decisiones que cambian una anterior van en D-127 (§10), con la aprobación del autor antes del código.

## §1. Quién hace el ajuste y dónde vive

**Decisión.**
- El ajuste es de **Generación**, que es la dueña de la versión y sus asignaciones (MD-01). Se guarda en una sola transacción de Generación: crea la versión si hace falta, aplica el cambio, guarda el ajuste y registra la entrada de la bitácora.
- **Aprobación decide si se puede ajustar**, porque conoce la etapa y el rol de la etapa (MD-04). Generación le pregunta en el momento, por el puerto que ya usa para D-99 y D-125: `EtapaDelConsolidado`, que suma `revisionParaAjustar(periodo, distributivoCreadoEn, roles)`. Con el mismo bloqueo compartido de la fila del proceso, la respuesta es una de dos:
  - el momento en que empezó la revisión en curso: el de la última transición que llegó a EN_REVISION_VRA;
  - o el motivo del rechazo: fuera de EN_REVISION_VRA (con la etapa), o los roles no incluyen el de la etapa.
- Los roles del token los lee el adaptador de entrada de Generación, como hace `FlujoControlador` con el `Solicitante`.

**Por qué.**
- La versión y su contenido no salen de Generación, y la etapa y la configuración no salen de Aprobación.
- Preguntar en el momento ya es el patrón de D-99: no hay una etapa copiada que se desincronice.
- El bloqueo compartido hace que un paso de etapa simultáneo (aprobar o devolver) espere al ajuste.

**Alternativas.**
- **Que Aprobación ordene crear la versión**, como en D-106: haría falta una segunda transacción y compensar si falla. Además, el primer cambio quedaría en una versión creada por otro módulo un instante antes.
- **Copiar la etapa en Generación:** es el estado copiado que D-99 rechazó.

## §2. Una versión por revisión

**Decisión** (aclaración 1).
- El primer ajuste de una revisión crea la versión nueva con el motivo `AJUSTE`, con el mismo `crearVersionNueva` de D-106 y D-113: copia los parciales, las planificaciones, las propuestas, las actividades, las justificaciones, la consolidación y el informe.
- **La versión anterior se queda como estaba,** EDITABLE, como la publicada de una reforma se queda CONGELADA. Deja de ser la vigente (la de número más alto), y nada escribe en una versión que no es la vigente. No se anula: no se rechazó, se ajustó.
- **Un ajuste es de la revisión en curso** si la vigente tiene el motivo `AJUSTE` y se creó después del momento en que empezó la revisión (§1). Si no, el ajuste crea otra versión. Así, después de un rechazo en firma (D-106), que crea su propia versión, el primer ajuste abre otra.

**Por qué.**
- Diez ajustes dejan una versión, y cada uno queda con su motivo (§4).
- Comparar con el momento de la revisión no exige guardar nada en Aprobación ni un número de revisión.

**Alternativas.**
- **Un estado nuevo, `REEMPLAZADA`:** cambia el glosario y el esquema, y nada lo lee.
- **Marcar la anterior como ANULADA:** el glosario reserva ANULADA para la versión rechazada en firma, con sus firmas anuladas.

## §3. Qué se ajusta y con qué reglas

**Decisión.**
- **Cinco operaciones**, todas con el motivo:
  - proponer, cambiar o quitar el docente de una asignatura y paralelo;
  - asignar o quitar una actividad de un parcial de carrera;
  - asignar o quitar una actividad de la planificación de una unidad (D-125);
  - justificar una inconsistencia blanda del panel (§5).
- **Las reglas son las mismas que en las carreras.** Los servicios que ya existen (`ProponerDocenteServicio`, `AsignarActividadServicio`, `ConfirmarHorasDeUnidadServicio` y `JustificarInconsistenciaServicio`) reciben un modo de edición:
  - **El modo de la carrera** (hoy): exige el parcial editable o la etapa de unidades, y lo propio.
  - **El modo del ajuste:**
    - exige la versión no congelada (`exigirAjustable`) y la revisión (§1), no el parcial editable;
    - valida igual: horas, tope de clase, RN-19, afinidad con su justificación, tope del proyecto y actividad del catálogo;
    - después crea la versión si hace falta, guarda el ajuste (§4) y registra la entrada.
- **Una violación dura de una regla de carga no se guarda.** Una blanda de la propuesta (RN-19) responde, como hoy, con la advertencia, y se guarda con el texto. Las inconsistencias del panel que no son de una asignación (un paralelo sin docente) se pueden dejar, y bloquean la aprobación (§6).
- **Un ajuste que no cambia nada** no crea versión ni deja entrada (D-94). La comparación es la misma de hoy (`mismosDatosQue`), antes de crear la versión.

**Por qué.**
- Reusar los servicios garantiza que el Vicerrector no salte una regla que una carrera sí cumple (FR-004).
- La diferencia está solo en quién puede y dónde se guarda.

**Alternativas.**
- **Un servicio de ajuste con su propia validación:** duplica el motor y se desincroniza con la próxima regla.
- **Devolver automáticamente el parcial, editarlo y reenviarlo:** deja transiciones falsas y PDF del parcial (F09-H01) que nadie envió.

## §4. El registro del ajuste

**Decisión.**
- **Una tabla nueva, `generacion.ajuste`**, de solo inserción (principio VII). Guarda:
  - la versión, el tipo (`PROPUESTA_GUARDADA`, `PROPUESTA_QUITADA`, `ACTIVIDAD_GUARDADA`, `ACTIVIDAD_QUITADA` e `INCONSISTENCIA_JUSTIFICADA`);
  - la carrera o la unidad, el docente y el objeto (asignatura y paralelo, o actividad y proyecto, o tipo y objeto de la inconsistencia);
  - lo anterior y lo nuevo en JSON: el docente y su nombre, o las horas;
  - el motivo, quién y cuándo.
- **La bitácora** recibe una entrada `DISTRIBUTIVO_AJUSTADO` por ajuste, con el periodo, la versión, si la creó, el tipo, el objeto, lo anterior, lo nuevo y el motivo.
  - El motivo sí va a la bitácora: es el «por qué» del criterio, no la justificación de una blanda.
  - Las entradas de hoy (`PROPUESTA_GUARDADA` y las demás) no se escriben en un ajuste: una sola entrada por cambio, como D-95 con el envío.
- **La tabla no se copia** a una versión nueva: los ajustes son de la revisión de su versión. Los de revisiones anteriores siguen en su versión y en la bitácora.

**Por qué.**
- El consolidado tiene que listar los ajustes sin leer la bitácora, que es de otro proceso.
- El contenido de la versión dice cómo quedó, no por qué.

## §5. Justificar una blanda en la revisión

**Decisión.**
- Hoy D-99 no deja justificar desde EN_REVISION_VRA, y el permiso es «Consolidación: escritura».
- Con esta historia, el rol de la etapa justifica como un ajuste más:
  - con «Distributivo: escritura»;
  - con el mismo texto de 10 a 500 caracteres, que sirve de motivo;
  - crea la versión si es el primer ajuste.
- El Responsable de consolidación sigue sin poder justificar en la revisión (D-99).

**Por qué.** Sin esto, un ajuste que deja una blanda del panel (por ejemplo, la proporción 60/40) bloquearía la aprobación sin salida, salvo devolver.

## §6. Aprobar exige 0 inconsistencias abiertas

**Decisión.**
- `aprobarContenido` le pide a Generación las condiciones del consolidado, como el envío a revisión (`CondicionesDeRevision`), y el agregado `validarAprobacion(quien, condiciones)` exige 0 duras y 0 blandas sin justificar (MD-07). Si no, 409 `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS` con las dos cuentas, el código que ya usa el envío a revisión.
- **No se exigen otra vez el consolidado al día ni el informe:** ya se exigieron al enviar a revisión, y los ajustes no los cambian (§7).
- Se comprueba antes de congelar, así que un rechazo no deja la versión congelada.

**Por qué.** Hoy nada impide aprobar porque nada cambia entre el envío y la aprobación. Con los ajustes, sí cambia.

**Alternativas.** Comprobar al congelar, dentro de Generación: Generación no sabe que está aprobando, y el 409 tiene que venir del flujo.

## §7. El consolidado con los ajustes

**Decisión.**
- `ConsultarConsolidado` suma la versión vigente (su número y su motivo) y la lista de ajustes de esa versión, del más reciente al más viejo.
- **«Desactualizado» no se calcula** cuando la vigente tiene el motivo `AJUSTE`. En esa versión solo cambia el Vicerrector, con su ajuste registrado. Lo que se compara con la consolidación son los cambios de las carreras.
- **La acción `AJUSTAR`** se suma a las acciones del flujo para el rol de EN_REVISION_VRA, en esa etapa. La SPA la usa para ofrecer el modo de ajuste.

**Por qué.**
- Sin la excepción, el primer ajuste pintaría el consolidado como «desactualizado» y pediría consolidar, algo que el Vicerrector no puede hacer.
- La acción viene del flujo, como `APROBAR_CONTENIDO`: la SPA no adivina la etapa ni el rol.

## §8. La API

**Decisión.**
- **Un recurso nuevo, `/api/generacion/periodos/{periodo}/ajustes`,** con el permiso `DISTRIBUTIVO:ESCRITURA` para escribir. Ocho operaciones, siete de escritura y una de lectura:
  - `GET …/ajustes`: los ajustes de la versión vigente, con lectura del distributivo o del consolidado;
  - `PUT …/ajustes/oferta/{asignatura}/{paralelo}/propuesta`: `{docente, texto?, motivo}`, con la misma respuesta que `proponerDocente` (guardada, o la advertencia);
  - `POST …/ajustes/oferta/{asignatura}/{paralelo}/propuesta/retiro`: `{motivo}`;
  - `PUT …/ajustes/parciales/{carrera}/docentes/{docente}/actividades/{actividad}`: el cuerpo de hoy, más el motivo;
  - `POST …/ajustes/parciales/{carrera}/docentes/{docente}/actividades/{actividad}/retiro`: `{proyecto?, motivo}`;
  - `PUT` y `POST …/retiro`, lo mismo para `…/ajustes/unidades/{unidad}/docentes/{docente}/actividades/{actividad}`;
  - `PUT …/ajustes/inconsistencias/justificacion`: el cuerpo de hoy; el texto es el motivo.
- **Quitar es un `POST …/retiro`** con cuerpo, y no un `DELETE`: los contratos son OpenAPI 3.0.3, que no define un cuerpo en `DELETE`, y el motivo no va en la URL.
- **Las respuestas de escritura** suman la versión en la que quedó el ajuste y si la creó.
- **Códigos nuevos:**
  - `GENERACION_FUERA_DE_LA_REVISION` (409), con la etapa en los detalles;
  - `GENERACION_MOTIVO_INVALIDO` (400), sin los espacios de los extremos, de 10 a 500, como `VALIDACIONOCS_OBSERVACION_INVALIDA`.
  - Un rol que no es el de la etapa recibe el 403 común `SEGURIDAD_ACCESO_NO_AUTORIZADO`.

**Por qué.**
- Separar el recurso deja el permiso, el motivo obligatorio y las reglas del ajuste en un solo lugar.
- Las operaciones de las carreras no cambian su contrato.

**Alternativas.**
- **Un `motivo` opcional en las operaciones de hoy:** mezcla dos permisos y dos reglas en la misma operación, y quitar no tiene dónde llevar el motivo.
- **Una sola operación con un `tipo`:** un esquema con campos opcionales según el tipo, que el contrato no valida.

## §9. La SPA

**Decisión.**
- **«Oferta y propuesta de docentes»:**
  - con `AJUSTAR` en las acciones del flujo, las filas de todas las carreras ofrecen «Ajustar docente» y «Quitar»;
  - los diálogos de hoy suman el campo «Motivo del ajuste», con su ayuda y su validación, y llaman a las operaciones de §8;
  - la sugerencia, la advertencia de RN-19 y su justificación no cambian.
- **«Actividades no lectivas»:**
  - lo mismo para las actividades de las carreras;
  - una sección «Planificación de las unidades», que hoy no existe, muestra las actividades de las unidades (`ActividadesDelPeriodo.unidades`) y, en el modo de ajuste, sus acciones.
- **«Panel de inconsistencias»:** el Vicerrector, en la revisión, justifica una blanda; el diálogo de hoy dice que es un ajuste.
- **«Consolidado del periodo»:**
  - la versión vigente;
  - la lista «Ajustes de la revisión», con el docente, la carrera o la unidad, qué cambió, quién, cuándo y el motivo;
  - al Vicerrector en la revisión, enlaces a las tres pantallas.
- **La tarjeta del flujo:** aprobar con inconsistencias muestra el error con las cuentas y un enlace al panel, con el mensaje que ya usa el envío a revisión.
- **Accesibilidad:** el motivo con su etiqueta y su ayuda (`aria-describedby`), los errores anunciados (`role="alert"`), y la lista de ajustes como tabla con su encabezado. axe sobre los diálogos y el consolidado.

## §10. La decisión y el glosario

**D-127** (por escribir con la aprobación del autor):

> El ajuste del Vicerrector: en EN_REVISION_VRA, el rol de la etapa ajusta propuestas, actividades de carreras y unidades, y justificaciones, con un motivo. Generación lo guarda en una transacción, pregunta a Aprobación si se puede, y el primer ajuste de cada revisión crea la versión nueva con el motivo AJUSTE; la anterior queda como estaba. Cada ajuste queda en `generacion.ajuste` y en la bitácora (`DISTRIBUTIVO_AJUSTADO`). Aprobar exige 0 inconsistencias abiertas (MD-07).

Precisa a D-99 (en la revisión, el rol de la etapa sí cambia el consolidado) y a D-100 (aprobar exige MD-07). La precisión de MD-04 sobre `crearVersionNueva` va en el texto: en un ajuste no la ordena Aprobación, sino Generación, después de que Aprobación dice que se puede.

**Glosario §7.** Precisar «Ajuste del Vicerrector»:

> Cambio que el rol de EN_REVISION_VRA hace con un motivo: una propuesta, una actividad o la justificación de una blanda. El primer ajuste de cada revisión crea una versión nueva, que recibe los demás.

Precisar también la operación `crearVersionNueva()`: la ordena Aprobación, salvo en un ajuste.

## §11. Los scripts

- **`deploy/probar_ajuste_revision.sh`** (nuevo), con su paso en `perfil-consolidado.yml`. Lleva el distributivo hasta EN_REVISION_VRA y recorre:
  - el ajuste y la versión nueva;
  - un segundo ajuste en la misma versión;
  - el motivo inválido;
  - la violación dura;
  - la advertencia de RN-19 con su texto;
  - una actividad de una unidad;
  - otros roles y otra etapa;
  - aprobar con un paralelo sin docente (409) y después de corregir;
  - la bitácora y la limpieza.
- **Los otros scripts no cambian.** Solo el nuevo crea ajustes, y cada script borra solo su periodo. Los que pasan por EN_REVISION_VRA y aprueban no encuentran inconsistencias, porque MD-07 ya se exigió al enviar a revisión. El nuevo borra `generacion.ajuste` antes que las versiones.
