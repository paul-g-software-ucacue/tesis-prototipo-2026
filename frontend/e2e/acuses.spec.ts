// F21-H02 en un navegador, con la API simulada: el Vicerrector y Talento Humano ven el seguimiento
// de los acuses y filtran los pendientes con el teclado; el Rector no ve la opción; y la pantalla no
// tiene fallas de accesibilidad con axe-core (SC-008).
import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';
import { ingresar, simularApi } from './simulacion';

function sesion(usuario: string, nombre: string, roles: string[], permisos: string[]) {
  return { estado: 200, cuerpo: { usuario, nombre, roles, permisos } };
}
const VICERRECTOR = sesion(
  'vicerrectorado.demo',
  'Vicerrectorado (demo)',
  ['VICERRECTOR'],
  ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA', 'ACUSES:LECTURA'],
);
const TALENTO_HUMANO = sesion(
  'datos.demo',
  'Talento Humano (demo)',
  ['OPERADOR_DATOS'],
  ['CARGAS:LECTURA', 'DOCENTES:LECTURA', 'ACUSES:LECTURA'],
);
const RECTOR = sesion(
  'rectorado.demo',
  'Rectorado (demo)',
  ['RECTOR'],
  ['DISTRIBUTIVO:LECTURA', 'REPORTES:LECTURA'],
);
const PUBLICACION = {
  periodo: '2026-I',
  version: 1,
  hash: 'a'.repeat(64),
  publicadaEn: '2026-11-18T15:00:00Z',
  publicadaPor: 'secretaria.demo',
  enReforma: false,
};
const SEGUIMIENTO = {
  publicacion: PUBLICACION,
  resumen: { acusados: 1, pendientes: 2, total: 3 },
  docentes: [
    {
      identificacion: '0109990341',
      nombre: 'AGUIRRE TAPIA ANDREA VERONICA',
      acuse: { version: 1, registradoEn: '2026-12-01T15:00:00Z' },
    },
    { identificacion: '0109990010', nombre: 'BRAVO LEON ANA' },
    { identificacion: '0109990020', nombre: 'CORDERO VEGA LUIS' },
  ],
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

async function simularAcuses(pagina: Page, publicaciones: unknown[] = [PUBLICACION]) {
  await pagina.route('**/api/reporting/acuses/publicaciones', (ruta) =>
    ruta.fulfill({ json: publicaciones }),
  );
  await pagina.route('**/api/reporting/periodos/2026-I/acuses', (ruta) =>
    ruta.fulfill({ json: SEGUIMIENTO }),
  );
  await pagina.route('**/api/notificaciones/**', (ruta) =>
    ruta.fulfill({ json: { notificaciones: [], sinLeer: 0 } }),
  );
}

test.describe('Acuses', () => {
  test('el Vicerrector ve el seguimiento y filtra los pendientes con el teclado', async ({
    page,
  }) => {
    await simularApi(page, { sesion: VICERRECTOR });
    await simularAcuses(page);
    await page.goto('/iniciar-sesion');
    await ingresar(page, 'vicerrectorado.demo');

    await page.getByRole('link', { name: 'Acuses' }).click();
    await expect(page.getByRole('heading', { level: 1, name: 'Acuses' })).toBeVisible();
    await expect(page.getByText('1 de 3 docentes acusaron recibo; faltan 2.')).toBeVisible();
    await sinFallas(page);

    await page.getByRole('button', { name: 'Pendientes' }).focus();
    await page.keyboard.press('Enter');
    const tabla = page.getByRole('table', { name: 'Acuses de la versión 1' });
    await expect(tabla.getByRole('row')).toHaveCount(3);
    await expect(tabla.getByText('AGUIRRE TAPIA ANDREA VERONICA')).toHaveCount(0);
    await expect(page.getByText('1 de 3 docentes acusaron recibo; faltan 2.')).toBeVisible();
    await sinFallas(page);
  });

  test('Talento Humano también lo ve, sin «Reportes»', async ({ page }) => {
    await simularApi(page, { sesion: TALENTO_HUMANO });
    await simularAcuses(page);
    await page.goto('/iniciar-sesion');
    await ingresar(page, 'datos.demo');

    await expect(page.getByRole('link', { name: 'Reportes' })).toHaveCount(0);
    await page.getByRole('link', { name: 'Acuses' }).click();
    await expect(page.getByText('1 de 3 docentes acusaron recibo; faltan 2.')).toBeVisible();
  });

  test('sin publicaciones, lo dice sin fallas', async ({ page }) => {
    await simularApi(page, { sesion: VICERRECTOR });
    await simularAcuses(page, []);
    await page.goto('/iniciar-sesion');
    await ingresar(page, 'vicerrectorado.demo');
    await page.getByRole('link', { name: 'Acuses' }).click();

    await expect(page.getByText('Todavía no hay un distributivo publicado.')).toBeVisible();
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
    await expect(page.getByRole('link', { name: 'Acuses' })).toHaveCount(0);
  });
});
