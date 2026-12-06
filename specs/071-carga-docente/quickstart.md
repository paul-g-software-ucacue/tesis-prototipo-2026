# Quickstart: Tablero · Carga docente

## En el perfil aislado

```bash
COMPOSE_PROJECT_NAME=mdd071prueba docker compose up -d --build --wait
deploy/probar_estado_periodo.sh   # pasos 0 a 22
```

Con `vicerrectorado.demo`, en http://localhost:8081:

1. El inicio abre el tablero en 2026-I. Elegir la pestaña «Carga docente»: la dirección dice `?vista=carga`.
2. Los cuatro indicadores, «Horas por carrera», «Horas por dedicación» y «Fuera de la política».
3. Elegir un docente de la lista y comparar sus horas y su límite con «Carga horaria» del docente: son iguales (SC-001).
4. Elegir una unidad y luego una carrera: todo cambia sin una consulta nueva (SC-003), y «Sin carrera» desaparece.
5. «Ver como tabla» en cada gráfico.

Con `coordinacion.demo`: el inicio de siempre; por `/tablero?vista=carga`, el aviso de permiso.

Al terminar, `COMPOSE_PROJECT_NAME=mdd071prueba docker compose down -v`, con el visto bueno del autor.
