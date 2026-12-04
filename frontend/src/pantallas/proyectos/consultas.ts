// Los tipos, las consultas y las operaciones de la pantalla «Proyectos» (contratos/docentes, tag
// Proyectos, F03-H05, RF-18).
import { useQuery } from '@tanstack/react-query';
import { apiDocentes, apiGeneracion, llamar } from '../../api/cliente';
import type { components } from '../../api/generado/docentes';
import type { components as deGeneracion } from '../../api/generado/generacion';

export type Proyecto = components['schemas']['Proyecto'];
export type ProyectoNuevo = components['schemas']['ProyectoNuevo'];
export type DatosDeProyecto = components['schemas']['DatosDeProyecto'];
export type TipoDeProyecto = components['schemas']['TipoDeProyecto'];
export type EstadoDeProyecto = components['schemas']['EstadoDeProyecto'];
export type RolDeParticipante = components['schemas']['RolDeParticipante'];
export type MotivoNoAsignable = components['schemas']['MotivoNoAsignable'];
export type PeriodoDeReferencia = components['schemas']['PeriodoDeReferencia'];

/** La clave de los proyectos, para recargarlos después de un cambio. */
export const CLAVE_PROYECTOS = ['proyectos'] as const;

/** Los proyectos por código y, con un periodo, si cada uno es asignable en él. */
export function useProyectos(periodo: string) {
  return useQuery({
    queryKey: [...CLAVE_PROYECTOS, periodo],
    queryFn: () =>
      llamar(
        apiDocentes.GET('/api/docentes/proyectos', {
          params: { query: { ...(periodo && { periodo }) } },
        }),
      ),
  });
}

/** Registra un proyecto aprobado por el OCS. */
export function registrarProyecto(cuerpo: ProyectoNuevo) {
  return llamar(apiDocentes.POST('/api/docentes/proyectos', { body: cuerpo }));
}

/** Corrige un proyecto o cambia su estado; su código no cambia. */
export function corregirProyecto(codigo: string, cuerpo: DatosDeProyecto) {
  return llamar(
    apiDocentes.PUT('/api/docentes/proyectos/{codigo}', {
      params: { path: { codigo } },
      body: cuerpo,
    }),
  );
}

// --- F08-H02, D-125: la planificación de la unidad (contratos/generacion, tag PlanificacionDeUnidad)

export type PlanificacionDeUnidad = deGeneracion['schemas']['PlanificacionDeUnidad'];
export type ConfirmacionDeHoras = deGeneracion['schemas']['ConfirmacionDeHoras'];
export type HorasDeCarreraContraProyecto = deGeneracion['schemas']['HorasDeCarreraContraProyecto'];

/** La clave de las planificaciones, para recargarlas después de confirmar o quitar. */
export const CLAVE_PLANIFICACIONES = ['generacion', 'planificacion-de-unidad'] as const;

/** La planificación de la unidad en el periodo; sin periodo o sin unidad, no consulta. */
export function usePlanificacionDeUnidad(periodo: string, unidad: string | undefined) {
  return useQuery({
    queryKey: [...CLAVE_PLANIFICACIONES, periodo, unidad],
    queryFn: () =>
      llamar(
        apiGeneracion.GET('/api/generacion/periodos/{periodo}/unidades/{unidad}/planificacion', {
          params: { path: { periodo, unidad: unidad ?? '' } },
        }),
      ),
    enabled: Boolean(periodo && unidad),
  });
}

/** Lo que identifica una confirmación en la planificación de una unidad. */
export interface LlaveDeConfirmacion {
  periodo: string;
  unidad: string;
  docente: string;
  actividad: string;
}

const RUTA_CONFIRMACION =
  '/api/generacion/periodos/{periodo}/unidades/{unidad}/docentes/{docente}/actividades/{actividad}';

/** Confirma las horas del participante, o las corrige. */
export function confirmarHoras(llave: LlaveDeConfirmacion, horas: number, proyecto: string) {
  return llamar(
    apiGeneracion.PUT(RUTA_CONFIRMACION, {
      params: { path: { ...llave } },
      body: { horas, proyecto },
    }),
  );
}

/** Quita una confirmación. */
export function quitarHoras(llave: LlaveDeConfirmacion, proyecto: string) {
  return llamar(
    apiGeneracion.DELETE(RUTA_CONFIRMACION, {
      params: { path: { ...llave }, query: { proyecto } },
    }),
  );
}
