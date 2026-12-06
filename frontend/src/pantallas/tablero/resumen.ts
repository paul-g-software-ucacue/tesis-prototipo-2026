// Lo que el tablero resume del recorrido (D-132): en qué etapa está y cuánto avanzó, los días de
// cada etapa frente a su plazo, cómo van las firmas y cuánto lleva el proceso.
import type { FirmasDeVersion, RecorridoDelPeriodo, TramoDelRecorrido } from './consultas';
import type { Tono } from './tonos';
import { dias, diasDelTramo, situacion } from './textos';

export type EstadoDeEtapa = 'HECHA' | 'EN_CURSO' | 'PENDIENTE';

export interface ResumenDeEtapa {
  etapa: string;
  nombre: string;
  plazoDias: number | undefined;
  estado: EstadoDeEtapa;
  /** Los días que estuvo o lleva, sumando sus tramos. */
  dias: number;
  /** «A tiempo», «Vencida por 2 días», «Vence el 10/12»; vacío si nunca estuvo. */
  situacion: string | undefined;
  tono: Tono;
}

function tonoDelTramo(tramo: TramoDelRecorrido | undefined, estado: EstadoDeEtapa): Tono {
  if (estado === 'PENDIENTE' || !tramo) {
    return 'neutro';
  }
  if (tramo.plazo?.estado === 'VENCIDO') {
    return 'mal';
  }
  if (estado === 'EN_CURSO') {
    return tramo.plazo?.estado === 'VENCE_HOY' ? 'aviso' : 'curso';
  }
  return 'bien';
}

/** Las etapas activas, en orden, con lo que se sabe de cada una. */
export function resumenDeEtapas(recorrido: RecorridoDelPeriodo): ResumenDeEtapa[] {
  const etapas = recorrido.etapas ?? [];
  const tramos = recorrido.tramos ?? [];
  const actual = tramos.at(-1)?.etapa;
  const posicion = etapas.findIndex((una) => una.etapa === actual);
  return etapas.map((una, indice) => {
    const suyos = tramos.filter((tramo) => tramo.etapa === una.etapa);
    const ultimo = suyos.at(-1);
    let estado: EstadoDeEtapa = 'PENDIENTE';
    if (indice < posicion) {
      estado = 'HECHA';
    } else if (indice === posicion) {
      estado = 'EN_CURSO';
    }
    return {
      etapa: una.etapa,
      nombre: una.nombre,
      plazoDias: una.plazoDias,
      estado,
      dias: suyos.reduce((suma, tramo) => suma + diasDelTramo(tramo, recorrido.consultadoEn), 0),
      situacion: ultimo && estado !== 'PENDIENTE' ? situacion(ultimo) : undefined,
      tono: tonoDelTramo(ultimo, estado),
    };
  });
}

/** El avance: cuántas etapas pasó de las activas; la última, si llegó, cuenta como hecha. */
export function avance(etapas: readonly ResumenDeEtapa[]) {
  const total = etapas.length;
  const posicion = etapas.findIndex((una) => una.estado === 'EN_CURSO');
  if (total === 0 || posicion < 0) {
    return { porcentaje: 0, actual: 0, total };
  }
  const hechas = posicion === total - 1 ? total : posicion;
  return { porcentaje: Math.round((hechas / total) * 100), actual: posicion + 1, total };
}

/** El texto de los días frente al plazo: «2 de 10 días», «Plazo de 3 días», «Sin plazo». */
export function diasFrenteAlPlazo(etapa: ResumenDeEtapa) {
  if (etapa.estado === 'PENDIENTE') {
    return etapa.plazoDias ? `Plazo de ${dias(etapa.plazoDias)}` : 'Sin plazo';
  }
  return etapa.plazoDias ? `${String(etapa.dias)} de ${dias(etapa.plazoDias)}` : dias(etapa.dias);
}

/** Cuánto del plazo usó, de 0 a 100; una etapa hecha sin plazo, completa. */
export function usoDelPlazo(etapa: ResumenDeEtapa) {
  if (etapa.estado === 'PENDIENTE') {
    return 0;
  }
  if (!etapa.plazoDias) {
    return etapa.estado === 'HECHA' ? 100 : 0;
  }
  return Math.min(100, Math.round((etapa.dias / etapa.plazoDias) * 100));
}

/** Las firmas de la versión más reciente que no está anulada, o de la más reciente. */
export function firmasVigentes(firmas: readonly FirmasDeVersion[]) {
  const porVersion = [...firmas].sort((una, otra) => otra.version - una.version);
  return porVersion.find((una) => !una.anulada) ?? porVersion[0];
}

/** Los días desde que se creó el distributivo, y cuántos tramos vencieron su plazo. */
export function tiempoDelProceso(recorrido: RecorridoDelPeriodo) {
  const tramos = recorrido.tramos ?? [];
  const primero = tramos[0];
  return {
    dias: primero ? diasDelTramo({ ...primero, salida: undefined }, recorrido.consultadoEn) : 0,
    vencidos: tramos.filter((tramo) => tramo.plazo?.estado === 'VENCIDO').length,
  };
}
