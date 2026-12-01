# Quickstart: Consultar mi distributivo publicado

F21-H01 (#270). Cómo comprobar la historia de punta a punta en el perfil local. Los detalles están en [contracts/reporting.md](contracts/reporting.md), [contracts/aprobacion.md](contracts/aprobacion.md), [contracts/spa.md](contracts/spa.md) y [contracts/demostracion.md](contracts/demostracion.md).

## Requisitos

- **El perfil:** construido desde la rama, con `docker compose build identidad distributivo salida frontend` y `docker compose up -d --wait`. `identidad` toma la identificación nueva de `docente.demo` al arrancar.
- **El distributivo:** 2026-I publicado, con `deploy/probar_documento_firmable.sh` y `MDD_CONSERVAR=PUBLICADO`.

## 1. El docente ve su distributivo (US1)

1. Entrar como `docente.demo`. **Pasa si** el menú tiene «Mi distributivo» y no tiene «Reportes».
2. Abrir «Mi distributivo». **Pasa si:**
   - propone 2026-I y dice «Versión 1, publicada el aaaa-mm-dd por secretaria.demo.»;
   - muestra los datos de AGUIRRE TAPIA ANDREA VERONICA, sus asignaturas y paralelos, sus actividades y sus horas por componente con su total;
   - no muestra nada del acuse.
3. En otra sesión, como `rectorado.demo`, abrir «Reportes» → 2026-I → la misma docente. **Pasa si** las asignaturas, las horas y el total son los mismos (SC-001).
4. Por la API, como `docente.demo`, pedir `GET /api/reporting/periodos/2026-I/docentes/0109990010/reporte`. **Pasa si** responde 403: no puede ver el de otro (SC-002).

## 2. Las descargas (US2)

1. Como `docente.demo`, descargar el PDF y el CSV. **Pasa si:**
   - el PDF se abre;
   - el CSV es idéntico al que descarga el Rector para la misma docente;
   - antes del CSV aparece el aviso de la cédula.
2. Como `vicerrectorado.demo`, abrir «Bitácora». **Pasa si** hay dos entradas `REPORTE_INDIVIDUAL_DESCARGADO` de `docente.demo`, una por formato, y ninguna por haber abierto la pantalla (SC-005).

## 3. La notificación (US3)

1. Como `docente.demo`, abrir la campana y pulsar «El distributivo de 2026-I fue publicado». **Pasa si** llega a «Mi distributivo» con un clic (SC-004).
2. Con la sesión vencida, abrir `/mi-distributivo`. **Pasa si** pide iniciar sesión y vuelve a «Mi distributivo».
3. Como `datos.demo`, pulsar la misma notificación. **Pasa si** sigue llevando al inicio.

## 4. Casos límite y acceso

- **Una cuenta sin docente:** como `docente.coordinador.demo`, abrir «Mi distributivo». **Pasa si** dice que la cuenta no está asociada a un docente.
- **Otros roles:** como `rectorado.demo`, el menú no tiene «Mi distributivo», y la API responde 403 (SC-003).
- **Accesibilidad:** la pantalla pasa axe-core (SC-007). El recorrido con lector de pantalla queda para el autor.

## 5. Las pruebas automáticas

```bash
cd backend
./gradlew :servicios:reporting:check :servicios:validacionocs:check :servicios:usuarios:check \
          :apps:salida:integrationTest
cd ../frontend && npx vitest run src/pantallas/mi-distributivo src/navegacion src/pantallas/reportes \
          && npx playwright test e2e/mi-distributivo.spec.ts
deploy/probar_documento_firmable.sh
```

**Pasa si** todo está en verde y el script pasa R1, R5 y R12.

**SC-006:** se mide en la evidencia con `curl -w '%{time_total}'` por el API Gateway (menos de 2 s).
