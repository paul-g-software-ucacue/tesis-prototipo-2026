# PostgreSQL del equipo de demostración (D-80). Es la imagen oficial con los paquetes de Alpine al día:
# trae vulnerabilidades ya corregidas, y solo se arreglan al reconstruirla. El volumen de datos no
# cambia, porque la versión de PostgreSQL es la misma.
# Ejemplo: docker build -f deploy/docker/postgres.Dockerfile -t mdd-postgres .

FROM postgres:19.0-alpine@sha256:cac45fb483caee3668946088a1c0532db89d5285c28dbfeac889b4068296e06f
RUN apk upgrade --no-cache
