// El diálogo de confirmar horas (F08-H02, D-125): con una sola actividad posible para el proyecto,
// va elegida; las horas se validan en la pantalla (principio XIV).
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { instalarApiSimulada, json, type ApiSimulada } from '../../pruebas/apiSimulada';
import { montarSpa } from '../../pruebas/montarSpa';
import { cerrarSesion, iniciarSesion } from '../../sesion/almacen';
import { REFERENCIAS } from '../docentes/datosDePrueba';
import { PRACTICAS_DE_LA_UNIDAD, POSIBLES_DEL_TUTOR } from './datosDePrueba';
import { horasEscritas } from './validacionDeProyecto';

describe('DialogoDeConfirmacion', () => {
  let simulada: ApiSimulada;

  beforeEach(() => {
    simulada = instalarApiSimulada();
    simulada.responder(
      'GET',
      '/api/usuarios/sesion',
      json(200, {
        usuario: 'gestion.demo',
        roles: [],
        permisos: ['PROYECTOS:LECTURA:PROPIO', 'PROYECTOS:ESCRITURA:PROPIO'],
      }),
    );
    simulada.responder('GET', '/api/docentes/referencias', json(200, REFERENCIAS));
    simulada.responder('GET', '/api/docentes/proyectos', json(200, [PRACTICAS_DE_LA_UNIDAD]));
    simulada.responder(
      'GET',
      '/api/generacion/periodos/2026-II/unidades/G-VIN/planificacion',
      json(200, { creado: true, etapaAbierta: true, confirmaciones: [], deLasCarreras: [] }),
    );
    simulada.responder(
      'GET',
      '/api/generacion/periodos/2026-II/docentes/0109990010/actividades-posibles',
      json(200, POSIBLES_DEL_TUTOR),
    );
    iniciarSesion('cabecera.cuerpo.firma', new Date(Date.now() + 60_000));
  });

  afterEach(() => {
    cerrarSesion();
  });

  it('en prácticas, con una sola actividad posible, la muestra elegida y sin lista', async () => {
    const usuario = userEvent.setup();
    montarSpa('/proyectos');
    const tabla = await screen.findByRole('table', { name: 'Proyectos' });
    await usuario.click(
      within(tabla).getByRole('button', { name: 'Ver participantes de PPP-2026-DS' }),
    );
    await usuario.click(
      await screen.findByRole('button', {
        name: 'Confirmar horas de PERALTA MALDONADO JUAN ANDRES',
      }),
    );

    const dialogo = await screen.findByRole('dialog', { name: 'Confirmar horas' });
    expect(
      await within(dialogo).findByText('Actividad: 142 c) Tutorar prácticas preprofesionales.'),
    ).toBeInTheDocument();
    expect(within(dialogo).queryByLabelText('Actividad')).not.toBeInTheDocument();
    expect(within(dialogo).getByText(/Quedan 2,5 h de las aprobadas/)).toBeInTheDocument();
  });

  it('acepta hasta 40 con dos decimales, con coma o punto, y rechaza lo demás', () => {
    expect(horasEscritas('40')).toBe(40);
    expect(horasEscritas('0,01')).toBe(0.01);
    expect(horasEscritas('2.5')).toBe(2.5);
    for (const mala of ['0', '-1', '2,555', '40,01', 'abc', '']) {
      expect(horasEscritas(mala)).toBeUndefined();
    }
  });
});
