// El cliente de la API (ADR-019): openapi-fetch con los tipos generados desde contratos/, en el
// mismo origen que la SPA. Agrega el token de la sesión en memoria (ADR-014, D-51) y, si una
// petición con sesión responde 401, la cierra como terminada (D-50). Cada petición del usuario
// cuenta como actividad para la renovación de la sesión (ADR-020); las automáticas, no.
import createClient, { type Middleware } from 'openapi-fetch';
import { FalloDeApi } from '../errores/traducir';
import { cerrarSesion, marcarActividad, obtenerToken } from '../sesion/almacen';
import type { paths as rutasDeAcademico } from './generado/academico';
import type { paths as rutasDeCargas } from './generado/cargas';
import type { paths as rutasDeDashboard } from './generado/dashboard';
import type { paths as rutasDeDocentes } from './generado/docentes';
import type { paths as rutasDeFirma } from './generado/firma';
import type { paths as rutasDeGeneracion } from './generado/generacion';
import type { paths as rutasDeNormativa } from './generado/normativa';
import type { paths as rutasDeNotificaciones } from './generado/notificaciones';
import type { paths as rutasDeReporting } from './generado/reporting';
import type { paths as rutasDeRoles } from './generado/roles';
import type { paths } from './generado/usuarios';
import type { paths as rutasDeValidacionocs } from './generado/validacionocs';

/**
 * Encabezado interno de las peticiones que no inicia el usuario, como la renovación del token: no
 * cuentan como actividad. No sale del navegador.
 */
export const ENCABEZADO_AUTOMATICA = 'X-MDD-Automatica';

const conToken: Middleware = {
  onRequest({ request }) {
    if (request.headers.has(ENCABEZADO_AUTOMATICA)) {
      request.headers.delete(ENCABEZADO_AUTOMATICA);
    } else {
      marcarActividad();
    }
    const token = obtenerToken();
    if (token) {
      request.headers.set('Authorization', `Bearer ${token}`);
    }
    return request;
  },
  onResponse({ request, response }) {
    if (response.status === 401 && request.headers.has('Authorization')) {
      cerrarSesion('sesion-terminada');
    }
    return response;
  },
};

export const api = createClient<paths>({
  baseUrl: globalThis.location?.origin ?? '',
  // fetch se lee en cada llamada, para que las pruebas puedan reemplazarlo.
  fetch: (peticion) => globalThis.fetch(peticion),
});
api.use(conToken);

/** El cliente de Roles (F05-H02), con el mismo token y la misma actividad que el de Usuarios. */
export const apiRoles = createClient<rutasDeRoles>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiRoles.use(conToken);

/**
 * Espera la respuesta: con 2xx devuelve los datos; con otro estado, rechaza con un
 * {@link FalloDeApi} que traduce traducirError. Un fallo de red rechaza con su TypeError.
 */
export async function llamar<T>(
  respuesta: Promise<{ data?: T; error?: unknown; response: Response }>,
): Promise<T> {
  const { data, error, response } = await respuesta;
  if (!response.ok) {
    throw new FalloDeApi(response.status, error);
  }
  return data as T;
}

/** El cliente de Normativa (F04-H01), con el mismo token y la misma actividad. */
export const apiNormativa = createClient<rutasDeNormativa>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiNormativa.use(conToken);

/** El cliente de Académico (F02-H01), con el mismo token y la misma actividad. */
export const apiAcademico = createClient<rutasDeAcademico>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiAcademico.use(conToken);

/** El cliente de Cargas (F01-H01), con el mismo token y la misma actividad. */
export const apiCargas = createClient<rutasDeCargas>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiCargas.use(conToken);

/** El cliente de Docentes (F03-H04), con el mismo token y la misma actividad. */
export const apiDocentes = createClient<rutasDeDocentes>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiDocentes.use(conToken);

/** El cliente de Generación (F06-H01), con el mismo token y la misma actividad. */
export const apiGeneracion = createClient<rutasDeGeneracion>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiGeneracion.use(conToken);

/** El cliente de Validación OCS (F12-H01), con el mismo token y la misma actividad. */
export const apiValidacionocs = createClient<rutasDeValidacionocs>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiValidacionocs.use(conToken);

/** El cliente de Firma (F13-H02), con el mismo token y la misma actividad. */
export const apiFirma = createClient<rutasDeFirma>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiFirma.use(conToken);

/** El cliente de Notificaciones (F16-H01), con el mismo token y la misma actividad. */
export const apiNotificaciones = createClient<rutasDeNotificaciones>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiNotificaciones.use(conToken);

/** El cliente de Reporting (F20-H01, D-115), con el mismo token y la misma actividad. */
export const apiReporting = createClient<rutasDeReporting>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiReporting.use(conToken);

/** El cliente del Dashboard (F02-H03, D-130), con el mismo token y la misma actividad. */
export const apiDashboard = createClient<rutasDeDashboard>({
  baseUrl: globalThis.location?.origin ?? '',
  fetch: (peticion) => globalThis.fetch(peticion),
});
apiDashboard.use(conToken);
