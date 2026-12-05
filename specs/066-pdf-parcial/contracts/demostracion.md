# Contrato: prueba de punta a punta

## `deploy/probar_pdf_parcial.sh` (nuevo)

Con el perfil consolidado y los datos de prueba. Crea su periodo, como los demás scripts, y lo borra al terminar.

1. `coordinacion.demo` envía el parcial de su carrera. En menos de 30 s, la lista de Firma tiene el envío `GENERADA` (SC-005), y la transición tiene `con_pdf`.
2. Descarga el PDF. El SHA-256 es el de la lista y el del `ETag` (FR-017). El archivo está en `documentos/` con ese nombre.
3. veraPDF (`verapdf/cli:v1.30.2`, perfil 2b) lo da conforme (SC-006). `pdftotext` encuentra en cada página «Versión N», el hash de la transición y «Página n de m» (SC-003), y el aviso «No lleva firma».
4. La bitácora tiene una entrada `PDF_DEL_PARCIAL_GENERADO` con el periodo, la carrera, la versión, el hash y el SHA-256. Consultar y descargar no suman entradas (FR-018).
5. Pedir «Generar el PDF» del mismo envío devuelve `GENERADA` sin otra fila ni otra entrada (FR-008).
6. Un coordinador de otra carrera: la lista no trae el envío, y la descarga y el reintento responden 403 (FR-016). `consolidacion.demo` lo ve y lo descarga.
7. **La falla:** con la carpeta `documentos/` del volumen sin escritura para el proceso, otra carrera envía su parcial. (Se descartó detener Datos: el envío le pide el estado del periodo, `exigirAbierto`, así que sin Datos el envío mismo falla y no hay PDF que reintentar.) El envío queda hecho, y el PDF queda `FALLIDA` con su motivo (SC-007). Con la escritura de vuelta, su coordinador pide «Generar el PDF» y queda `GENERADA`.
8. **El reenvío:** se devuelve el primer parcial y se reenvía sin cambios. Hay dos PDF de la carrera. El primero se descarga con la misma huella (FR-009, SC-004).
9. **El parcial cambiado:** se devuelve otra vez, se cambia una asignación y se fuerza a `FALLIDA` la generación del último envío. «Generar el PDF» responde 409 `FIRMA_PARCIAL_CAMBIADO`.
10. **El último parcial:** las demás carreras envían el suyo; el último mueve la etapa, y su PDF también queda `GENERADA`.
11. Limpieza: borra lo que creó, también en `firma.generacion_pdf_parcial`, `firma.pdf_parcial` y los archivos, y comprueba que no queda nada.

Se suma un paso en `.github/workflows/perfil-consolidado.yml`.

## Los otros scripts que envían parciales

`probar_avance`, `probar_aprobacion`, `probar_devolucion`, `probar_revision`, `probar_consolidado_en_revision`, `probar_documento_firmable`, `probar_rechazo_en_firma` y `probar_horas_unidad` suman a su limpieza, y a su cuenta final, las dos tablas nuevas de Firma.
