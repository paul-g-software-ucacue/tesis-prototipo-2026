// F03-H03 en un navegador, con la API simulada: el Vicerrector oferta una asignatura de 4 horas en
// 3 paralelos y ve 12 horas a cubrir; retira uno y ve 8. También la accesibilidad de «Oferta del
// periodo» y de sus diálogos con axe-core (WCAG 2.1 AA). Y F06-H02: la sugerencia de docentes de una
// asignatura-paralelo, con su desglose. Y F06-H03: proponer con y sin justificación. Y F12-H02: el
// coordinador envía el parcial de su carrera, y después ya no propone.
import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';
import { ingresar, simularApi } from './simulacion';

interface Paralelo {
  periodo: string;
  asignatura: string;
  paralelo: string;
  jornada: string;
  modalidad: string;
  estudiantes: number;
  horasSemanales?: number;
  sede?: string;
  estado: string;
}

const VICERRECTOR = {
  estado: 200,
  cuerpo: {
    usuario: 'vicerrectorado.demo',
    nombre: 'Vicerrector académico (demo)',
    roles: ['VICERRECTOR'],
    permisos: ['DISTRIBUTIVO:LECTURA', 'DISTRIBUTIVO:ESCRITURA'],
  },
};

const PERIODOS = [
  {
    codigo: '2026-2',
    nombre: 'Periodo 2026-2',
    inicio: '2026-09-01',
    fin: '2027-02-28',
    estado: 'PLANIFICACION',
  },
];

const DS = {
  codigo: '550613A01-P-0301',
  nombre: 'DESARROLLO DE SOFTWARE',
  siglas: 'DS',
  sede: 'MATRIZ',
  nivelFormacion: 'TECNOLOGICO_SUPERIOR',
  modalidad: 'PRESENCIAL',
  jornadas: ['NOCTURNA'],
  campoAmplio: '06',
  campoEspecifico: '061',
  numeroCiclos: 5,
  estado: 'VIGENTE',
  mallas: [{ codigo: 'DS-2019', estado: 'VIGENTE', asignaturas: 1, horasSemanalesClase: 4 }],
};

const CAMPO = { codigo: '06', nombre: 'Tecnologías de la información y la comunicación' };

const POO = {
  codigo: 'DS-P-II-POO-204',
  carrera: DS.codigo,
  malla: 'DS-2019',
  nombre: 'PROGRAMACIÓN ORIENTADA A OBJETOS',
  ciclo: 2,
  unidadOrganizacionCurricular: 'PROFESIONAL',
  horasSemanalesClase: 4,
  troncoComun: false,
  campoAmplio: CAMPO,
  campoEspecifico: '061',
  palabrasClave: ['programación', 'objetos'],
  activa: true,
};

// La oferta en memoria, con los totales que calcularía Académico.
async function simularAcademico(pagina: Page, iniciales: Paralelo[]) {
  const oferta: Paralelo[] = structuredClone(iniciales);
  const respuesta = (una: Paralelo) => ({
    ...una,
    nombre: POO.nombre,
    carrera: DS.codigo,
    malla: POO.malla,
    ciclo: POO.ciclo,
    sede: una.sede ?? DS.sede,
    sedeIndicada: una.sede !== undefined,
    horasSemanales: una.horasSemanales ?? POO.horasSemanalesClase,
    horasIndicadas: una.horasSemanales !== undefined,
    horasDeLaAsignatura: POO.horasSemanalesClase,
    porEncimaDeLaAsignatura: false,
    troncoComun: POO.troncoComun,
    campoAmplio: CAMPO,
    campoEspecifico: POO.campoEspecifico,
    palabrasClave: POO.palabrasClave,
  });
  const delPeriodo = () => {
    const ofertadas = oferta.filter((una) => una.estado === 'OFERTADA');
    const total = ofertadas.reduce(
      (suma, una) => suma + (una.horasSemanales ?? POO.horasSemanalesClase),
      0,
    );
    return {
      periodo: '2026-2',
      estadoDelPeriodo: 'PLANIFICACION',
      modificable: true,
      horasACubrir: total,
      carreras:
        oferta.length === 0
          ? []
          : [
              {
                carrera: DS.codigo,
                nombre: DS.nombre,
                horasACubrir: total,
                asignaturas: [
                  {
                    asignatura: POO.codigo,
                    nombre: POO.nombre,
                    ciclo: POO.ciclo,
                    paralelos: ofertadas.length,
                    horasACubrir: total,
                  },
                ],
              },
            ],
      asignaturasParalelo: [...oferta]
        .sort((a, b) => a.paralelo.localeCompare(b.paralelo))
        .map(respuesta),
    };
  };
  await pagina.route('**/api/generacion/periodos/*/parciales', (ruta) =>
    ruta.fulfill({ json: { creado: false, parciales: [] } }),
  );
  await pagina.route('**/api/academico/periodos', (ruta) => ruta.fulfill({ json: PERIODOS }));
  await pagina.route('**/api/academico/carreras', (ruta) => ruta.fulfill({ json: [DS] }));
  await pagina.route('**/api/academico/unidades', (ruta) =>
    ruta.fulfill({
      json: [{ codigo: 'MATRIZ', tipo: 'SEDE_MATRIZ', nombre: 'Sede matriz', activa: true }],
    }),
  );
  await pagina.route(/\/api\/academico\/carreras\/[^/]+\/asignaturas$/, (ruta) =>
    ruta.fulfill({ json: [POO] }),
  );
  await pagina.route('**/api/academico/periodos/2026-2/oferta', async (ruta) => {
    if (ruta.request().method() === 'POST') {
      const nueva = {
        ...(ruta.request().postDataJSON() as Omit<Paralelo, 'periodo' | 'estado'>),
        periodo: '2026-2',
        estado: 'OFERTADA',
      };
      oferta.push(nueva);
      await ruta.fulfill({ status: 201, json: respuesta(nueva) });
      return;
    }
    await ruta.fulfill({ json: delPeriodo() });
  });
  await pagina.route(/\/oferta\/[^/]+\/[^/]+\/estado$/, async (ruta) => {
    const [, asignatura, paralelo] =
      /oferta\/([^/]+)\/([^/]+)\/estado$/.exec(ruta.request().url()) ?? [];
    const una = oferta.find(
      (candidata) => candidata.asignatura === asignatura && candidata.paralelo === paralelo,
    );
    if (!una) {
      await ruta.fulfill({ status: 404, json: {} });
      return;
    }
    una.estado = (ruta.request().postDataJSON() as { estado: string }).estado;
    await ruta.fulfill({ json: respuesta(una) });
  });
}

function nocturna(paralelo: string): Paralelo {
  return {
    periodo: '2026-2',
    asignatura: POO.codigo,
    paralelo,
    jornada: 'NOCTURNA',
    modalidad: 'PRESENCIAL',
    estudiantes: 28,
    estado: 'OFERTADA',
  };
}

async function abrirOferta(
  pagina: Page,
  iniciales: Paralelo[] = [],
  sesion: typeof VICERRECTOR = VICERRECTOR,
) {
  await simularApi(pagina, { sesion });
  await simularAcademico(pagina, iniciales);
  await pagina.goto('/iniciar-sesion');
  await ingresar(pagina, sesion.cuerpo.usuario);
  await pagina.getByRole('link', { name: 'Oferta del periodo' }).click();
  await expect(pagina.getByRole('heading', { level: 1, name: 'Oferta del periodo' })).toBeVisible();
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

test('el Vicerrector oferta una asignatura de 4 horas en 3 paralelos, ve 12 horas y con uno retirado 8', async ({
  page,
}) => {
  await abrirOferta(page);

  for (const paralelo of ['A_NOCTURNA', 'B_NOCTURNA', 'C_NOCTURNA']) {
    await page.getByRole('button', { name: 'Ofertar asignatura' }).click();
    const dialogo = page.getByRole('dialog', { name: 'Ofertar asignatura' });
    await dialogo.getByLabel('Carrera').selectOption(DS.codigo);
    await dialogo.getByRole('combobox', { name: 'Asignatura' }).selectOption(POO.codigo);
    await dialogo.getByLabel('Paralelo').fill(paralelo);
    await dialogo.getByLabel('Estudiantes previstos').fill('28');
    await dialogo.getByRole('button', { name: 'Ofertar' }).click();
    await expect(dialogo).toBeHidden();
  }

  await expect(page.getByText('Horas a cubrir: 12 h')).toBeVisible();
  const tabla = page.getByRole('table', { name: 'Oferta de DESARROLLO DE SOFTWARE' });
  await expect(tabla).toContainText('3 paralelos');

  await page.getByRole('button', { name: `Retirar ${POO.codigo} C_NOCTURNA` }).click();
  await page
    .getByRole('dialog', { name: `Retirar ${POO.codigo} de C_NOCTURNA` })
    .getByRole('button', { name: 'Retirar' })
    .click();
  await expect(page.getByText('Horas a cubrir: 8 h')).toBeVisible();
  await expect(tabla).toContainText(
    'C_NOCTURNA · Nocturna · Presencial · 28 estudiantes · 4 h · Retirada',
  );
});

test('la oferta del periodo', async ({ page }) => {
  await abrirOferta(page, [
    nocturna('A_NOCTURNA'),
    { ...nocturna('B_NOCTURNA'), estado: 'RETIRADA' },
  ]);
  await expect(page.getByRole('table', { name: 'Oferta de DESARROLLO DE SOFTWARE' })).toBeVisible();

  await sinFallas(page);
});

for (const [boton, titulo] of [
  ['Ofertar asignatura', 'Ofertar asignatura'],
  [`Corregir ${POO.codigo} A_NOCTURNA`, `Corregir ${POO.codigo} en A_NOCTURNA`],
  [`Retirar ${POO.codigo} A_NOCTURNA`, `Retirar ${POO.codigo} de A_NOCTURNA`],
] as const) {
  test(`el diálogo «${titulo}»`, async ({ page }) => {
    await abrirOferta(page, [nocturna('A_NOCTURNA')]);
    await expect(
      page.getByRole('table', { name: 'Oferta de DESARROLLO DE SOFTWARE' }),
    ).toBeVisible();
    await page.getByRole('button', { name: boton }).click();
    const dialogo = page.getByRole('dialog', { name: titulo });
    await expect(dialogo).toBeVisible();
    // Sin esperar a que termine la transición, axe mide el contraste a media opacidad.
    await expect(page.locator('.MuiDialog-container')).toHaveCSS('opacity', '1');
    if (boton === 'Ofertar asignatura') {
      await dialogo.getByLabel('Carrera').selectOption(DS.codigo);
      await expect(dialogo.getByRole('combobox', { name: 'Asignatura' })).toBeVisible();
    }

    await sinFallas(page);
  });
}

const SUGERENCIA = {
  periodo: '2026-2',
  asignatura: POO.codigo,
  nombre: POO.nombre,
  paralelo: 'A_NOCTURNA',
  horasDelParalelo: 4,
  troncoComun: false,
  version: 2,
  minimoAfinidad: 2,
  fueraPorElMinimo: 1,
  candidatos: [
    {
      identificacion: '0109990010',
      nombre: 'PERALTA MALDONADO JUAN ANDRES',
      dedicacion: 'TC',
      horasContratadas: 40,
      horasDisponibles: 37.5,
      horasEnOtrasCarreras: 2.5,
      horasSuficientes: true,
      puntaje: {
        asignatura: POO.codigo,
        nombre: POO.nombre,
        total: 7,
        topeAplicado: false,
        desglose: [
          {
            tipo: 'CUARTO_NIVEL',
            nombre: 'MÁSTER EN TELEMÁTICA',
            coincidencia: 'CAMPO_ESPECIFICO',
            aporte: 7,
          },
        ],
      },
    },
    {
      identificacion: '0109990020',
      nombre: 'TORRES LEON LUIS',
      dedicacion: 'TP',
      horasContratadas: 10,
      horasDisponibles: 2,
      horasEnOtrasCarreras: 8,
      horasSuficientes: false,
      puntaje: {
        asignatura: POO.codigo,
        nombre: POO.nombre,
        total: 9,
        topeAplicado: false,
        desglose: [],
      },
    },
  ],
  bajoElMinimo: [
    {
      identificacion: '0109990040',
      nombre: 'VERA CAMPOS ROSA',
      dedicacion: 'TC',
      horasContratadas: 40,
      horasDisponibles: 40,
      horasEnOtrasCarreras: 0,
      horasSuficientes: true,
      puntaje: {
        asignatura: POO.codigo,
        nombre: POO.nombre,
        total: 1,
        topeAplicado: false,
        desglose: [],
      },
    },
  ],
  distributivoCreado: true,
};

test('la sugerencia de docentes de una asignatura-paralelo, con su desglose', async ({ page }) => {
  await page.route('**/api/generacion/periodos/*/oferta/*/*/sugerencia', (ruta) =>
    ruta.fulfill({ json: SUGERENCIA }),
  );
  await abrirOferta(page, [nocturna('A_NOCTURNA')]);

  await page.getByRole('button', { name: `Sugerencia de ${POO.codigo} A_NOCTURNA` }).click();

  const dialogo = page.getByRole('dialog', {
    name: `Docentes sugeridos para ${POO.nombre} · A_NOCTURNA`,
  });
  await expect(page.locator('.MuiDialog-container')).toHaveCSS('opacity', '1');
  await expect(dialogo.getByRole('button', { name: 'Docentes bajo el mínimo (1)' })).toBeVisible();
  await expect(
    dialogo.getByText(
      'Tiempo completo · 40 h contratadas · 37,5 h disponibles · 2,5 h en otras carreras y unidades',
    ),
  ).toBeVisible();
  await expect(dialogo.getByText('Sin horas suficientes')).toBeVisible();

  await dialogo.getByRole('button', { name: /PERALTA MALDONADO/ }).click();
  await expect(
    dialogo.getByText('Título de cuarto nivel: MÁSTER EN TELEMÁTICA · campo específico · 7 puntos'),
  ).toBeVisible();

  await sinFallas(page);
});

const COORDINADOR = {
  estado: 200,
  cuerpo: {
    usuario: 'coordinacion.demo',
    nombre: 'Coordinación (demo)',
    roles: ['COORDINADOR_CARRERA'],
    permisos: [
      'OFERTA:LECTURA:PROPIO',
      'OFERTA:ESCRITURA:PROPIO',
      'DISTRIBUTIVO:LECTURA:PROPIO',
      'DOCENTES:LECTURA',
    ],
  },
};

/** El coordinador abre la sugerencia; cada propuesta queda en los parciales simulados. */
async function abrirComoCoordinador(pagina: Page, { pideTexto = false } = {}) {
  const propuestas: unknown[] = [];
  await pagina.route('**/api/generacion/periodos/*/oferta/*/*/sugerencia', (ruta) =>
    ruta.fulfill({ json: SUGERENCIA }),
  );
  await pagina.route('**/api/generacion/periodos/*/oferta/*/*/propuesta', async (ruta) => {
    const { docente, texto } = ruta.request().postDataJSON() as {
      docente: string;
      texto?: string;
    };
    if (pideTexto && !texto) {
      await ruta.fulfill({
        json: {
          guardada: false,
          advertencia: {
            regla: 'RN-19',
            titulo: 'Falta la justificación',
            descripcion: 'Este docente está bajo el mínimo de afinidad.',
          },
        },
      });
      return;
    }
    const propuesta = {
      asignatura: POO.codigo,
      paralelo: 'A_NOCTURNA',
      docente,
      nombreDocente: 'PROPUESTO DEL SERVIDOR',
      justificacion: texto ? 'EXCEPCION' : 'AFINIDAD',
      texto,
      retirada: false,
      horasSuficientes: true,
      ...(texto ? { inconsistencia: { regla: 'RN-19', estado: 'JUSTIFICADA' } } : {}),
    };
    propuestas.push(propuesta);
    await ruta.fulfill({ json: { guardada: true, propuesta } });
  });
  await abrirOferta(pagina, [nocturna('A_NOCTURNA')], COORDINADOR);
  await pagina.route('**/api/generacion/periodos/*/parciales', (ruta) =>
    ruta.fulfill({
      json: {
        creado: true,
        parciales: [
          {
            carrera: DS.codigo,
            estado: 'EN_ELABORACION',
            ofertadas: 1,
            conPropuesta: propuestas.length,
            completo: propuestas.length === 1,
            propuestas,
          },
        ],
      },
    }),
  );
  await pagina.getByRole('button', { name: `Sugerencia de ${POO.codigo} A_NOCTURNA` }).click();
  await expect(pagina.locator('.MuiDialog-container').first()).toHaveCSS('opacity', '1');
  return pagina.getByRole('dialog', { name: /^Docentes sugeridos para/ });
}

test('el coordinador propone a un candidato y ve el parcial completo', async ({ page }) => {
  const dialogo = await abrirComoCoordinador(page);

  await dialogo.getByRole('button', { name: /^Proponer a PERALTA/ }).click();

  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page.getByText('Propuesto: PROPUESTO DEL SERVIDOR · Afinidad')).toBeVisible();
  await expect(page.getByText('1 de 1 propuestas')).toBeVisible();
  await expect(page.getByText('Parcial completo')).toBeVisible();
  await sinFallas(page);
});

test('si el servidor pide la justificación, abre el campo, sin error, y guarda', async ({
  page,
}) => {
  const dialogo = await abrirComoCoordinador(page, { pideTexto: true });

  await dialogo
    .getByRole('button', { name: /^Proponer a / })
    .first()
    .click();

  const justificar = page.getByRole('dialog', { name: /^Justificar a / });
  await expect(page.locator('.MuiDialog-container').last()).toHaveCSS('opacity', '1');
  await expect(justificar.getByRole('status')).toContainText('Falta la justificación');
  await expect(justificar.getByRole('alert')).toHaveCount(0);
  await sinFallas(page);

  await justificar.getByLabel(/Justificación/).fill('Dictó esta materia durante tres años');
  await justificar.getByRole('button', { name: 'Guardar propuesta' }).click();

  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page.getByText('Bajo el mínimo, justificada')).toBeVisible();
  await sinFallas(page);
});

test('proponer bajo el mínimo exige la justificación, y el diálogo es accesible', async ({
  page,
}) => {
  const dialogo = await abrirComoCoordinador(page);

  await dialogo.getByRole('button', { name: 'Docentes bajo el mínimo (1)' }).click();
  await sinFallas(page);
  await dialogo
    .getByRole('button', { name: /^Proponer a / })
    .last()
    .click();

  const justificar = page.getByRole('dialog', { name: /^Justificar a / });
  await expect(page.locator('.MuiDialog-container').last()).toHaveCSS('opacity', '1');
  await justificar.getByRole('button', { name: 'Guardar propuesta' }).click();
  await expect(justificar.getByText(/en 10 a 500 caracteres/)).toBeVisible();
  await sinFallas(page);

  await justificar.getByLabel(/Justificación/).fill('Dictó esta materia durante tres años');
  await justificar.getByRole('button', { name: 'Guardar propuesta' }).click();

  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page.getByText('Propuesto: PROPUESTO DEL SERVIDOR · Excepción')).toBeVisible();
  await expect(page.getByText('Dictó esta materia durante tres años')).toBeVisible();
  await sinFallas(page);
});

// F12-H02: el coordinador envía su parcial; después la sugerencia ya no deja proponer.
test('el coordinador envía el parcial de su carrera y ya no propone', async ({ page }) => {
  let enviado = false;
  const flujo = () => ({
    periodo: '2026-2',
    etapa: 'BORRADOR_CARRERA',
    nombreDeEtapa: 'Propuesta de carrera',
    version: 1,
    parciales: [
      enviado
        ? {
            carrera: DS.codigo,
            enviado: true,
            pendienteDeConfirmar: false,
            enviadoPor: 'coordinacion.demo',
            enviadoEn: '2026-11-07T17:02:14Z',
          }
        : { carrera: DS.codigo, enviado: false, pendienteDeConfirmar: false },
    ],
    acciones: enviado ? [] : ['ENVIAR_PARCIAL'],
    transiciones: [],
  });
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({ json: flujo() }),
  );
  await page.route('**/api/validacionocs/periodos/*/parciales/*/envio', (ruta) => {
    enviado = true;
    return ruta.fulfill({ json: flujo() });
  });
  await page.route('**/api/generacion/periodos/*/oferta/*/*/sugerencia', (ruta) =>
    ruta.fulfill({ json: SUGERENCIA }),
  );
  await abrirOferta(page, [nocturna('A_NOCTURNA')], COORDINADOR);
  await page.route('**/api/generacion/periodos/*/parciales', (ruta) =>
    ruta.fulfill({
      json: {
        creado: true,
        parciales: [
          {
            carrera: DS.codigo,
            estado: enviado ? 'ENVIADO' : 'EN_ELABORACION',
            ofertadas: 1,
            conPropuesta: 0,
            completo: false,
            propuestas: [],
          },
        ],
      },
    }),
  );
  const estado = page.getByRole('region', { name: 'Estado del distributivo' });
  await expect(estado).toContainText(`${DS.nombre}: pendiente`);
  await sinFallas(page);

  await estado.getByRole('button', { name: 'Enviar parcial' }).click();
  const confirmar = page.getByRole('dialog', { name: `Enviar el parcial de ${DS.nombre}` });
  await expect(confirmar).toContainText('no podrás cambiar las propuestas ni las actividades');
  await confirmar.getByRole('button', { name: 'Enviar' }).click();

  await expect(estado).toContainText(`${DS.nombre}: enviado por coordinacion.demo`);
  await expect(estado.getByRole('button', { name: 'Enviar parcial' })).toHaveCount(0);
  await expect(
    page.getByText('Ya se envió el parcial: sus propuestas quedan en solo lectura.'),
  ).toBeVisible();
  await expect(page.getByText('No cambias la oferta, pero propones sus docentes.')).toHaveCount(0);
  await page.reload();
  await ingresar(page, COORDINADOR.cuerpo.usuario);
  await page.getByRole('link', { name: 'Oferta del periodo' }).click();
  await page.getByRole('button', { name: `Sugerencia de ${POO.codigo} A_NOCTURNA` }).click();
  const dialogo = page.getByRole('dialog', { name: /^Docentes sugeridos para/ });
  await expect(dialogo.getByText(/PERALTA/).first()).toBeVisible();
  await expect(dialogo.getByRole('button', { name: /^Proponer a/ })).toHaveCount(0);
});

// F12-H05: el coordinador ve la observación de su parcial devuelto y lo reenvía.
test('el coordinador ve por qué le devolvieron el parcial y puede reenviarlo', async ({ page }) => {
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({
      json: {
        periodo: '2026-2',
        etapa: 'BORRADOR_CARRERA',
        nombreDeEtapa: 'Propuesta de carrera',
        version: 1,
        parciales: [
          {
            carrera: DS.codigo,
            enviado: false,
            pendienteDeConfirmar: false,
            devolucion: {
              por: 'consolidacion.demo',
              en: '2026-11-08T22:10:00Z',
              observacion: 'Faltan docentes en los paralelos nocturnos.',
            },
          },
        ],
        acciones: ['ENVIAR_PARCIAL'],
        transiciones: [],
      },
    }),
  );
  await abrirOferta(page, [nocturna('A_NOCTURNA')], COORDINADOR);

  const estado = page.getByRole('region', { name: 'Estado del distributivo' });
  await expect(estado).toContainText(`${DS.nombre}: devuelto por consolidacion.demo`);
  await expect(estado).toContainText('Faltan docentes en los paralelos nocturnos.');
  await expect(estado.getByRole('button', { name: 'Reenviar parcial' })).toBeVisible();
  await sinFallas(page);
});

// F09-H01 (D-126): el PDF del parcial enviado, en la tarjeta del flujo. Generado, se descarga con
// el nombre del servidor; los envíos anteriores se abren; fallido, «Generar el PDF» lo genera.
const ULTIMO_ENVIO = '3f2504e0-4f89-41d3-9a0c-0305e82c3301';
const ENVIO_ANTERIOR = '3f2504e0-4f89-41d3-9a0c-0305e82c3302';

function pdfDelParcial(cambios: object = {}) {
  return {
    envio: ULTIMO_ENVIO,
    carrera: DS.codigo,
    version: 2,
    hashParcial: 'e'.repeat(64),
    enviadoPor: 'coordinacion.demo',
    enviadoEn: '2026-12-04T15:32:10Z',
    estado: 'GENERADA',
    sha256: 'b'.repeat(64),
    tamano: 2048,
    paginas: 2,
    acciones: [],
    ...cambios,
  };
}

async function conElParcialEnviado(pagina: Page, envios: () => object[]) {
  await pagina.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({
      json: {
        periodo: '2026-2',
        etapa: 'BORRADOR_CARRERA',
        nombreDeEtapa: 'Propuesta de carrera',
        version: 2,
        parciales: [
          {
            carrera: DS.codigo,
            enviado: true,
            pendienteDeConfirmar: false,
            enviadoPor: 'coordinacion.demo',
            enviadoEn: '2026-12-04T15:32:10Z',
            ultimoEnvio: { id: ULTIMO_ENVIO, conPdf: true },
          },
        ],
        acciones: [],
        transiciones: [],
      },
    }),
  );
  await pagina.route('**/api/firma/periodos/*/parciales/pdf', (ruta) =>
    ruta.fulfill({ json: { periodo: '2026-2', envios: envios() } }),
  );
}

test('el coordinador descarga el PDF de su parcial y abre los envíos anteriores', async ({
  page,
}) => {
  await conElParcialEnviado(page, () => [
    pdfDelParcial(),
    pdfDelParcial({ envio: ENVIO_ANTERIOR, version: 1, enviadoEn: '2026-12-01T13:05:00Z' }),
  ]);
  await page.route(`**/api/firma/periodos/*/parciales/pdf/${ULTIMO_ENVIO}/archivo`, (ruta) =>
    ruta.fulfill({
      body: '%PDF-1.7',
      headers: {
        'Content-Type': 'application/pdf',
        'Content-Disposition': 'attachment; filename="parcial-2026-2-DS-v2-20261204T153210Z.pdf"',
      },
    }),
  );
  await abrirOferta(page, [nocturna('A_NOCTURNA')], COORDINADOR);

  const estado = page.getByRole('region', { name: 'Estado del distributivo' });
  await expect(estado).toContainText(
    'PDF del parcial: versión 2, enviado el 4 de diciembre de 2026',
  );
  await sinFallas(page);
  const descarga = page.waitForEvent('download');
  await estado
    .getByRole('button', { name: /^Descargar el PDF del envío del 4 de diciembre/ })
    .click();
  expect((await descarga).suggestedFilename()).toBe('parcial-2026-2-DS-v2-20261204T153210Z.pdf');

  const anteriores = estado.getByRole('button', { name: 'Envíos anteriores (1)' });
  await anteriores.focus();
  await page.keyboard.press('Enter');
  await expect(anteriores).toHaveAttribute('aria-expanded', 'true');
  await expect(estado).toContainText('Enviado el 1 de diciembre de 2026 a las 08:05 · versión 1');
  await sinFallas(page);
});

test('con el PDF fallido, el coordinador lo genera otra vez y es accesible', async ({ page }) => {
  let generado = false;
  await conElParcialEnviado(page, () => [
    generado
      ? pdfDelParcial()
      : pdfDelParcial({
          estado: 'FALLIDA',
          sha256: undefined,
          tamano: undefined,
          paginas: undefined,
          motivo:
            'No se pudo generar el PDF. Vuelve a intentarlo; si sigue fallando, revisa el registro del proceso.',
          acciones: ['GENERAR'],
        }),
  ]);
  await page.route(`**/api/firma/periodos/*/parciales/pdf/${ULTIMO_ENVIO}/generacion`, (ruta) => {
    generado = true;
    return ruta.fulfill({ json: pdfDelParcial() });
  });
  await abrirOferta(page, [nocturna('A_NOCTURNA')], COORDINADOR);

  const estado = page.getByRole('region', { name: 'Estado del distributivo' });
  await expect(estado.getByRole('alert')).toContainText('El PDF no se pudo generar');
  await sinFallas(page);
  await estado.getByRole('button', { name: 'Generar el PDF' }).click();

  await expect(estado).toContainText('PDF del parcial: versión 2');
  await expect(estado.getByRole('alert')).toHaveCount(0);
  await sinFallas(page);
});

// F11-H01, D-127: en la revisión, el Vicerrector ajusta el docente de cualquier carrera con un
// motivo; el ajuste dice en qué versión quedó.
const FLUJO_EN_REVISION = {
  periodo: '2026-2',
  etapa: 'EN_REVISION_VRA',
  nombreDeEtapa: 'Revisión del Vicerrectorado',
  version: 2,
  parciales: [{ carrera: DS.codigo, enviado: true, pendienteDeConfirmar: false }],
  acciones: ['APROBAR_CONTENIDO', 'AJUSTAR'],
  transiciones: [],
};

test('el Vicerrector ajusta el docente con un motivo y ve en qué versión quedó', async ({
  page,
}) => {
  const motivos: string[] = [];
  await page.route('**/api/validacionocs/periodos/*/flujo', (ruta) =>
    ruta.fulfill({ json: FLUJO_EN_REVISION }),
  );
  await page.route('**/api/generacion/periodos/*/oferta/*/*/sugerencia', (ruta) =>
    ruta.fulfill({ json: SUGERENCIA }),
  );
  await page.route('**/api/generacion/periodos/*/ajustes/oferta/*/*/propuesta', async (ruta) => {
    const { docente, motivo } = ruta.request().postDataJSON() as {
      docente: string;
      motivo: string;
    };
    motivos.push(motivo);
    await ruta.fulfill({
      json: {
        guardada: true,
        propuesta: {
          asignatura: POO.codigo,
          paralelo: 'A_NOCTURNA',
          docente,
          nombreDocente: 'PROPUESTO DEL SERVIDOR',
          justificacion: 'AFINIDAD',
          retirada: false,
          horasSuficientes: true,
        },
        ajuste: { id: '0f8b5a8e-3c43-4f39-9a3d-6c1f8b7a2e10', version: 3, versionCreada: true },
      },
    });
  });
  await abrirOferta(page, [nocturna('A_NOCTURNA')]);

  await expect(
    page.getByText('Estás ajustando el distributivo en la revisión. Cada cambio pide un motivo.'),
  ).toBeVisible();
  const abrir = page.getByRole('button', { name: `Ajustar docente de ${POO.codigo} A_NOCTURNA` });
  await abrir.click();
  const dialogo = page.getByRole('dialog', { name: /^Docentes sugeridos para/ });
  await expect(page.locator('.MuiDialog-container')).toHaveCSS('opacity', '1');
  const motivo = dialogo.getByRole('textbox', { name: /Motivo del ajuste/ });
  await motivo.fill('corto');
  await dialogo.getByRole('button', { name: /^Ajustar a PERALTA/ }).click();

  await expect(motivo).toHaveAttribute('aria-invalid', 'true');
  await expect(dialogo.getByText(/^Escribe el motivo del ajuste/)).toBeVisible();
  expect(motivos).toEqual([]);
  await sinFallas(page);

  await motivo.fill('Corrección pedida por el Consejo Académico');
  await dialogo.getByRole('button', { name: /^Ajustar a PERALTA/ }).click();

  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page.getByRole('status').filter({ hasText: 'Ajuste guardado' })).toHaveText(
    'Ajuste guardado en la versión 3.',
  );
  expect(motivos).toEqual(['Corrección pedida por el Consejo Académico']);
  await expect(abrir).toBeFocused();
  await sinFallas(page);
});
