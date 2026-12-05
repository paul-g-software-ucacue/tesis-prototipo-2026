// El PDF del parcial de cada envío (contratos/firma, etiqueta PdfDelParcial, F09-H01, D-126): la
// lista del periodo, la descarga y «Generar el PDF». El servidor decide qué carreras ve el usuario.
import { useQuery } from '@tanstack/react-query';
import { apiFirma, llamar } from '../../api/cliente';
import type { components } from '../../api/generado/firma';
import { FalloDeApi } from '../../errores/traducir';
import { guardar, nombreDelServidor } from '../plantillas/consultas';
import type { ParcialDelFlujo } from './flujo';

export type PdfDelParcial = components['schemas']['PdfDelParcial'];

/** La clave de la lista, para recargarla después de enviar o de generar. */
export const CLAVE_PDFS_DEL_PARCIAL = ['firma', 'parciales', 'pdf'] as const;

// Mientras se genera, se vuelve a consultar; hasta 1 minuto con el intervalo por defecto.
const CONSULTAS_MAXIMAS = 20;

/** El último envío de la carrera en la lista de Firma, si ya está. */
export function ultimoDe(
  parcial: ParcialDelFlujo,
  envios: readonly PdfDelParcial[],
): PdfDelParcial | undefined {
  return envios.find((uno) => uno.envio === parcial.ultimoEnvio?.id);
}

/** Si la lista todavía espera el PDF de algún último envío. */
export function esperaAlgunPdf(
  envios: readonly PdfDelParcial[] | undefined,
  parciales: readonly ParcialDelFlujo[],
): boolean {
  if (!envios) {
    return false;
  }
  return (
    envios.some((uno) => uno.estado === 'EN_CURSO') ||
    parciales.some(
      (parcial) =>
        parcial.ultimoEnvio?.conPdf === true &&
        !envios.some((uno) => uno.envio === parcial.ultimoEnvio?.id),
    )
  );
}

/**
 * Los envíos del periodo con su PDF, solo de las carreras que el usuario lee. Consulta si algún
 * parcial tiene un envío, y vuelve a consultar cada {@code intervalo} milisegundos mientras alguno
 * esté EN_CURSO o un último envío con PDF todavía no esté en la lista. Cada envío nuevo es otra
 * consulta, con su propia cuenta.
 */
export function usePdfsDeLosParciales(
  periodo: string,
  parciales: readonly ParcialDelFlujo[],
  intervalo = 3000,
) {
  const ultimos = parciales.flatMap((uno) => (uno.ultimoEnvio ? [uno.ultimoEnvio.id] : []));
  return useQuery({
    queryKey: [...CLAVE_PDFS_DEL_PARCIAL, periodo, ultimos.join(',')],
    queryFn: () =>
      llamar(
        apiFirma.GET('/api/firma/periodos/{periodo}/parciales/pdf', {
          params: { path: { periodo } },
        }),
      ),
    enabled: ultimos.length > 0,
    // Sin permiso para leerlos (403), la tarjeta sigue sin el PDF.
    retry: false,
    refetchInterval: (consulta) =>
      esperaAlgunPdf(consulta.state.data?.envios, parciales) &&
      consulta.state.dataUpdateCount < CONSULTAS_MAXIMAS
        ? intervalo
        : false,
  });
}

/**
 * Pide el PDF con el token, que está solo en memoria (D-51), y lo guarda con el nombre que manda el
 * servidor en Content-Disposition.
 */
export async function descargarPdfDelParcial(periodo: string, pdf: PdfDelParcial): Promise<void> {
  const { data, error, response } = await apiFirma.GET(
    '/api/firma/periodos/{periodo}/parciales/pdf/{envio}/archivo',
    { params: { path: { periodo, envio: pdf.envio } }, parseAs: 'blob' },
  );
  if (!response.ok || !data) {
    throw new FalloDeApi(response.status, error);
  }
  guardar(
    data,
    nombreDelServidor(response) ?? `parcial-${periodo}-${pdf.carrera}-v${String(pdf.version)}.pdf`,
  );
}

/** «Generar el PDF» de un envío cuyo PDF falló (FR-013). */
export function generarPdfDelParcial(periodo: string, envio: string) {
  return llamar(
    apiFirma.POST('/api/firma/periodos/{periodo}/parciales/pdf/{envio}/generacion', {
      params: { path: { periodo, envio } },
    }),
  );
}
