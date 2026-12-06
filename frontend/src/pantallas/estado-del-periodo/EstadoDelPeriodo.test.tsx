// La pantalla «Estado del periodo» (F02-H03, D-17, D-130): la etapa, los parciales, las firmas que
// faltan y las inconsistencias abiertas, de solo lectura, con cada sección que no se pudo cargar
// dicha aparte.
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { instalarApiSimulada, json, type ApiSimulada } from '../../pruebas/apiSimulada';
import { montarSpa } from '../../pruebas/montarSpa';
import { cerrarSesion, iniciarSesion } from '../../sesion/almacen';
import { PERIODOS, PLANIFICACION, VIGENTE } from '../periodos/datosDePrueba';
import { DISTRIBUTIVO, ESTADO, FIRMAS, INCONSISTENCIAS, SIN_DISTRIBUTIVO } from './datosDePrueba';

const VICERRECTOR = ['DISTRIBUTIVO:LECTURA', 'DISTRIBUTIVO:ESCRITURA'];
const RECTOR = ['DISTRIBUTIVO:LECTURA', 'DISTRIBUTIVO:FIRMA'];
const RUTA = '/api/dashboard/periodos/2026-2/estado';

describe('Estado del periodo', () => {
  let simulada: ApiSimulada;

  beforeEach(() => {
    simulada = instalarApiSimulada();
    simulada.responder('GET', '/api/academico/periodos', json(200, PERIODOS));
    simulada.responder('GET', RUTA, json(200, ESTADO));
    iniciarSesion('cabecera.cuerpo.firma', new Date(Date.now() + 60_000));
  });

  afterEach(() => {
    cerrarSesion('cierre');
  });

  function responder(estado: unknown, ruta = RUTA) {
    simulada.responder('GET', ruta, json(200, estado));
  }

  async function abrir(permisos = VICERRECTOR, ruta = '/estado-del-periodo') {
    simulada.responder(
      'GET',
      '/api/usuarios/sesion',
      json(200, { usuario: 'demo', nombre: 'demo (demo)', roles: [], permisos }),
    );
    montarSpa(ruta);
    return screen.findByRole('heading', { name: 'Estado del periodo', level: 1 });
  }

  function seccion(nombre: string) {
    const titulo = screen.getByRole('heading', { name: nombre, level: 2 });
    return titulo.parentElement ?? titulo;
  }

  describe('el periodo y la consulta', () => {
    it('sin periodo en la dirección, abre el más reciente con distributivo (D-133)', async () => {
      responder(SIN_DISTRIBUTIVO);
      responder({ ...ESTADO, periodo: '2026-1' }, '/api/dashboard/periodos/2026-1/estado');
      await abrir();

      await waitFor(() => {
        expect(screen.getByLabelText('Periodo')).toHaveValue('2026-1');
      });
      expect(
        screen.queryByText('Este periodo todavía no tiene distributivo.'),
      ).not.toBeInTheDocument();
    });

    it('con el periodo en la dirección, abre ese aunque no tenga distributivo', async () => {
      responder(SIN_DISTRIBUTIVO);
      await abrir(VICERRECTOR, '/estado-del-periodo?periodo=2026-2');

      expect(await screen.findByText('Este periodo todavía no tiene distributivo.')).toBeVisible();
      expect(simulada.peticiones.some((una) => una.url.includes('/periodos/2026-1/'))).toBe(false);
    });

    it('abre por omisión el periodo en Planificación', async () => {
      await abrir();

      expect(await screen.findByText(/Etapa: En firma/)).toBeVisible();
      expect(screen.getByLabelText('Periodo')).toHaveValue(PLANIFICACION.codigo);
      expect(screen.getByRole('option', { name: '2026-2 · Planificación' })).toBeInTheDocument();
    });

    it('con ?periodo= abre ese periodo', async () => {
      responder(
        { ...SIN_DISTRIBUTIVO, periodo: '2026-1' },
        '/api/dashboard/periodos/2026-1/estado',
      );
      await abrir(VICERRECTOR, `/estado-del-periodo?periodo=${VIGENTE.codigo}`);

      expect(await screen.findByText('Este periodo todavía no tiene distributivo.')).toBeVisible();
      expect(screen.getByLabelText('Periodo')).toHaveValue(VIGENTE.codigo);
    });

    it('sin periodos lo dice y no muestra el selector', async () => {
      simulada.responder('GET', '/api/academico/periodos', json(200, []));
      await abrir();

      expect(await screen.findByText('Todavía no hay periodos académicos.')).toBeVisible();
      expect(screen.queryByLabelText('Periodo')).not.toBeInTheDocument();
    });

    it('dice a qué hora se consultó', async () => {
      await abrir();

      expect(await screen.findByText('Consultado a las 16:40')).toBeVisible();
    });

    it('«Actualizar» vuelve a pedir la vista y lo anuncia', async () => {
      await abrir();
      await screen.findByText(/Etapa: En firma/);
      const antes = simulada.peticiones.filter((una) => una.url.endsWith(RUTA)).length;

      await userEvent.click(screen.getByRole('button', { name: 'Actualizar' }));

      expect(await screen.findByText('Estado actualizado')).toBeVisible();
      expect(screen.getByText('Estado actualizado')).toHaveAttribute('aria-live', 'polite');
      expect(simulada.peticiones.filter((una) => una.url.endsWith(RUTA)).length).toBe(antes + 1);
    });

    it('un error de la consulta entera se muestra con el aviso de siempre', async () => {
      simulada.responder(
        'GET',
        RUTA,
        json(500, { titulo: 'Error interno', descripcion: 'Intenta más tarde.', codigo: 'X' }),
      );
      await abrir();

      expect(await screen.findByRole('alert')).toHaveTextContent('Error interno');
    });
  });

  describe('el distributivo', () => {
    it('sin distributivo lo dice, con el estado académico del periodo', async () => {
      responder(SIN_DISTRIBUTIVO);
      await abrir();

      expect(await screen.findByText('Este periodo todavía no tiene distributivo.')).toBeVisible();
      expect(screen.getByText('Estado del periodo académico: Planificación')).toBeVisible();
      expect(screen.queryByRole('heading', { name: 'Firmas' })).not.toBeInTheDocument();
    });

    it('muestra la etapa con la versión, el plazo con texto y el estado académico', async () => {
      await abrir();

      expect(await screen.findByText('Etapa: En firma · versión 2')).toBeVisible();
      expect(screen.getByText('Vence el 12/12/2026 · A tiempo')).toBeVisible();
      expect(screen.getByText('Estado del periodo académico: Planificación')).toBeVisible();
    });

    it.each([
      ['VENCE_HOY', 'Vence hoy'],
      ['VENCIDO', 'Vencido'],
    ])('dice el plazo %s con texto', async (estado, texto) => {
      responder({
        ...ESTADO,
        distributivo: { ...DISTRIBUTIVO, plazo: { fechaLimite: '2026-12-05', estado } },
      });
      await abrir();

      expect(await screen.findByText(`Vence el 05/12/2026 · ${texto}`)).toBeVisible();
    });

    it('resume los parciales y los lista por estado con el nombre de la carrera', async () => {
      await abrir();

      expect(
        await screen.findByText(
          'Parciales de las carreras: 2 enviados · 1 devuelto · 0 en elaboración',
        ),
      ).toBeVisible();
      const enviados = screen.getByRole('list', { name: 'Enviados' });
      expect(within(enviados).getByText('Desarrollo de Software')).toBeVisible();
      expect(within(enviados).getByText('Redes')).toBeVisible();
      expect(
        within(screen.getByRole('list', { name: 'Devueltos' })).getByText('Contabilidad'),
      ).toBeVisible();
      expect(screen.queryByRole('list', { name: 'En elaboración' })).not.toBeInTheDocument();
    });

    it('publicado, dice cuándo y qué versión; en reforma, cuál sigue publicada', async () => {
      responder({
        ...ESTADO,
        distributivo: {
          ...DISTRIBUTIVO,
          etapa: 'PUBLICADO',
          nombreDeEtapa: 'Publicado',
          plazo: undefined,
          publicacion: { version: 1, en: '2026-11-20T15:00:00Z' },
          reforma: { versionPublicada: 1, version: 2, iniciadaEn: '2026-12-01T15:00:00Z' },
        },
      });
      await abrir();

      expect(await screen.findByText('Publicado el 20/11/2026 · versión 1')).toBeVisible();
      expect(
        screen.getByText(
          'En reforma desde el 01/12/2026: la versión 1 sigue publicada mientras se prepara la versión 2.',
        ),
      ).toBeVisible();
      expect(screen.queryByText(/Vence el/)).not.toBeInTheDocument();
    });

    it('un periodo Cerrado se abre igual, con su estado académico', async () => {
      simulada.responder(
        'GET',
        '/api/academico/periodos',
        json(200, [{ ...PLANIFICACION, estado: 'CERRADO' }]),
      );
      await abrir();

      expect(await screen.findByText('Estado del periodo académico: Cerrado')).toBeVisible();
      expect(screen.getByText('Etapa: En firma · versión 2')).toBeVisible();
    });

    it('sin cargar, lo dice y muestra las demás secciones', async () => {
      responder({ ...ESTADO, distributivo: undefined, seccionesSinCargar: ['FLUJO'] });
      await abrir();

      await screen.findByRole('heading', { name: 'Distributivo', level: 2 });
      expect(
        within(seccion('Distributivo')).getByText(
          'No se pudo cargar esta sección. Intenta actualizar.',
        ),
      ).toBeVisible();
      expect(screen.getByText('Faltan 2 firmas')).toBeVisible();
    });
  });

  describe('las firmas', () => {
    it('el escenario del issue: «Faltan 2 firmas» y cada paso con su estado', async () => {
      await abrir();

      expect(await screen.findByText('Faltan 2 firmas')).toBeVisible();
      const cadena = screen.getByRole('list', { name: 'Faltan 2 firmas' });
      const pasos = within(cadena).getAllByRole('listitem');
      expect(pasos[0]).toHaveTextContent('F1 · Elaborado por · PEREZ ANA · Firmado el 03/12/2026');
      expect(pasos[1]).toHaveTextContent('F2 · Revisado por · En turno');
      expect(pasos[2]).toHaveTextContent('F3 · Aprobado por · Pendiente');
    });

    it.each([
      ['SIN_GENERAR', 'Todavía no hay documento para firmar'],
      ['EN_CURSO', 'Se está generando'],
      ['FALLIDA', 'El documento no se pudo generar'],
    ])('con el documento %s lo dice', async (documento, texto) => {
      responder({ ...ESTADO, firmas: { documento, anulado: false, pendientes: 0, cadena: [] } });
      await abrir();

      expect(await screen.findByText(texto)).toBeVisible();
      expect(screen.queryByText(/Faltan/)).not.toBeInTheDocument();
    });

    it('con un rechazo en firma, dice quién rechazó, en qué paso y cuándo', async () => {
      responder({
        ...ESTADO,
        distributivo: {
          ...DISTRIBUTIVO,
          etapa: 'EN_CONSOLIDACION',
          nombreDeEtapa: 'Consolidación',
          rechazoEnFirma: {
            orden: 2,
            rol: 'RECTOR',
            por: 'rectorado.demo',
            en: '2026-12-04T15:00:00Z',
            versionAnulada: 1,
            versionNueva: 2,
          },
        },
        firmas: { documento: 'GENERADO', version: 1, anulado: true, pendientes: 0, cadena: [] },
      });
      await abrir();

      expect(
        await screen.findByText(
          'Rechazado en el paso 2 (Rector) por rectorado.demo el 04/12/2026. El distributivo volvió a la revisión.',
        ),
      ).toBeVisible();
    });

    it('de vuelta en firma con el documento nuevo, muestra la cadena sin el rechazo', async () => {
      await abrir();

      expect(await screen.findByText('Faltan 2 firmas')).toBeVisible();
      expect(screen.queryByText(/Rechazado en el paso/)).not.toBeInTheDocument();
    });

    it('con el documento generado y la cadena vacía, lo dice', async () => {
      responder({ ...ESTADO, firmas: { ...FIRMAS, pendientes: 0, cadena: [] } });
      await abrir();

      expect(await screen.findByText('La cadena todavía no tiene firmantes')).toBeVisible();
    });

    it('sin cargar, lo dice', async () => {
      responder({ ...ESTADO, firmas: undefined, seccionesSinCargar: ['FIRMAS'] });
      await abrir();

      await screen.findByRole('heading', { name: 'Firmas', level: 2 });
      expect(
        within(seccion('Firmas')).getByText('No se pudo cargar esta sección. Intenta actualizar.'),
      ).toBeVisible();
    });
  });

  describe('las inconsistencias abiertas', () => {
    it('da la cuenta y, a quien lee el panel, el enlace', async () => {
      await abrir();

      expect(
        await screen.findByText('5 abiertas: 2 duras y 3 blandas sin justificar'),
      ).toBeVisible();
      expect(screen.getByRole('link', { name: 'Ver el panel de inconsistencias' })).toHaveAttribute(
        'href',
        '/inconsistencias?periodo=2026-2',
      );
    });

    it('al Rector, que no lee el panel, no le muestra el enlace', async () => {
      await abrir(RECTOR);

      expect(
        await screen.findByText('5 abiertas: 2 duras y 3 blandas sin justificar'),
      ).toBeVisible();
      expect(
        screen.queryByRole('link', { name: 'Ver el panel de inconsistencias' }),
      ).not.toBeInTheDocument();
    });

    it('sin abiertas, lo dice', async () => {
      responder({
        ...ESTADO,
        inconsistencias: { ...INCONSISTENCIAS, duras: 0, blandas: 0, total: 0 },
      });
      await abrir();

      expect(await screen.findByText('No hay inconsistencias abiertas')).toBeVisible();
    });

    it('sin cargar, lo dice', async () => {
      responder({ ...ESTADO, inconsistencias: undefined, seccionesSinCargar: ['INCONSISTENCIAS'] });
      await abrir();

      await screen.findByRole('heading', { name: 'Inconsistencias abiertas', level: 2 });
      await waitFor(() => {
        expect(
          screen.getByText('No se pudo cargar esta sección. Intenta actualizar.'),
        ).toBeVisible();
      });
    });
  });

  it('no tiene acciones: solo «Actualizar» y enlaces', async () => {
    await abrir();
    await screen.findByText('Faltan 2 firmas');

    const main = screen.getByRole('main');
    expect(
      within(main)
        .getAllByRole('button')
        .map((uno) => uno.textContent),
    ).toEqual(['Actualizar']);
  });
});
