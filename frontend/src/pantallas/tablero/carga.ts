// Las métricas de la carga docente (D-134), calculadas con las carreras que dejan ver los filtros.
// Generación da la carga de cada docente con las cifras de sus totales (RF-27, D-75); aquí solo se
// suman. Las horas de clase cuentan en la carrera de la asignatura y las no lectivas en la carrera
// base del docente: cada hora una sola vez.
import type { Carrera } from './avance';
import { nombreDeCarrera } from './avance';
import type { CargaDeDocente, CargaDocente } from './consultas';

export type Dedicacion = NonNullable<CargaDeDocente['dedicacion']>;

export const SIN_CARRERA = 'Sin carrera';
export const SIN_DEDICACION = 'Sin dedicación vigente';

export const DEDICACIONES: readonly { dedicacion: Dedicacion; nombre: string }[] = [
  { dedicacion: 'TC', nombre: 'Tiempo completo' },
  { dedicacion: 'MT', nombre: 'Medio tiempo' },
  { dedicacion: 'TP', nombre: 'Tiempo parcial' },
];

const HORAS = new Intl.NumberFormat('es-EC', { maximumFractionDigits: 2 });

/** «22,5 h», con hasta dos decimales y coma decimal. */
export function horas(numero: number) {
  return `${HORAS.format(numero)} h`;
}

/** Suma sin el ruido de los decimales binarios: al centésimo. */
function sumar(...numeros: number[]) {
  return Math.round(numeros.reduce((suma, uno) => suma + uno, 0) * 100) / 100;
}

/** Si nadie tiene horas asignadas en el periodo. */
export function sinCargaAsignada(carga: CargaDocente) {
  return carga.docentes.every((uno) => uno.asignadas === 0);
}

/**
 * Sin filtros, todos; con filtros, los que tienen clase en una carrera visible o cuya carrera base
 * es visible.
 */
export function docentesVisibles(
  carga: CargaDocente,
  visibles: readonly Carrera[],
  sinFiltros: boolean,
): CargaDeDocente[] {
  if (sinFiltros) {
    return [...carga.docentes];
  }
  const codigos = new Set(visibles.map((una) => una.codigo));
  return carga.docentes.filter(
    (uno) =>
      uno.clase.some((clase) => codigos.has(clase.carrera)) ||
      (uno.carreraBase !== undefined && codigos.has(uno.carreraBase)),
  );
}

/** Las horas de un docente en las carreras visibles: todas, sin filtros. */
function enLasVisibles(docente: CargaDeDocente, codigos: Set<string>, sinFiltros: boolean) {
  const clase = sumar(
    ...docente.clase
      .filter((una) => sinFiltros || codigos.has(una.carrera))
      .map((una) => una.horas),
  );
  const base = docente.carreraBase;
  const noLectivas =
    sinFiltros || (base !== undefined && codigos.has(base)) ? docente.noLectivas : 0;
  return { clase, noLectivas };
}

export interface HorasDeCarrera {
  /** Sin código, «Sin carrera». */
  codigo?: string;
  nombre: string;
  clase: number;
  noLectivas: number;
}

/**
 * Por carrera, las horas de clase y las no lectivas, de la que tiene más a la que tiene menos.
 * «Sin carrera» (las no lectivas de quien ya no está activo) va al final y solo sin filtros.
 */
export function horasPorCarrera(
  docentes: readonly CargaDeDocente[],
  visibles: readonly Carrera[],
  sinFiltros: boolean,
): HorasDeCarrera[] {
  const codigos = new Set(visibles.map((una) => una.codigo));
  const porCodigo = new Map<string, { clase: number; noLectivas: number }>();
  let sinCarrera = 0;
  const sumarA = (codigo: string, clase: number, noLectivas: number) => {
    if (!sinFiltros && !codigos.has(codigo)) {
      return;
    }
    const antes = porCodigo.get(codigo) ?? { clase: 0, noLectivas: 0 };
    porCodigo.set(codigo, {
      clase: sumar(antes.clase, clase),
      noLectivas: sumar(antes.noLectivas, noLectivas),
    });
  };
  for (const docente of docentes) {
    for (const clase of docente.clase) {
      sumarA(clase.carrera, clase.horas, 0);
    }
    if (docente.noLectivas > 0) {
      if (docente.carreraBase === undefined) {
        sinCarrera = sumar(sinCarrera, docente.noLectivas);
      } else {
        sumarA(docente.carreraBase, 0, docente.noLectivas);
      }
    }
  }
  const filas: HorasDeCarrera[] = [...porCodigo]
    .map(([codigo, cuentas]) => ({ codigo, nombre: nombreDeCarrera(visibles, codigo), ...cuentas }))
    .filter((una) => una.clase + una.noLectivas > 0)
    .sort(
      (una, otra) =>
        otra.clase + otra.noLectivas - (una.clase + una.noLectivas) ||
        una.nombre.localeCompare(otra.nombre, 'es'),
    );
  if (sinFiltros && sinCarrera > 0) {
    filas.push({ nombre: SIN_CARRERA, clase: 0, noLectivas: sinCarrera });
  }
  return filas;
}

export interface HorasDeDedicacion {
  /** Sin dedicación, la de quien ya no está activo. */
  dedicacion?: Dedicacion;
  nombre: string;
  docentes: number;
  clase: number;
  noLectivas: number;
}

/**
 * TC, MT y TP, y «Sin dedicación vigente» si hay, con el número de docentes y sus horas en las
 * carreras visibles.
 */
export function horasPorDedicacion(
  docentes: readonly CargaDeDocente[],
  visibles: readonly Carrera[],
  sinFiltros: boolean,
): HorasDeDedicacion[] {
  const codigos = new Set(visibles.map((una) => una.codigo));
  const grupo = (de: readonly CargaDeDocente[]) =>
    de.reduce(
      (cuentas, docente) => {
        const suyas = enLasVisibles(docente, codigos, sinFiltros);
        return {
          docentes: cuentas.docentes + 1,
          clase: sumar(cuentas.clase, suyas.clase),
          noLectivas: sumar(cuentas.noLectivas, suyas.noLectivas),
        };
      },
      { docentes: 0, clase: 0, noLectivas: 0 },
    );
  const filas: HorasDeDedicacion[] = DEDICACIONES.map((una) => ({
    ...una,
    ...grupo(docentes.filter((docente) => docente.dedicacion === una.dedicacion)),
  }));
  const sinDedicacion = grupo(docentes.filter((docente) => docente.dedicacion === undefined));
  if (sinDedicacion.docentes > 0) {
    filas.push({ nombre: SIN_DEDICACION, ...sinDedicacion });
  }
  return filas;
}

export interface FueraDeLaPolitica {
  nombre: string;
  dedicacion: Dedicacion;
  asignadas: number;
  limite: number;
  sobran: number;
  faltan: number;
}

/**
 * Los docentes activos con horas distintas de su límite: primero a los que les sobran, de más a
 * menos; después a los que les faltan, de más a menos.
 */
export function fueraDeLaPolitica(docentes: readonly CargaDeDocente[]): FueraDeLaPolitica[] {
  return docentes
    .flatMap((uno) =>
      uno.dedicacion !== undefined && uno.limite !== undefined
        ? [
            {
              nombre: uno.nombre,
              dedicacion: uno.dedicacion,
              asignadas: uno.asignadas,
              limite: uno.limite,
              sobran: uno.sobran ?? 0,
              faltan: uno.faltan ?? 0,
            },
          ]
        : [],
    )
    .filter((uno) => uno.sobran > 0 || uno.faltan > 0)
    .sort(
      (uno, otro) =>
        otro.sobran - uno.sobran ||
        otro.faltan - uno.faltan ||
        uno.nombre.localeCompare(otro.nombre, 'es'),
    );
}

/** La diferencia dicha con texto (FR-006): «Sobran 2 h», «Faltan 4,5 h». */
export function diferencia(uno: Pick<FueraDeLaPolitica, 'sobran' | 'faltan'>) {
  return uno.sobran > 0 ? `Sobran ${horas(uno.sobran)}` : `Faltan ${horas(uno.faltan)}`;
}

/**
 * Los indicadores: los docentes visibles; sus horas asignadas en el periodo frente a la suma de sus
 * límites; a cuántos les faltan horas y a cuántos les sobran, con cuántas.
 */
export function indicadoresDeCarga(docentes: readonly CargaDeDocente[]) {
  const fuera = fueraDeLaPolitica(docentes);
  const conFaltan = fuera.filter((uno) => uno.faltan > 0);
  const conSobran = fuera.filter((uno) => uno.sobran > 0);
  return {
    docentes: docentes.length,
    asignadas: sumar(...docentes.map((uno) => uno.asignadas)),
    limites: sumar(...docentes.map((uno) => uno.limite ?? 0)),
    conFaltan: conFaltan.length,
    faltan: sumar(...conFaltan.map((uno) => uno.faltan)),
    conSobran: conSobran.length,
    sobran: sumar(...conSobran.map((uno) => uno.sobran)),
  };
}
