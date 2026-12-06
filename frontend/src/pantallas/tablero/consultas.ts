// Los tipos y las consultas del tablero (contratos/dashboard, D-131, D-132, D-133, D-134).
import { useQuery } from '@tanstack/react-query';
import { apiDashboard, llamar } from '../../api/cliente';
import type { components } from '../../api/generado/dashboard';

export type RecorridoDelPeriodo = components['schemas']['RecorridoDelPeriodo'];
export type EtapaDelTablero = components['schemas']['EtapaDelTablero'];
export type TramoDelRecorrido = components['schemas']['TramoDelRecorrido'];
export type EventoDelRecorrido = components['schemas']['EventoDelRecorrido'];
export type CarreraDelRecorrido = components['schemas']['CarreraDelRecorrido'];
export type FirmasDeVersion = components['schemas']['FirmasDeVersion'];
export type PasoDeFirma = components['schemas']['PasoDeFirma'];
export type SeccionDelRecorrido = components['schemas']['SeccionDelRecorrido'];
export type AvanceDelPeriodo = components['schemas']['AvanceDelPeriodo'];
export type ParcialDeCarrera = components['schemas']['ParcialDeCarrera'];
export type InconsistenciasDeCarrera = components['schemas']['InconsistenciasDeCarrera'];
export type CargaDocenteDelTablero = components['schemas']['CargaDocenteDelTablero'];
export type CargaDocente = components['schemas']['CargaDocente'];
export type CargaDeDocente = components['schemas']['CargaDeDocente'];

/**
 * El recorrido se arma en el momento con los datos de sus dueños: no guarda en caché; sin periodo,
 * no consulta. La unidad y la carrera filtran en la pantalla, sin consultar de nuevo (research §6).
 */
export function useRecorrido(periodo: string | undefined) {
  return useQuery({
    queryKey: ['dashboard', 'recorrido', periodo],
    queryFn: () =>
      llamar(
        apiDashboard.GET('/api/dashboard/periodos/{periodo}/recorrido', {
          params: { path: { periodo: periodo ?? '' } },
        }),
      ),
    enabled: Boolean(periodo),
    gcTime: 0,
  });
}

/** El avance por carrera (D-133): como el recorrido, sin caché y filtrado en la pantalla. */
export function useAvance(periodo: string | undefined) {
  return useQuery({
    queryKey: ['dashboard', 'avance', periodo],
    queryFn: () =>
      llamar(
        apiDashboard.GET('/api/dashboard/periodos/{periodo}/avance', {
          params: { path: { periodo: periodo ?? '' } },
        }),
      ),
    enabled: Boolean(periodo),
    gcTime: 0,
  });
}

/** La carga docente (D-134): como el avance, sin caché y filtrada en la pantalla. */
export function useCarga(periodo: string | undefined) {
  return useQuery({
    queryKey: ['dashboard', 'carga', periodo],
    queryFn: () =>
      llamar(
        apiDashboard.GET('/api/dashboard/periodos/{periodo}/carga', {
          params: { path: { periodo: periodo ?? '' } },
        }),
      ),
    enabled: Boolean(periodo),
    gcTime: 0,
  });
}
