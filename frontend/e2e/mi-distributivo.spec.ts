// F21-H01 en un navegador, con la API simulada: el docente ve su distributivo publicado, descarga
// su CSV, llega desde la notificación de la publicación y vuelve a su pantalla al iniciar sesión;
// el Rector no ve la opción; y la pantalla no tiene fallas de accesibilidad con axe-core (SC-007).
import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';
import { ingresar, simularApi } from './simulacion';

const DOCENTE = {
  estado: 200,
  cuerpo: {
    usuario: 'docente.demo',
    nombre: 'Docente (demo)',
    roles: ['DOCENTE'],
    permisos: ['MI_DISTRIBUTIVO:LECTURA', 'MI_DISTRIBUTIVO:ESCRITURA'],
  },
};
const RECTOR = {
  estado: 200,
  cuerpo: {
    usuario: 'rectorado.demo',
    nombre: 'Rectorado (demo)',
    roles: ['RECTOR'],
    permisos: ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA'],
  },
};
const PUBLICACION = {
  periodo: '2026-I',
  version: 1,
  hash: 'a'.repeat(64),
  publicadaEn: '2026-11-18T15:00:00Z',
  publicadaPor: 'secretaria.demo',
  enReforma: false,
};
const REPORTE = {
  publicacion: PUBLICACION,
  docente: {
    identificacion: '0109990341',
    nombre: 'AGUIRRE TAPIA ANDREA VERONICA',
    dedicacion: 'TC',
    horasContratadas: 40,
  },
  asignaturas: [
    { carrera: 'Software', codigo: 'BD-301', nombre: 'Bases de datos', paralelo: 'A', horas: 8 },
  ],
  actividades: [],
  horas: { clase: 8, otrasDocencia: 0, investigacion: 0, vinculacion: 0, gestion: 0, total: 8 },
  generadoPor: 'docente.demo',
  generadoEn: '2026-12-01T15:00:00Z',
};
const NOTIFICACION = {
  id: '7a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d',
  periodo: '2026-I',
  titulo: 'El distributivo de 2026-I fue publicado',
  detalle: 'Versión 1. Es la versión oficial del periodo.',
  enlace: '/mi-distributivo',
  autor: 'secretaria.demo',
  autorNombre: 'Secretaría general académica (demo)',
  momento: '2026-11-18T15:00:00Z',
  leida: false,
};

async function sinFallas(pagina: Page) {
  const resultado = await new AxeBuilder({ page: pagina })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();
  const fallas = resultado.violations.map(
    (falla) =>
      `${falla.id} (${falla.impact}): ${falla.nodes.map((nodo) => nodo.target.join(' ')).join(', ')}`,
  );
  expect(fallas, fallas.join('\n')).toEqual([]);
}

async function simularMiDistributivo(
  pagina: Page,
  {
    publicaciones = [PUBLICACION],
    reporte = 200,
  }: { publicaciones?: unknown[]; reporte?: number } = {},
) {
  await pagina.route('**/api/reporting/mi-distributivo/publicaciones', (ruta) =>
    ruta.fulfill({ json: publicaciones }),
  );
  await pagina.route('**/api/reporting/periodos/2026-I/mi-distributivo', (ruta) =>
    reporte === 200
      ? ruta.fulfill({ json: REPORTE })
      : ruta.fulfill({
          status: 404,
          json: {
            titulo: 'Docente sin distributivo',
            descripcion:
              'El docente no tiene asignaciones en la versión publicada de este periodo.',
            codigo: 'REPORTING_DOCENTE_SIN_DISTRIBUTIVO',
          },
        }),
  );
  // F21-H02 (D-123): el acuse, pendiente hasta que se registra.
  let acusado = false;
  await pagina.route('**/api/reporting/periodos/2026-I/mi-distributivo/acuse', (ruta) => {
    if (ruta.request().method() === 'POST') {
      acusado = true;
      return ruta.fulfill({
        status: 201,
        json: {
          periodo: '2026-I',
          version: 1,
          identificacion: '0109990341',
          registradoEn: '2026-12-01T15:00:00Z',
          registradoPor: 'docente.demo',
        },
      });
    }
    return ruta.fulfill({
      json: acusado
        ? { version: 1, acuse: { version: 1, registradoEn: '2026-12-01T15:00:00Z' } }
        : { version: 1 },
    });
  });
  await pagina.route('**/api/reporting/periodos/2026-I/mi-distributivo.csv', (ruta) =>
    ruta.fulfill({
      status: 200,
      contentType: 'text/csv; charset=UTF-8',
      headers: {
        'Content-Disposition': 'attachment; filename="reporte-individual-2026-I-0109990341.csv"',
      },
      body: 'DOCENTE;0109990341\r\n',
    }),
  );
  await pagina.route('**/api/notificaciones/bandeja/sin-leer', (ruta) =>
    ruta.fulfill({ json: { sinLeer: 1 } }),
  );
  await pagina.route('**/api/notificaciones/bandeja?*', (ruta) =>
    ruta.fulfill({ json: { notificaciones: [NOTIFICACION], sinLeer: 1 } }),
  );
  await pagina.route('**/api/notificaciones/bandeja/*/lectura', (ruta) =>
    ruta.fulfill({ json: { ...NOTIFICACION, leida: true, leidaEn: '2026-11-18T15:05:00Z' } }),
  );
}

test.describe('Mi distributivo', () => {
  test('el docente ve su distributivo, descarga el CSV y no tiene fallas', async ({ page }) => {
    await simularApi(page, { sesion: DOCENTE });
    await simularMiDistributivo(page);
    await page.goto('/iniciar-sesion');
    await ingresar(page, 'docente.demo');

    await page.getByRole('link', { name: 'Mi distributivo' }).click();
    await expect(page.getByRole('heading', { level: 1, name: 'Mi distributivo' })).toBeVisible();
    await expect(
      page.getByRole('heading', { name: 'AGUIRRE TAPIA ANDREA VERONICA' }),
    ).toBeVisible();
    await expect(page.getByText('BD-301')).toBeVisible();
    await sinFallas(page);

    const csv = page.waitForEvent('download');
    await page.getByRole('button', { name: 'Descargar CSV' }).click();
    expect((await csv).suggestedFilename()).toBe('reporte-individual-2026-I-0109990341.csv');
  });

  test('el docente acusa recibo con el teclado, y no hay fallas', async ({ page }) => {
    await simularApi(page, { sesion: DOCENTE });
    await simularMiDistributivo(page);
    await page.goto('/iniciar-sesion');
    await ingresar(page, 'docente.demo');
    await page.getByRole('link', { name: 'Mi distributivo' }).click();

    await expect(page.getByText('Todavía no acusaste recibo de la versión 1.')).toBeVisible();
    await sinFallas(page);
    await page.getByRole('button', { name: 'Acusar recibo' }).focus();
    await page.keyboard.press('Enter');
    const dialogo = page.getByRole('dialog', { name: 'Acusar recibo de la versión 1' });
    await expect(dialogo).toBeVisible();
    await expect(dialogo.getByRole('button', { name: 'Cancelar' })).toBeFocused();
    // axe-core mide el contraste: primero, que termine la animación de entrada del diálogo.
    await expect(page.locator('.MuiDialog-container')).toHaveCSS('opacity', '1');
    await sinFallas(page);
    await page.keyboard.press('Tab');
    await expect(dialogo.getByRole('button', { name: 'Acusar recibo' })).toBeFocused();
    await page.keyboard.press('Enter');

    await expect(page.getByRole('status').filter({ hasText: 'Acuse registrado.' })).toBeVisible();
    await expect(page.getByText(/Acusaste recibo de la versión 1 el/)).toBeVisible();
    await expect(page.getByRole('button', { name: 'Acusar recibo' })).toHaveCount(0);
    await sinFallas(page);
  });

  test('desde la campana, la notificación de la publicación lleva a «Mi distributivo»', async ({
    page,
  }) => {
    await simularApi(page, { sesion: DOCENTE });
    await simularMiDistributivo(page);
    await page.goto('/iniciar-sesion');
    await ingresar(page, 'docente.demo');

    await page.getByRole('button', { name: 'Notificaciones, 1 sin leer' }).click();
    await page
      .getByRole('list', { name: 'Notificaciones' })
      .getByRole('button', { name: /El distributivo de 2026-I fue publicado/ })
      .click();

    await expect(page).toHaveURL(/\/mi-distributivo\?periodo=2026-I$/);
    await expect(page.getByRole('heading', { level: 1, name: 'Mi distributivo' })).toBeVisible();
  });

  test('sin sesión, pide iniciarla y vuelve a «Mi distributivo»', async ({ page }) => {
    await simularApi(page, { sesion: DOCENTE });
    await simularMiDistributivo(page);

    await page.goto('/mi-distributivo');
    await expect(page).toHaveURL(/\/iniciar-sesion/);
    await ingresar(page, 'docente.demo');

    await expect(page.getByRole('heading', { level: 1, name: 'Mi distributivo' })).toBeVisible();
  });

  test('sin publicaciones, lo dice sin fallas', async ({ page }) => {
    await simularApi(page, { sesion: DOCENTE });
    await simularMiDistributivo(page, { publicaciones: [] });
    await page.goto('/iniciar-sesion');
    await ingresar(page, 'docente.demo');
    await page.getByRole('link', { name: 'Mi distributivo' }).click();
    await expect(page.getByText('Todavía no hay un distributivo publicado.')).toBeVisible();
    await sinFallas(page);
  });

  test('sin carga en el periodo, lo dice sin fallas', async ({ page }) => {
    await simularApi(page, { sesion: DOCENTE });
    await simularMiDistributivo(page, { reporte: 404 });
    await page.goto('/iniciar-sesion');
    await ingresar(page, 'docente.demo');
    await page.getByRole('link', { name: 'Mi distributivo' }).click();
    await expect(
      page.getByText('No tienes carga en el distributivo publicado de 2026-I.'),
    ).toBeVisible();
    await sinFallas(page);
  });

  test('el Rector no ve la opción', async ({ page }) => {
    await simularApi(page, { sesion: RECTOR });
    await page.route('**/api/notificaciones/**', (ruta) =>
      ruta.fulfill({ json: { notificaciones: [], sinLeer: 0 } }),
    );
    await page.goto('/iniciar-sesion');
    await ingresar(page, 'rectorado.demo');

    await expect(page.getByRole('link', { name: 'Reportes' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Mi distributivo' })).toHaveCount(0);
  });
});
