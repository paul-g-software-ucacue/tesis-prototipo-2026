// Los tipos y la consulta de la pantalla «Estado del periodo» (contratos/dashboard, F02-H03, D-130).
import { useQuery } from '@tanstack/react-query';
import { apiDashboard, llamar } from '../../api/cliente';
import type { components } from '../../api/generado/dashboard';

export type EstadoDelPeriodo = components['schemas']['EstadoDelPeriodo'];
export type DistributivoDelPeriodo = components['schemas']['DistributivoDelPeriodo'];
export type FirmasDelPeriodo = components['schemas']['FirmasDelPeriodo'];
export type InconsistenciasAbiertas = components['schemas']['InconsistenciasAbiertas'];
export type ParcialDeCarrera = components['schemas']['ParcialDeCarrera'];
export type Seccion = components['schemas']['Seccion'];

/**
 * La vista se arma en el momento con los datos de sus dueños: no guarda en caché; sin periodo, no
 * consulta.
 */
export function useEstadoDelPeriodo(periodo: string | undefined) {
  return useQuery({
    queryKey: ['dashboard', 'estado-del-periodo', periodo],
    queryFn: () =>
      llamar(
        apiDashboard.GET('/api/dashboard/periodos/{periodo}/estado', {
          params: { path: { periodo: periodo ?? '' } },
        }),
      ),
    enabled: Boolean(periodo),
    gcTime: 0,
  });
}
