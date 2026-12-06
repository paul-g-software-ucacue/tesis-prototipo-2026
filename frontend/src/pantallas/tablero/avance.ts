// Las métricas del avance por carrera (D-133), calculadas con las carreras que dejan ver los
// filtros: los parciales por estado, los envíos en el tiempo, la puntualidad frente a la fecha
// límite del borrador, las devoluciones y las inconsistencias. Todo sale de lo que ya llegó: el
// recorrido y el avance.
import type {
  AvanceDelPeriodo,
  EventoDelRecorrido,
  ParcialDeCarrera,
  RecorridoDelPeriodo,
} from './consultas';
import { SERIES, type Tono } from './tonos';
import { diaDeEcuador, diasEntre } from './textos';

const BORRADOR = 'BORRADOR_CARRERA';

/** Una carrera, con su código y su nombre. */
export interface Carrera {
  codigo: string;
  nombre: string;
}

export type EstadoDelParcial = ParcialDeCarrera['estado'];

export const ESTADOS_DEL_PARCIAL: readonly {
  estado: EstadoDelParcial;
  nombre: string;
  /** El de una sola carrera. */
  deUna: string;
  color: string;
  tono: Tono;
}[] = [
  { estado: 'ENVIADO', nombre: 'Enviados', deUna: 'Enviado', color: SERIES.verde, tono: 'bien' },
  {
    estado: 'DEVUELTO',
    nombre: 'Devueltos',
    deUna: 'Devuelto',
    color: SERIES.ambar,
    tono: 'aviso',
  },
  {
    estado: 'EN_ELABORACION',
    nombre: 'En elaboración',
    deUna: 'En elaboración',
    color: SERIES.azul,
    tono: 'curso',
  },
];

/** El nombre de una carrera por su código; su código si no está en el recorrido. */
export function nombreDeCarrera(carreras: readonly Carrera[], codigo: string) {
  return carreras.find((una) => una.codigo === codigo)?.nombre ?? codigo;
}

export interface ParcialVisible {
  carrera: string;
  nombre: string;
  estado: EstadoDelParcial;
}

/** Los parciales de las carreras visibles, por nombre. */
export function parcialesVisibles(
  avance: AvanceDelPeriodo,
  visibles: readonly Carrera[],
): ParcialVisible[] {
  const codigos = new Set(visibles.map((una) => una.codigo));
  return (avance.parciales ?? [])
    .filter((parcial) => codigos.has(parcial.carrera))
    .map((parcial) => ({
      carrera: parcial.carrera,
      nombre: nombreDeCarrera(visibles, parcial.carrera),
      estado: parcial.estado,
    }))
    .sort((uno, otro) => uno.nombre.localeCompare(otro.nombre, 'es'));
}

function deLasVisibles(
  eventos: readonly EventoDelRecorrido[],
  tipo: EventoDelRecorrido['tipo'],
  visibles: readonly Carrera[],
) {
  const codigos = new Set(visibles.map((una) => una.codigo));
  return eventos
    .filter((evento) => evento.tipo === tipo && evento.carrera && codigos.has(evento.carrera))
    .sort((uno, otro) => Date.parse(uno.momento) - Date.parse(otro.momento));
}

/** La fecha límite del primer borrador, «AAAA-MM-DD»; vacía si no tiene plazo. */
export function fechaLimiteDelBorrador(recorrido: RecorridoDelPeriodo) {
  return recorrido.tramos?.find((tramo) => tramo.etapa === BORRADOR)?.plazo?.fechaLimite;
}

export interface DiaDeEnvios {
  dia: string;
  envios: number;
  acumulados: number;
}

/**
 * Los envíos de cada día, con los reenvíos después de una devolución, desde la llegada al primer
 * borrador hasta el último envío o el día de la consulta.
 */
export function enviosPorDia(
  recorrido: RecorridoDelPeriodo,
  visibles: readonly Carrera[],
): DiaDeEnvios[] {
  const envios = deLasVisibles(recorrido.eventos ?? [], 'ENVIO_PARCIAL', visibles);
  const llegada = recorrido.tramos?.find((tramo) => tramo.etapa === BORRADOR)?.llegada;
  if (!llegada || envios.length === 0) {
    return [];
  }
  const primero = diaDeEcuador(llegada);
  const ultimoEnvio = diaDeEcuador(envios.at(-1)?.momento ?? llegada);
  const hoy = diaDeEcuador(recorrido.consultadoEn);
  const borrador = recorrido.tramos?.find((tramo) => tramo.etapa === BORRADOR);
  const finDelBorrador = borrador?.salida ? diaDeEcuador(borrador.salida) : hoy;
  const ultimo = ultimoEnvio > finDelBorrador ? ultimoEnvio : finDelBorrador;
  const porDia = new Map<string, number>();
  for (const envio of envios) {
    const dia = diaDeEcuador(envio.momento);
    porDia.set(dia, (porDia.get(dia) ?? 0) + 1);
  }
  const dias: DiaDeEnvios[] = [];
  let acumulados = 0;
  for (let paso = 0; paso <= diasEntre(primero, ultimo); paso++) {
    const dia = new Date(Date.parse(`${primero}T00:00:00Z`) + paso * 86_400_000)
      .toISOString()
      .slice(0, 10);
    const envios = porDia.get(dia) ?? 0;
    acumulados += envios;
    dias.push({ dia, envios, acumulados });
  }
  return dias;
}

export interface RangoDePuntualidad {
  nombre: string;
  color: string;
  carreras: string[];
}

/**
 * Cuándo envió cada carrera su primer parcial frente a la fecha límite del borrador: las carreras
 * con parcial, o las visibles si los parciales no se pudieron cargar. Vacío si el borrador no tiene
 * plazo.
 */
export function puntualidad(
  recorrido: RecorridoDelPeriodo,
  visibles: readonly Carrera[],
): RangoDePuntualidad[] {
  const limite = fechaLimiteDelBorrador(recorrido);
  if (!limite) {
    return [];
  }
  const rangos: RangoDePuntualidad[] = [
    { nombre: '3 días o más antes', color: SERIES.verde, carreras: [] },
    { nombre: '1 a 2 días antes', color: SERIES.verde, carreras: [] },
    { nombre: 'El día límite', color: SERIES.azul, carreras: [] },
    { nombre: '1 a 2 días tarde', color: SERIES.ambar, carreras: [] },
    { nombre: '3 días o más tarde', color: SERIES.coral, carreras: [] },
    { nombre: 'Sin enviar', color: SERIES.gris, carreras: [] },
  ];
  const envios = deLasVisibles(recorrido.eventos ?? [], 'ENVIO_PARCIAL', visibles);
  for (const carrera of visibles) {
    const primero = envios.find((envio) => envio.carrera === carrera.codigo);
    const rango = primero ? rangoDe(diasEntre(limite, diaDeEcuador(primero.momento))) : 5;
    rangos[rango]?.carreras.push(carrera.nombre);
  }
  return rangos;
}

function rangoDe(diferencia: number) {
  if (diferencia <= -3) {
    return 0;
  }
  if (diferencia < 0) {
    return 1;
  }
  if (diferencia === 0) {
    return 2;
  }
  return diferencia <= 2 ? 3 : 4;
}

/** Las carreras que enviaron a tiempo y las que enviaron, de las visibles. */
export function enviosATiempo(rangos: readonly RangoDePuntualidad[]) {
  const cuantas = (desde: number, hasta: number) =>
    rangos.slice(desde, hasta).reduce((suma, rango) => suma + rango.carreras.length, 0);
  return { aTiempo: cuantas(0, 3), enviaron: cuantas(0, 5) };
}

export interface DevolucionesDeCarrera {
  carrera: string;
  nombre: string;
  observaciones: { momento: string; observacion: string | undefined; quien: string }[];
}

/** Las devoluciones de cada carrera visible, de la que tuvo más a la que tuvo menos. */
export function devolucionesPorCarrera(
  recorrido: RecorridoDelPeriodo,
  visibles: readonly Carrera[],
): DevolucionesDeCarrera[] {
  const porCarrera = new Map<string, DevolucionesDeCarrera>();
  for (const evento of deLasVisibles(recorrido.eventos ?? [], 'DEVOLUCION', visibles)) {
    const codigo = evento.carrera ?? '';
    const suya = porCarrera.get(codigo) ?? {
      carrera: codigo,
      nombre: nombreDeCarrera(visibles, codigo),
      observaciones: [],
    };
    suya.observaciones.push({
      momento: evento.momento,
      observacion: evento.observacion,
      quien: evento.nombre,
    });
    porCarrera.set(codigo, suya);
  }
  return [...porCarrera.values()].sort(
    (una, otra) =>
      otra.observaciones.length - una.observaciones.length ||
      una.nombre.localeCompare(otra.nombre, 'es'),
  );
}

export interface InconsistenciasVisibles {
  nombre: string;
  duras: number;
  blandas: number;
  justificadas: number;
}

/**
 * Las inconsistencias de las carreras visibles, en el orden de Generación. Las de «Sin carrera»
 * solo sin filtros: no son de ninguna carrera ni de ninguna unidad.
 */
export function inconsistenciasVisibles(
  avance: AvanceDelPeriodo,
  visibles: readonly Carrera[],
  sinFiltros: boolean,
): InconsistenciasVisibles[] {
  const codigos = new Set(visibles.map((una) => una.codigo));
  return (avance.inconsistencias?.carreras ?? [])
    .filter((una) => (una.carrera ? codigos.has(una.carrera) : sinFiltros))
    .map((una) => ({
      nombre: una.carrera ? nombreDeCarrera(visibles, una.carrera) : 'Sin carrera',
      duras: una.duras,
      blandas: una.blandas,
      justificadas: una.justificadas,
    }));
}

/** La suma de las inconsistencias visibles. */
export function totalDeInconsistencias(filas: readonly InconsistenciasVisibles[]) {
  return filas.reduce(
    (suma, una) => ({
      duras: suma.duras + una.duras,
      blandas: suma.blandas + una.blandas,
      justificadas: suma.justificadas + una.justificadas,
    }),
    { duras: 0, blandas: 0, justificadas: 0 },
  );
}
