# Research: El escenario de carga del cierre de ola

Lo que se decidió para la spec y por qué. Las rutas y los códigos son los de los contratos de `contratos/*/openapi.yaml`.

## 1. Un solo escenario para todos los cierres

- **Decisión:** el escenario vive en `pruebas/k6/escenario.js` y el cierre lo corre siempre, sin buscar un script por tag. Se borra el paso «¿Hay escenario de carga para esta ola?».
- **Por qué:** D-19 deja un solo escenario de k6 en el MVP, y desde la ola 4 el MVP está completo (spec, casos borde). El nombre por tag (`pruebas/k6/ola-N.js`) suponía un escenario distinto en cada ola.
- **Alternativas:** copiar el script como `ola-4.js`, `ola-5.js`…: duplica sin ganar nada.

## 2. k6 en Docker, sin las acciones de Grafana

- **Decisión:** la imagen `grafana/k6:2.4.0`, fijada por *digest* (`sha256:d41bb79cd8de5a7ad619b53570e3712633e8bff0937010a5c6c57a4747e7a276`), con `--network host`. Así corre igual en el runner y en el equipo del autor, que no tiene k6 instalado. Se quitan `grafana/setup-k6-action` y `grafana/run-k6-action`.
- **Por qué:**
  - El cierre ya corre ZAP así.
  - Docker deja poner al generador en otras CPU que el sistema (§6).
  - k6 2.4.0 salió el 2026-11-12, hace más de dos semanas (D-81).
  - El panel web y su exportación a HTML (`K6_WEB_DASHBOARD_EXPORT`) siguen en la versión 2.
- **Alternativas:**
  - Las acciones de Grafana: instalan k6 en el runner, sin control de CPU, y no sirven para la corrida a mano.
  - k6 1.8.3: es la rama anterior, y la 2.x no rompe nada que el escenario use.

## 3. La población la hace el propio escenario

- **Decisión:** el `setup()` de k6 deja el sistema listo antes de medir. Si un paso falla, aborta con `exec.test.abort` y dice cuál fue.
- **Antes de poblar**, comprueba que el sistema está vacío: sin periodos en `GET /api/academico/periodos` y sin distributivo de 2026-I (404 `GENERACION_DISTRIBUTIVO_NO_ENCONTRADO`). Si encuentra algo, no toca nada.
- **Los pasos**, en el orden de `deploy/equipo/poblar_demo.sh`:
  1. Las 10 cargas de prueba, subidas y confirmadas con `datos.demo`.
  2. La importación medida de los 1.000 docentes (§4).
  3. La política del periodo, con `vicerrectorado.demo`. El número de la versión sale de `GET /api/normativa/versiones`, sin leer la base.
  4. Una carrera para cada uno de los dos coordinadores, con `admin.demo`: las dos con más oferta.
  5. El distributivo de 2026-I, con `vicerrectorado.demo`.
- **Si algo tarda:** los pasos que dependen de un evento entre procesos se repiten hasta 60 s, como `hasta` en los scripts. `setupTimeout` es de 10 min.
- **Por qué:**
  - Una sola herramienta, sin `docker exec` a la base. La corrida a mano (FR-009) queda en un comando.
  - Las peticiones del `setup()` no llevan la etiqueta `scenario`, así que no entran en las metas del pico.
- **Alternativas:**
  - Un script de Bash aparte, como `poblar_demo.sh`: necesita leer la base para el número de la versión y duplica los pasos.
  - Reusar `poblar_demo.sh`: está hecho para la demo (`/opt/mdd`, Caddy y `secretos/claves-demo`) y no debe tocar otro sistema.
- **Orden en el cierre:** k6 corre **antes** que ZAP, sobre la base recién levantada. El escaneo de la API de ZAP manda peticiones con el token de `autor.prueba` y puede dejar datos que hagan fallar la comprobación de «vacío». ZAP no necesita una base vacía, y tener datos le da más superficie.

## 4. La importación de 1.000 docentes

- **Decisión:** `pruebas/k6/generar_docentes.py` escribe un archivo de 1.000 docentes ficticios en una carpeta temporal antes de la corrida. El archivo no se versiona.
- **Cómo arma cada fila:** copia una fila de `06_docentes.csv`, que ya pasa la validación, en ronda. Cambia solo cinco campos:
  - la identificación: `PASAPORTE` con `K6` y 4 dígitos, para no generar cédulas que podrían ser de personas reales (RNF-SEG-06);
  - los nombres, de una lista fija de nombres comunes;
  - el correo: `k6.NNNN@instituto-prueba.edu.ec`;
  - el teléfono: `0991` y 6 dígitos;
  - las asignaturas afines declaradas, que quedan como en la fila copiada.
- **Qué se mide:** la subida (`POST /api/cargas/plantillas/docentes/archivo`, que valida y devuelve la vista previa con su huella) más la confirmación (`…/archivo/confirmacion`, que aplica y responde `APLICADA`). Va a la métrica `importacion_docentes`, con la meta `max < 60000` ms. El archivo pesa unos 700 kB, lejos de los 5 MB del límite.
- **Por qué antes del pico:** el pico trabaja con los 1.047 docentes (47 de prueba y 1.000 importados), la escala de RNF-REN-01. Las sugerencias recorren los docentes activos, así que el pico se mide con el tamaño de institución de la ERS y no con 47. Esto precisa el escenario 2 de la historia 2 de la spec.
- **Alternativas:**
  - Un archivo versionado: unos 700 kB en el repositorio, y regenerarlo es trivial.
  - Cédulas válidas por módulo 10: podrían coincidir con personas reales.
  - Importar después del pico: el pico se mediría con 47 docentes.

## 5. Los usuarios simulados y su mezcla

Hay 50 usuarios en el tramo sostenido, en tres perfiles. Cada uno es un escenario `ramping-vus`: 1 min de subida, 5 min sostenidos y 30 s de bajada.

| Perfil | Usuarios | Cuentas | Lo que hace en cada vuelta | Pausa |
|---|---|---|---|---|
| Coordinador de carrera | 35 | `coordinacion.demo` (18) y `docente.coordinador.demo` (17), cada una con su carrera | Los parciales; la sugerencia de una asignatura-paralelo de su carrera, al azar; propone uno de los tres primeros candidatos (**la validación en línea**); los totales del docente propuesto | 5 a 10 s |
| Vicerrector y Responsable | 10 | `vicerrectorado.demo` (5) y `consolidacion.demo` (5) | El estado del periodo, el avance y la carga del tablero; las inconsistencias (el panel); el consolidado | 10 a 20 s |
| Talento Humano | 5 | `datos.demo` | El estado de las cargas y la lista de docentes | 10 a 20 s |

- **La sesión:** cada usuario inicia sesión en su primera vuelta (`POST /api/usuarios/sesion`, acción `inicio_sesion`) y guarda su token. El token dura 30 min y la corrida unos 7. Varias sesiones de una misma cuenta conviven: no hay sesión única (D-60).
- **Acciones etiquetadas:** cada petición lleva `accion` (`inicio_sesion`, `parciales`, `sugerencia`, `validacion`, `totales_docente`, `estado`, `avance`, `carga`, `inconsistencias`, `consolidado`, `estado_cargas`, `docentes`). El informe da el p95 de cada una.
- **Por qué esta mezcla:** al inicio del periodo trabajan sobre todo los coordinadores, y la validación en línea es su acción. El resto consulta.
  - Solo hay dos cuentas con el rol de Coordinador de carrera (`usuarios-demo.yaml`), así que los 35 se reparten en dos carreras. Varias propuestas a la vez sobre la misma asignatura-paralelo son parte del pico: la propuesta es un *upsert* por (versión, asignatura, paralelo).
  - «Mi distributivo» no entra: solo existe después de la publicación.
- **Alternativas:**
  - 50 coordinadores: no es el inicio de periodo de la ERS.
  - Iteraciones sin pausa: miden el rendimiento máximo, no 50 usuarios.

## 6. Qué es un error, las metas y el resultado

- **Error (aclaración 2):** una respuesta 5xx o un tiempo agotado (estado 0). Va a la métrica `errores` (Rate), con la meta `rate < 0.01` sobre las peticiones del pico.
  - Los 4xx esperados no son errores: el 409 de horas excedidas o del tope de clase, y el 200 con `guardada: false` y su advertencia.
  - `http.setResponseCallback` marca como esperados del 200 al 499, para que `http_req_failed` diga lo mismo.
- **Validación en línea:** `http_req_duration{accion:validacion}` con la meta `p(95) < 1000`.
- **Importación:** `importacion_docentes`, con la meta `max < 60000`.
- **Que el escenario hace lo que debe:** `checks` con la meta `rate > 0.99`. Cada acción comprueba su estado esperado (por ejemplo, 200 o 409 en la validación). Un 401 o un 403 en masa daría tiempos bajos y cero errores, y parecería cumplido. Este check lo marca como no cumplido.
- **Usuarios simultáneos:** `vus_max` y el máximo de `vus` en el informe. La meta es `≥ 50`, que se comprueba en `handleSummary`; k6 no tiene un umbral para eso.
- **Una meta no cumplida (aclaración 1):** k6 termina con 99. `medir.sh` lo traduce a un aviso (`::warning::`) y termina con 0. Cualquier otro código distinto de 0 (el 108 de un `abort` en la población, un fallo de Docker) hace fallar el paso. Aun así, el job `evidencia` corre con `if: always()` y publica lo que haya.
- **Alternativas:** dejar `http_req_failed` con su criterio por defecto (todo lo que no es 2xx o 3xx es error): contaría como errores los avisos de reglas, en contra de la aclaración 2.

## 7. Dos CPU para el sistema y el generador aparte

> **Corregido por D-136:** el equipo de despliegue es de 4 núcleos y 8 GiB (D-36), así que la medición usa 4 CPU; con 2 CPU queda como historia en evidencia.md. Con 4 vCPU en el runner, k6 comparte las CPU del sistema.

- **Decisión:** `medir.sh` pone los contenedores del perfil en las CPU 0 y 1 con `docker update --cpuset-cpus 0,1`, durante la corrida. Al terminar los devuelve a todas, con un `trap`, para que ZAP no corra limitado. El contenedor de k6 va en las demás CPU (`--cpuset-cpus 2-…`). Los límites de memoria de `compose.yaml` (R-19: 3 264 MiB en total) no cambian.
- **Por qué:**
  - Un `cpuset` común reparte 2 CPU entre todos los contenedores, como en la VM de 2 vCPU. `--cpus` es por contenedor y daría 2 a cada uno.
  - El runner `ubuntu-latest` tiene 4 vCPU. El equipo del autor, 12.
  - Si hay menos de 3 CPU, `medir.sh` termina con un mensaje.
- **Lo que no iguala:** el disco y la red son los del runner, y la memoria del equipo es más grande, aunque los contenedores tienen su límite. El informe dice la máquina (CPU, memoria y sistema) y los límites (aclaración 4).
- **Alternativas:**
  - `--cpus=2` en cada servicio de `compose.yaml`: no suma 2 en total y cambia el perfil de todos.
  - Una VM de 2 vCPU en el runner: mucho más lenta de preparar.

## 8. El informe

- **Decisión:** los archivos quedan en `k6/`, que el cierre sube con `zap/` en el artefacto `zap-k6`. El job `evidencia` lo mete en `informes.tgz`.
  - `k6/informe-k6.html`: el panel web exportado (gráficos en el tiempo, por acción).
  - `k6/informe-k6.md`: lo escribe `handleSummary`. Tiene:
    - una tabla de las cuatro metas, con el valor medido y «cumplida» o «no cumplida»;
    - una tabla por acción, con las peticiones, el p95 y la tasa de errores;
    - los usuarios simultáneos y el tiempo de la importación;
    - la máquina y los límites, que `medir.sh` pasa en `MAQUINA` y `LIMITES`.
  - `k6/resumen-k6.json`: el resumen crudo de k6.
- **En el cierre**, `informe-k6.md` también va a `$GITHUB_STEP_SUMMARY`, para leerlo en la página del run.
- **Por qué:** el HTML da el detalle, y el Markdown dice cumplido o no sin abrir nada (FR-005, FR-007). Sin dependencias remotas: no se importa `jslib.k6.io`, y la salida de texto la arma el propio script.
- **Secretos:** la clave entra por `-e MDD_USUARIOS_DEMO_CLAVE` (sin valor en la línea de órdenes) y no se escribe en ningún informe. Los tokens tampoco. El informe no tiene datos personales: los docentes del archivo son ficticios y no aparecen en él.

## 9. La decisión y las horas

- **D-135** registra:
  - el escenario único y su ubicación;
  - k6 en Docker y antes que ZAP;
  - la población en el `setup()`;
  - la importación de 1.000 docentes ficticios con pasaporte;
  - la mezcla de usuarios, la definición de error y las cuatro metas;
  - que una meta no cumplida no falla el cierre;
  - las 2 CPU para el sistema.
  
  No amplía el alcance: D-19 ya tiene «un escenario de k6» y D-27, «k6 al cerrar cada ola».
- **Horas:** la estimación del plan (`Estimacion_desarrollo_MDD.xlsx`, hoja 4) tiene 15 h para «Medición con k6 de un solo escenario (D-19)». Este plan estima 8 h:
  - el escenario y el generador, 4 h;
  - `medir.sh` y el workflow, 1,5 h;
  - las corridas locales y el cierre a mano, 1,5 h;
  - la decisión, la evidencia y los documentos, 1 h.
  
  No toma holgura.
