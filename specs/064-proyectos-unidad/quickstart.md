# Quickstart: comprobar los proyectos de la unidad del Gestor

Requisitos: el perfil consolidado levantado (`docker compose up -d --wait`), con las cargas de prueba confirmadas: la estructura orgánica con `G-INV` (G07) y `G-VIN` (G06), los periodos y los 11 proyectos de la carga 9. Para la demo, `deploy/equipo/poblar_demo.sh` deja `gestion.demo` con la unidad `G-INV`.

## 1. El Gestor sin unidad (US1, escenario 5)

- `gestion.demo` abre «Proyectos». No ve ninguna tabla, y un aviso le pide que solicite su unidad.
- `listarProyectos` responde 403 `COMUN_UNIDAD_SIN_INDICAR`.

## 2. Indicar la unidad (US3)

- Con `admin.demo`, en «Roles de usuarios», «Indicar unidad» de `gestion.demo` ofrece solo `G-INV` y `G-VIN`. Elige `G-INV`.
- La tabla la muestra, y la bitácora tiene `INDICAR_UNIDAD` con la unidad anterior y la nueva.
- Pedido directo a la API:
  - a un usuario sin el rol: 409 `ROLES_UNIDAD_SIN_ROL`;
  - con `gestion.demo`: 403.

## 3. Solo lo propio (US1)

- `gestion.demo` entra de nuevo. En 2026-I ve `INV-2025-01` e `INV-2026-02`, con sus participantes, sus horas y la suma.
- `GET /api/docentes/proyectos/VIN-2026-01` responde 404.
- Con la unidad cambiada a `G-VIN` y una sesión nueva, ve los 2 de vinculación y los 7 de prácticas, y ninguno de investigación.
- Con `G-TIC`, puesto por la API: 409 `DOCENTES_UNIDAD_NO_VALIDA`.

## 4. No asignable (US2)

- Con `G-VIN` en 2026-II (del 2026-10-05 al 2027-02-05):
  - las 7 prácticas de 2026-I (vigentes hasta el 2026-08-14) dicen «No asignable: fuera de vigencia en este periodo»;
  - `VIN-2026-01` y `VIN-2026-02` dicen «Asignable».
- El filtro «No asignables» deja solo las 7 prácticas.
- `vicerrectorado.demo` ve la misma condición en los mismos proyectos (SC-003).

## 5. Solo lectura y alcance total

- `gestion.demo` no ve «Registrar proyecto» ni «Corregir». `POST /api/docentes/proyectos` le responde 403.
- `consolidacion.demo` y `coordinacion.demo` siguen viendo los 11 proyectos.

## 6. Punta a punta

- `deploy/probar_proyectos_unidad.sh` repite estos pasos y deja la base como estaba.
- Las pantallas pasan axe en Playwright (SC-008).
