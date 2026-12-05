# Quickstart: Ver el estado del periodo

Cómo comprobar F02-H03 de punta a punta. Los contratos están en [contracts/](contracts/) y las reglas de las secciones en [data-model.md](data-model.md).

## 1. Pruebas automáticas (desarrollo)

```bash
cd backend
./gradlew -q spotlessApply
./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest
```

Lo que debe pasar:
- **Dashboard:** `EstadoDelPeriodoServicioTest` (secciones, fallas parciales, sin distributivo), los adaptadores `…Desde…` y `EstadoDelPeriodoContratoTest` (200 por rol, 403 del Coordinador y de los demás).
- **Rutas internas:** sus pruebas de contrato en Validación OCS, Firma y Generación.
- **Plataforma:** `AlcanceDeCarreraTest`, con `sobreTodo`.
- **Arquitectura:** `ArquitecturaTest` y `ApplicationModules.verify()`; el Dashboard no depende de clases de otros servicios.
- **Cobertura:** el Dashboard, con un 60 % o más de líneas.

```bash
docker run --rm -u $(id -u):$(id -g) -v $PWD:/w -w /w/frontend node:24-bookworm-slim \
  sh -c 'npx prettier --check . && npx tsc -b && npx eslint . && npx vitest run'
git checkout -- frontend/*.tsbuildinfo
```

Playwright, con `mcr.microsoft.com/playwright:v1.65.1-noble`, `--ipc=host -e HOME=/tmp`: `e2e/estado-del-periodo.spec.ts`, con axe sin fallas.

## 2. Perfil consolidado aislado

```bash
COMPOSE_PROJECT_NAME=mdd069prueba ...   # levantar como en los scripts anteriores
deploy/probar_estado_periodo.sh
# y los demás probar_*.sh, para ver que nada se rompió
docker compose -p mdd069prueba down -v
```

Lo que espera el script está en [contracts/demostracion.md](contracts/demostracion.md).

## 3. Comprobación del autor en la demostración (SC-001)

Requiere que 2026-I esté en CONGELADO_EN_FIRMA con F1 firmada. Si no lo está, se puede comprobar en la etapa en que esté.

1. Entra con `vicerrectorado.demo` y abre «Estado del periodo».
2. Mide cuánto tardas, desde que se abre la vista, en decir la etapa, cuántas firmas faltan y cuántas inconsistencias hay abiertas. La meta es menos de 30 s.
3. Compara los números con la tarjeta del flujo de «Consolidado del periodo», «Pendientes de firma» y el panel (SC-003).
4. Entra con `rectorado.demo`: ves los mismos totales, sin el enlace al panel.
5. Entra con `coordinacion.demo`: no ves la entrada, y `/estado-del-periodo` dice que no tienes permiso (SC-004).
6. Pulsa «Actualizar» y revisa que cambie la hora de la consulta.
