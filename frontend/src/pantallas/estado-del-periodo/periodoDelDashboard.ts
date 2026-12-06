// El periodo de las pantallas del Dashboard, «Estado del periodo» y «Tablero» (D-133, a pedido del
// autor el 2026-12-05): sin uno en la dirección, el más reciente con distributivo, para no abrir el
// inicio en un periodo vacío. Lo busca con el estado del periodo, que sin distributivo responde
// enseguida (solo pregunta al flujo), del más reciente al más antiguo. Si ninguno tiene, o la
// búsqueda falla, la regla de siempre de usePeriodoElegido.
import { useQuery } from '@tanstack/react-query';
import { useSearchParams } from 'react-router';
import { apiDashboard, llamar } from '../../api/cliente';
import type { PeriodoAcademico } from '../periodos/consultas';
import { usePeriodoElegido } from '../periodos/periodoElegido';

/**
 * @param periodos los periodos, más reciente primero; undefined mientras llegan
 * @returns el periodo que se muestra (undefined mientras se busca) y cómo elegir otro
 */
export function usePeriodoDelDashboard(periodos: readonly PeriodoAcademico[] | undefined) {
  const [parametros] = useSearchParams();
  const pedido = parametros.get('periodo');
  const hayPedido = Boolean(periodos?.some((uno) => uno.codigo === pedido));
  const busqueda = useQuery({
    queryKey: ['dashboard', 'periodo-con-distributivo', periodos?.map((uno) => uno.codigo)],
    queryFn: async () => {
      for (const uno of periodos ?? []) {
        const estado = await llamar(
          apiDashboard.GET('/api/dashboard/periodos/{periodo}/estado', {
            params: { path: { periodo: uno.codigo } },
          }),
        );
        if (estado.creado) {
          return uno.codigo;
        }
      }
      return null;
    },
    enabled: Boolean(periodos && periodos.length > 0 && !hayPedido),
    staleTime: Number.POSITIVE_INFINITY,
  });
  const [periodo, elegir] = usePeriodoElegido(periodos, busqueda.data ?? undefined);
  return [busqueda.isLoading ? undefined : periodo, elegir] as const;
}
