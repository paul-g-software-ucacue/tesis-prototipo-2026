# Quickstart: Tablero visual del distributivo (historia 1)

Cómo comprobar la historia 1 de punta a punta. Los contratos están en [contracts/](contracts/) y las reglas en [data-model.md](data-model.md).

## 1. Pruebas automáticas (desarrollo)

```bash
cd backend
./gradlew -q spotlessApply
./gradlew spotlessCheck spotbugsMain test jacocoTestReport jacocoTestCoverageVerification integrationTest
```

Lo que debe pasar:
- **Validación OCS:** `RecorridoDelProcesoTest` (los tramos, con una devolución desde la revisión y un rechazo en firma; los plazos cerrados y el actual; el rol de cada evento) y la prueba de contrato de la ruta interna.
- **Usuarios, Firma y Académico:** las pruebas de contrato de sus rutas internas, nuevas o ampliadas.
- **Dashboard:** `RecorridoDelPeriodoTest`, `ConsultarRecorridoDelPeriodoServicioTest` (las dos tandas, cada falla), los adaptadores y `RecorridoDelPeriodoContratoTest` (200 para los seis roles y 403 para los otros cuatro de la matriz D-16, 400 y 401).
- **Cobertura:** 60 % o más de líneas en cada módulo.

```bash
docker run --rm -u $(id -u):$(id -g) -v $PWD:/w -w /w/frontend node:24-bookworm-slim \
  sh -c 'npx prettier --check . && npx tsc -b && npx eslint . && npx vitest run'
git checkout -- frontend/*.tsbuildinfo
```

Playwright, con `mcr.microsoft.com/playwright:v1.65.1-noble` y `--ipc=host -e HOME=/tmp`: `e2e/tablero.spec.ts`, con axe sin fallas.

## 2. Perfil consolidado aislado

```bash
export COMPOSE_PROJECT_NAME=mdd070prueba
docker compose build && docker compose up -d --wait
deploy/probar_estado_periodo.sh      # pasos 0 a 14 (contracts/demostracion.md)
docker compose down -v
```

Nunca sobre el perfil local del autor ni sobre `/opt/mdd`.

## 3. A mano, en la demo (después del despliegue)

1. Con `vicerrectorado.demo`, abrir «Estado del periodo» y pasar a la pestaña «Tablero».
2. Ver «Días en cada etapa» y su tabla con «Ver como tabla».
3. En «Recorrido», abrir con el teclado la etapa del borrador: una rama por carrera, con quién envió y cuándo.
4. Elegir una unidad: las ramas se reducen a sus carreras y la dirección cambia; copiarla y abrirla en otra pestaña con la misma sesión.
5. Medir SC-001: decir en qué etapa se atrasó el periodo, y quién tenía que actuar, en menos de 1 minuto.
6. Con `coordinacion.demo`: no hay pestañas ni entrada; por `/tablero`, el aviso de permiso.
