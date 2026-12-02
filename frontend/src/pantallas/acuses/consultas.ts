// El seguimiento de los acuses (contratos/reporting, F21-H02, D-123), con ACUSES:LECTURA.
import { useQuery } from '@tanstack/react-query';
import { apiReporting, llamar } from '../../api/cliente';

/** Los periodos con distributivo publicado, del más reciente al más antiguo. */
export function usePublicacionesDeAcuses() {
  return useQuery({
    queryKey: ['acuses', 'publicaciones'],
    queryFn: () => llamar(apiReporting.GET('/api/reporting/acuses/publicaciones')),
  });
}

/** Cada docente con carga en la versión publicada vigente del periodo, con su acuse. */
export function useSeguimientoDeAcuses(periodo: string) {
  return useQuery({
    queryKey: ['acuses', periodo],
    retry: false,
    queryFn: () =>
      llamar(
        apiReporting.GET('/api/reporting/periodos/{periodo}/acuses', {
          params: { path: { periodo } },
        }),
      ),
  });
}
