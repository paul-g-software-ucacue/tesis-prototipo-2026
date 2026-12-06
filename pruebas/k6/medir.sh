#!/usr/bin/env bash
# Corre el escenario de carga (D-135) contra el perfil consolidado ya levantado y deja el informe en
# k6/ (specs/072-escenario-k6/contracts/cierre-ola.md). Uso, desde cualquier directorio:
#   pruebas/k6/medir.sh
# Con el perfil de este repositorio recién levantado (docker compose up -d --wait), y vacío: el
# escenario lo puebla con los datos de prueba ficticios. Genera los 1.000 docentes ficticios, pone
# los contenedores del perfil en CPUS_SISTEMA CPU (4, como el equipo de despliegue de D-36) mientras
# mide, corre k6 en Docker en las demás CPU y, al salir, aunque algo falle, devuelve todas las CPU. Si
# la máquina no tiene CPU de sobra (el runner de 4 vCPU), el sistema y k6 las comparten y el informe
# lo dice. Nunca corre
# contra la demo (el proyecto de Compose «mdd») ni contra contenedores de otro directorio.
# Variables: URL_BASE (http://localhost:8080), SOSTENIDO (5m), META_VALIDACION_MS (1000), CPUS_SISTEMA
# (4, como el equipo de D-36; otro valor es un diagnóstico, no evidencia) y las de
# Compose, como COMPOSE_PROJECT_NAME. La clave de las cuentas *.demo sale de .env o de .env.ejemplo
# y no se imprime. Termina con 0 si la medición terminó (también si una meta no se cumplió: deja un
# aviso) y con otro código si no se pudo medir.
set -euo pipefail
cd "$(dirname "$0")/../.."

readonly RAIZ=$PWD
readonly IMAGEN=grafana/k6:2.4.0@sha256:d41bb79cd8de5a7ad619b53570e3712633e8bff0937010a5c6c57a4747e7a276
readonly DATOS=backend/servicios/cargas/src/test/resources/cargas/datos-de-prueba
readonly URL_BASE="${URL_BASE:-http://localhost:8080}"
readonly SOSTENIDO="${SOSTENIDO:-5m}"
readonly META_VALIDACION_MS="${META_VALIDACION_MS:-1000}"
readonly CPUS_SISTEMA="${CPUS_SISTEMA:-4}"

falla() { echo "medir.sh: $*" >&2; exit 1; }

# --- Lo que hace falta ------------------------------------------------------------------------
for herramienta in docker python3 jq curl nproc; do
    command -v "$herramienta" >/dev/null || falla "falta $herramienta."
done
cpus=$(nproc)
[[ $CPUS_SISTEMA =~ ^[1-9][0-9]*$ ]] || falla "CPUS_SISTEMA debe ser un número de CPU."
((cpus >= CPUS_SISTEMA)) || falla "hacen falta al menos $CPUS_SISTEMA CPU para el sistema; hay $cpus."
((CPUS_SISTEMA == 4)) || echo "medir.sh: el sistema tendrá $CPUS_SISTEMA CPU, no las 4 del equipo de despliegue (D-36): es un diagnóstico, no evidencia." >&2
# Con CPU de sobra, k6 va aparte; si no (el runner de 4 vCPU), comparte las del sistema.
aparte=false
((cpus > CPUS_SISTEMA)) && aparte=true
curl -s -o /dev/null --max-time 10 "$URL_BASE/actuator/health" \
    || falla "$URL_BASE no responde: ¿está levantado el perfil?"

# --- El perfil: contenedores de este repositorio y nunca la demo ------------------------------
mapfile -t contenedores < <(docker compose ps -q)
((${#contenedores[@]} > 0)) || falla "el proyecto de Compose no tiene contenedores corriendo."
for contenedor in "${contenedores[@]}"; do
    IFS=$'\t' read -r proyecto directorio < <(docker inspect -f \
        '{{index .Config.Labels "com.docker.compose.project"}}{{"\t"}}{{index .Config.Labels "com.docker.compose.project.working_dir"}}' \
        "$contenedor")
    [[ $proyecto != mdd ]] || falla "el proyecto «mdd» es el equipo de demostración: no se toca."
    [[ $directorio == "$RAIZ" ]] || falla "el contenedor $contenedor es de $directorio, no de este repositorio."
done

# --- La clave ficticia de las cuentas *.demo, como env_file en compose.yaml: .env pisa al ejemplo --
clave_de() { grep -E '^MDD_USUARIOS_DEMO_CLAVE=' "$1" 2>/dev/null | tail -1 | cut -d= -f2- || true; }
MDD_USUARIOS_DEMO_CLAVE=$(clave_de .env)
[[ -n $MDD_USUARIOS_DEMO_CLAVE ]] || MDD_USUARIOS_DEMO_CLAVE=$(clave_de .env.ejemplo)
[[ -n $MDD_USUARIOS_DEMO_CLAVE ]] || falla "no hay MDD_USUARIOS_DEMO_CLAVE en .env ni en .env.ejemplo."
export MDD_USUARIOS_DEMO_CLAVE

# --- Los 1.000 docentes ficticios ---------------------------------------------------------------
temporal=$(mktemp -d)
rango_completo="0-$((cpus - 1))"
# shellcheck disable=SC2329 # la invoca el trap
limpiar() {
    docker update --cpuset-cpus "$rango_completo" "${contenedores[@]}" >/dev/null 2>&1 \
        || echo "medir.sh: no se pudieron devolver las CPU a los contenedores." >&2
    rm -rf "$temporal"
}
trap limpiar EXIT
python3 -I pruebas/k6/generar_docentes.py "$DATOS/06_docentes.csv" "$temporal/docentes.csv"
chmod -R a+rX "$temporal"

# --- CPUS_SISTEMA CPU (4) para el sistema, las demás para k6 ------------------------------------
docker update --cpuset-cpus "0-$((CPUS_SISTEMA - 1))" "${contenedores[@]}" >/dev/null
if $aparte; then
    cpus_k6="$CPUS_SISTEMA-$((cpus - 1))"
    donde_k6="k6 en las CPU $CPUS_SISTEMA a $((cpus - 1))"
else
    cpus_k6="0-$((cpus - 1))"
    donde_k6="k6 comparte las mismas CPU, porque la máquina no tiene más: la medición es algo pesimista"
fi
memoria=$(awk '/MemTotal/ { printf "%.1f GiB", $2 / 1048576 }' /proc/meminfo)
MAQUINA="$cpus CPU, $memoria, $(uname -sr)"
LIMITES="sistema en las CPU 0 a $((CPUS_SISTEMA - 1)) ($CPUS_SISTEMA CPU para los ${#contenedores[@]} contenedores) con los límites de memoria de compose.yaml (R-19); $donde_k6"
export MAQUINA LIMITES

rm -rf k6 && mkdir -p k6
echo "Midiendo contra $URL_BASE: $MAQUINA; $LIMITES."
set +e
docker run --rm --network host --cpuset-cpus "$cpus_k6" -u "$(id -u):$(id -g)" \
    -v "$RAIZ:/repo:ro" -v "$RAIZ/k6:/repo/k6" -v "$temporal:/docentes:ro" -w /repo \
    -e MDD_USUARIOS_DEMO_CLAVE -e MAQUINA -e LIMITES \
    -e URL_BASE="$URL_BASE" -e DOCENTES=/docentes/docentes.csv \
    -e SOSTENIDO="$SOSTENIDO" -e META_VALIDACION_MS="$META_VALIDACION_MS" -e CPUS_SISTEMA="$CPUS_SISTEMA" \
    -e K6_WEB_DASHBOARD=true -e K6_WEB_DASHBOARD_PORT=-1 -e K6_WEB_DASHBOARD_EXPORT=k6/informe-k6.html \
    -e K6_NO_USAGE_REPORT=true \
    "$IMAGEN" run --quiet --include-system-env-vars pruebas/k6/escenario.js 2>&1 | tee k6/salida.txt
codigo=${PIPESTATUS[0]}
set -e

# --- Cómo terminaron los contenedores: un proceso caído explica los errores del informe -------------
caidos=()
{
    echo
    echo '## Los contenedores al terminar'
    echo
    echo '| Contenedor | Estado | Sin memoria (OOM) | Reinicios | Código de salida | Memoria |'
    echo '|---|---|---|---|---|---|'
    for contenedor in "${contenedores[@]}"; do
        IFS=$'\t' read -r nombre estado oom reinicios salida < <(docker inspect -f \
            '{{.Name}}{{"\t"}}{{.State.Status}}{{"\t"}}{{.State.OOMKilled}}{{"\t"}}{{.RestartCount}}{{"\t"}}{{.State.ExitCode}}' \
            "$contenedor")
        nombre=${nombre#/}
        memoria='—'
        [[ $estado == running ]] && memoria=$(docker stats --no-stream --format '{{.MemUsage}}' "$contenedor")
        echo "| $nombre | $estado | $oom | $reinicios | $salida | $memoria |"
        if [[ $estado != running || $oom == true || $reinicios != 0 ]]; then
            caidos+=("$nombre")
            docker logs --tail 80 "$contenedor" >"k6/registro-$nombre.txt" 2>&1 || true
        fi
    done
} >>k6/informe-k6.md
if ((${#caidos[@]} > 0)); then
    echo "::warning::Contenedores que no terminaron sanos: ${caidos[*]} (ver k6/informe-k6.md y k6/registro-*.txt)."
fi

case $codigo in
    0) echo "Todas las metas se cumplieron." ;;
    99)
        no_cumplidas=$(awk -F'|' '/\| no cumplida \|/ { gsub(/^ +| +$/, "", $2); gsub(/^ +| +$/, "", $4); printf "%s%s (%s)", sep, $2, $4; sep = "; " }' \
            k6/informe-k6.md 2>/dev/null || true)
        echo "::warning::Metas no cumplidas: ${no_cumplidas:-ver k6/informe-k6.md}."
        codigo=0 ;;
    108) echo "medir.sh: el escenario abortó antes de medir (ver arriba o k6/salida.txt)." >&2; codigo=1 ;;
    *) echo "medir.sh: k6 terminó con $codigo." >&2 ;;
esac
exit "$codigo"
