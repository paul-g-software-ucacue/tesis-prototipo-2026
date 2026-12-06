// El escenario de carga del cierre de ola (D-135; specs/072-escenario-k6).
//
// Sobre el perfil consolidado recién levantado y vacío: setup() lo puebla por la API con los datos de
// prueba ficticios y mide la importación de 1.000 docentes ficticios (RNF-REN-01); después, 50
// usuarios simulan el pico de inicio de periodo (RNF-REN-02), con el sistema en las 4 CPU del equipo
// de despliegue (D-36, D-136): 35 Coordinadores de carrera (la
// validación en línea de una propuesta, RNF-REN-01), 10 autoridades y 5 de Talento Humano. Un error
// es un 5xx o un tiempo agotado; un 4xx esperado (un 409 de regla dura) no lo es. Una meta no
// cumplida no aborta: k6 termina con 99 y el informe lo dice (k6/informe-k6.md).
//
// Se corre con pruebas/k6/medir.sh, que pasa las variables (data-model.md) y limita las CPU. La clave
// y los tokens no se imprimen ni van al informe.

import http from 'k6/http';
import exec from 'k6/execution';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

const URL_BASE = __ENV.URL_BASE || 'http://localhost:8080';
const CLAVE = __ENV.MDD_USUARIOS_DEMO_CLAVE;
const SOSTENIDO = __ENV.SOSTENIDO || '5m';
const META_VALIDACION_MS = Number(__ENV.META_VALIDACION_MS || 1000);
const CPUS_SISTEMA = __ENV.CPUS_SISTEMA || '4';
const PERIODO = '2026-I';
const ESPERA_S = 60;
const DATOS = '../../backend/servicios/cargas/src/test/resources/cargas/datos-de-prueba';
const CARGAS = [
  'estructura_organica', 'carreras', 'ciclos_academicos', 'asignaturas_malla', 'oferta_periodo',
  'docentes', 'politica_carga_horaria', 'cargos_autoridades', 'proyectos_practicas', 'matriculados_carrera',
];
const ACCIONES = [
  'inicio_sesion', 'parciales', 'sugerencia', 'validacion', 'totales_docente', 'estado', 'avance', 'carga',
  'inconsistencias', 'consolidado', 'estado_cargas', 'docentes',
];
const USUARIOS = { coordinadores: 35, autoridades: 10, talento_humano: 5 };

if (!CLAVE) throw new Error('Falta MDD_USUARIOS_DEMO_CLAVE.');
if (!__ENV.DOCENTES) throw new Error('Falta DOCENTES, la ruta del archivo de docentes ficticios.');

// Al cargar el script: los archivos de las 10 cargas y el de los docentes ficticios.
const ARCHIVOS = CARGAS.map((codigo, i) => {
  const nombre = `${String(i + 1).padStart(2, '0')}_${codigo}.csv`;
  return { codigo, nombre, contenido: open(`${DATOS}/${nombre}`, 'b') };
});
const DOCENTES_FICTICIOS = open(__ENV.DOCENTES, 'b');
const POLITICA = open(`${DATOS}/07_politica_carga_horaria.csv`).split('\n')[1].split(',')[0].trim();
const CANTIDAD_FICTICIOS = open(__ENV.DOCENTES).trim().split('\n').length - 1;

const errores = new Rate('errores');
const importacion = new Trend('importacion_docentes', true);

const etapas = (usuarios) => ({
  executor: 'ramping-vus',
  startVUs: 0,
  stages: [
    { duration: '1m', target: usuarios },
    { duration: SOSTENIDO, target: usuarios },
    { duration: '30s', target: 0 },
  ],
  gracefulRampDown: '30s',
});

// Umbrales neutros por acción: k6 solo calcula una submétrica si tiene un umbral.
const porAccion = {};
for (const accion of ACCIONES) {
  porAccion[`http_req_duration{accion:${accion}}`] = ['max>=0'];
  porAccion[`errores{accion:${accion}}`] = ['rate>=0'];
}

export const options = {
  setupTimeout: '10m',
  scenarios: {
    coordinadores: { ...etapas(USUARIOS.coordinadores), exec: 'coordinador' },
    autoridades: { ...etapas(USUARIOS.autoridades), exec: 'autoridad' },
    talento_humano: { ...etapas(USUARIOS.talento_humano), exec: 'talentoHumano' },
  },
  thresholds: {
    ...porAccion,
    'http_req_duration{accion:validacion}': [`p(95)<${META_VALIDACION_MS}`],
    importacion_docentes: ['max<60000'],
    errores: ['rate<0.01'],
    checks: ['rate>0.99'],
  },
  summaryTrendStats: ['avg', 'med', 'p(95)', 'max', 'count'],
};

// Los avisos de reglas (4xx) son respuestas esperadas: http_req_failed cuenta solo 5xx y tiempos agotados.
http.setResponseCallback(http.expectedStatuses({ min: 200, max: 499 }));

// --- Peticiones -----------------------------------------------------------------------------------

function cabeceras(token, json = true) {
  const h = { Authorization: `Bearer ${token}` };
  if (json) h['Content-Type'] = 'application/json';
  return h;
}

function cuerpoDe(respuesta) {
  try {
    return respuesta.json();
  } catch (_) {
    return null;
  }
}

function codigoDe(respuesta) {
  const cuerpo = cuerpoDe(respuesta);
  return cuerpo && cuerpo.codigo ? ` ${cuerpo.codigo}` : '';
}

// Una petición del pico: etiqueta la acción, comprueba el estado esperado y cuenta los errores.
function pedir(metodo, ruta, cuerpo, token, accion, esperados = [200]) {
  const parametros = { headers: cabeceras(token), tags: { accion } };
  const respuesta = http.request(metodo, `${URL_BASE}${ruta}`, cuerpo === null ? null : JSON.stringify(cuerpo), parametros);
  check(respuesta, { [`${accion}: ${esperados.join(' o ')}`]: (r) => esperados.includes(r.status) }, { accion });
  errores.add(respuesta.status === 0 || respuesta.status >= 500, { accion });
  return respuesta;
}

function iniciarSesion(usuario, accion) {
  const parametros = { headers: { 'Content-Type': 'application/json' }, tags: { accion: accion || 'poblacion' } };
  const respuesta = http.post(`${URL_BASE}/api/usuarios/sesion`, JSON.stringify({ usuario, clave: CLAVE }), parametros);
  if (accion) {
    check(respuesta, { 'inicio_sesion: 200': (r) => r.status === 200 }, { accion });
    errores.add(respuesta.status === 0 || respuesta.status >= 500, { accion });
  }
  const cuerpo = respuesta.status === 200 ? cuerpoDe(respuesta) : null;
  return cuerpo && cuerpo.token ? cuerpo.token : null;
}

// --- La población (setup) ---------------------------------------------------------------------------

function abortar(paso, descripcion, respuesta) {
  const detalle = respuesta ? ` (${respuesta.status}${codigoDe(respuesta)})` : '';
  exec.test.abort(`Paso ${paso}: ${descripcion}${detalle}.`);
}

function sesionDe(paso, usuario) {
  const token = iniciarSesion(usuario);
  if (!token) abortar(paso, `${usuario} no inicia sesión`);
  return token;
}

function api(metodo, ruta, cuerpo, token) {
  return http.request(metodo, `${URL_BASE}${ruta}`, cuerpo === null ? null : JSON.stringify(cuerpo), {
    headers: cabeceras(token),
    tags: { accion: 'poblacion' },
  });
}

// Repite hasta que la condición se cumpla o pasen ESPERA_S segundos: algunos pasos dependen de un
// evento que otro proceso todavía no recibe. Devuelve la última respuesta.
function hasta(condicion, pedirla) {
  const limite = Date.now() + ESPERA_S * 1000;
  let respuesta = pedirla();
  while (!condicion(respuesta) && Date.now() < limite) {
    sleep(2);
    respuesta = pedirla();
  }
  return respuesta;
}

// Sube y confirma un archivo de carga; devuelve los milisegundos de las dos peticiones.
function subirYConfirmar(paso, codigo, nombre, contenido, token) {
  const ruta = `${URL_BASE}/api/cargas/plantillas/${codigo}/archivo`;
  const parametros = { headers: cabeceras(token, false), tags: { accion: 'poblacion' }, timeout: '120s' };
  const previa = http.post(ruta, { archivo: http.file(contenido, nombre, 'text/csv') }, parametros);
  const vista = cuerpoDe(previa);
  const huella = vista && vista.vistaPrevia ? vista.vistaPrevia.huella : null;
  if (previa.status !== 200 || !vista || vista.errores !== 0 || !huella) {
    abortar(paso, `${codigo}: la vista previa falló${vista && vista.errores ? ` con ${vista.errores} errores` : ''}`, previa);
  }
  const confirmacion = http.post(
    `${ruta}/confirmacion`,
    { archivo: http.file(contenido, nombre, 'text/csv'), huella },
    parametros,
  );
  const resultado = cuerpoDe(confirmacion);
  if (confirmacion.status !== 200 || !resultado || resultado.resultado !== 'APLICADA') {
    abortar(paso, `${codigo}: la confirmación falló`, confirmacion);
  }
  return previa.timings.duration + confirmacion.timings.duration;
}

export function setup() {
  const inicio = Date.now();

  // 0. El sistema está vacío: sin periodos ni distributivo de 2026-I. Si no, no se toca nada.
  let vicerrectorado = sesionDe(0, 'vicerrectorado.demo');
  const periodos = api('GET', '/api/academico/periodos', null, vicerrectorado);
  if (periodos.status !== 200 || (cuerpoDe(periodos) || []).length !== 0) {
    abortar(0, 'el sistema no está vacío: ya tiene periodos académicos', periodos);
  }
  const distributivo = api('GET', `/api/generacion/periodos/${PERIODO}/distributivo`, null, vicerrectorado);
  if (distributivo.status !== 404) abortar(0, `el sistema no está vacío: ${PERIODO} ya tiene distributivo`, distributivo);
  console.log('Paso 0. El sistema está vacío.');

  // 1. Las 10 cargas de prueba, con datos.demo.
  const datos = sesionDe(1, 'datos.demo');
  for (const archivo of ARCHIVOS) subirYConfirmar(1, archivo.codigo, archivo.nombre, archivo.contenido, datos);
  console.log('Paso 1. Las 10 cargas de prueba, subidas y confirmadas.');

  // 2. La importación medida de los docentes ficticios (RNF-REN-01: menos de 60 s).
  const duracion = subirYConfirmar(2, 'docentes', 'docentes_ficticios.csv', DOCENTES_FICTICIOS, datos);
  importacion.add(duracion);
  console.log(`Paso 2. ${CANTIDAD_FICTICIOS} docentes ficticios importados en ${(duracion / 1000).toFixed(1)} s.`);

  // 3. La política del periodo, con vicerrectorado.demo.
  vicerrectorado = sesionDe(3, 'vicerrectorado.demo');
  const versiones = hasta(
    (r) => r.status === 200 && (cuerpoDe(r) || []).some((v) => v.codigo === POLITICA),
    () => api('GET', '/api/normativa/versiones', null, vicerrectorado),
  );
  const version = (cuerpoDe(versiones) || []).find((v) => v.codigo === POLITICA);
  if (!version) abortar(3, `la versión ${POLITICA} no aparece en Normativa`, versiones);
  const normativa = hasta(
    (r) => r.status === 200,
    () => api('PUT', `/api/academico/periodos/${PERIODO}/normativa`, { version: version.numero }, vicerrectorado),
  );
  if (normativa.status !== 200) abortar(3, `no se pudo asignar ${POLITICA} a ${PERIODO}`, normativa);
  const preparacion = hasta(
    (r) => r.status === 200 && (cuerpoDe(r) || {}).listo === true,
    () => api('GET', `/api/cargas/preparacion?periodo=${PERIODO}`, null, vicerrectorado),
  );
  if ((cuerpoDe(preparacion) || {}).listo !== true) abortar(3, `${PERIODO} no queda listo`, preparacion);
  console.log(`Paso 3. La política ${POLITICA} rige ${PERIODO}.`);

  // 4. Las dos carreras con más oferta, una para cada coordinador, con admin.demo.
  const oferta = api('GET', `/api/academico/periodos/${PERIODO}/oferta`, null, vicerrectorado);
  const paralelos = ((cuerpoDe(oferta) || {}).asignaturasParalelo || []).filter((p) => p.estado === 'OFERTADA');
  const porCarrera = {};
  for (const p of paralelos) (porCarrera[p.carrera] = porCarrera[p.carrera] || []).push({ asignatura: p.asignatura, paralelo: p.paralelo });
  const carreras = Object.keys(porCarrera).sort((a, b) => porCarrera[b].length - porCarrera[a].length || a.localeCompare(b)).slice(0, 2);
  if (carreras.length < 2) abortar(4, `la oferta de ${PERIODO} no tiene dos carreras`, oferta);
  const admin = sesionDe(4, 'admin.demo');
  const coordinadores = [
    { usuario: 'coordinacion.demo', carrera: carreras[0], paralelos: porCarrera[carreras[0]] },
    { usuario: 'docente.coordinador.demo', carrera: carreras[1], paralelos: porCarrera[carreras[1]] },
  ];
  for (const c of coordinadores) {
    const r = hasta(
      (x) => x.status === 200,
      () => api('PUT', `/api/roles/usuarios/${c.usuario}/carrera`, { carrera: c.carrera }, admin),
    );
    if (r.status !== 200) abortar(4, `${c.usuario} no recibe la carrera ${c.carrera}`, r);
  }
  console.log(`Paso 4. Coordinan ${carreras[0]} (${coordinadores[0].paralelos.length} paralelos) y ${carreras[1]} (${coordinadores[1].paralelos.length}).`);

  // 5. El distributivo del periodo, con vicerrectorado.demo.
  const creado = hasta(
    (r) => r.status === 201,
    () => api('POST', `/api/generacion/periodos/${PERIODO}/distributivo`, null, vicerrectorado),
  );
  if (creado.status !== 201) abortar(5, `no se pudo crear el distributivo de ${PERIODO}`, creado);
  console.log(`Paso 5. El distributivo de ${PERIODO}. Población lista en ${Math.round((Date.now() - inicio) / 1000)} s.`);

  return { coordinadores, poblacionS: Math.round((Date.now() - inicio) / 1000) };
}

// --- Los usuarios del pico ----------------------------------------------------------------------------

let token = null;

function pausa(desde, hasta_) {
  sleep(desde + Math.random() * (hasta_ - desde));
}

function alAzar(lista) {
  return lista[Math.floor(Math.random() * lista.length)];
}

function sesion(usuario) {
  if (!token) token = iniciarSesion(usuario, 'inicio_sesion');
  return token;
}

// 35 Coordinadores: 18 con coordinacion.demo y 17 con docente.coordinador.demo, cada uno en su carrera.
export function coordinador(datos) {
  const yo = datos.coordinadores[exec.vu.idInTest % 2];
  if (!sesion(yo.usuario)) return pausa(5, 10);
  const base = `/api/generacion/periodos/${PERIODO}`;
  pedir('GET', `${base}/parciales`, null, token, 'parciales');
  const { asignatura, paralelo } = alAzar(yo.paralelos);
  const sugerencia = cuerpoDe(pedir('GET', `${base}/oferta/${asignatura}/${paralelo}/sugerencia`, null, token, 'sugerencia'));
  const candidatos = (sugerencia && sugerencia.candidatos) || [];
  if (candidatos.length > 0) {
    const docente = alAzar(candidatos.slice(0, 3)).identificacion;
    const propuesta = pedir('PUT', `${base}/oferta/${asignatura}/${paralelo}/propuesta`, { docente }, token, 'validacion', [200, 409]);
    if (propuesta.status === 200 && (cuerpoDe(propuesta) || {}).guardada === true) {
      pedir('GET', `${base}/docentes/${docente}/carga-horaria`, null, token, 'totales_docente');
    }
  }
  pausa(5, 10);
}

// 10 autoridades: 5 con vicerrectorado.demo y 5 con consolidacion.demo.
export function autoridad() {
  const usuario = exec.vu.idInTest % 2 === 0 ? 'vicerrectorado.demo' : 'consolidacion.demo';
  if (!sesion(usuario)) return pausa(10, 20);
  pedir('GET', `/api/dashboard/periodos/${PERIODO}/estado`, null, token, 'estado');
  pedir('GET', `/api/dashboard/periodos/${PERIODO}/avance`, null, token, 'avance');
  pedir('GET', `/api/dashboard/periodos/${PERIODO}/carga`, null, token, 'carga');
  pedir('GET', `/api/generacion/periodos/${PERIODO}/inconsistencias`, null, token, 'inconsistencias');
  pedir('GET', `/api/generacion/periodos/${PERIODO}/consolidado`, null, token, 'consolidado');
  pausa(10, 20);
}

// 5 de Talento Humano, con datos.demo.
export function talentoHumano() {
  if (!sesion('datos.demo')) return pausa(10, 20);
  pedir('GET', '/api/cargas/estado', null, token, 'estado_cargas');
  pedir('GET', '/api/docentes/docentes', null, token, 'docentes');
  pausa(10, 20);
}

// --- El informe -------------------------------------------------------------------------------------

function valor(data, metrica, estadistica) {
  const m = data.metrics[metrica];
  return m && m.values && m.values[estadistica] !== undefined ? m.values[estadistica] : null;
}

// Sin muestras (por ejemplo, si la población abortó) no hay meta cumplida ni no cumplida: «sin datos».
function cumplida(data, metrica) {
  const m = data.metrics[metrica];
  if (!m || !m.thresholds || !m.values) return null;
  const muestras = m.values.count ?? (m.values.passes ?? 0) + (m.values.fails ?? 0);
  if (!muestras) return null;
  return Object.values(m.thresholds).every((t) => t.ok);
}

const ms = (x) => (x === null || x === undefined ? '—' : `${Math.round(x)} ms`);
const pct = (x) => (x === null ? '—' : `${(x * 100).toFixed(2)} %`);
const estado = (ok) => (ok === null ? 'sin datos' : ok ? 'cumplida' : 'no cumplida');

export function handleSummary(data) {
  const usuarios = valor(data, 'vus', 'max');
  const validacion = valor(data, 'http_req_duration{accion:validacion}', 'p(95)');
  const importada = valor(data, 'importacion_docentes', 'max');
  const midio = (valor(data, 'iterations', 'count') ?? 0) > 0;
  const metas = [
    ['Validación en línea, p95 (RNF-REN-01)', `< ${META_VALIDACION_MS} ms`, ms(validacion), cumplida(data, 'http_req_duration{accion:validacion}')],
    [`Importación de ${CANTIDAD_FICTICIOS} docentes (RNF-REN-01)`, '< 60000 ms', ms(importada), cumplida(data, 'importacion_docentes')],
    ['Usuarios simultáneos (RNF-REN-02)', '≥ 50', usuarios === null ? '—' : String(usuarios), !midio || usuarios === null ? null : usuarios >= 50],
    ['Errores: 5xx o tiempo agotado (D-135)', '< 1 %', pct(valor(data, 'errores', 'rate')), cumplida(data, 'errores')],
    ['Checks: el escenario hace lo que debe (D-135)', '> 99 %', pct(valor(data, 'checks', 'rate')), cumplida(data, 'checks')],
  ];
  const lineas = [
    '# Escenario de carga del cierre de ola (D-135)',
    '',
    `- **Fecha:** ${new Date().toISOString()}`,
    `- **Sistema:** ${URL_BASE}, periodo ${PERIODO}, ${47 + CANTIDAD_FICTICIOS} docentes (47 de prueba y ${CANTIDAD_FICTICIOS} ficticios)`,
    `- **Usuarios:** ${USUARIOS.coordinadores} Coordinadores, ${USUARIOS.autoridades} autoridades y ${USUARIOS.talento_humano} de Talento Humano; 1 min de subida, ${SOSTENIDO} sostenidos y 30 s de bajada`,
    `- **Máquina:** ${__ENV.MAQUINA || 'desconocida'}`,
    `- **Límites:** ${__ENV.LIMITES || 'desconocidos'}`,
  ];
  if (!midio) {
    lineas.push('', '> **No se midió:** la población no terminó (ver el paso que falló en `k6/salida.txt`). Ninguna meta tiene datos.');
  }
  if (SOSTENIDO !== '5m' || META_VALIDACION_MS !== 1000 || CPUS_SISTEMA !== '4') {
    lineas.push('', `> **Corrida de prueba, no vale como evidencia:** tramo sostenido de ${SOSTENIDO}, meta de validación de ${META_VALIDACION_MS} ms y ${CPUS_SISTEMA} CPU para el sistema.`);
  }
  lineas.push('', '## Metas', '', '| Meta | Umbral | Medido | Resultado |', '|---|---|---|---|');
  for (const [meta, umbral, medido, ok] of metas) lineas.push(`| ${meta} | ${umbral} | ${ok === null ? "—" : medido} | ${estado(ok)} |`);
  lineas.push('', '## Por acción', '', '| Acción | Peticiones | Mediana | p95 | Máximo | Errores |', '|---|---|---|---|---|---|');
  for (const accion of ACCIONES) {
    const metrica = `http_req_duration{accion:${accion}}`;
    const cuantas = valor(data, metrica, 'count');
    if (!cuantas) continue;
    lineas.push(`| ${accion} | ${cuantas} | ${ms(valor(data, metrica, 'med'))} | ${ms(valor(data, metrica, 'p(95)'))} | ${ms(valor(data, metrica, 'max'))} | ${pct(valor(data, `errores{accion:${accion}}`, 'rate'))} |`);
  }
  lineas.push('', `Peticiones del pico: ${(valor(data, 'errores', 'passes') ?? 0) + (valor(data, 'errores', 'fails') ?? 0)}; iteraciones: ${valor(data, 'iterations', 'count') ?? '—'}.`, '');
  const markdown = lineas.join('\n');
  return {
    stdout: `${markdown}\n`,
    'k6/informe-k6.md': markdown,
    'k6/resumen-k6.json': JSON.stringify(data, null, 2),
  };
}
