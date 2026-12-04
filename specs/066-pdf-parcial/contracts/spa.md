# Contrato: SPA

## `pantallas/comun/pdfDelParcial.ts` (nuevo)

- `usePdfsDeLosParciales(periodo)`: `GET /api/firma/periodos/{periodo}/parciales/pdf`. Vuelve a pedir cada 3 s mientras algún envío esté `EN_CURSO`, o mientras el último envío de una carrera tenga `conPdf` y no esté en la lista.
- `descargarPdfDelParcial(periodo, envio)`: guarda el archivo con `guardar` y el nombre de `Content-Disposition`.
- `generarPdfDelParcial(periodo, envio)`: `POST …/generacion`; invalida la consulta.

## `PdfDelParcial` (componente nuevo, en `pantallas/comun/`)

**En la fila del parcial propio de la tarjeta del flujo, en «Oferta y propuesta de docentes»** (FR-012 a FR-014):

| Situación | Lo que se ve |
|---|---|
| Sin envío | Nada. |
| Último envío con `conPdf: false` | «Este envío no tiene PDF.» Sin acciones. |
| `EN_CURSO`, o con `conPdf` y sin fila en Firma | «Se está generando el PDF del parcial.» |
| `GENERADA` | «PDF del parcial: versión N, enviado el …», el hash con `HuellaCopiable` y el botón «Descargar el PDF». |
| `FALLIDA` | Alerta «El PDF no se pudo generar» con el motivo y, si trae la acción `GENERAR`, el botón «Generar el PDF». El error del reintento se muestra con `AvisoDeError`. |

- «Envíos anteriores»: un desplegable (botón con `aria-expanded`) con los demás envíos de la carrera, del más reciente al más viejo. Cada uno muestra su fecha, su versión, su hash y su estado, con «Descargar el PDF» si está `GENERADA`.
- **En «Consolidado del periodo»** (FR-015, aclaración 5): el botón «Descargar el PDF del parcial de {carrera}» va en la fila de cada carrera de `EstadoDelFlujo`, no en `Consolidado.tsx`. Se muestra solo si la lista de Firma trae esa carrera con su último envío `GENERADA`; si la trae en otro estado, el estado en texto. Como la lista del coordinador solo trae su carrera, en «Oferta y propuesta de docentes» no ve botones de otras carreras.

## Accesibilidad (FR-019, SC-008)

- El estado del PDF va en un contenedor con `role="status"`, que se anuncia cuando cambia.
- Los botones tienen nombres que distinguen la carrera y el envío («Descargar el PDF del envío del 4 de diciembre de 2026, 10:32»).
- Todo se usa con el teclado. Playwright corre axe sobre la tarjeta con el PDF generado, fallido y con la lista abierta.
