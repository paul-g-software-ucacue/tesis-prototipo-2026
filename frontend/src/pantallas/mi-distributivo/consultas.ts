// «Mi distributivo» (contratos/reporting, F21-H01, RF-51, D-122): el reporte individual del docente
// de la sesión. Ninguna petición lleva una identificación: el backend la saca de la cuenta.
import { useQuery } from '@tanstack/react-query';
import { apiReporting, llamar } from '../../api/cliente';

/** Los periodos con distributivo publicado, del más reciente al más antiguo. */
export function useMisPublicaciones() {
  return useQuery({
    queryKey: ['mi-distributivo', 'publicaciones'],
    queryFn: () => llamar(apiReporting.GET('/api/reporting/mi-distributivo/publicaciones')),
  });
}

/** El reporte individual del docente de la sesión en la versión publicada vigente del periodo. */
export function useMiDistributivo(periodo: string | null) {
  return useQuery({
    queryKey: ['mi-distributivo', periodo],
    enabled: periodo !== null,
    retry: false,
    queryFn: () =>
      llamar(
        apiReporting.GET('/api/reporting/periodos/{periodo}/mi-distributivo', {
          params: { path: { periodo: periodo ?? '' } },
        }),
      ),
  });
}

/** El acuse del docente de la sesión en la versión publicada vigente del periodo (F21-H02). */
export function useMiAcuse(periodo: string) {
  return useQuery({
    queryKey: ['mi-distributivo', periodo, 'acuse'],
    retry: false,
    queryFn: () =>
      llamar(
        apiReporting.GET('/api/reporting/periodos/{periodo}/mi-distributivo/acuse', {
          params: { path: { periodo } },
        }),
      ),
  });
}

/** Registra el acuse; el docente y la versión los pone el backend (D-123). */
export function registrarMiAcuse(periodo: string) {
  return llamar(
    apiReporting.POST('/api/reporting/periodos/{periodo}/mi-distributivo/acuse', {
      params: { path: { periodo } },
    }),
  );
}
