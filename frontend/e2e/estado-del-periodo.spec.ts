// F02-H03 en un navegador, con la API simulada: el estado del periodo con el escenario del issue (el
// distributivo en firma, F1 firmada, F2 en turno y F3 pendiente), recorrido con el teclado, su
// accesibilidad con axe-core (WCAG 2.1 AA, SC-006) y el coordinador sin la entrada (D-130).
import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';
import { ingresar, simularApi } from './simulacion';

const VICERRECTOR = {
  estado: 200,
  cuerpo: {
    usuario: 'vicerrectorado.demo',
    nombre: 'Vicerrector académico (demo)',
    roles: ['VICERRECTOR'],
    permisos: ['DISTRIBUTIVO:LECTURA', 'DISTRIBUTIVO:ESCRITURA'],
  },
};

const COORDINADOR = {
  estado: 200,
  cuerpo: {
    usuario: 'coordinacion.demo',
    nombre: 'Coordinador de carrera (demo)',
    roles: ['COORDINADOR_CARRERA'],
    permisos: ['DISTRIBUTIVO:LECTURA:PROPIO', 'OFERTA:LECTURA:PROPIO'],
  },
};

const PERIODOS = [
  {
    codigo: '2026-II',
    nombre: 'Periodo académico 2026-II',
    inicio: '2026-09-01',
    fin: '2027-02-28',
    estado: 'PLANIFICACION',
  },
];

const ESTADO = {
  periodo: '2026-II',
  consultadoEn: '2026-12-05T21:40:00Z',
  creado: true,
  seccionesSinCargar: [],
  distributivo: {
    etapa: 'CONGELADO_EN_FIRMA',
    nombreDeEtapa: 'En firma',
    version: 2,
    plazo: { fechaLimite: '2026-12-12', estado: 'A_TIEMPO' },
    parciales: [
      { carrera: 'CON', nombre: 'Contabilidad', estado: 'ENVIADO' },
      { carrera: 'DSW', nombre: 'Desarrollo de Software', estado: 'ENVIADO' },
    ],
  },
  firmas: {
    documento: 'GENERADO',
    version: 2,
    anulado: false,
    pendientes: 2,
    cadena: [
      {
        orden: 1,
        rotulo: 'Elaborado por',
        firmante: 'PEREZ ANA',
        estado: 'FIRMADO',
        firmadoEn: '2026-12-03T15:00:00Z',
      },
      { orden: 2, rotulo: 'Revisado por', estado: 'EN_TURNO' },
      { orden: 3, rotulo: 'Aprobado por', estado: 'PENDIENTE' },
    ],
  },
  inconsistencias: { version: 2, duras: 2, blandas: 3, total: 5 },
};

async function entrar(pagina: Page, sesion: typeof VICERRECTOR) {
  await simularApi(pagina, { sesion });
  await pagina.route('**/api/academico/periodos', (ruta) => ruta.fulfill({ json: PERIODOS }));
  await pagina.route('**/api/dashboard/periodos/*/estado', (ruta) =>
    ruta.fulfill({ json: ESTADO }),
  );
  await pagina.goto('/iniciar-sesion');
  await ingresar(pagina, sesion.cuerpo.usuario);
}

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

test('el Vicerrector ve el escenario del issue y lo recorre con el teclado', async ({ page }) => {
  await entrar(page, VICERRECTOR);
  await page.getByRole('link', { name: 'Estado del periodo' }).click();

  await expect(page.getByRole('heading', { level: 1, name: 'Estado del periodo' })).toBeVisible();
  await expect(page.getByText('Etapa: En firma · versión 2')).toBeVisible();
  await expect(page.getByText('Faltan 2 firmas')).toBeVisible();
  const cadena = page.getByRole('list', { name: 'Faltan 2 firmas' });
  await expect(cadena.getByRole('listitem').nth(0)).toContainText('F1 · Elaborado por · PEREZ ANA');
  await expect(cadena.getByRole('listitem').nth(1)).toContainText('En turno');
  await expect(page.getByText('5 abiertas: 2 duras y 3 blandas sin justificar')).toBeVisible();

  // Con el teclado: el selector, «Actualizar» y el enlace al panel, en ese orden.
  await page.getByLabel('Periodo').focus();
  await page.keyboard.press('Tab');
  await expect(page.getByRole('button', { name: 'Actualizar' })).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(page.getByText('Estado actualizado')).toBeVisible();
  await page.keyboard.press('Tab');
  await expect(page.getByRole('link', { name: 'Ver el panel de inconsistencias' })).toBeFocused();

  await sinFallas(page);
});

test('el Coordinador no tiene la entrada y la ruta le dice que no tiene permiso', async ({
  page,
}) => {
  await entrar(page, COORDINADOR);

  await expect(page.getByRole('link', { name: 'Periodos' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Estado del periodo' })).toBeHidden();

  // Sin recargar: la sesión está en memoria (D-51).
  await page.evaluate(() => {
    window.history.pushState({}, '', '/estado-del-periodo');
    window.dispatchEvent(new PopStateEvent('popstate'));
  });
  await expect(page.getByText('Acceso no autorizado')).toBeVisible();
  await sinFallas(page);
});
