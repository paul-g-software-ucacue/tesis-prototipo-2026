# Contrato: prueba de punta a punta

## `deploy/probar_ajuste_revision.sh` (nuevo)

Con el perfil consolidado y los datos de prueba. Crea su periodo, como los demás scripts, y lo borra al terminar. Si la base ya tiene sus datos, falla sin tocar nada.

0. **Preparación:**
   - las cargas, el periodo abierto, el distributivo y una propuesta;
   - todos los parciales enviados;
   - el avance de la unidad (D-125);
   - consolidar, el informe y el envío a revisión.
   El flujo queda en EN_REVISION_VRA, y `vicerrectorado.demo` tiene `AJUSTAR` en sus acciones.
1. **El primer ajuste:** `vicerrectorado.demo` cambia el docente de un paralelo con un motivo.
   - 200, con `versionCreada: true` y la versión N+1.
   - La versión N sigue EDITABLE y con el docente anterior.
   - Una entrada `DISTRIBUTIVO_AJUSTADO` con el motivo, lo anterior y lo nuevo.
2. **El segundo ajuste:** una actividad de un docente, con otro motivo.
   - Queda en la misma versión, con `versionCreada: false`.
   - No hay otra versión.
3. **El motivo:** de 9 caracteres o solo espacios, 400 (`GENERACION_MOTIVO_INVALIDO` o `COMUN_SOLICITUD_INVALIDA`). No se guarda nada.
4. **Las reglas:**
   - unas horas que pasan la dedicación del docente: 409 `GENERACION_HORAS_EXCEDIDAS`, sin guardar;
   - un docente con RN-19 blanda: sin texto, la advertencia; con el texto, se guarda.
5. **La unidad:** una actividad de la planificación de `G-INV` se ajusta con su motivo y queda con su unidad.
6. **Quién:**
   - los demás usuarios de la demo reciben 403 con el mismo cuerpo, también `consolidacion.demo` y `coordinacion.demo`;
   - el Coordinador, con la operación de la carrera, recibe el 409 de siempre.
7. **El consolidado:** la versión N+1 con su motivo, los ajustes de 1, 2, 4 y 5, del más reciente al más viejo, y no está «desactualizado».
8. **Aprobar con una inconsistencia:**
   - `vicerrectorado.demo` quita la propuesta de un paralelo, con su motivo;
   - aprobar responde 409 `VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS`, con al menos una dura en su detalle;
   - la versión no se congela.
9. **Corregir y aprobar:**
   - un ajuste devuelve el docente al paralelo, y las blandas abiertas se justifican como ajustes;
   - se designa al Responsable de consolidación (`docente.demo`), cuyo nombre lleva el documento firmable;
   - aprobar pasa a CONGELADO_EN_FIRMA con la versión N+1 y su hash;
   - el documento firmable se genera con esa versión.
10. **Otra etapa:** en CONGELADO_EN_FIRMA, un ajuste responde 409 `GENERACION_VERSION_CONGELADA`. Fuera de la revisión, sin congelar (en EN_CONSOLIDACION, en una corrida aparte del paso 0), responde 409 `GENERACION_FUERA_DE_LA_REVISION`.
11. **Limpieza:** borra lo que creó, también `generacion.ajuste`, y comprueba que no queda nada.

Mide SC-001 (el primer ajuste, en el tiempo de la llamada) y SC-006 (la validación y los totales después del ajuste, en menos de 2 s).

Se suma un paso en `.github/workflows/perfil-consolidado.yml`.

## Los otros scripts

Cambian por dos motivos:

- `probar_aprobacion.sh` (paso 2) y `probar_rechazo_en_firma.sh` (paso 6): en EN_REVISION_VRA, las acciones de `vicerrectorado.demo` son ahora `["APROBAR_CONTENIDO","AJUSTAR"]`.
- **La limpieza de los 19 scripts que borran versiones del distributivo.** El rol del proceso no puede cambiar `generacion.ajuste` (V13), así que tampoco pasa la verificación de la clave foránea al borrar una versión, aunque la versión no tenga ajustes («permission denied for table ajuste»). La versión se borra con `session_replication_role = replica`. Sin los disparadores tampoco corre el `on delete cascade`: antes se borran `carga_congelada`, `contenido_congelado`, `informe_sustentado`, `consolidacion` y `justificacion_inconsistencia` de esas versiones.

Solo `probar_ajuste_revision.sh` crea ajustes, y cada script borra solo su periodo. Si un script que pasa por EN_REVISION_VRA aprueba, la aprobación no encuentra inconsistencias, porque MD-07 ya se exigió al enviar a revisión. Esto se comprueba con la corrida completa del perfil consolidado.

El script nuevo borra `generacion.ajuste` antes que las versiones, con el superusuario y `session_replication_role = replica`, porque el rol del proceso no puede borrarlo (principio VII). Borra `planificacion_unidad` después de sus actividades (`actividad_de_planificacion`), y la designación del Responsable del periodo.
