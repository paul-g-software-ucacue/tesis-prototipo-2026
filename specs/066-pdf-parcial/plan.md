# Implementation Plan: Generar el PDF del parcial al enviarlo

**Branch**: `066-pdf-parcial` | **Date**: 2026-12-04 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/066-pdf-parcial/spec.md` (issue #263, F09-H01)

## Summary

Cada envío del parcial de una carrera genera su PDF/A, con la versión y el hash del parcial en el pie de cada página. El PDF no lleva firma (D-19), y la Coordinadora lo descarga desde la tarjeta del flujo.

- **Quién y cómo** (research §1 y §2):
  - lo genera Firma, que ya tiene el generador PDF/A, el almacén por SHA-256 y la generación en tres pasos con su reintento;
  - Validación OCS publica `ParcialEnviado` en la transacción de cada envío, y su oyente llama a la API publicada `PrepararPdfDelParcial`;
  - el envío no espera al PDF, y un fallo no lo deshace.
- **Uno por envío** (§3): dos tablas nuevas en Firma, `generacion_pdf_parcial` y `pdf_parcial`, con el `id` de la transición como clave. El documento firmable no cambia.
- **El contenido** (§4): Generación publica `ContenidoDeParcial`. Firma genera solo si la versión y el hash coinciden con los del envío; si no, `FIRMA_PARCIAL_CAMBIADO`.
- **El PDF** (§5): `GeneradorPdfa` suma el parcial, con el encabezado, el aviso «No lleva firma», el detalle por docente y el pie «Versión · Hash · Página n de m». Sin campos de firma.
- **La API** (§7): consultar la lista del periodo, descargar y «Generar el PDF», con «Oferta: lectura», «Distributivo: lectura» y «Oferta: aprobación», y el alcance de carrera (D-64).
- **Los envíos viejos** (§8): `transicion.con_pdf` distingue un envío anterior a la historia de uno cuyo PDF todavía no empieza.
- **La SPA** (§9): `PdfDelParcial` en la tarjeta del flujo de «Oferta y propuesta de docentes», con la lista de envíos anteriores, y la descarga por carrera en «Consolidado del periodo».
- **Scripts** (§10): uno nuevo, `probar_pdf_parcial.sh`, y ocho que amplían su limpieza.
- **D-126 y el glosario** (§11), con la aprobación del autor antes del código.

## Technical Context

**Language/Version**: Java 25 (Spring Boot 4.1.1) · TypeScript 5.9 (React 19) · Bash

**Primary Dependencies**: ninguna nueva. Firma ya usa openhtmltopdf y PDFBox (F13-H02).

**Storage**:
- `V8__pdf_del_parcial.sql` en `firma`: las tablas `generacion_pdf_parcial` y `pdf_parcial`;
- `V10__pdf_del_parcial.sql` en `validacionocs`: `transicion.con_pdf`;
- los archivos, en `documentos/` del volumen D-88, nombrados por su SHA-256.

**Testing**:
- **Dominio de Firma** (TDD, principio VIII): `GeneracionDelPdfDelParcialTest` (los estados, `puedeEmpezar` y `puedeReintentar`) y `EnvioDelParcialTest`.
- **Aplicación (Mockito):** `PdfDelParcialServicioTest`:
  - los tres pasos;
  - idempotencia por envío;
  - el hash que no coincide;
  - la falla registrada y no relanzada;
  - el reintento con 409;
  - el alcance de carrera.
- **Generación:** `ContenidoDeParcialServicioTest`. El hash del record es el de `ContenidoDelParcial.de` y el que devuelve `marcarParcialEnviado`.
- **Adaptadores:**
  - `GeneradorPdfaTest`: el PDF del parcial pasa veraPDF 2b con `VerificadorPdfa`, el pie va en cada página, y lleva el aviso y ningún campo de firma;
  - `RepositorioPdfsDelParcialJdbcIntegrationTest` (Testcontainers): V8, las restricciones y el bloqueo;
  - `ContenidoDeParcialDesdeGeneracionTest`.
- **Validación OCS:**
  - `FlujoDelDistributivoServicioTest`: el aviso en cada envío, y no en un envío repetido;
  - el oyente (`PreparacionDelPdfDelParcialTest`);
  - la integración del registro de publicaciones;
  - V10 con `con_pdf`;
  - `FlujoContratoTest` con `envio`.
- **Contrato y permisos:**
  - `PdfDelParcialContratoTest` (nuevo), con tokens con reclamos reales: el coordinador propio, el de otra carrera y `consolidacion`;
  - `ErroresFirmaTest` con `FIRMA_PARCIAL_CAMBIADO`;
  - `VerificadorDePermisos`.
- **SPA:**
  - Vitest: `PdfDelParcial.test.tsx`, `EstadoDelFlujo.test.tsx` y `Consolidado.test.tsx`;
  - Playwright con axe, en `oferta.spec.ts` y en el consolidado.
- **Punta a punta:** `probar_pdf_parcial.sh` y los ocho scripts ajustados.

**Target Platform**: el perfil consolidado y el equipo de demostración.

**Project Type**: monorepo web. Tres módulos del proceso `distributivo` (Firma, Validación OCS y Generación), los contratos, la SPA y los scripts.

**Performance Goals**:
- el PDF disponible en menos de 30 s después del envío (SC-005). Hoy el consolidado completo se genera en unos segundos;
- el envío no se alarga: el aviso es una fila más en su transacción.

**Constraints**:
- una transacción por módulo: el contenido de Generación y el PDF, fuera de toda transacción (D-83, principio V);
- el archivo nunca se sobrescribe, y lo registrado no se modifica (principio VII);
- el PDF solo muestra el contenido del envío: si el hash no coincide, no se genera;
- 60 % de líneas por módulo (principio VIII).

**Scale/Scope**:
- 3 operaciones HTTP nuevas en Firma;
- 2 API publicadas nuevas, una en Firma y otra en Generación;
- 1 evento interno;
- 1 esquema que cambia en Validación OCS;
- 2 migraciones;
- 1 código de error nuevo y 1 que amplía su descripción;
- 1 acción de bitácora;
- 1 componente nuevo y 2 pantallas que lo usan;
- 1 script nuevo y 8 ajustados;
- 1 decisión (D-126), y en el glosario 1 término nuevo y 1 precisado.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo respeta el plan | Estado |
|---|---|---|
| I. Capas | Los estados de la generación y la comprobación del hash viven en el dominio y la aplicación de Firma. El PDF, el disco y Generación se usan por puertos, y el token solo lo lee el adaptador de entrada (`AlcanceDeCarrera`). | ✅ |
| II. DDD según el subdominio | Firma es central: la generación es un agregado con sus invariantes (uno por envío; `FALLIDA` con motivo). El contenido sigue siendo de Generación (MD-01) y el envío, de Aprobación (MD-04). | ✅ |
| III. Lenguaje ubicuo | «PDF del parcial» entra al glosario, y «Documento firmable» se precisa, antes del código y con la aprobación del autor (research §11). | ⏳ pendiente de aprobación |
| IV. API primero | Los contratos ([contracts/](contracts/)) van antes del código. | ✅ |
| V. Límites | Firma no lee tablas de otros módulos: recibe el envío por la API publicada y lee el contenido por la de Generación. Sin ciclos: Aprobación → Firma y Firma → Generación, como hoy (MD-05). | ✅ |
| VI. Las reglas son datos | Sin reglas nuevas. | ✅ |
| VII. Inmutabilidad y trazabilidad | `pdf_parcial` es de solo inserción. El archivo se nombra por su SHA-256 y no se sobrescribe. Cada PDF va a la bitácora, y la lectura no deja entradas. | ✅ |
| VIII. Pruebas | Primero el dominio de Firma y la comprobación del hash. veraPDF en las pruebas del adaptador y en el script. | ✅ |
| IX. Seguridad y datos personales | Mínimo privilegio: lectura de la oferta o del distributivo, con el alcance de carrera; el reintento, con «Oferta: aprobación». El PDF lleva los mismos datos de los docentes que el consolidado, sin contacto ni contrato. | ✅ |
| X. Simplicidad | Reutiliza el generador, el almacén y el patrón de tres pasos. Dos tablas en lugar de forzar el documento firmable. | ✅ |
| XI y XII | Sin módulos nuevos. JavaDoc en español. | ✅ |
| XIII. Errores | 1 código nuevo con sus 8 columnas, en «tú». `FIRMA_GENERACION_FALLIDA` amplía su descripción. | ✅ |
| XIV. Validación de las entradas | El periodo y el envío (UUID), en el contrato y en el servidor. | ✅ |
| §6.4 Decisiones | D-126 se escribe antes del código, con la aprobación del autor. | ⏳ pendiente de aprobación |

**Resultado del gate antes de la fase 0:** pasa con dos condiciones: D-126 y el glosario deben estar aprobados antes del código. No hay violaciones que justificar.

**Revisión después de la fase 1:** pasa. El diseño solo agrega lo listado, y no toca el documento firmable ni su cadena.

## Project Structure

### Documentation (this feature)

```text
specs/066-pdf-parcial/
├── spec.md
├── plan.md                  # este archivo
├── research.md              # fase 0
├── data-model.md            # fase 1
├── quickstart.md            # fase 1
├── contracts/
│   ├── firma.md
│   ├── validacionocs.md
│   ├── generacion.md
│   ├── spa.md
│   └── demostracion.md
├── checklists/
│   └── requirements.md
├── evidencia.md             # se crea al implementar
└── tasks.md                 # /speckit-tasks
```

### Source Code (repository root)

```text
backend/servicios/firma/            # dominio (generación del PDF del parcial), PdfDelParcialServicio,
                                    # GeneradorPdfa, repositorio, controlador, V8
backend/servicios/validacionocs/    # ParcialEnviado, su oyente, con_pdf (V10), ParcialDelFlujo.ultimoEnvio
backend/servicios/generacion/       # ContenidoDeParcial (API publicada) y su servicio
contratos/{firma,validacionocs}/openapi.yaml, contratos/comun/errores.md
frontend/src/pantallas/comun/       # pdfDelParcial.ts, PdfDelParcial.tsx, EstadoDelFlujo.tsx
frontend/src/pantallas/consolidado/ # la descarga por carrera
deploy/probar_pdf_parcial.sh y ocho probar_*.sh
.github/workflows/perfil-consolidado.yml
docs/decisiones.md                  # D-126
```

**Structure Decision**: Firma es la dueña de los documentos PDF/A del distributivo (mapa de contextos: «F09 (PDF del parcial)»). Aprobación es la dueña del envío (D-95) y Generación, del contenido (MD-01). Cada uno cambia lo suyo.

## Fases de implementación (guía para /speckit-tasks)

1. **Base:**
   - D-126 y el glosario, con la aprobación del autor;
   - los contratos, el código de error y la acción de bitácora.
2. **Dominio de Firma (TDD):** `EnvioDelParcial`, `GeneracionDelPdfDelParcial` y `ParcialCambiado`.
3. **Generación:** `ContenidoDeParcial` y su servicio, con la prueba del hash.
4. **Firma, aplicación y adaptadores:**
   - V8 y el repositorio;
   - el PDF del parcial en `GeneradorPdfa`;
   - `PdfDelParcialServicio`;
   - el controlador con el alcance.
5. **Validación OCS:** V10, el aviso en `enviar`, el oyente y `ParcialDelFlujo.ultimoEnvio`.
6. **SPA:** `PdfDelParcial`, la tarjeta, el consolidado, Vitest y Playwright con axe.
7. **Scripts y cierre:**
   - `probar_pdf_parcial.sh` y su paso en el flujo de CI;
   - los ocho scripts;
   - la evidencia, el PR, la fusión con tu aprobación, el despliegue, tu comprobación y el PR de evidencia con `Closes #263`.

## Complexity Tracking

| Pieza | Por qué hace falta | Alternativa más simple descartada porque |
|---|---|---|
| Dos tablas propias en lugar de un tipo más en `documento_firmable` | La clave del documento firmable es la versión, y un parcial tiene varios envíos por versión (aclaración 1). Además, el documento firmable lleva la cadena, las firmas y la anulación. | Ampliar la clave y llenar el agregado de excepciones arriesga un flujo central que ya funciona. |
| `transicion.con_pdf` | Distingue un envío anterior a la historia de uno cuyo PDF todavía no empieza (aclaración 4). | Comparar con la fecha del despliegue depende del reloj, y registrar en Firma dentro de la transacción del envío rompe el principio V. |
| Comprobar el hash antes de generar | El pie debe ser el hash del contenido impreso (FR-002, SC-003). | Guardar una copia del contenido al enviar: más esquema en Generación para un caso que el reenvío ya resuelve. |
