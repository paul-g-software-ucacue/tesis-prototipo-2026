// «Acuses» (F21-H02, D-123, contracts/spa.md): el seguimiento de los acuses de la versión publicada
// vigente, con el resumen, el filtro y la versión anterior que acusó cada pendiente.
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { instalarApiSimulada, json, type ApiSimulada } from '../../pruebas/apiSimulada';
import { montarSpa } from '../../pruebas/montarSpa';
import { cerrarSesion, iniciarSesion } from '../../sesion/almacen';

function publicacion(periodo: string, version = 1) {
  return {
    periodo,
    version,
    hash: 'a'.repeat(64),
    publicadaEn: '2026-11-18T15:00:00Z',
    publicadaPor: 'secretaria.demo',
    enReforma: false,
  };
}
const SEGUIMIENTO = {
  publicacion: publicacion('2026-I', 2),
  resumen: { acusados: 1, pendientes: 2, total: 3 },
  docentes: [
    {
      identificacion: '0109990341',
      nombre: 'AGUIRRE TAPIA ANDREA VERONICA',
      acuse: { version: 2, registradoEn: '2026-12-01T15:00:00Z' },
    },
    {
      identificacion: '0109990010',
      nombre: 'BRAVO LEON ANA',
      anterior: { version: 1, registradoEn: '2026-11-19T15:00:00Z' },
    },
    { identificacion: '0109990020', nombre: 'CORDERO VEGA LUIS' },
  ],
};
const PUBLICACIONES = '/api/reporting/acuses/publicaciones';
const DE_2026_I = '/api/reporting/periodos/2026-I/acuses';

describe('Acuses', () => {
  let simulada: ApiSimulada;

  beforeEach(() => {
    simulada = instalarApiSimulada();
    simulada.responder(
      'GET',
      '/api/usuarios/sesion',
      json(200, { usuario: 'vicerrectorado.demo', roles: [], permisos: ['ACUSES:LECTURA'] }),
    );
    simulada.responder('GET', PUBLICACIONES, json(200, [publicacion('2026-I', 2)]));
    simulada.responder('GET', DE_2026_I, json(200, SEGUIMIENTO));
    iniciarSesion('cabecera.cuerpo.firma', new Date(Date.now() + 60_000));
  });

  afterEach(() => {
    cerrarSesion('cierre');
    vi.restoreAllMocks();
  });

  function filas() {
    const tabla = screen.getByRole('table', { name: 'Acuses de la versión 2' });
    return within(tabla).getAllByRole('row').slice(1);
  }

  it('muestra el resumen y cada docente con su estado y su fecha', async () => {
    montarSpa('/acuses');

    expect(await screen.findByRole('heading', { name: 'Acuses', level: 1 })).toBeVisible();
    expect(await screen.findByText('1 de 3 docentes acusaron recibo; faltan 2.')).toBeVisible();
    expect(screen.getByText(/Versión 2, publicada el/)).toBeVisible();
    const [aguirre, bravo, cordero] = filas() as [HTMLElement, HTMLElement, HTMLElement];
    expect(within(aguirre).getByText('Acusó')).toBeVisible();
    expect(within(aguirre).getByText('1/12/26, 10:00')).toBeVisible();
    expect(within(bravo).getByText('Pendiente · acusó la versión 1')).toBeVisible();
    expect(within(bravo).getByText('19/11/26, 10:00')).toBeVisible();
    expect(within(cordero).getByText('Pendiente')).toBeVisible();
    expect(within(cordero).getByText('—')).toBeVisible();
  });

  it('el filtro cambia la lista y no el resumen', async () => {
    montarSpa('/acuses');
    await screen.findByText('1 de 3 docentes acusaron recibo; faltan 2.');

    await userEvent.click(screen.getByRole('button', { name: 'Pendientes' }));
    expect(filas()).toHaveLength(2);
    expect(screen.queryByText('AGUIRRE TAPIA ANDREA VERONICA')).toBeNull();
    await userEvent.click(screen.getByRole('button', { name: 'Acusados' }));
    expect(filas()).toHaveLength(1);
    expect(screen.getByText('AGUIRRE TAPIA ANDREA VERONICA')).toBeVisible();
    expect(screen.getByText('1 de 3 docentes acusaron recibo; faltan 2.')).toBeVisible();
    await userEvent.click(screen.getByRole('button', { name: 'Todos' }));
    expect(filas()).toHaveLength(3);
  });

  it('cambia de periodo y pide su seguimiento', async () => {
    simulada.responder(
      'GET',
      PUBLICACIONES,
      json(200, [publicacion('2026-II'), publicacion('2026-I', 2)]),
    );
    simulada.responder(
      'GET',
      '/api/reporting/periodos/2026-II/acuses',
      json(200, {
        publicacion: publicacion('2026-II'),
        resumen: { acusados: 0, pendientes: 0, total: 0 },
        docentes: [],
      }),
    );
    montarSpa('/acuses');

    expect(await screen.findByText('Ningún docente en esta vista.')).toBeVisible();
    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Periodo' }), '2026-I');

    await waitFor(() =>
      expect(simulada.peticiones.map((p) => new URL(p.url).pathname)).toContain(DE_2026_I),
    );
    expect(await screen.findByText('1 de 3 docentes acusaron recibo; faltan 2.')).toBeVisible();
  });

  it('sin publicaciones, lo dice', async () => {
    simulada.responder('GET', PUBLICACIONES, json(200, []));
    montarSpa('/acuses');

    expect(await screen.findByText('Todavía no hay un distributivo publicado.')).toBeVisible();
  });

  it('un error, con el aviso del catálogo', async () => {
    simulada.responder(
      'GET',
      DE_2026_I,
      json(504, {
        titulo: 'Servicio sin respuesta',
        descripcion: 'Una parte del sistema tardó demasiado en responder.',
        codigo: 'COMUN_PROCESO_SIN_RESPUESTA',
      }),
    );
    montarSpa('/acuses');

    expect(await screen.findByText('Servicio sin respuesta')).toBeVisible();
  });
});
