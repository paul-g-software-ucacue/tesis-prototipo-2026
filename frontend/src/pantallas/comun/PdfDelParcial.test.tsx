// El PDF del parcial en la tarjeta del flujo (F09-H01, D-126, contracts/spa.md): sin PDF,
// generándose, generado con su huella y su descarga, fallido con «Generar el PDF», y los envíos
// anteriores en un desplegable.
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { instalarApiSimulada, json, type ApiSimulada } from '../../pruebas/apiSimulada';
import { EstadoDelFlujoDelPeriodo } from './EstadoDelFlujo';
import type { EstadoDelFlujo, ParcialDelFlujo } from './flujo';
import { esperaAlgunPdf, type PdfDelParcial } from './pdfDelParcial';

const FLUJO = '/api/validacionocs/periodos/2026-I/flujo';
const PDFS = '/api/firma/periodos/2026-I/parciales/pdf';
const ULTIMO = '3f2504e0-4f89-41d3-9a0c-0305e82c3301';
const ANTERIOR = '3f2504e0-4f89-41d3-9a0c-0305e82c3302';
const SHA = 'b'.repeat(64);
const HASH = 'e'.repeat(64);

function flujo(ultimoEnvio?: ParcialDelFlujo['ultimoEnvio']): EstadoDelFlujo {
  return {
    periodo: '2026-I',
    etapa: 'BORRADOR_CARRERA',
    nombreDeEtapa: 'Propuesta de carrera',
    version: 1,
    parciales: [
      {
        carrera: 'DS',
        enviado: true,
        pendienteDeConfirmar: false,
        enviadoPor: 'coordinacion.demo',
        enviadoEn: '2026-12-04T15:32:10Z',
        ...(ultimoEnvio ? { ultimoEnvio } : {}),
      },
      { carrera: 'TDS', enviado: false, pendienteDeConfirmar: false },
    ],
    acciones: [],
    transiciones: [],
  };
}

function pdf(cambios: Partial<PdfDelParcial> = {}): PdfDelParcial {
  return {
    envio: ULTIMO,
    carrera: 'DS',
    version: 2,
    hashParcial: HASH,
    enviadoPor: 'coordinacion.demo',
    enviadoEn: '2026-12-04T15:32:10Z',
    estado: 'GENERADA',
    sha256: SHA,
    tamano: 2048,
    paginas: 2,
    acciones: [],
    ...cambios,
  };
}

function montar(intervalo?: number) {
  const consultas = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={consultas}>
      <EstadoDelFlujoDelPeriodo periodo="2026-I" carrera="DS" />
    </QueryClientProvider>,
  );
  return { consultas, intervalo };
}

describe('PdfDelParcial', () => {
  let simulada: ApiSimulada;

  beforeEach(() => {
    simulada = instalarApiSimulada();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('sin envío no muestra nada ni pide la lista', async () => {
    simulada.responder('GET', FLUJO, json(200, flujo()));
    montar();

    expect(await screen.findByText(/DS: enviado/)).toBeVisible();
    expect(screen.queryByText(/PDF/)).not.toBeInTheDocument();
    expect(simulada.peticiones.some((una) => una.url.endsWith(PDFS))).toBe(false);
  });

  it('un envío anterior a la historia dice que no tiene PDF y no ofrece generarlo', async () => {
    simulada.responder('GET', FLUJO, json(200, flujo({ id: ULTIMO, conPdf: false })));
    simulada.responder('GET', PDFS, json(200, { periodo: '2026-I', envios: [] }));
    montar();

    expect(await screen.findByText('Este envío no tiene PDF.')).toBeVisible();
    expect(screen.queryByRole('button', { name: 'Generar el PDF' })).not.toBeInTheDocument();
  });

  it('mientras se genera lo dice en una región de estado', async () => {
    simulada.responder('GET', FLUJO, json(200, flujo({ id: ULTIMO, conPdf: true })));
    simulada.responder(
      'GET',
      PDFS,
      json(200, { periodo: '2026-I', envios: [pdf({ estado: 'EN_CURSO', sha256: undefined })] }),
    );
    montar();

    const estado = await screen.findByText('Se está generando el PDF del parcial.');
    expect(estado).toHaveAttribute('role', 'status');
  });

  it('generado, muestra la versión, la fecha, la huella y descarga con el nombre del servidor', async () => {
    const crear = vi.fn(() => 'blob:pdf');
    Object.assign(URL, { createObjectURL: crear, revokeObjectURL: vi.fn() });
    const enlaces: string[] = [];
    vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function (
      this: HTMLAnchorElement,
    ) {
      enlaces.push(this.download);
    });
    simulada.responder('GET', FLUJO, json(200, flujo({ id: ULTIMO, conPdf: true })));
    simulada.responder('GET', PDFS, json(200, { periodo: '2026-I', envios: [pdf()] }));
    simulada.responder(
      'GET',
      `${PDFS}/${ULTIMO}/archivo`,
      new Response(new Blob(['%PDF-1.7']), {
        status: 200,
        headers: {
          'Content-Type': 'application/pdf',
          'Content-Disposition': 'attachment; filename="parcial-2026-I-DS-v2-20261204T153210Z.pdf"',
        },
      }),
    );
    montar();

    expect(
      await screen.findByText(/PDF del parcial: versión 2, enviado el 4 de diciembre de 2026/),
    ).toBeVisible();
    expect(screen.getByText(`Huella del PDF: ${SHA.slice(0, 12)}…`)).toBeVisible();
    await userEvent.click(
      screen.getByRole('button', { name: /Descargar el PDF del envío del 4 de diciembre de 2026/ }),
    );

    await waitFor(() => expect(crear).toHaveBeenCalledTimes(1));
    expect(enlaces).toEqual(['parcial-2026-I-DS-v2-20261204T153210Z.pdf']);
  });

  it('fallido, muestra el motivo y «Generar el PDF» lo genera', async () => {
    const fallido = pdf({
      estado: 'FALLIDA',
      sha256: undefined,
      motivo: 'No se pudo generar el PDF.',
      acciones: ['GENERAR'],
    });
    let generado = false;
    simulada.responder('GET', FLUJO, json(200, flujo({ id: ULTIMO, conPdf: true })));
    simulada.responder('GET', PDFS, () =>
      json(200, { periodo: '2026-I', envios: [generado ? pdf() : fallido] }),
    );
    simulada.responder('POST', `${PDFS}/${ULTIMO}/generacion`, () => {
      generado = true;
      return json(200, pdf());
    });
    montar();

    const alerta = await screen.findByRole('alert');
    expect(alerta).toHaveTextContent('El PDF no se pudo generar');
    expect(alerta).toHaveTextContent('No se pudo generar el PDF.');
    await userEvent.click(screen.getByRole('button', { name: 'Generar el PDF' }));

    expect(await screen.findByText(/PDF del parcial: versión 2/)).toBeVisible();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('fallido sin la acción, no ofrece generarlo', async () => {
    simulada.responder('GET', FLUJO, json(200, flujo({ id: ULTIMO, conPdf: true })));
    simulada.responder(
      'GET',
      PDFS,
      json(200, {
        periodo: '2026-I',
        envios: [pdf({ estado: 'FALLIDA', sha256: undefined, motivo: 'Falló.' })],
      }),
    );
    montar();

    expect(await screen.findByRole('alert')).toHaveTextContent('Falló.');
    expect(screen.queryByRole('button', { name: 'Generar el PDF' })).not.toBeInTheDocument();
  });

  it('un reintento que vuelve a fallar se muestra con el aviso común', async () => {
    simulada.responder('GET', FLUJO, json(200, flujo({ id: ULTIMO, conPdf: true })));
    simulada.responder(
      'GET',
      PDFS,
      json(200, {
        periodo: '2026-I',
        envios: [
          pdf({ estado: 'FALLIDA', sha256: undefined, motivo: 'Falló.', acciones: ['GENERAR'] }),
        ],
      }),
    );
    simulada.responder(
      'POST',
      `${PDFS}/${ULTIMO}/generacion`,
      json(409, {
        titulo: 'El parcial cambió',
        descripcion:
          'El parcial cambió después de este envío y ya no se puede generar su PDF. Envía el parcial otra vez para tener el PDF de lo que tiene ahora.',
        codigo: 'FIRMA_PARCIAL_CAMBIADO',
      }),
    );
    montar();

    await userEvent.click(await screen.findByRole('button', { name: 'Generar el PDF' }));

    expect(await screen.findByText(/El parcial cambió después de este envío/)).toBeVisible();
  });

  it('los envíos anteriores se abren con el teclado y cada uno se descarga', async () => {
    simulada.responder('GET', FLUJO, json(200, flujo({ id: ULTIMO, conPdf: true })));
    simulada.responder(
      'GET',
      PDFS,
      json(200, {
        periodo: '2026-I',
        envios: [pdf(), pdf({ envio: ANTERIOR, version: 1, enviadoEn: '2026-12-01T13:05:00Z' })],
      }),
    );
    montar();

    const boton = await screen.findByRole('button', { name: 'Envíos anteriores (1)' });
    expect(boton).toHaveAttribute('aria-expanded', 'false');
    boton.focus();
    await userEvent.keyboard('{Enter}');

    expect(boton).toHaveAttribute('aria-expanded', 'true');
    expect(
      screen.getByText(/Enviado el 1 de diciembre de 2026 a las 08:05 · versión 1/),
    ).toBeVisible();
    expect(
      screen.getByRole('button', { name: /Descargar el PDF del envío del 1 de diciembre de 2026/ }),
    ).toBeEnabled();
  });
});

describe('esperaAlgunPdf', () => {
  const parcial = (conPdf: boolean): ParcialDelFlujo => ({
    carrera: 'DS',
    enviado: true,
    pendienteDeConfirmar: false,
    ultimoEnvio: { id: ULTIMO, conPdf },
  });

  it('espera mientras alguno está en curso o falta el último envío con PDF', () => {
    expect(esperaAlgunPdf([pdf({ estado: 'EN_CURSO' })], [parcial(true)])).toBe(true);
    expect(esperaAlgunPdf([], [parcial(true)])).toBe(true);
    expect(esperaAlgunPdf([], [parcial(false)])).toBe(false);
    expect(esperaAlgunPdf([pdf()], [parcial(true)])).toBe(false);
    expect(esperaAlgunPdf(undefined, [parcial(true)])).toBe(false);
  });
});
