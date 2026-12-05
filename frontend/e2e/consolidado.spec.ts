// F10-H02 en un navegador, con la API simulada: consolidar, adjuntar el informe y su accesibilidad
// con axe-core (WCAG 2.1 AA). F10-H03: lo que falta para enviar a revisión, y el envío. F12-H05:
// devolver dos carreras con su observación. F13-H01: el Vicerrector aprueba el contenido y ve la
// constancia de la versión congelada.
import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';
import { ingresar, simularApi } from './simulacion';

const CONSOLIDACION = {
  estado: 200,
  cuerpo: {
    usuario: 'consolidacion.demo',
    nombre: 'Responsable de consolidación (demo)',
    roles: ['RESPONSABLE_CONSOLIDACION'],
    permisos: [
      'CONSOLIDACION:LECTURA',
      'CONSOLIDACION:ESCRITURA',
      'DISTRIBUTIVO:LECTURA',
      'OFERTA:LECTURA',
    ],
  },
};

const VICERRECTORADO = {
  estado: 200,
  cuerpo: {
    usuario: 'vicerrectorado.demo',
    nombre: 'Vicerrectorado (demo)',
    roles: ['VICERRECTOR'],
    permisos: [
      'DISTRIBUTIVO:LECTURA',
      'DISTRIBUTIVO:ESCRITURA',
      'DISTRIBUTIVO:APROBACION',
      'DISTRIBUTIVO:FIRMA',
    ],
  },
};

const HORAS = { clase: 10, otrasDocencia: 6, investigacion: 0, vinculacion: 0, gestion: 2 };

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

// propia: otra respuesta del consolidado, para el envío a revisión (F10-H03).
async function abrirConsolidado(
  pagina: Page,
  propia?: () => object,
  sesion: typeof CONSOLIDACION = CONSOLIDACION,
) {
  let consolidado = false;
  let informe = false;
  const comun = () => ({
    periodo: '2026-2',
    creado: true,
    modificable: true,
    version: 1,
    desactualizado: false,
    carreras: [
      {
        carrera: 'TDS',
        estado: 'EN_ELABORACION',
        paralelos: 3,
        propuestos: 2,
        completo: false,
        horas: HORAS,
      },
    ],
    totales: HORAS,
    abiertas: { duras: 1, blandas: 1 },
    ...(consolidado
      ? { consolidacion: { por: 'consolidacion.demo', en: '2026-11-02T15:00:00Z' } }
      : {}),
    ...(informe
      ? {
          informe: {
            nombre: 'informe.pdf',
            tamano: 2048,
            huella: 'a'.repeat(64),
            por: 'consolidacion.demo',
            en: '2026-11-02T15:10:00Z',
          },
        }
      : {}),
  });
  const respuesta = (): { informe?: unknown } => propia?.() ?? comun();
  await simularApi(pagina, { sesion });
  await pagina.route('**/api/academico/periodos', (ruta) =>
    ruta.fulfill({
      json: [
        {
          codigo: '2026-2',
          nombre: 'Periodo 2026-2',
          inicio: '2026-09-01',
          fin: '2027-02-28',
          estado: 'PLANIFICACION',
        },
      ],
    }),
  );
  await pagina.route('**/api/academico/carreras', (ruta) => ruta.fulfill({ json: [] }));
  await pagina.route('**/api/generacion/periodos/*/consolidado', async (ruta) => {
    if (ruta.request().method() === 'POST') {
      consolidado = true;
    }
    await ruta.fulfill({ json: respuesta() });
  });
  await pagina.route('**/api/generacion/periodos/*/consolidado/informe', async (ruta) => {
    informe = true;
    await ruta.fulfill({ json: respuesta().informe });
  });
  await pagina.goto('/iniciar-sesion');
  await ingresar(pagina, sesion.cuerpo.usuario);
  await pagina.getByRole('link', { name: 'Consolidado del periodo' }).click();
  await expect(
    pagina.getByRole('heading', { level: 1, name: 'Consolidado del periodo' }),
  ).toBeVisible();
}

test('consolida, adjunta el informe y es accesible en cada estado', async ({ page }) => {
  await abrirConsolidado(page);

  await expect(page.getByRole('table', { name: 'Carreras del consolidado' })).toBeVisible();
  await sinFallas(page);

  await page.getByRole('button', { name: 'Consolidar' }).click();
  await expect(page.getByText(/Consolidado por consolidacion\.demo/)).toBeVisible();
  await sinFallas(page);

  await page.getByLabel('Adjuntar el informe').setInputFiles({
    name: 'informe.pdf',
    mimeType: 'application/pdf',
    buffer: Buffer.from('%PDF-1.7\n%%EOF'),
  });
  await expect(page.getByRole('button', { name: 'Descargar el informe' })).toBeVisible();
  await sinFallas(page);
});

test('dice lo que falta para enviar a revisión, envía cuando está listo y es accesible', async ({
  page,
}) => {
  let etapa = 'EN_CONSOLIDACION';
  let listo = false;
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({
      json: {
        periodo: '2026-2',
        etapa,
        nombreDeEtapa:
          etapa === 'EN_CONSOLIDACION' ? 'Consolidación' : 'Revisión del Vicerrectorado',
        version: 1,
        parciales: [{ carrera: 'TDS', enviado: true, pendienteDeConfirmar: false }],
        acciones: etapa === 'EN_CONSOLIDACION' ? ['ENVIAR_A_REVISION'] : [],
        transiciones: [],
      },
    }),
  );
  await page.route('**/api/validacionocs/periodos/*/revision', async (ruta) => {
    etapa = 'EN_REVISION_VRA';
    await ruta.fulfill({
      json: {
        periodo: '2026-2',
        etapa,
        nombreDeEtapa: 'Revisión del Vicerrectorado',
        version: 1,
        parciales: [],
        acciones: [],
        transiciones: [],
      },
    });
  });
  await abrirConsolidado(page, () => ({
    periodo: '2026-2',
    creado: true,
    modificable: true,
    version: 1,
    desactualizado: false,
    carreras: [
      {
        carrera: 'TDS',
        estado: listo ? 'ENVIADO' : 'EN_ELABORACION',
        paralelos: 3,
        propuestos: 3,
        completo: true,
        horas: HORAS,
      },
    ],
    totales: HORAS,
    abiertas: listo ? { duras: 0, blandas: 0 } : { duras: 1, blandas: 1 },
    consolidacion: { por: 'consolidacion.demo', en: '2026-11-02T15:00:00Z' },
    ...(listo
      ? {
          informe: {
            nombre: 'informe.pdf',
            tamano: 2048,
            huella: 'a'.repeat(64),
            por: 'consolidacion.demo',
            en: '2026-11-02T15:10:00Z',
          },
        }
      : {}),
  }));

  const falta = page.getByRole('list', { name: 'Falta para enviar a revisión' });
  await expect(falta).toContainText('Adjunta el informe sustentado.');
  await expect(falta).toContainText('Quedan 2 inconsistencias abiertas');
  await expect(page.getByRole('button', { name: 'Enviar a revisión' })).toBeDisabled();
  await sinFallas(page);

  // Volver a consolidar recarga el consolidado, que ya está listo.
  listo = true;
  await page.getByRole('button', { name: 'Volver a consolidar' }).click();
  await expect(falta).toHaveCount(0);
  await page.getByRole('button', { name: 'Enviar a revisión' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Enviar' }).click();
  await expect(page.getByText('Revisión del Vicerrectorado · versión 1')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Enviar a revisión' })).toHaveCount(0);
  await sinFallas(page);
});

// F12-H05: el Responsable devuelve dos carreras, cada una con su observación.
test('devuelve dos carreras con su observación y el diálogo es accesible', async ({ page }) => {
  let devueltas: { carrera: string; observacion: string }[] = [];
  const flujo = () => ({
    periodo: '2026-2',
    etapa: devueltas.length > 0 ? 'BORRADOR_CARRERA' : 'EN_CONSOLIDACION',
    nombreDeEtapa: devueltas.length > 0 ? 'Propuesta de carrera' : 'Consolidación',
    version: 1,
    parciales: ['TDS', 'DS', 'EL'].map((carrera) => {
      const devuelta = devueltas.find((una) => una.carrera === carrera);
      return devuelta
        ? {
            carrera,
            enviado: false,
            pendienteDeConfirmar: false,
            devolucion: {
              por: 'consolidacion.demo',
              en: '2026-11-08T22:10:00Z',
              observacion: devuelta.observacion,
            },
          }
        : { carrera, enviado: true, pendienteDeConfirmar: false };
    }),
    acciones: devueltas.length > 0 ? [] : ['ENVIAR_A_REVISION', 'DEVOLVER_PARCIALES'],
    transiciones: [],
  });
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({ json: flujo() }),
  );
  await page.route('**/api/validacionocs/periodos/*/devolucion', async (ruta) => {
    devueltas = (ruta.request().postDataJSON() as { devoluciones: typeof devueltas }).devoluciones;
    await ruta.fulfill({ json: flujo() });
  });
  await abrirConsolidado(page);

  await page.getByRole('button', { name: 'Devolver parciales' }).click();
  const dialogo = page.getByRole('dialog', { name: 'Devolver parciales' });
  await dialogo.getByRole('checkbox', { name: 'TDS', exact: true }).check();
  await dialogo.getByRole('checkbox', { name: 'DS', exact: true }).check();
  await dialogo.getByLabel(/^Observación para TDS/).fill('Faltan docentes en primer nivel.');
  await dialogo.getByLabel(/^Observación para DS/).fill('corta');
  await expect(dialogo.getByRole('button', { name: 'Devolver' })).toBeDisabled();
  await sinFallas(page);
  await dialogo.getByLabel(/^Observación para DS/).fill('Un docente sin clase en segundo nivel.');
  await dialogo.getByRole('button', { name: 'Devolver' }).click();

  const estado = page.getByRole('region', { name: 'Estado del distributivo' });
  await expect(estado).toContainText('Propuesta de carrera · versión 1');
  await expect(estado).toContainText('TDS: devuelto por consolidacion.demo');
  await expect(estado).toContainText('Faltan docentes en primer nivel.');
  await expect(estado).toContainText('Un docente sin clase en segundo nivel.');
  await expect(page.getByRole('button', { name: 'Devolver parciales' })).toHaveCount(0);
  expect(devueltas.map((una) => una.carrera)).toEqual(['TDS', 'DS']);
  await sinFallas(page);
});

// #215: en revisión, el consolidado se lee y el informe se descarga, pero no se consolida ni adjunta.
test('en revisión no ofrece consolidar ni adjuntar, avisa por qué y es accesible', async ({
  page,
}) => {
  await abrirConsolidado(page, () => ({
    periodo: '2026-2',
    creado: true,
    modificable: true,
    enRevision: true,
    version: 1,
    desactualizado: false,
    carreras: [
      {
        carrera: 'TDS',
        estado: 'ENVIADO',
        paralelos: 3,
        propuestos: 3,
        completo: true,
        horas: HORAS,
      },
    ],
    totales: HORAS,
    abiertas: { duras: 0, blandas: 0 },
    consolidacion: { por: 'consolidacion.demo', en: '2026-11-02T15:00:00Z' },
    informe: {
      nombre: 'informe.pdf',
      tamano: 2048,
      huella: 'a'.repeat(64),
      por: 'consolidacion.demo',
      en: '2026-11-02T15:10:00Z',
    },
  }));

  await expect(
    page.getByText(
      'El distributivo está en revisión del Vicerrectorado: el consolidado ya no cambia.',
    ),
  ).toBeVisible();
  await expect(page.getByRole('button', { name: /onsolidar/ })).toHaveCount(0);
  await expect(page.getByRole('button', { name: /Adjuntar/ })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Descargar el informe' })).toBeVisible();
  await sinFallas(page);
});

// F13-H01: el Vicerrector cancela, aprueba y congela; la tarjeta muestra la constancia con la huella
// y las pantallas, el aviso de versión congelada.
test('el Vicerrector aprueba y congela, ve la constancia y es accesible', async ({ page }) => {
  const HASH = '0123456789abcdef'.repeat(4);
  let congelado = false;
  let aprobaciones = 0;
  const flujo = () => ({
    periodo: '2026-2',
    etapa: congelado ? 'CONGELADO_EN_FIRMA' : 'EN_REVISION_VRA',
    nombreDeEtapa: congelado ? 'En firma' : 'Revisión del Vicerrectorado',
    version: 1,
    parciales: [{ carrera: 'TDS', enviado: true, pendienteDeConfirmar: false }],
    acciones: congelado ? [] : ['APROBAR_CONTENIDO'],
    transiciones: [],
    ...(congelado
      ? {
          congelacion: {
            version: 1,
            hash: HASH,
            quien: 'vicerrectorado.demo',
            momento: '2026-11-10T15:30:00Z',
          },
        }
      : {}),
  });
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({ json: flujo() }),
  );
  await page.route('**/api/validacionocs/periodos/*/aprobacion', async (ruta) => {
    aprobaciones++;
    congelado = true;
    await ruta.fulfill({ json: flujo() });
  });
  // F13-H02: al entrar en firma, el documento se genera solo; primero en curso, después generado.
  let consultasDelDocumento = 0;
  await page.route('**/api/firma/periodos/*/documento', (ruta) => {
    consultasDelDocumento++;
    return ruta.fulfill({
      json:
        consultasDelDocumento < 2
          ? { periodo: '2026-2', version: 1, estado: 'EN_CURSO', acciones: [], cadena: [] }
          : {
              periodo: '2026-2',
              version: 1,
              estado: 'GENERADO',
              documento: {
                sha256: 'f'.repeat(64),
                hashContenido: HASH,
                generadoPor: 'sistema',
                generadoEn: '2026-11-10T15:30:20Z',
              },
              acciones: [],
              cadena: [],
            },
    });
  });
  await abrirConsolidado(
    page,
    () => ({
      periodo: '2026-2',
      creado: true,
      modificable: true,
      enRevision: true,
      versionCongelada: congelado,
      version: 1,
      desactualizado: false,
      carreras: [
        {
          carrera: 'TDS',
          estado: 'ENVIADO',
          paralelos: 3,
          propuestos: 3,
          completo: true,
          horas: HORAS,
        },
      ],
      totales: HORAS,
      abiertas: { duras: 0, blandas: 0 },
      consolidacion: { por: 'consolidacion.demo', en: '2026-11-02T15:00:00Z' },
      informe: {
        nombre: 'informe.pdf',
        tamano: 2048,
        huella: 'a'.repeat(64),
        por: 'consolidacion.demo',
        en: '2026-11-02T15:10:00Z',
      },
    }),
    VICERRECTORADO,
  );

  await page.getByRole('button', { name: 'Aprobar el contenido' }).click();
  const dialogo = page.getByRole('dialog', { name: 'Aprobar el contenido' });
  await expect(dialogo).toContainText(
    'La versión 1 queda congelada: es la que se firmará. Todo cambio posterior exigirá una versión nueva.',
  );
  await expect(dialogo.getByRole('button', { name: 'Cancelar' })).toBeFocused();
  await sinFallas(page);
  await dialogo.getByRole('button', { name: 'Cancelar' }).click();
  await expect(dialogo).toHaveCount(0);
  expect(aprobaciones).toBe(0);

  await page.getByRole('button', { name: 'Aprobar el contenido' }).click();
  await page
    .getByRole('dialog', { name: 'Aprobar el contenido' })
    .getByRole('button', { name: 'Aprobar y congelar' })
    .click();

  const estado = page.getByRole('region', { name: 'Estado del distributivo' });
  await expect(estado).toContainText('En firma · versión 1');
  await expect(estado).toContainText(
    'Versión 1 congelada por vicerrectorado.demo el 10/11/26, 10:30',
  );
  await expect(estado).toContainText('Huella: 0123456789ab…');
  await expect(page.getByRole('button', { name: 'Aprobar el contenido' })).toHaveCount(0);
  await expect(page.getByText('La versión 1 está congelada: ya no cambia.')).toBeVisible();
  await expect(page.getByRole('button', { name: /onsolidar/ })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Descargar el informe' })).toBeVisible();
  expect(aprobaciones).toBe(1);
  await expect(estado).toContainText('Documento firmable generado el 10/11/26, 10:30');
  await expect(estado).toContainText('Huella del PDF: ffffffffffff…');
  await sinFallas(page);
});

// F18-H02: con el distributivo publicado, el Vicerrector inicia una reforma con el teclado; la
// publicada sigue vigente. axe-core con el diálogo abierto y después.
test('el Vicerrector inicia una reforma con el teclado, ve la reforma en curso y es accesible', async ({
  page,
}) => {
  const MOTIVO = 'Cambia el docente de Software por una licencia.';
  let reformado = false;
  let cuerpo = '';
  const publicacion = {
    version: 1,
    publicadaPor: 'secretaria.demo',
    publicadaEn: '2026-11-18T15:30:00Z',
  };
  const flujo = () => ({
    periodo: '2026-2',
    etapa: reformado ? 'EN_CONSOLIDACION' : 'PUBLICADO',
    nombreDeEtapa: reformado ? 'Consolidación' : 'Publicado',
    version: reformado ? 2 : 1,
    parciales: [{ carrera: 'TDS', enviado: true, pendienteDeConfirmar: false }],
    acciones: reformado ? [] : ['INICIAR_REFORMA'],
    transiciones: [],
    publicacion,
    ...(reformado
      ? {
          reforma: {
            versionPublicada: 1,
            version: 2,
            motivo: MOTIVO,
            iniciadaPor: 'vicerrectorado.demo',
            iniciadaEn: '2026-11-20T15:30:00Z',
          },
        }
      : {}),
  });
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({ json: flujo() }),
  );
  await page.route('**/api/validacionocs/periodos/*/reforma', async (ruta) => {
    cuerpo = ruta.request().postData() ?? '';
    reformado = true;
    await ruta.fulfill({ json: flujo() });
  });
  await page.route('**/api/firma/periodos/*/documento', (ruta) =>
    ruta.fulfill({
      json: {
        periodo: '2026-2',
        version: 1,
        estado: 'GENERADO',
        documento: {
          sha256: 'f'.repeat(64),
          hashContenido: '0123456789abcdef'.repeat(4),
          generadoPor: 'sistema',
          generadoEn: '2026-11-10T15:30:20Z',
        },
        acciones: [],
        cadena: [],
      },
    }),
  );
  await abrirConsolidado(
    page,
    () => ({
      periodo: '2026-2',
      creado: true,
      modificable: true,
      enRevision: !reformado,
      versionCongelada: !reformado,
      version: reformado ? 2 : 1,
      desactualizado: false,
      carreras: [
        {
          carrera: 'TDS',
          estado: 'ENVIADO',
          paralelos: 3,
          propuestos: 3,
          completo: true,
          horas: HORAS,
        },
      ],
      totales: HORAS,
      abiertas: { duras: 0, blandas: 0 },
      consolidacion: { por: 'consolidacion.demo', en: '2026-11-02T15:00:00Z' },
    }),
    VICERRECTORADO,
  );
  const estado = page.getByRole('region', { name: 'Estado del distributivo' });
  await expect(estado).toContainText('Publicado · versión 1');

  await page.getByRole('button', { name: 'Iniciar una reforma' }).focus();
  await page.keyboard.press('Enter');
  const dialogo = page.getByRole('dialog', { name: 'Iniciar una reforma' });
  await expect(dialogo).toContainText('Se creará la versión 2, una reforma de la versión 1');
  await expect(dialogo.getByRole('button', { name: 'Cancelar' })).toBeFocused();
  // axe mide el contraste: primero, que termine la animación de apertura.
  await expect(page.locator('.MuiDialog-container')).toHaveCSS('opacity', '1');
  await sinFallas(page);
  // Con el teclado: del botón «Cancelar» al motivo, y de ahí a «Iniciar la reforma».
  await page.keyboard.press('Shift+Tab');
  await expect(dialogo.getByLabel(/Motivo de la reforma/)).toBeFocused();
  await page.keyboard.type(MOTIVO);
  await page.keyboard.press('Tab');
  await page.keyboard.press('Tab');
  await expect(dialogo.getByRole('button', { name: 'Iniciar la reforma' })).toBeFocused();
  await page.keyboard.press('Enter');

  await expect(estado).toContainText('Consolidación · versión 2');
  await expect(estado).toContainText(
    'Reforma de la versión 1 en curso: versión 2, iniciada por vicerrectorado.demo el 20/11/26, 10:30',
  );
  await expect(estado).toContainText(MOTIVO);
  await expect(estado).toContainText('Vigente hasta que se publique la reforma.');
  await expect(page.getByRole('dialog')).toHaveCount(0);
  expect(JSON.parse(cuerpo)).toEqual({ motivo: MOTIVO });
  await sinFallas(page);
});

// F13-H02: el documento firmable no se pudo generar; el Responsable lo genera con «Generar el PDF».
test('el Responsable genera el PDF que falló y la sección es accesible en cada estado', async ({
  page,
}) => {
  let generado = false;
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({
      json: {
        periodo: '2026-2',
        etapa: 'CONGELADO_EN_FIRMA',
        nombreDeEtapa: 'En firma',
        version: 1,
        parciales: [{ carrera: 'TDS', enviado: true, pendienteDeConfirmar: false }],
        acciones: [],
        transiciones: [],
        congelacion: {
          version: 1,
          hash: 'e'.repeat(64),
          quien: 'vicerrectorado.demo',
          momento: '2026-11-10T15:30:00Z',
        },
      },
    }),
  );
  const estadoDelDocumento = () =>
    generado
      ? {
          periodo: '2026-2',
          version: 1,
          estado: 'GENERADO',
          documento: {
            sha256: 'f'.repeat(64),
            hashContenido: 'e'.repeat(64),
            generadoPor: 'consolidacion.demo',
            generadoEn: '2026-11-10T15:40:00Z',
          },
          acciones: [],
          cadena: [],
        }
      : {
          periodo: '2026-2',
          version: 1,
          estado: 'FALLIDA',
          motivo: 'Falta el nombre del Rector.',
          acciones: ['GENERAR'],
          cadena: [],
        };
  await page.route('**/api/firma/periodos/*/documento', async (ruta) => {
    if (ruta.request().method() === 'POST') {
      generado = true;
    }
    await ruta.fulfill({ json: estadoDelDocumento() });
  });
  await abrirConsolidado(page, () => ({
    periodo: '2026-2',
    creado: true,
    modificable: true,
    enRevision: true,
    versionCongelada: true,
    version: 1,
    desactualizado: false,
    carreras: [],
    totales: HORAS,
    abiertas: { duras: 0, blandas: 0 },
  }));

  const estado = page.getByRole('region', { name: 'Estado del distributivo' });
  await expect(estado.getByRole('alert')).toContainText('El PDF no se pudo generar');
  await expect(estado.getByRole('alert')).toContainText('Falta el nombre del Rector.');
  await sinFallas(page);
  await estado.getByRole('button', { name: 'Generar el PDF' }).click();
  await expect(estado).toContainText('Documento firmable generado el 10/11/26, 10:40');
  await expect(estado.getByRole('button', { name: 'Generar el PDF' })).toHaveCount(0);
  await sinFallas(page);
});

// F16-H02, D-110: el Vicerrector ve la cadena de firmas, con F2 en turno, y es accesible.
test('el Vicerrector ve la cadena de firmas con F2 en turno, y es accesible', async ({ page }) => {
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({
      json: {
        periodo: '2026-2',
        etapa: 'CONGELADO_EN_FIRMA',
        nombreDeEtapa: 'En firma',
        version: 1,
        parciales: [{ carrera: 'TDS', enviado: true, pendienteDeConfirmar: false }],
        acciones: [],
        transiciones: [],
        congelacion: {
          version: 1,
          hash: 'e'.repeat(64),
          quien: 'vicerrectorado.demo',
          momento: '2026-11-10T15:30:00Z',
        },
      },
    }),
  );
  await page.route('**/api/firma/periodos/*/documento', (ruta) =>
    ruta.fulfill({
      json: {
        periodo: '2026-2',
        version: 1,
        estado: 'GENERADO',
        documento: {
          sha256: 'f'.repeat(64),
          hashContenido: 'e'.repeat(64),
          generadoPor: 'sistema',
          generadoEn: '2026-11-10T15:40:00Z',
        },
        acciones: [],
        cadena: [
          {
            orden: 1,
            rotulo: 'Elaborado por',
            firmante: 'PÉREZ ANA',
            estado: 'FIRMADO',
            firmadoEn: '2026-11-18T15:04:05Z',
          },
          { orden: 2, rotulo: 'Revisado por', firmante: 'LÓPEZ LUIS', estado: 'EN_TURNO' },
          { orden: 3, rotulo: 'Aprobado por', firmante: 'MORA EVA', estado: 'PENDIENTE' },
        ],
      },
    }),
  );
  await abrirConsolidado(
    page,
    () => ({
      periodo: '2026-2',
      creado: true,
      modificable: true,
      enRevision: true,
      versionCongelada: true,
      version: 1,
      desactualizado: false,
      carreras: [],
      totales: HORAS,
      abiertas: { duras: 0, blandas: 0 },
    }),
    VICERRECTORADO,
  );

  const cadena = page.getByRole('list', { name: 'Cadena de firmas' });
  await expect(cadena.getByRole('listitem')).toHaveCount(3);
  await expect(cadena.getByRole('listitem').nth(0)).toContainText('Firmado el 18/11/26, 10:04');
  await expect(cadena.getByRole('listitem').nth(1)).toContainText('F2 · Revisado por · LÓPEZ LUIS');
  await expect(cadena.getByRole('listitem').nth(1)).toContainText('En turno');
  await expect(cadena.getByRole('listitem').nth(2)).toContainText('Pendiente');
  await sinFallas(page);
});

// F12-H03 (D-114): la tarjeta del flujo con el plazo de la etapa y las etapas activas; vencido, con
// texto y no solo color. axe-core en los dos estados, que miden el contraste del borde y del texto.
for (const [estado, diasRestantes, texto] of [
  ['A_TIEMPO', 2, 'Faltan 2 días.'],
  ['VENCIDO', -3, 'Vencido hace 3 días.'],
] as const) {
  test(`la tarjeta muestra el plazo ${estado} y las etapas, y es accesible`, async ({ page }) => {
    await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
      ruta.fulfill({
        json: {
          periodo: '2026-2',
          etapa: 'EN_CONSOLIDACION',
          nombreDeEtapa: 'Consolidación',
          version: 1,
          parciales: [],
          acciones: [],
          transiciones: [],
          plazo: {
            etapa: 'EN_CONSOLIDACION',
            llegada: '2026-11-04T15:00:00Z',
            dias: 5,
            fechaLimite: '2026-11-09',
            diasRestantes,
            estado,
          },
          etapas: [
            {
              etapa: 'BORRADOR_CARRERA',
              nombre: 'Propuesta de carrera',
              plazoDias: 15,
              actual: false,
            },
            { etapa: 'EN_CONSOLIDACION', nombre: 'Consolidación', plazoDias: 5, actual: true },
            { etapa: 'PUBLICADO', nombre: 'Publicado', actual: false },
          ],
        },
      }),
    );
    await abrirConsolidado(page);

    const plazo = page.getByRole('group', { name: 'Plazo de la etapa' });
    await expect(plazo).toContainText(
      `En «Consolidación» desde el 04/11/2026. Fecha límite: 09/11/2026. ${texto}`,
    );
    await expect(plazo.getByText('Plazo vencido')).toHaveCount(estado === 'VENCIDO' ? 1 : 0);
    const etapas = page.getByRole('list', { name: 'Etapas del flujo' }).getByRole('listitem');
    await expect(etapas).toHaveCount(3);
    await expect(etapas.nth(1)).toHaveAttribute('aria-current', 'step');
    await sinFallas(page);
  });
}

// F09-H01 (FR-015, aclaración 5): en la fila de cada carrera de la tarjeta del flujo, la descarga
// del PDF de su último envío; en otro estado, el estado en texto.
test('descarga el PDF del parcial de cada carrera desde la tarjeta del flujo y es accesible', async ({
  page,
}) => {
  const ultimos = {
    TDS: '3f2504e0-4f89-41d3-9a0c-0305e82c3301',
    DS: '3f2504e0-4f89-41d3-9a0c-0305e82c3302',
  };
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({
      json: {
        periodo: '2026-2',
        etapa: 'EN_CONSOLIDACION',
        nombreDeEtapa: 'Consolidación',
        version: 1,
        parciales: (['TDS', 'DS'] as const).map((carrera) => ({
          carrera,
          enviado: true,
          pendienteDeConfirmar: false,
          ultimoEnvio: { id: ultimos[carrera], conPdf: true },
        })),
        acciones: [],
        transiciones: [],
      },
    }),
  );
  const envio = (carrera: 'TDS' | 'DS', estado: string) => ({
    envio: ultimos[carrera],
    carrera,
    version: 1,
    hashParcial: 'e'.repeat(64),
    enviadoPor: 'coordinacion.demo',
    enviadoEn: '2026-12-04T15:32:10Z',
    estado,
    ...(estado === 'GENERADA'
      ? { sha256: 'b'.repeat(64), tamano: 2048, paginas: 2 }
      : { motivo: 'No se pudo generar el PDF.' }),
    acciones: [],
  });
  await page.route('**/api/firma/periodos/*/parciales/pdf', (ruta) =>
    ruta.fulfill({
      json: { periodo: '2026-2', envios: [envio('DS', 'FALLIDA'), envio('TDS', 'GENERADA')] },
    }),
  );
  await page.route(`**/api/firma/periodos/*/parciales/pdf/${ultimos.TDS}/archivo`, (ruta) =>
    ruta.fulfill({
      body: '%PDF-1.7',
      headers: {
        'Content-Type': 'application/pdf',
        'Content-Disposition': 'attachment; filename="parcial-2026-2-TDS-v1-20261204T153210Z.pdf"',
      },
    }),
  );
  await abrirConsolidado(page);

  const estado = page.getByRole('region', { name: 'Estado del distributivo' });
  const boton = estado.getByRole('button', { name: 'Descargar el PDF del parcial de TDS' });
  await expect(boton).toBeVisible();
  await expect(estado).toContainText('PDF del parcial: no se pudo generar');
  await expect(
    estado.getByRole('button', { name: 'Descargar el PDF del parcial de DS' }),
  ).toHaveCount(0);
  await sinFallas(page);
  const descarga = page.waitForEvent('download');
  await boton.click();
  expect((await descarga).suggestedFilename()).toBe('parcial-2026-2-TDS-v1-20261204T153210Z.pdf');
});

// F11-H01, D-127: en la revisión, el consolidado dice la versión del ajuste y lista los ajustes con
// su motivo; aprobar con inconsistencias abiertas no congela, dice cuántas y lleva al panel.
test('el Vicerrector ve los ajustes de la revisión y no aprueba con inconsistencias abiertas', async ({
  page,
}) => {
  let aprobaciones = 0;
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({
      json: {
        periodo: '2026-2',
        etapa: 'EN_REVISION_VRA',
        nombreDeEtapa: 'Revisión del Vicerrectorado',
        version: 3,
        parciales: [{ carrera: 'TDS', enviado: true, pendienteDeConfirmar: false }],
        acciones: ['APROBAR_CONTENIDO', 'AJUSTAR'],
        transiciones: [],
      },
    }),
  );
  await page.route('**/api/generacion/periodos/*/ajustes', (ruta) =>
    ruta.fulfill({
      json: {
        version: 3,
        motivo: 'AJUSTE',
        ajustes: [
          {
            id: '0f8b5a8e-3c43-4f39-9a3d-6c1f8b7a2e10',
            tipo: 'ACTIVIDAD_GUARDADA',
            carrera: 'TDS',
            docente: '0109990010',
            objeto: { actividad: '140-b' },
            anterior: { horas: '4' },
            nuevo: { horas: '5' },
            motivo: 'Corrección pedida por el Consejo Académico',
            por: 'vicerrectorado.demo',
            en: '2026-11-21T15:00:00Z',
          },
        ],
      },
    }),
  );
  await page.route('**/api/validacionocs/periodos/*/aprobacion', async (ruta) => {
    aprobaciones++;
    await ruta.fulfill({
      status: 409,
      json: {
        titulo: 'Inconsistencias abiertas',
        descripcion:
          'Quedan inconsistencias abiertas. Corrige las duras y justifica las blandas en el panel de inconsistencias.',
        codigo: 'VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS',
        detalles: [
          { campo: 'inconsistencias', descripcion: 'Quedan 2: 1 dura y 1 blanda sin justificar.' },
        ],
      },
    });
  });
  await abrirConsolidado(
    page,
    () => ({
      periodo: '2026-2',
      creado: true,
      modificable: true,
      enRevision: true,
      versionCongelada: false,
      version: 3,
      motivoDeVersion: 'AJUSTE',
      desactualizado: false,
      carreras: [
        {
          carrera: 'TDS',
          estado: 'ENVIADO',
          paralelos: 3,
          propuestos: 3,
          completo: true,
          horas: HORAS,
        },
      ],
      totales: HORAS,
      abiertas: { duras: 1, blandas: 1 },
      consolidacion: { por: 'consolidacion.demo', en: '2026-11-02T15:00:00Z' },
    }),
    VICERRECTORADO,
  );

  await expect(page.getByText('Versión 3 · ajuste del Vicerrector')).toBeVisible();
  const tabla = page.getByRole('table', { name: /Los ajustes del Vicerrector/ });
  await expect(tabla.getByText('Corrección pedida por el Consejo Académico')).toBeVisible();
  await expect(tabla.getByText('Actividad 140-b: horas 4 → horas 5')).toBeVisible();
  const enlaces = page.getByRole('navigation', { name: 'Ajustar el distributivo' });
  await expect(enlaces.getByRole('link', { name: 'Ajustar propuestas' })).toBeVisible();
  await sinFallas(page);

  await page.getByRole('button', { name: 'Aprobar el contenido' }).click();
  const dialogo = page.getByRole('dialog', { name: 'Aprobar el contenido' });
  await dialogo.getByRole('button', { name: 'Aprobar y congelar' }).click();
  const aviso = dialogo.getByRole('alert');
  await expect(aviso).toContainText('Inconsistencias abiertas');
  await expect(aviso).toContainText('Quedan 2: 1 dura y 1 blanda sin justificar.');
  await sinFallas(page);
  expect(aprobaciones).toBe(1);

  await page.route('**/api/generacion/periodos/*/inconsistencias', (ruta) =>
    ruta.fulfill({
      json: {
        periodo: '2026-2',
        creado: true,
        modificable: true,
        enRevision: true,
        versionCongelada: false,
        version: 3,
        abiertas: { duras: 1, blandas: 1 },
        inconsistencias: [],
        sinEvaluar: [],
      },
    }),
  );
  await aviso.getByRole('link', { name: 'Ir al panel de inconsistencias' }).click();
  await expect(page).toHaveURL(/\/inconsistencias\?periodo=2026-2$/);
  await expect(
    page.getByRole('heading', { level: 1, name: 'Panel de inconsistencias' }),
  ).toBeVisible();
});

// F11-H02, D-129: el Vicerrector devuelve el consolidado a consolidación con una observación, con
// el teclado; una corta muestra el error junto al campo. axe-core con el diálogo abierto, con el
// error y con el aviso de la observación en la tarjeta (SC-008).
test('el Vicerrector devuelve el consolidado con una observación y es accesible', async ({
  page,
}) => {
  const OBSERVACION = 'Rehaz la justificación de Software.';
  let devuelto = false;
  let cuerpo = '';
  const flujo = () => ({
    periodo: '2026-2',
    etapa: devuelto ? 'EN_CONSOLIDACION' : 'EN_REVISION_VRA',
    nombreDeEtapa: devuelto ? 'Consolidación' : 'Revisión del Vicerrectorado',
    version: 1,
    parciales: [{ carrera: 'TDS', enviado: true, pendienteDeConfirmar: false }],
    acciones: devuelto ? [] : ['APROBAR_CONTENIDO', 'DEVOLVER_CONSOLIDADO'],
    transiciones: [],
    ...(devuelto
      ? {
          devolucionDeRevision: {
            por: 'vicerrectorado.demo',
            en: '2026-11-21T15:30:00Z',
            observacion: OBSERVACION,
          },
        }
      : {}),
  });
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({ json: flujo() }),
  );
  await page.route('**/api/validacionocs/periodos/*/devolucion-de-revision', async (ruta) => {
    cuerpo = ruta.request().postData() ?? '';
    devuelto = true;
    await ruta.fulfill({ json: flujo() });
  });
  await page.route('**/api/generacion/periodos/*/ajustes', (ruta) =>
    ruta.fulfill({ json: { version: 1, ajustes: [] } }),
  );
  await abrirConsolidado(
    page,
    () => ({
      periodo: '2026-2',
      creado: true,
      modificable: true,
      enRevision: !devuelto,
      version: 1,
      desactualizado: false,
      carreras: [
        {
          carrera: 'TDS',
          estado: 'ENVIADO',
          paralelos: 3,
          propuestos: 3,
          completo: true,
          horas: HORAS,
        },
      ],
      totales: HORAS,
      abiertas: { duras: 0, blandas: 0 },
      consolidacion: { por: 'consolidacion.demo', en: '2026-11-02T15:00:00Z' },
    }),
    VICERRECTORADO,
  );
  const estado = page.getByRole('region', { name: 'Estado del distributivo' });
  await expect(estado).toContainText('Revisión del Vicerrectorado · versión 1');

  await page.getByRole('button', { name: 'Devolver a consolidación' }).focus();
  await page.keyboard.press('Enter');
  const dialogo = page.getByRole('dialog', { name: 'Devolver a consolidación' });
  await expect(dialogo.getByRole('button', { name: 'Cancelar' })).toBeFocused();
  await expect(page.locator('.MuiDialog-container')).toHaveCSS('opacity', '1');
  await sinFallas(page);
  // Con el teclado: de «Cancelar» a la observación; una corta deja el error junto al campo.
  await page.keyboard.press('Shift+Tab');
  const campo = dialogo.getByLabel(/Observación/);
  await expect(campo).toBeFocused();
  await page.keyboard.type('corta');
  await expect(campo).toHaveAttribute('aria-invalid', 'true');
  await expect(dialogo).toContainText('Escribe qué hay que corregir, de 10 a 500 caracteres.');
  await expect(dialogo.getByRole('button', { name: 'Devolver' })).toBeDisabled();
  await sinFallas(page);
  await campo.fill(OBSERVACION);
  await dialogo.getByRole('button', { name: 'Devolver' }).focus();
  await page.keyboard.press('Enter');

  await expect(estado).toContainText('Consolidación · versión 1');
  await expect(
    estado.getByRole('note', {
      name: 'Devuelto desde la revisión por vicerrectorado.demo el 21/11/26, 10:30',
    }),
  ).toContainText(OBSERVACION);
  await expect(page.getByRole('dialog')).toHaveCount(0);
  expect(JSON.parse(cuerpo)).toEqual({ observacion: OBSERVACION });
  await sinFallas(page);
});
