# Evidencia: Ver los proyectos aprobados de mi unidad

F08-H01 (#261). Cada sección dice qué se verificó, cómo y con qué resultado. Las comprobaciones son del 2026-12-02, sobre la rama `064-proyectos-unidad`, antes del pull request.

## Pruebas y comprobaciones (T031)

| Comprobación | Resultado | Cómo |
|---|---|---|
| Backend completo | 4252 pruebas unitarias y de integración (4 omitidas), 0 fallas. Dos fallas ajenas a la historia en la primera corrida, con el perfil levantado en paralelo:<br>• `ClienteDeEventosLocalTest` (`plataforma:eventos`), por un `IOException` del servidor HTTP local de la prueba; pasó 3 de 3 al repetirla.<br>• `unArchivoDeDocentesDeCasiCincoMegas…` (`apps:datos`), con 68 s contra un límite de 60; con el perfil abajo tardó 15 s.<br>La corrida final, con el perfil abajo, quedó en verde | `./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest` |
| Cobertura de líneas (60 %, D-32) | `seguridad` 99,2 %; `errores-nucleo` 93,3 %; `errores` 81,8 %; Roles 77,5 %; Usuarios 85,2 %; Docentes 82,3 % | `jacocoTestReport` |
| Plataforma (sin dobles) | `AlcanceDeUnidadTest` (7):<br>• solo «Proyectos» propio con unidad: esa unidad;<br>• sin unidad: `UnidadSinIndicar`;<br>• propio más `DOCENTES:LECTURA` sobre todo: todos (RF-03);<br>• `PROYECTOS:LECTURA` sobre todo: todos;<br>• ninguno de los cuatro permisos: todos;<br>• una carrera no cuenta como unidad;<br>• sin autoridades.<br>`AutoridadesDelTokenTest` (+2): `UNIDAD_<código>` solo si viene el reclamo. `RespuestaErrorTest`: 16 códigos comunes | `:plataforma:*:test` |
| Roles, aplicación (Mockito) | `AsignarUnidadServicioTest` (8): guarda y registra; reemplaza; la misma no registra (D-94); sin el rol, `UnidadSinRol`; normaliza el usuario; quita; quitar sin unidad, `UsuarioSinUnidad`.<br>`AsignarRolesServicioTest` (+3): quitar `GESTOR_UNIDAD` borra la unidad en la misma transacción; conservarlo no la toca; si borrar falla, falla la transacción.<br>`AutorizacionServiciosTest` (+2) | `:servicios:roles:test` |
| Roles, contrato y permisos | `RolesContratoTest` (+6 métodos): `indicarUnidad` 200, 409 `ROLES_UNIDAD_SIN_ROL`, 400 en los límites (`g-inv`, `G INV`, `G-INV.1`, 22 caracteres, vacío) y 200 en los límites (`G-INV`, `G_INV`, 20 caracteres); `quitarUnidad` 200 y 404 `ROLES_USUARIO_SIN_UNIDAD`; la lista trae la unidad.<br>`PermisosRolesTest`: 15 operaciones.<br>`ErroresRolesTest` y `AutorizacionContratoTest` | `:servicios:roles:test` |
| Roles, base (Testcontainers) | `RepositoriosJdbcIntegrationTest` (+2): guardar, reemplazar y quitar la unidad; la restricción acepta `INDICAR_UNIDAD` y `QUITAR_UNIDAD` (V11). 21 de 21 | `:servicios:roles:integrationTest` |
| Usuarios | `EmisorJwtTest` (+1): el reclamo `unidad`, sin `carrera`; sin unidad, no va. `AutorizacionDesdeRolesTest` (2, nueva) | `:servicios:usuarios:test` |
| Docentes, dominio (sin dobles) | `TipoDeProyectoTest` (4, nueva): investigación es G07 y los otros tres tipos, G06.<br>`ReferenciasTest` (+3): `gestionDeUnidad` con G-INV y G-VIN; `UnidadNoValida` con una unidad que no existe, con `G-TIC`, con `CC-DS` y con una inactiva | `:servicios:docentes:test` |
| Docentes, aplicación (Mockito) | `ProyectosServiciosTest` (+6), con los 11 proyectos de la carga 09:<br>• G-INV da 2 y G-VIN da 9;<br>• sin unidad, 11;<br>• uno de otra unidad, `ProyectoNoEncontrado`;<br>• una unidad no válida, `UnidadNoValida`;<br>• la asignabilidad y los nombres no cambian con el filtro | `:servicios:docentes:test` |
| Docentes, contrato y permisos | `ProyectosContratoTest` (+8, con tokens con reclamos reales):<br>• el Gestor de G-INV, solo los 2;<br>• el de G-VIN, 9;<br>• `VIN-2026-01` desde G-INV, 404 con el mismo cuerpo que uno que no existe;<br>• sin unidad, 403 `COMUN_UNIDAD_SIN_INDICAR` sin datos;<br>• con G-TIC, 409 `DOCENTES_UNIDAD_NO_VALIDA`;<br>• registrar y corregir, 403;<br>• el Responsable y un Gestor que además es Coordinador, los 11;<br>• en 2026-II, la asignabilidad del Gestor es la misma que la del Vicerrector (SC-003).<br>`DocentesContratoTest` (+1): las referencias con solo «Proyectos: lectura».<br>`PermisosDocentesTest`: las tres lecturas abiertas, las demás siguen en 403.<br>`ErroresDocentesTest` y `VerificadorDeCatalogo` | `:servicios:docentes:test` |
| SPA: tipos, ESLint y Prettier | En verde. Los tipos se regeneraron de los contratos | `node:24-bookworm-slim` |
| SPA: Vitest | 752 de 752.<br>`Roles.test.tsx` (+9): la unidad junto a los roles y «Sin unidad»; el botón solo en los Gestores; la lista solo con las unidades activas de G06 y G07; indicar, quitar y el 409; sin escritura, sin acción.<br>`Proyectos.test.tsx` (+8): el Gestor en solo lectura, sin pedir la lista de docentes; el detalle con la resolución, las carreras y los participantes; los avisos de 403 y de 409; el fallo de las referencias; sin periodos; «fuera de vigencia» y el filtro; el filtro desactivado sin periodo.<br>`Marco.test.tsx` (+2): «Proyectos» en el menú y la ruta para el Gestor | `vitest run` |
| SPA: Playwright | 165 de 165, toda la suite.<br>`roles.spec.ts` (+1): indicar la unidad con el teclado, con axe-core sobre el diálogo.<br>`proyectos-unidad.spec.ts` (4, nueva): el Gestor despliega los participantes con el teclado y filtra; sin unidad, el aviso; axe-core con el detalle desplegado y con el aviso.<br>`cargos-proyectos.spec.ts`: el texto nuevo de «no asignable».<br>**Encontrado por el CI del PR #299:** axe-core 4.14.1 marcó `label-content-name-mismatch` en el botón del detalle, que al desplegarse decía «Ocultar» con el nombre «Ver participantes de …» (WCAG 2.5.3). En local no salió porque el `node_modules` estaba atrasado respecto del lockfile (axe-core 4.14.0, Playwright 1.64.0). Se corrigió: el texto queda en «Ver participantes» y el estado lo dice `aria-expanded`. Con `npm ci` (axe-core 4.14.1, Playwright 1.65.1): 165 de 165 | `mcr.microsoft.com/playwright:v1.65.1-noble` |
| Shellcheck | Sin hallazgos en `probar_proyectos_unidad.sh` ni en `poblar_demo.sh` | `koalaman/shellcheck:stable` |
| Gitleaks | Sin hallazgos en los 84 archivos de la rama, copiados aparte y escaneados con `.gitleaks.toml` | `ghcr.io/gitleaks/gitleaks:v8.30.1 dir --redact` |

## El script punta a punta (T030)

`deploy/probar_proyectos_unidad.sh` se corrió sobre un perfil construido desde la rama. Para no tocar los datos de tu perfil local, la prueba usó un proyecto de Compose aparte (`COMPOSE_PROJECT_NAME=mdd064prueba`) con volúmenes nuevos, que se bajó con `down -v` al terminar:

```text
OK     0. La base no tiene estructura ni proyectos; la política entra como la versión P626-POL-2024
OK     1. Las cargas 01 a 09 de prueba, subidas y confirmadas
OK     2. Sin unidad: 403 COMUN_UNIDAD_SIN_INDICAR en la lista y en un proyecto; las referencias, 200
OK     3. Indicarla: 403 sin permiso, 409 sin el rol, 400 mal escrita y 404 al quitar la que no hay
OK     4. admin.demo indica G-INV, se ve junto a sus roles y llega a la bitácora
OK     5. Con G-INV ve los 2 proyectos de investigación, iguales al conteo aparte
OK     6. Un proyecto de otra unidad responde como uno que no existe
OK     7. No registra ni corrige proyectos: 403
OK     8. Con G-VIN, la sesión abierta no cambia hasta renovarla; después, los 9 restantes
OK     9. En 2026-II las 7 prácticas no son asignables por su vigencia, igual que para vicerrectorado.demo
OK     10. Con G-TIC: 409 DOCENTES_UNIDAD_NO_VALIDA
       la lista de su unidad tardó 0.048282 s
OK     11. La lista tarda menos de 2 s y consultar no deja entradas
OK     12. Quitar el rol borra la unidad
```

- **Pasa sin cambios del script ni del código.** La segunda corrida empezó con la base vacía (paso 0): la limpieza deja la base como estaba.
- **`probar_cargos_proyectos.sh` (F03-H05), encontrado por el CI del PR #299:** su paso 7 esperaba que `gestion.demo` recibiera el 403 común al listar los proyectos; ahora, sin unidad, recibe 403 `COMUN_UNIDAD_SIN_INDICAR`. El paso se puso al día, y suma que el Gestor sigue sin leer los cargos. Pasa en un perfil aislado.
- **`probar_carrera_coordinador.sh`** también pasa en el mismo perfil (13 OK), porque la historia toca `AsignarRolesServicio` y el token.
- **Tu perfil local** quedó levantado de nuevo con sus datos. Ya corre la versión de la rama, y Roles aplicó V11 al arrancar.
- **`poblar_demo.sh`** (T029) no se corrió aquí: necesita el equipo de demostración (`/opt/mdd`). Pasó shellcheck; su paso 4 nuevo indica `G-INV` a `gestion.demo`.

## Los criterios de terminado

| Criterio | Estado |
|---|---|
| SC-002, SC-003, SC-004, SC-005, SC-006 y SC-007 | Cumplidos: pruebas automáticas y los pasos 2, 4, 5, 7, 9 y 11 del script. SC-007: 48 ms |
| SC-008 | Cumplido: axe-core sin fallas en «Roles de usuarios» con el diálogo de la unidad y en «Proyectos» con el detalle desplegado y con el aviso |
| SC-001 | Pendiente: lo mide el autor en la demo (T032) |
| D-124 y el glosario (T001, T002) | Escritos con la aprobación del autor del 2026-12-02. El `.md` y el `.docx` del glosario tienen «Unidad del gestor» y «Proyecto aprobado» ampliado; los originales quedan como `*.antes-F08-H01`. El `.docx` no tenía «Carrera del coordinador», así que «Unidad del gestor» va después de «Gestor de investigación o de vinculación» |
| El equipo de demostración | Desplegado y verificado en solo lectura (sección siguiente). Falta la comprobación del autor: con `admin.demo`, indicar `G-INV` a `gestion.demo` |

## El equipo de demostración

Verificado el 2026-12-02 en solo lectura, después de fusionar el #299 (`d5fec09`).

| Comprobación | Resultado |
|---|---|
| El despliegue | `mdd-actualizar` desplegó `d5fec09` a las 22:12 (03:12 UTC): «Sano en 67 s» en GitHub Deployments (`demostracion`). Los ocho contenedores, en `*-d5fec09b5ef7` y sanos |
| La migración | Roles aplicó V11 («unidad del gestor») con éxito. `roles.unidad_de_gestor` existe y está vacía; `gestion.demo` tiene el rol `GESTOR_UNIDAD` |
| Las rutas públicas | Por Caddy y sin token, `GET /api/docentes/proyectos`, `GET /api/docentes/proyectos/INV-2025-01`, `GET /api/docentes/referencias` y `PUT /api/roles/usuarios/gestion.demo/unidad` responden 401 `SEGURIDAD_NO_AUTENTICADO`: llegan al gateway. `/interno/roles/autorizaciones/…` responde 401 sin cuerpo del catálogo: no se expone desde fuera |
| `gestion.demo` en la demo | **Sin unidad todavía:** la demo ya estaba poblada, así que el paso 4 nuevo de `poblar_demo.sh` no se corrió. Hasta que `admin.demo` le indique `G-INV`, `gestion.demo` ve el aviso «Falta tu unidad» en «Proyectos» |
| SC-001 y la comprobación del autor | **Pendientes:** exigen una sesión de la demo, cuyas claves están solo en el equipo. Con `admin.demo`, en «Roles de usuarios», indicar `G-INV` a `gestion.demo`; al volver a entrar, `gestion.demo` ve los 2 proyectos de investigación con sus participantes, y el autor mide cuánto tarda en encontrarlos. Lo demás lo cubren `probar_proyectos_unidad.sh` y `probar_cargos_proyectos.sh` en la CI (`perfil-consolidado`), en verde en el #299 |

**Antes de fusionar** hubo que resolver tres cosas:
- **El check «5 · imágenes»:** fallaba por CVE-2026-140044 (alta, con arreglo) en busybox de la imagen del frontend. Se resolvió en el #300. También desbloqueó la publicación, detenida desde la fusión del #298 (F21-H02).
- **El paso 7 de `probar_cargos_proyectos.sh`:** esperaba el 403 común de cuando el Gestor no veía proyectos. Se puso al día con `COMUN_UNIDAD_SIN_INDICAR`.
- **La regla de cambios sin atribuir de `main`:** bloqueaba la fusión por un commit de merge sin `Co-Authored-By`. Se rehízo con la atribución.

