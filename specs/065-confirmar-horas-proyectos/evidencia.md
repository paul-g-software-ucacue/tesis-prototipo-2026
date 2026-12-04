# Evidencia: Confirmar las horas de los participantes de los proyectos de la unidad

F08-H02 (#262). Cada sección dice qué se verificó, cómo y con qué resultado. Las comprobaciones son del 2026-12-03, sobre la rama `065-confirmar-horas-proyectos`, antes del pull request.

## Pruebas y comprobaciones (T029)

| Comprobación | Resultado | Cómo |
|---|---|---|
| Backend completo | 4326 pruebas unitarias y de integración (4 omitidas), 0 fallas.<br>**En la primera corrida fallaron 14 de las 46 pruebas de integración de Validación OCS** (`Aprobacion`, `Devolucion`, `EnvioARevision`, `EtapaDelConsolidado` y `RevisarPlazos`). Es la misma causa que las pruebas unitarias del flujo: usan la plantilla real, que desde D-125 trae `BORRADOR_UNIDADES` activa, y esperaban pasar del último parcial a `EN_CONSOLIDACION`. Ahora parten de una `PlantillaSinUnidades`, gemela de la de las pruebas unitarias. La etapa de unidades tiene sus propias pruebas con la plantilla real. 46 de 46 | `./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest` |
| Cobertura de líneas (60 %, D-32; 80 % en el motor de reglas) | `jacocoTestCoverageVerification` en verde. Generación 86,0 %; Validación OCS 84,2 %; Docentes 82,6 %; Reporting 91,3 % | `jacocoTestReport` |
| Generación, aplicación (Mockito) | `ConfirmarHorasDeUnidadServicioTest` (17, nueva):<br>• confirma, registra la entrada con `unidad` y sin `carrera`, y crea la planificación si falta;<br>• lo mismo otra vez no registra (D-94);<br>• fuera de `BORRADOR_UNIDADES`, `FueraDeLaEtapaDeUnidades` con la etapa;<br>• un proyecto de otra unidad o del que no es participante, `ProyectoNoValido`;<br>• el tope del participante, solo y con lo de las carreras;<br>• las reglas duras, como en una carrera;<br>• otra unidad que la propia, `OtraUnidad`;<br>• quitar y la versión no editable.<br>`AsignarActividadServicioTest` (53): la carrera también choca con el tope común cuando la unidad ya confirmó.<br>`ConsultarActividadesServicioTest`, `ConsultarCargaHorariaServicioTest` y `ContenidoCongeladoTest`: las confirmaciones cuentan en los totales y en lo congelado | `:servicios:generacion:test` |
| Generación, contrato y permisos | `PlanificacionDeUnidadContratoTest` (20, nueva): confirmar, corregir, quitar y consultar; 403 sin permiso y con otra unidad; 409 `GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES` con la etapa y `GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS` con aprobadas y asignadas; 400 en las horas y sin proyecto.<br>`ActividadesContratoTest` (48): las actividades posibles para `PROYECTOS:ESCRITURA`, el tope de la carrera y las unidades en la lista.<br>`PermisosGeneracionTest`: 21 operaciones. `ErroresGeneracionTest`: los dos códigos nuevos | `:servicios:generacion:test` |
| Generación, base (Testcontainers) | `RepositorioDistributivosIntegrationTest` (27): la planificación y sus actividades se guardan, se leen y se copian a la versión nueva de una reforma | `:servicios:generacion:integrationTest` |
| Docentes | `ReferenciasTest` (10): `unidadDeLaGestion`.<br>`ConsultarProyectosYCargosServicioTest` (5) e `InternoDocentesContratoTest` (14): cada proyecto del docente trae `horasAprobadas` y `unidad`, sin datos personales.<br>`ProyectosContratoTest` (15): `unidad` en el `Proyecto` público (G-INV y G-VIN) | `:servicios:docentes:test` |
| Validación OCS | La etapa activa por defecto: `LectorYamlTest`, `EtapasAlCrearseTest` (suma 53 días), `CargarConfiguracionServicioTest` y `ConfiguracionContratoTest` (RN-23 con 23 días de menos).<br>`FlujoDelDistributivoServicioTest` (51): con la plantilla real, el último parcial lleva a `BORRADOR_UNIDADES` con `PASO_DE_ETAPA`; el Gestor avanza a `EN_CONSOLIDACION`, y el Coordinador recibe `RolDeOtraEtapa`.<br>`MensajesDeTransicionTest` (11): el aviso lleva a `/proyectos` | `:servicios:validacionocs:test` |
| Reporting | `ClientesDeReportingTest` (16) y `FilasParaSigaTest` (10): una actividad de la unidad sale con su unidad en lugar de la carrera | `:servicios:reporting:test` |
| SPA: tipos, ESLint y Prettier | En verde, con `npm ci` (las versiones del lockfile). Los tipos se regeneraron de los contratos | `mcr.microsoft.com/playwright:v1.65.1-noble` |
| SPA: Vitest | 759 de 759.<br>`Proyectos.test.tsx` (+5): las columnas de la planificación, confirmar y su anuncio, corregir, quitar y los avisos fuera de la etapa y sin distributivo.<br>`DialogoDeConfirmacion.test.tsx` (nueva): las horas válidas y las que no, una sola actividad posible como texto, el tope de lo que queda y el 409 del servidor.<br>**Una falla pasajera:** en la primera corrida, con la construcción del perfil en paralelo, falló 1 prueba (758 de 759). La salida guardada solo tenía el resumen, así que no se sabe cuál fue. No se repitió en tres corridas más, dos de ellas con los scripts de punta a punta en paralelo: 759 de 759 | `vitest run` |
| SPA: Playwright | 167 de 167, toda la suite.<br>`proyectos-unidad.spec.ts` (+2): el Gestor confirma con el teclado (desplegar, «Confirmar horas», la actividad, las horas, Tab hasta «Confirmar», Enter) y oye «Horas guardadas para …»; axe-core sobre el detalle con las acciones y sobre el diálogo, ya en opacidad 1, vacío y con las horas marcadas en rojo | `mcr.microsoft.com/playwright:v1.65.1-noble` |
| Shellcheck | Sin hallazgos nuevos en `probar_horas_unidad.sh` ni en los ocho scripts tocados; quedan los avisos `SC2015` (info) que ya tenía `probar_documento_firmable.sh` | `koalaman/shellcheck:stable` |
| Gitleaks | Sin hallazgos en los 110 archivos de la rama, copiados aparte y escaneados con `.gitleaks.toml` | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |

## Los scripts de punta a punta (T028 y T029)

Todo corrió sobre un perfil construido desde la rama. Para no tocar los datos de tu perfil local, la prueba usó un proyecto de Compose aparte (`COMPOSE_PROJECT_NAME=mdd065prueba`) con volúmenes nuevos, que se bajó con `down -v` al terminar. Tu perfil local no estaba levantado y no se tocó. El despliegue de la demo (`/opt/mdd`) siguió corriendo; no publica el 8080 del host.

`deploy/probar_horas_unidad.sh`:

```text
OK     0. La base no tiene estructura, distributivos ni unidades de gestores
OK     1. Las cargas 01 a 09, 2026-I abierto, el distributivo y G-INV para gestion.demo
OK     2. En BORRADOR_CARRERA, confirmar: 409 GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES con la etapa
OK     3. Una carrera asigna 4 h contra INV-2026-02 a 0109990218 y 36 h a 0109990226
OK     4. Todos los parciales: BORRADOR_UNIDADES, y el aviso a gestion.demo hacia /proyectos
       confirmar respondió en 197 ms (SC-007: menos de 2000)
OK     5. gestion.demo confirma 10 h en menos de 2 s; lo mismo otra vez no deja otra entrada
OK     6. La planificación y la carga horaria muestran lo confirmado y lo de la carrera
OK     7. El tope: 409 con 10 aprobadas y 0 asignadas; con la carrera, 14 y 4; 10 h pasan
OK     8. Otra unidad: un proyecto de G-VIN, 409 GENERACION_PROYECTO_NO_VALIDO; la ruta de G-VIN, 403
OK     9. Una regla dura: 409 GENERACION_HORAS_EXCEDIDAS, sin guardar
OK     10. gestion.demo avanza a EN_CONSOLIDACION; confirmar y quitar, 409; lo confirmado sigue
```

- **La primera corrida falló en el paso 6 por el script:** comparaba como texto `10.00` con `10`. Ahora compara números. La segunda empezó con la base vacía (paso 0): la limpieza deja la base como estaba.
- **El perfil consolidado entero:** los 39 scripts del workflow, en su orden, en un perfil nuevo. Pasan todos (`probar_equipo.sh` no se corrió: simula el equipo de demostración y va después de bajar el perfil). Además del paso nuevo de `gestion.demo` en los siete scripts que envían todos los parciales (research §4), hubo que poner al día dos:
  - **`probar_documento_firmable.sh`, paso 18.** Según el contrato de F16 (`specs/053-notificaciones-internas/contracts/eventos.md`), `ENVIO_PARCIAL` va al rol de la etapa activa que sigue a `BORRADOR_CARRERA`. Ahora esa es la de unidades, así que los avisos «La carrera … envió su parcial» llegan a `gestion.demo`, junto con el de la etapa de unidades. El paso 20 falló por la misma causa.
  - **`probar_flujo.sh`, paso 17 (RN-23).** La plantilla suma 53 días: a 60 días del inicio faltan 23, no 13.
- **Una limitación de antes, de F21-H02:** `probar_documento_firmable.sh` solo pasa una vez por perfil. Las tablas de Reporting (`acuse`, `exportacion_siga`) son de solo inserción, y la limpieza no puede borrarlas. Una segunda corrida en el mismo perfil falla en R1, R6 y R13. En el CI no pasa, porque cada corrida usa un perfil nuevo.
- **El equipo se reinició a mitad de la primera corrida de los scripts.** El perfil aislado se bajó con `down -v` y todo se volvió a correr desde cero.

## Los casos límite que cubre la lógica que ya existía

| Caso | Por qué queda cubierto |
|---|---|
| Dos Gestores con la misma unidad | Editan la misma planificación de la versión. Cada guardado bloquea la versión vigente (`bloquearVigente`, D-83) y la última confirmación vale. La bitácora dice quién hizo cada una, porque la entrada lleva el usuario de la solicitud |
| Dos confirmaciones simultáneas del mismo participante | El mismo bloqueo de D-83: queda una |
| El docente pasa a inactivo o se le quita del proyecto después de confirmar | La confirmación es una actividad no lectiva más de la versión: sigue hasta que el Gestor la quite. El panel de inconsistencias de F10-H01 la muestra al consolidar, porque revisa todas las actividades de la versión sin mirar quién las asignó |
| El proyecto deja de ser asignable después de confirmar | Igual que el anterior. Confirmar de nuevo responde `GENERACION_PROYECTO_NO_VALIDO` (la validación de RN-25 en cada guardado) |
| Una reforma del distributivo publicado | La versión nueva copia la planificación y sus actividades (`RepositorioDistributivosIntegrationTest`) y vuelve a `EN_CONSOLIDACION` sin pasar por la etapa de unidades (D-113) |
| Un reenvío después de una devolución | El último parcial reenviado lleva otra vez a `BORRADOR_UNIDADES`: el Gestor puede corregir y vuelve a avanzar. Lo recorren `probar_devolucion.sh` y `probar_documento_firmable.sh` |

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| SC-002, SC-003, SC-004, SC-005, SC-006 y SC-007 | Cumplidos: pruebas automáticas y los pasos 2, 5 a 10 del script. SC-007: 197 ms |
| SC-008 | Cumplido: axe-core sin fallas en «Proyectos» con el detalle y las acciones, y en el diálogo, vacío y con las horas marcadas en rojo |
| SC-001 | Pendiente: lo mide el autor en la demo (T030) |
| D-125 y el glosario (T001, T002) | Escritos con la aprobación del autor. El `.md` y el `.docx` del glosario tienen «Planificación de la unidad»; los originales quedan como `*.antes-F08-H02` |
| El equipo de demostración | Desplegado y verificado en solo lectura (sección siguiente). **Corrección:** el PR #302 decía que un distributivo de la demo sin configuración cargada pasaría por la etapa de unidades. No es así: el proceso de aprobación guarda una copia de sus etapas al crearse (`validacionocs.proceso_aprobacion.etapas`), así que solo los distributivos creados después del despliegue traen `BORRADOR_UNIDADES` activa |

## El equipo de demostración

Verificado el 2026-12-03 en solo lectura, después de fusionar el #302 (`7c97af7`).

| Comprobación | Resultado |
|---|---|
| El despliegue | `mdd-actualizar` desplegó `7c97af7` a las 21:25 (02:25 UTC): «Sano en 55 s» en GitHub Deployments (`demostracion`). Los ocho contenedores, en `*-7c97af72c2d7` y sanos |
| La migración | Generación aplicó V12 («planificacion de unidad») con éxito. `generacion.planificacion_unidad` existe y está vacía |
| Las rutas públicas | Por Caddy y sin token, `GET …/unidades/G-INV/planificacion`, `PUT …/unidades/G-INV/docentes/{docente}/actividades/{actividad}` y su `DELETE` responden 401 `SEGURIDAD_NO_AUTENTICADO`: llegan al gateway. `/interno/docentes/…/proyectos-y-cargos` responde 401 sin cuerpo del catálogo: no se expone desde fuera |
| 2026-I en la demo | **Ya está en `EN_CONSOLIDACION`, y su proceso tiene `BORRADOR_UNIDADES` con `activa: false`.** Se creó el 2026-11-07, antes de D-125, y conserva sus etapas. En 2026-I el Gestor ve en «Proyectos» el aviso de que el distributivo está en otra etapa, sin la acción de confirmar |
| `gestion.demo` en la demo | **Sin unidad todavía:** `roles.unidad_de_gestor` está vacía. Falta lo que quedó pendiente de F08-H01: con `admin.demo`, indicar `G-INV` en «Roles de usuarios» |
| SC-001 y la comprobación del autor | **Pendientes.** Exigen una sesión de la demo, cuyas claves están solo en el equipo, y un distributivo creado después del despliegue. Hay dos caminos:<br>• abrir otro periodo y crear su distributivo;<br>• o, si se quiere usar 2026-I, volver a crearlo desde cero, porque una reforma vuelve a `EN_CONSOLIDACION` sin pasar por la etapa de unidades (D-113).<br>Después: indicar `G-INV` a `gestion.demo`; enviar todos los parciales; con `gestion.demo`, en «Proyectos», confirmar las horas de `INV-2026-02` y medir el tiempo y las acciones. Lo demás lo cubren `probar_horas_unidad.sh` y los siete scripts que envían todos los parciales en la CI (`perfil-consolidado`), en verde en el #302 |

**Antes de fusionar** hubo que resolver tres cosas:
- **Un incidente de GitHub Actions:** los eventos del PR llegaron tarde y en desorden. La corrida que quedó válida trató el PR como borrador y omitió `test-integracion`, `perfil-consolidado`, los SBOM y `sca`. Se relanzaron las corridas canceladas, que sí lo trataron como listo, y todo pasó.
- **El check «5 · imágenes»:** falló dos veces porque Maven Central respondió 429 («Too Many Requests») al bajar `spotless-lib`. Pasó al relanzarlo unos minutos después.
- **Las pruebas de integración de Validación OCS y dos scripts:** se pusieron al día con la etapa nueva (secciones anteriores).

