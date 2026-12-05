// El ajuste del Vicerrector en la revisión (F11-H01, D-127): las operaciones de «…/ajustes» de
// Generación y si el usuario puede ajustar ahora. La SPA no deduce la etapa ni el rol: el modo de
// ajuste se activa cuando las acciones del flujo traen AJUSTAR.
import { useQuery } from '@tanstack/react-query';
import { apiGeneracion, llamar } from '../../api/cliente';
import type { components } from '../../api/generado/generacion';
import { useFlujo } from './flujo';

export type AjusteRegistrado = components['schemas']['AjusteRegistrado'];
export type AjusteDelVicerrector = components['schemas']['AjusteDelVicerrector'];
export type AjustesDeLaVersion = components['schemas']['AjustesDeLaVersion'];
export type MotivoDeVersion = components['schemas']['MotivoDeVersion'];
type TipoDeInconsistencia = components['schemas']['TipoDeInconsistencia'];

/** El largo del motivo, el mismo que exige el servidor sin los espacios de los extremos. */
export const MOTIVO_MINIMO = 10;
export const MOTIVO_MAXIMO = 500;
export const AYUDA_DEL_MOTIVO = 'De 10 a 500 caracteres. Queda en el consolidado y en la bitácora.';
export const AVISO_DEL_AJUSTE =
  'Estás ajustando el distributivo en la revisión. Cada cambio pide un motivo.';

/** Qué le falta al motivo, o nada si sirve. */
export function errorDelMotivo(motivo: string): string | null {
  const largo = motivo.trim().length;
  if (largo < MOTIVO_MINIMO) {
    return 'Escribe el motivo del ajuste, de 10 a 500 caracteres.';
  }
  if (largo > MOTIVO_MAXIMO) {
    return 'El motivo pasa de 500 caracteres: acórtalo.';
  }
  return null;
}

/** Lo que se anuncia al guardar: en qué versión quedó. */
export function anuncioDelAjuste(ajuste: AjusteRegistrado) {
  return `Ajuste guardado en la versión ${String(ajuste.version)}.`;
}

/** Cómo se nombra el motivo de una versión en pantalla. */
export const NOMBRE_DEL_MOTIVO: Record<MotivoDeVersion, string> = {
  AJUSTE: 'ajuste del Vicerrector',
  RECHAZO_EN_FIRMA: 'rechazo en firma',
  REFORMA: 'reforma',
};

/** Si el usuario puede ajustar el consolidado del periodo ahora: AJUSTAR en el flujo. */
export function useModoDeAjuste(periodo: string | undefined) {
  const flujo = useFlujo(periodo);
  return Boolean(flujo.data?.acciones.includes('AJUSTAR'));
}

export const CLAVE_AJUSTES = ['generacion', 'ajustes'] as const;

/** La versión vigente y sus ajustes, del más reciente al más viejo. */
export function useAjustes(periodo: string | undefined, creado: boolean) {
  return useQuery({
    queryKey: [...CLAVE_AJUSTES, periodo],
    queryFn: () =>
      llamar(
        apiGeneracion.GET('/api/generacion/periodos/{periodo}/ajustes', {
          params: { path: { periodo: periodo ?? '' } },
        }),
      ),
    enabled: Boolean(periodo) && creado,
    gcTime: 0,
  });
}

export function ajustarPropuesta(
  periodo: string,
  asignatura: string,
  paralelo: string,
  cuerpo: { docente: string; texto?: string; motivo: string },
) {
  return llamar(
    apiGeneracion.PUT(
      '/api/generacion/periodos/{periodo}/ajustes/oferta/{asignatura}/{paralelo}/propuesta',
      { params: { path: { periodo, asignatura, paralelo } }, body: cuerpo },
    ),
  );
}

export function quitarPropuestaEnAjuste(
  periodo: string,
  asignatura: string,
  paralelo: string,
  motivo: string,
) {
  return llamar(
    apiGeneracion.POST(
      '/api/generacion/periodos/{periodo}/ajustes/oferta/{asignatura}/{paralelo}/propuesta/retiro',
      { params: { path: { periodo, asignatura, paralelo } }, body: { motivo } },
    ),
  );
}

/** El dueño de una actividad: una carrera o una unidad. */
export type DuenoDeLaActividad = { carrera: string } | { unidad: string };

export function ajustarActividad(
  periodo: string,
  dueno: DuenoDeLaActividad,
  docente: string,
  actividad: string,
  cuerpo: { horas: number; proyecto?: string; motivo: string },
) {
  return 'carrera' in dueno
    ? llamar(
        apiGeneracion.PUT(
          '/api/generacion/periodos/{periodo}/ajustes/parciales/{carrera}/docentes/{docente}/actividades/{actividad}',
          {
            params: { path: { periodo, carrera: dueno.carrera, docente, actividad } },
            body: cuerpo,
          },
        ),
      )
    : llamar(
        apiGeneracion.PUT(
          '/api/generacion/periodos/{periodo}/ajustes/unidades/{unidad}/docentes/{docente}/actividades/{actividad}',
          {
            params: { path: { periodo, unidad: dueno.unidad, docente, actividad } },
            body: cuerpo,
          },
        ),
      );
}

export function quitarActividadEnAjuste(
  periodo: string,
  dueno: DuenoDeLaActividad,
  docente: string,
  actividad: string,
  cuerpo: { proyecto?: string; motivo: string },
) {
  return 'carrera' in dueno
    ? llamar(
        apiGeneracion.POST(
          '/api/generacion/periodos/{periodo}/ajustes/parciales/{carrera}/docentes/{docente}/actividades/{actividad}/retiro',
          {
            params: { path: { periodo, carrera: dueno.carrera, docente, actividad } },
            body: cuerpo,
          },
        ),
      )
    : llamar(
        apiGeneracion.POST(
          '/api/generacion/periodos/{periodo}/ajustes/unidades/{unidad}/docentes/{docente}/actividades/{actividad}/retiro',
          {
            params: { path: { periodo, unidad: dueno.unidad, docente, actividad } },
            body: cuerpo,
          },
        ),
      );
}

/** Justifica una blanda como un ajuste: el texto es el motivo (FR-016). */
export function justificarEnAjuste(
  periodo: string,
  tipo: TipoDeInconsistencia,
  objeto: string,
  motivo: string,
) {
  return llamar(
    apiGeneracion.PUT('/api/generacion/periodos/{periodo}/ajustes/inconsistencias/justificacion', {
      params: { path: { periodo } },
      body: { tipo, objeto, texto: motivo },
    }),
  );
}
