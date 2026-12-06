// Cómo se dicen las fechas, los días y los plazos del tablero, en la hora de Ecuador.
import type { EventoDelRecorrido, PasoDeFirma, TramoDelRecorrido } from './consultas';

const ZONA = 'America/Guayaquil';
// Día y mes con dos cifras, «05/12», armados a mano: es-EC no siempre rellena el día.
const PARTES = new Intl.DateTimeFormat('en-US', {
  day: 'numeric',
  month: 'numeric',
  timeZone: ZONA,
});
// La fecha límite es un día sin hora: en UTC, para que la zona del navegador no la corra.
const PARTES_UTC = new Intl.DateTimeFormat('en-US', {
  day: 'numeric',
  month: 'numeric',
  timeZone: 'UTC',
});
const HORA = new Intl.DateTimeFormat('es-EC', {
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
  timeZone: ZONA,
});
const FECHA = new Intl.DateTimeFormat('en-CA', { timeZone: ZONA });
const UN_DIA = 86_400_000;

function dosCifras(formato: Intl.DateTimeFormat, fecha: Date) {
  const partes = formato.formatToParts(fecha);
  const parte = (tipo: 'day' | 'month') =>
    (partes.find((una) => una.type === tipo)?.value ?? '').padStart(2, '0');
  return `${parte('day')}/${parte('month')}`;
}

/** El día de un instante en la hora de Ecuador, «2026-12-05». */
export function diaDeEcuador(instante: string) {
  return FECHA.format(new Date(instante));
}

/** Los días de calendario de un día «AAAA-MM-DD» a otro. */
export function diasEntre(desde: string, hasta: string) {
  return Math.round((Date.parse(`${hasta}T00:00:00Z`) - Date.parse(`${desde}T00:00:00Z`)) / UN_DIA);
}

/** «60 %», redondeado; sin total, «0 %». */
export function porcentaje(parte: number, total: number) {
  return `${String(total > 0 ? Math.round((parte * 100) / total) : 0)} %`;
}

export function diaYMes(instante: string) {
  return dosCifras(PARTES, new Date(instante));
}

export function hora(instante: string) {
  return HORA.format(new Date(instante));
}

export function momento(instante: string) {
  return `${diaYMes(instante)} ${hora(instante)}`;
}

/** La fecha límite es un día sin hora: en UTC, para que la zona del navegador no la corra. */
export function limite(fecha: string) {
  return dosCifras(PARTES_UTC, new Date(`${fecha}T00:00:00Z`));
}

/** «1 día», «3 días». */
export function dias(numero: number) {
  return `${String(numero)} ${numero === 1 ? 'día' : 'días'}`;
}

/** Los días de calendario, en la hora de Ecuador, entre la llegada y la salida, o hasta ahora. */
export function diasDelTramo(tramo: TramoDelRecorrido, consultadoEn: string) {
  const desde = Date.parse(`${FECHA.format(new Date(tramo.llegada))}T00:00:00Z`);
  const hasta = Date.parse(`${FECHA.format(new Date(tramo.salida ?? consultadoEn))}T00:00:00Z`);
  return Math.max(0, Math.round((hasta - desde) / UN_DIA));
}

/** El plazo dicho con texto, no solo con color (FR-009). */
export function situacion(tramo: TramoDelRecorrido) {
  const plazo = tramo.plazo;
  if (!plazo) {
    return undefined;
  }
  if (plazo.estado === 'VENCIDO') {
    return `Vencida por ${dias(plazo.diasVencidos)}`;
  }
  if (tramo.salida) {
    return 'A tiempo';
  }
  return plazo.estado === 'VENCE_HOY' ? 'Vence hoy' : `Vence el ${limite(plazo.fechaLimite)}`;
}

/** «Borrador · versión 1 · del 03/12 al 04/12 · 1 día · A tiempo». */
export function textoDelTramo(tramo: TramoDelRecorrido, consultadoEn: string) {
  const partes = [tramo.nombreDeEtapa, `versión ${String(tramo.version)}`];
  if (tramo.salida) {
    partes.push(`del ${diaYMes(tramo.llegada)} al ${diaYMes(tramo.salida)}`);
    partes.push(dias(diasDelTramo(tramo, consultadoEn)));
  } else {
    partes.push(`desde el ${diaYMes(tramo.llegada)}`, 'en curso');
  }
  const plazo = situacion(tramo);
  if (plazo) {
    partes.push(plazo);
  }
  return partes.join(' · ');
}

const VERBO: Record<EventoDelRecorrido['tipo'], string> = {
  ENVIO_PARCIAL: 'Enviado',
  PASO_DE_ETAPA: 'Avanzado',
  DEVOLUCION: 'Devuelto',
  RECHAZO_EN_FIRMA: 'Rechazado en firma',
  VERSION_NUEVA: 'Versión nueva',
  REFORMA: 'Reforma iniciada',
  DEVOLUCION_DE_REVISION: 'Devuelto desde la revisión',
};

/** «Enviado por Nombre (Coordinador de carrera) el 02/12 10:00: «observación»». */
export function textoDelEvento(evento: EventoDelRecorrido, nombreDelRol: (rol: string) => string) {
  const quien = evento.rol ? `${evento.nombre} (${nombreDelRol(evento.rol)})` : evento.nombre;
  const base = `${VERBO[evento.tipo]} por ${quien} el ${momento(evento.momento)}`;
  return evento.observacion ? `${base}: «${evento.observacion}»` : base;
}

const ESTADO_DEL_PASO: Record<PasoDeFirma['estado'], string> = {
  FIRMADO: 'Firmado',
  EN_TURNO: 'En turno',
  PENDIENTE: 'Pendiente',
  RECHAZADO: 'Rechazado',
};

/** «F1 · Elaborado por · Nombre · Firmado el 05/12». */
export function textoDelPaso(paso: PasoDeFirma) {
  const partes = [`F${String(paso.orden)}`, paso.rotulo];
  if (paso.firmante) {
    partes.push(paso.firmante);
  }
  partes.push(
    paso.firmadoEn ? `Firmado el ${diaYMes(paso.firmadoEn)}` : ESTADO_DEL_PASO[paso.estado],
  );
  return partes.join(' · ');
}
