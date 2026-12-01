// «Mi distributivo» (F21-H01, D-122, contracts/spa.md): el reporte individual del docente de la
// sesión, sus descargas y sus estados. Nunca pide una identificación.
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { instalarApiSimulada, json, type ApiSimulada } from '../../pruebas/apiSimulada';
import { montarSpa } from '../../pruebas/montarSpa';
import { cerrarSesion, iniciarSesion } from '../../sesion/almacen';
import { AVISO_DEL_CSV } from '../reportes/Reportes';

const HASH = 'a'.repeat(64);
function publicacion(periodo: string, version = 1, enReforma = false) {
  return {
    periodo,
    version,
    hash: HASH,
    publicadaEn: '2026-11-18T15:00:00Z',
    publicadaPor: 'secretaria.demo',
    enReforma,
  };
}
const REPORTE = {
  publicacion: publicacion('2026-I'),
  docente: {
    identificacion: '0109990341',
    nombre: 'AGUIRRE TAPIA ANDREA VERONICA',
    dedicacion: 'TC',
    horasContratadas: 40,
  },
  asignaturas: [
    {
      carrera: 'Software',
      codigo: 'BD-301',
      nombre: 'Bases de datos',
      paralelo: 'A',
      horas: 8,
    },
  ],
  actividades: [
    {
      componente: 'INVESTIGACION',
      codigo: '141-a',
      nombre: 'Proyecto',
      unidad: 'Suelos',
      horas: 2.5,
    },
  ],
  horas: {
    clase: 8,
    otrasDocencia: 0,
    investigacion: 2.5,
    vinculacion: 0,
    gestion: 0,
    total: 10.5,
  },
  generadoPor: 'docente.demo',
  generadoEn: '2026-12-01T15:00:00Z',
};
const PUBLICACIONES = '/api/reporting/mi-distributivo/publicaciones';
const MIO = '/api/reporting/periodos/2026-I/mi-distributivo';

describe('Mi distributivo', () => {
  let simulada: ApiSimulada;

  beforeEach(() => {
    simulada = instalarApiSimulada();
    simulada.responder(
      'GET',
      '/api/usuarios/sesion',
      json(200, {
        usuario: 'docente.demo',
        roles: [],
        permisos: ['MI_DISTRIBUTIVO:LECTURA', 'MI_DISTRIBUTIVO:ESCRITURA'],
      }),
    );
    simulada.responder('GET', PUBLICACIONES, json(200, [publicacion('2026-I')]));
    simulada.responder('GET', MIO, json(200, REPORTE));
    iniciarSesion('cabecera.cuerpo.firma', new Date(Date.now() + 60_000));
  });

  afterEach(() => {
    cerrarSesion('cierre');
    vi.restoreAllMocks();
  });

  it('muestra el distributivo publicado del docente con el estado de la versión', async () => {
    montarSpa('/mi-distributivo');

    expect(await screen.findByRole('heading', { name: 'Mi distributivo', level: 1 })).toBeVisible();
    expect(
      await screen.findByRole('heading', { name: 'AGUIRRE TAPIA ANDREA VERONICA' }),
    ).toBeVisible();
    expect(screen.getByText(/Versión 1, publicada el/)).toBeVisible();
    expect(screen.getByText('BD-301')).toBeVisible();
    expect(screen.getByText('Proyecto')).toBeVisible();
    // Ninguna petición lleva una identificación (FR-004), y nada del acuse (FR-014a).
    expect(simulada.peticiones.map((p) => new URL(p.url).pathname)).not.toContainEqual(
      expect.stringContaining('/docentes/'),
    );
    expect(screen.queryByText(/acuse/i)).toBeNull();
  });

  it('durante una reforma, lo dice', async () => {
    simulada.responder('GET', PUBLICACIONES, json(200, [publicacion('2026-I', 1, true)]));
    simulada.responder(
      'GET',
      MIO,
      json(200, { ...REPORTE, publicacion: publicacion('2026-I', 1, true) }),
    );
    montarSpa('/mi-distributivo');

    expect(await screen.findByText(/Hay una reforma en curso/)).toBeVisible();
  });

  it('sin publicaciones, dice que todavía no hay un distributivo publicado', async () => {
    simulada.responder('GET', PUBLICACIONES, json(200, []));
    montarSpa('/mi-distributivo');

    expect(await screen.findByText('Todavía no hay un distributivo publicado.')).toBeVisible();
  });

  it('sin carga en el periodo, lo dice', async () => {
    simulada.responder(
      'GET',
      MIO,
      json(404, {
        titulo: 'Docente sin distributivo',
        descripcion: 'El docente no tiene asignaciones en la versión publicada de este periodo.',
        codigo: 'REPORTING_DOCENTE_SIN_DISTRIBUTIVO',
      }),
    );
    montarSpa('/mi-distributivo');

    expect(
      await screen.findByText('No tienes carga en el distributivo publicado de 2026-I.'),
    ).toBeVisible();
  });

  it('con una cuenta sin docente, muestra el mensaje del catálogo', async () => {
    simulada.responder(
      'GET',
      MIO,
      json(409, {
        titulo: 'Cuenta sin docente',
        descripcion:
          'Tu cuenta no está asociada a un docente, así que no hay un distributivo que mostrar. Comunícate con el administrador.',
        codigo: 'REPORTING_CUENTA_SIN_DOCENTE',
      }),
    );
    montarSpa('/mi-distributivo');

    const alerta = await screen.findByRole('alert');
    expect(within(alerta).getByText('Cuenta sin docente')).toBeVisible();
  });

  it('cambia de periodo y pide el distributivo de ese periodo', async () => {
    simulada.responder(
      'GET',
      PUBLICACIONES,
      json(200, [publicacion('2026-II', 1), publicacion('2026-I')]),
    );
    simulada.responder(
      'GET',
      '/api/reporting/periodos/2026-II/mi-distributivo',
      json(200, { ...REPORTE, publicacion: publicacion('2026-II') }),
    );
    montarSpa('/mi-distributivo');

    await screen.findByRole('heading', { name: 'AGUIRRE TAPIA ANDREA VERONICA' });
    await userEvent.selectOptions(screen.getByRole('combobox', { name: 'Periodo' }), '2026-I');

    await waitFor(() =>
      expect(simulada.peticiones.map((p) => new URL(p.url).pathname)).toContain(MIO),
    );
  });

  it('desde la notificación, propone el periodo del enlace', async () => {
    simulada.responder(
      'GET',
      PUBLICACIONES,
      json(200, [publicacion('2026-II', 1), publicacion('2026-I')]),
    );
    montarSpa('/mi-distributivo?periodo=2026-I');

    expect(await screen.findByRole('combobox', { name: 'Periodo' })).toHaveValue('2026-I');
  });

  // US2 (T016): las descargas del propio reporte y el aviso de la cédula.
  it('descarga su PDF y su CSV por sus propias rutas, y avisa cómo abrir el CSV', async () => {
    Object.assign(URL, { createObjectURL: vi.fn(() => 'blob:x'), revokeObjectURL: vi.fn() });
    const nombres: string[] = [];
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function (
      this: HTMLAnchorElement,
    ) {
      nombres.push(this.download);
    });
    for (const formato of ['pdf', 'csv']) {
      simulada.responder(
        'GET',
        `${MIO}.${formato}`,
        () =>
          new Response(new Blob(['x']), {
            status: 200,
            headers: {
              'Content-Disposition': `attachment; filename="reporte-individual-2026-I-0109990341.${formato}"`,
            },
          }),
      );
    }
    montarSpa('/mi-distributivo');

    await userEvent.click(await screen.findByRole('button', { name: 'Descargar PDF' }));
    await userEvent.click(screen.getByRole('button', { name: 'Descargar CSV' }));

    await waitFor(() =>
      expect(nombres).toEqual([
        'reporte-individual-2026-I-0109990341.pdf',
        'reporte-individual-2026-I-0109990341.csv',
      ]),
    );
    expect(await screen.findByText(AVISO_DEL_CSV)).toBeVisible();
  });
});
