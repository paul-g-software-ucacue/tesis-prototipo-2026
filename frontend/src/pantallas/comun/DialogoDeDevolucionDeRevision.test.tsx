// Devolver el consolidado desde la revisión (F11-H02, contracts/spa.md): el largo de la
// observación, el envío, el 400 junto al campo y el 409 en el diálogo.
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { instalarApiSimulada, json, type ApiSimulada } from '../../pruebas/apiSimulada';
import { DialogoDeDevolucionDeRevision } from './DialogoDeDevolucionDeRevision';

const RUTA = '/api/validacionocs/periodos/2026-I/devolucion-de-revision';
const OBSERVACION = 'Rehaz la justificación de Software.';

function montar() {
  const alCerrar = vi.fn();
  const alDevolver = vi.fn(() => Promise.resolve());
  render(
    <DialogoDeDevolucionDeRevision periodo="2026-I" alCerrar={alCerrar} alDevolver={alDevolver} />,
  );
  const dialogo = screen.getByRole('dialog', { name: 'Devolver a consolidación' });
  return {
    alCerrar,
    alDevolver,
    dialogo,
    campo: within(dialogo).getByRole('textbox', { name: /Observación/ }),
    devolver: within(dialogo).getByRole('button', { name: 'Devolver' }),
  };
}

function posts(simulada: ApiSimulada) {
  return simulada.peticiones.filter((una) => una.method === 'POST');
}

describe('DialogoDeDevolucionDeRevision', () => {
  let simulada: ApiSimulada;

  beforeEach(() => {
    simulada = instalarApiSimulada();
  });

  it('dice qué pasa, enfoca «Cancelar» y no deja devolver sin observación', () => {
    const { dialogo, devolver } = montar();

    expect(dialogo).toHaveTextContent(
      'El distributivo vuelve a consolidación con la misma versión y sus ajustes.',
    );
    expect(within(dialogo).getByRole('button', { name: 'Cancelar' })).toHaveFocus();
    expect(devolver).toBeDisabled();
    expect(dialogo).toHaveTextContent('0 de 500 caracteres.');
  });

  it('con menos de 10 caracteres sin los espacios, el error va junto al campo', async () => {
    const { dialogo, campo, devolver } = montar();
    const usuario = userEvent.setup();

    await usuario.type(campo, '   corta    ');

    expect(devolver).toBeDisabled();
    expect(campo).toHaveAttribute('aria-invalid', 'true');
    expect(dialogo).toHaveTextContent(
      'Escribe qué hay que corregir, de 10 a 500 caracteres. 12 de 500 caracteres.',
    );
    await usuario.clear(campo);
    await usuario.type(campo, '  Revisa DS.  ');
    expect(devolver).toBeEnabled();
  });

  it('envía la observación sin los espacios de los extremos, una vez', async () => {
    let terminar: (respuesta: Response) => void = () => undefined;
    simulada.responder(
      'POST',
      RUTA,
      () =>
        new Promise<Response>((listo) => {
          terminar = listo;
        }),
    );
    const { alDevolver, campo, devolver } = montar();
    const usuario = userEvent.setup();

    await usuario.type(campo, `  ${OBSERVACION}  `);
    await usuario.click(devolver);
    await waitFor(() => expect(devolver).toBeDisabled());
    terminar(json(200, {}));

    await waitFor(() => expect(alDevolver).toHaveBeenCalledTimes(1));
    expect(posts(simulada)).toHaveLength(1);
    expect(await posts(simulada)[0]?.json()).toEqual({ observacion: OBSERVACION });
  });

  it('el 400 del servidor va junto al campo', async () => {
    simulada.responder(
      'POST',
      RUTA,
      json(400, {
        titulo: 'Observación inválida',
        descripcion: 'La observación de una devolución tiene de 10 a 500 caracteres.',
        codigo: 'VALIDACIONOCS_OBSERVACION_INVALIDA',
        detalles: [
          {
            campo: 'observacion',
            descripcion: 'Escribe qué hay que corregir, de 10 a 500 caracteres.',
          },
        ],
      }),
    );
    const { alDevolver, campo, devolver, dialogo } = montar();
    const usuario = userEvent.setup();

    await usuario.type(campo, OBSERVACION);
    await usuario.click(devolver);

    await waitFor(() => expect(campo).toHaveAttribute('aria-invalid', 'true'));
    expect(within(dialogo).queryByRole('alert')).not.toBeInTheDocument();
    expect(alDevolver).not.toHaveBeenCalled();
  });

  it('el 409 se muestra en el diálogo con el mensaje del catálogo', async () => {
    simulada.responder(
      'POST',
      RUTA,
      json(409, {
        titulo: 'Fuera de la revisión',
        descripcion: 'El distributivo ya no está en la revisión del Vicerrectorado.',
        codigo: 'VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION',
      }),
    );
    const { alDevolver, campo, devolver, dialogo } = montar();
    const usuario = userEvent.setup();

    await usuario.type(campo, OBSERVACION);
    await usuario.click(devolver);

    expect(await within(dialogo).findByRole('alert')).toHaveTextContent('Fuera de la revisión');
    expect(alDevolver).not.toHaveBeenCalled();
    expect(devolver).toBeEnabled();
  });

  it('«Cancelar» no llama a la API', async () => {
    const { alCerrar } = montar();
    const usuario = userEvent.setup();

    await usuario.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(alCerrar).toHaveBeenCalled();
    expect(posts(simulada)).toHaveLength(0);
  });
});
