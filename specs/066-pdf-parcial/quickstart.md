# Quickstart: comprobar el PDF del parcial

**Requisitos:**
- el perfil consolidado levantado, con las cargas 01 a 09 de prueba confirmadas;
- un periodo con su política y su distributivo en `BORRADOR_CARRERA`;
- `coordinacion.demo` (Coordinadora de su carrera) y `consolidacion.demo` (lee todas las carreras).

Los contratos están en [contracts/](contracts/), y el modelo en [data-model.md](data-model.md).

## 1. Enviar y descargar (US1, US3)

- Con `coordinacion.demo`, en «Oferta y propuesta de docentes», enviar el parcial.
- En la tarjeta del flujo aparece «Se está generando el PDF del parcial.» y, en unos segundos, «Descargar el PDF» (SC-005: menos de 30 s).
- Descargarlo. El archivo se llama `parcial-<periodo>-<carrera>-v<N>-<momento>.pdf`, y su SHA-256 es el que muestra la tarjeta (FR-017).
- Después de enviar, descargarlo es una sola acción desde la pantalla, «Descargar el PDF» (SC-001).

## 2. El contenido y el pie (US2)

- El encabezado tiene el periodo, la carrera, la versión, quién envió y cuándo, y el resumen de la carrera.
- El PDF dice que no lleva firma (D-19).
- Cada página tiene en el pie «Versión N», el hash del parcial (el de la transición, en `consultarFlujo`) y «Página n de m» (SC-003).
- veraPDF lo da conforme con PDF/A-2b (SC-006).

## 3. Quién lo ve (FR-015, FR-016)

- Con `consolidacion.demo`, en «Consolidado del periodo», la fila de la carrera ofrece «Descargar el PDF del parcial de {carrera}».
- Con el coordinador de otra carrera, `GET …/parciales/pdf/{envio}/archivo` responde 403 `SEGURIDAD_ACCESO_NO_AUTORIZADO`, y la lista no trae el envío.

## 4. El reenvío (US4)

- Devolver el parcial (F12-H05) y reenviarlo sin cambios. Aparece otro PDF; «Envíos anteriores» muestra el primero.
- El primero se descarga con la misma huella de antes (SC-004).

## 5. La falla y el reintento (US5)

- Con Datos detenido, otra carrera envía su parcial. El envío queda hecho y el flujo sigue (SC-007). La tarjeta muestra «El PDF no se pudo generar» con el motivo.
- Con Datos arriba, el coordinador pulsa «Generar el PDF», y queda disponible.
- Si el parcial se devolvió y cambió antes del reintento, responde 409 `FIRMA_PARCIAL_CAMBIADO`.

## 6. Envíos anteriores a la historia (aclaración 4)

- En el equipo de demostración, los parciales de 2026-I muestran «Este envío no tiene PDF.» y no ofrecen «Generar el PDF».

## 7. La bitácora (FR-010, FR-018)

- Cada PDF generado deja `PDF_DEL_PARCIAL_GENERADO`. Consultar, descargar o pedir otra vez el de un envío ya generado no deja entradas.

## 8. Punta a punta

`deploy/probar_pdf_parcial.sh` repite estos pasos y deja la base como estaba ([contracts/demostracion.md](contracts/demostracion.md)). Los ocho scripts que envían parciales siguen pasando con su limpieza ampliada.
