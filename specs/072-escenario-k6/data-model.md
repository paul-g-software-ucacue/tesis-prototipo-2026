# Data Model: El escenario de carga del cierre de ola

No hay tablas ni migraciones. Los «datos» de esta feature son la configuración del escenario y su resultado. Todo vive en `pruebas/k6/`, y el resultado en `k6/` en cada corrida.

## Escenario de carga (`pruebas/k6/escenario.js`)

| Campo | Valor | Origen |
|---|---|---|
| Periodo | `2026-I` | Los datos de prueba (`03_ciclos_academicos.csv`) |
| Perfiles | Coordinador (35), Vicerrector y Responsable (10), Talento Humano (5) | research §5 |
| Etapas de cada perfil | 1 min de subida, 5 min sostenidos y 30 s de bajada (`ramping-vus`) | research §5 |
| Pausas | Coordinador de 5 a 10 s; los demás, de 10 a 20 s, al azar | research §5 |
| `setupTimeout` | 10 min | research §3 |
| Espera de un evento | Hasta 60 s, cada 2 s | Como `hasta` en los scripts |

Variables de entorno (todas con valor por defecto, salvo la clave):

| Variable | Por defecto | Para qué |
|---|---|---|
| `URL_BASE` | `http://localhost:8080` | El API Gateway del perfil |
| `MDD_USUARIOS_DEMO_CLAVE` | — (obligatoria) | La clave ficticia de las cuentas `*.demo` (`.env.ejemplo`, o `.env` si existe) |
| `DOCENTES` | — (obligatoria) | La ruta, dentro del contenedor, del archivo de 1.000 docentes |
| `MAQUINA`, `LIMITES` | `desconocida` | Lo que el informe dice de la máquina y de los límites (research §7) |
| `SOSTENIDO` | `5m` | La duración del tramo sostenido. Solo se cambia para una prueba rápida, y el informe la dice |
| `META_VALIDACION_MS` | `1000` | El umbral de la validación. Solo se cambia para probar una meta no cumplida, y el informe lo dice |

Reglas:

- Si falta la clave o el archivo, el escenario aborta antes de tocar nada.
- Si el sistema no está vacío (hay periodos, o ya existe el distributivo de 2026-I), aborta sin tocar nada.
- Si un paso de la población falla, aborta y dice cuál fue y qué respondió el sistema (estado y código del catálogo, sin el cuerpo entero).

## Acción

Cada petición del pico lleva la etiqueta `accion`.

| Acción | Petición | Estados esperados | Perfil |
|---|---|---|---|
| `inicio_sesion` | `POST /api/usuarios/sesion` | 200 | Todos (una vez) |
| `parciales` | `GET /api/generacion/periodos/2026-I/parciales` | 200 | Coordinador |
| `sugerencia` | `GET …/oferta/{asignatura}/{paralelo}/sugerencia` | 200 | Coordinador |
| `validacion` | `PUT …/oferta/{asignatura}/{paralelo}/propuesta` | 200 (guardada o con advertencia) o 409 (una regla dura) | Coordinador |
| `totales_docente` | `GET …/docentes/{docente}/carga-horaria` | 200 | Coordinador |
| `estado` | `GET /api/dashboard/periodos/2026-I/estado` | 200 | Vicerrector y Responsable |
| `avance` | `GET /api/dashboard/periodos/2026-I/avance` | 200 | Vicerrector y Responsable |
| `carga` | `GET /api/dashboard/periodos/2026-I/carga` | 200 | Vicerrector y Responsable |
| `inconsistencias` | `GET /api/generacion/periodos/2026-I/inconsistencias` | 200 | Vicerrector y Responsable |
| `consolidado` | `GET /api/generacion/periodos/2026-I/consolidado` | 200 | Vicerrector y Responsable |
| `estado_cargas` | `GET /api/cargas/estado` | 200 | Talento Humano |
| `docentes` | `GET /api/docentes/docentes` | 200 | Talento Humano |

- **Error:** un estado 0 (tiempo agotado o conexión caída) o uno de 500 a 599 suma a `errores`.
- **Check:** el estado no está entre los esperados de la acción.
- **Totales del docente sin propuesta:** si la validación no guardó (409 o `guardada: false`), la vuelta no consulta los totales.

## Metas

| Meta | Métrica de k6 | Umbral | Requisito |
|---|---|---|---|
| La validación en línea | `http_req_duration{accion:validacion}` | `p(95) < 1000` | RNF-REN-01 |
| La importación | `importacion_docentes` (Trend, ms) | `max < 60000` | RNF-REN-01 |
| Los errores | `errores` (Rate, solo el pico) | `rate < 0.01` | Aclaración 2 |
| Los usuarios simultáneos | `vus_max` | `≥ 50`, comprobado en `handleSummary` | RNF-REN-02 |
| Que el escenario hace lo que debe | `checks` | `rate > 0.99` | research §6 |

Ningún umbral aborta la corrida (`abortOnFail: false`). Una meta no cumplida se ve en el informe y en el código 99 (research §6).

## Resultado de la medición (`k6/`)

| Archivo | Contenido |
|---|---|
| `informe-k6.html` | El panel web de k6, exportado al terminar |
| `informe-k6.md` | Las metas, con su valor y «cumplida» o «no cumplida»; por acción, las peticiones, el p95 y la tasa de errores; los usuarios simultáneos; el tiempo de la importación; la duración del tramo sostenido; la máquina y los límites; la versión de k6 y el commit |
| `resumen-k6.json` | El resumen de k6, sin cambios |
| `salida.txt` | La salida de k6, con los pasos de la población o el motivo de un abort |

Lo que el informe **no** tiene: la clave, los tokens y los nombres o identificaciones de docentes.

## Archivo de 1.000 docentes (temporal)

- **Formato:** el de `06_docentes.csv`, con las 26 columnas y su encabezado, en UTF-8.
- **Las filas:** 1.000. La fila *i* copia la fila `1 + (i mod 47)` de los datos de prueba.
- **Lo que cambia de la fila copiada:**

| Columna | Valor |
|---|---|
| `tipo_identificacion` | `PASAPORTE` |
| `numero_identificacion` | `K6` y 4 dígitos (`K60001` a `K61000`) |
| `primer_apellido`, `segundo_apellido`, `primer_nombre`, `segundo_nombre` | De listas fijas de nombres comunes, en combinación según *i* |
| `correo_institucional` | `k6.NNNN@instituto-prueba.edu.ec` |
| `telefono` | `0991` y 6 dígitos según *i* |

- **Lo demás** queda como en la fila copiada: la dedicación, las horas, la carrera base, los títulos y el estado `ACTIVO`.
- **Dónde vive:** se genera en cada corrida, en la carpeta temporal de `medir.sh`, y se borra al terminar.
