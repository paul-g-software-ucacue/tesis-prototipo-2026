#!/usr/bin/env bash
# Las condiciones se invocan a través de verificar; shellcheck no lo ve.
# shellcheck disable=SC2329
# Los proyectos de la unidad del Gestor de punta a punta sobre el perfil levantado, con los procesos
# reales (F08-H01, D-124; quickstart.md de specs/064-proyectos-unidad).
# Uso, desde cualquier directorio: deploy/probar_proyectos_unidad.sh
# Con una base sin estructura orgánica, carreras, docentes ni proyectos: sube y confirma las cargas
# 01 a 09 de prueba (ficticias, RNF-SEG-06), con la política bajo un código nuevo. Prueba a
# gestion.demo sin unidad; las reglas al indicarla; le indica G-INV con admin.demo y lo comprueba en
# la bitácora; compara sus proyectos con un conteo hecho aparte con el CSV de la carga 09 (SC-002);
# pide un proyecto de otra unidad; intenta registrar uno; cambia a G-VIN y renueva la sesión;
# compara la condición de asignable en 2026-II con la de vicerrectorado.demo (SC-003); prueba una
# unidad que no es de G06 ni de G07; mide la lista (SC-007); revisa que consultar no deje entradas;
# y le quita el rol. Si la base ya tiene alguno de esos datos, el script falla sin tocar nada. Al
# terminar, aunque un paso falle, borra lo que creó, le devuelve el rol a gestion.demo y la deja sin
# unidad. Termina con 0 si todos los pasos pasan y con 1 si alguno falla. Nunca imprime el token ni
# la contraseña.
set -euo pipefail
cd "$(dirname "$0")/.."

readonly GATEWAY="${MDD_GATEWAY:-http://localhost:8080}"
readonly DATOS=backend/servicios/cargas/src/test/resources/cargas/datos-de-prueba
readonly CARGAS=(estructura_organica carreras ciclos_academicos asignaturas_malla oferta_periodo
    docentes politica_carga_horaria cargos_autoridades proyectos_practicas)
readonly GESTOR=gestion.demo
readonly INVESTIGACION=G-INV
readonly VINCULACION=G-VIN
readonly OTRA_GESTION=G-TIC
readonly SEGUNDOS_DE_LA_LISTA=2
# Lo que tarda un evento entre procesos en llegar a la bitácora, con margen (el reenvío es cada 30 s).
readonly ESPERA=60

carpeta=$(mktemp -d)

# El valor de una variable: el de .env si existe, si no el de .env.ejemplo.
valor_de_entorno() {
    local archivo linea valor=""
    for archivo in .env.ejemplo .env; do
        [[ -f $archivo ]] || continue
        linea=$(grep -E "^$1=" "$archivo" | tail -1 || true)
        [[ -n $linea ]] && valor=${linea#*=}
    done
    printf '%s' "$valor"
}

fallas=0
verificar() {
    local numero=$1 descripcion=$2
    shift 2
    if "$@"; then
        echo "OK     $numero. $descripcion"
    else
        echo "FALLA  $numero. $descripcion"
        echo "       última respuesta: $estado ${cuerpo:0:200}" | tr -d '\r'
        fallas=$((fallas + 1))
    fi
}

# Deja el estado en $estado, el cuerpo en $cuerpo y los segundos en $segundos.
estado=''
cuerpo=''
segundos=0
pedir() {  # pedir <método> <url> [autorización] [cuerpo json]
    local archivo resultado
    archivo=$(mktemp -p "$carpeta")
    local argumentos=(-s -o "$archivo" -w '%{http_code} %{time_total}' -X "$1" "$2")
    [[ -n ${3:-} ]] && argumentos+=(-H "Authorization: $3")
    [[ -n ${4:-} ]] && argumentos+=(-H 'Content-Type: application/json' --data "$4")
    resultado=$(curl "${argumentos[@]}" || echo '000 0')
    estado=${resultado%% *}
    segundos=${resultado##* }
    cuerpo=$(cat "$archivo")
}

# subir <carga> <archivo>: valida el archivo y deja la respuesta.
subir() {
    local archivo
    archivo=$(mktemp -p "$carpeta")
    estado=$(curl -s -o "$archivo" -w '%{http_code}' -X POST -H "Authorization: Bearer $token" \
        -F "archivo=@$2;filename=$(basename "$2")" \
        "$GATEWAY/api/cargas/plantillas/$1/archivo" || echo '000')
    cuerpo=$(cat "$archivo")
}

# confirmar <carga> <archivo> <huella>: lo confirma y deja la respuesta.
confirmar() {
    local archivo
    archivo=$(mktemp -p "$carpeta")
    estado=$(curl -s -o "$archivo" -w '%{http_code}' -X POST -H "Authorization: Bearer $token" \
        -F "archivo=@$2;filename=$(basename "$2")" -F "huella=$3" \
        "$GATEWAY/api/cargas/plantillas/$1/archivo/confirmacion" || echo '000')
    cuerpo=$(cat "$archivo")
}

# iniciar <usuario>: deja el token en $token, o vacío si no entró.
iniciar() {
    pedir POST "$GATEWAY/api/usuarios/sesion" "" \
        "$(jq -cn --arg u "$1" --arg c "$(valor_de_entorno MDD_USUARIOS_DEMO_CLAVE)" '{usuario: $u, clave: $c}')"
    token=$(jq -r '.token // empty' <<<"$cuerpo" 2>/dev/null || true)
}

# psql en la base del perfil; imprime el resultado sin alineación ni encabezados.
consultar_base() {
    docker compose exec -T postgres psql -q -At -U postgres -d "$(valor_de_entorno POSTGRES_DB)" \
        -v ON_ERROR_STOP=1 -c "$1"
}

es_codigo() {  # es_codigo <estado> <código del catálogo>
    [[ $estado == "$1" && $(jq -r '.codigo' <<<"$cuerpo" 2>/dev/null) == "$2" ]]
}

# La política entra con un código nuevo, para no chocar con una versión que ya exista.
version="P$(printf '%03d' $((RANDOM % 1000)))-POL-2024"

# --- Los archivos: los de prueba, con la política con el código nuevo; y el conteo aparte ---
python3 -I - "$DATOS" "$carpeta" "$version" <<'PY'
import csv, glob, io, os, sys
datos, carpeta, version = sys.argv[1:]

def leer(ruta):
    with open(ruta, encoding='utf-8-sig', newline='') as archivo:
        filas = list(csv.reader(archivo))
    return filas[0], filas[1:]

for ruta in sorted(glob.glob(f'{datos}/0[1-9]_*.csv')):
    encabezados, filas = leer(ruta)
    if os.path.basename(ruta).startswith('07'):
        i = encabezados.index('codigo_version_politica')
        for fila in filas:
            fila[i] = version
    salida = io.StringIO()
    csv.writer(salida, lineterminator='\r\n').writerows([encabezados, *filas])
    with open(f'{carpeta}/{os.path.basename(ruta)}', 'w', encoding='utf-8', newline='') as archivo:
        archivo.write(salida.getvalue())

def lista(nombre, archivo, campo):
    encabezados, filas = leer(f'{datos}/{archivo}')
    i = encabezados.index(campo)
    with open(f'{carpeta}/{nombre}.lista', 'w') as salida:
        salida.write(','.join("'" + v + "'" for v in sorted({f[i] for f in filas if f[i]})))

lista('unidades', '01_estructura_organica.csv', 'codigo_unidad')
lista('carreras', '02_carreras.csv', 'codigo_carrera')
lista('periodos', '03_ciclos_academicos.csv', 'codigo_periodo')
lista('docentes', '06_docentes.csv', 'numero_identificacion')
lista('proyectos', '09_proyectos_practicas.csv', 'codigo_proyecto')

# El conteo aparte (SC-002): investigación es de G07; lo demás, de G06 (D-124).
encabezados, filas = leer(f'{datos}/09_proyectos_practicas.csv')
codigo, tipo = encabezados.index('codigo_proyecto'), encabezados.index('tipo_proyecto')
for nombre, cumple in (('investigacion', lambda t: t == 'INVESTIGACION'),
                       ('vinculacion', lambda t: t != 'INVESTIGACION')):
    with open(f'{carpeta}/{nombre}.valores', 'w') as salida:
        salida.write('\n'.join(sorted(f[codigo] for f in filas if cumple(f[tipo]))) + '\n')
PY
unidades=$(cat "$carpeta/unidades.lista")
carreras=$(cat "$carpeta/carreras.lista")
periodos=$(cat "$carpeta/periodos.lista")
docentes=$(cat "$carpeta/docentes.lista")
proyectos=$(cat "$carpeta/proyectos.lista")
de_investigacion=$(wc -l <"$carpeta/investigacion.valores")
de_vinculacion=$(wc -l <"$carpeta/vinculacion.valores")
inicio=$(consultar_base "select now()")
limpiar() {
    consultar_base "delete from docentes.proyecto where codigo in ($proyectos);
delete from docentes.cargo where docente in ($docentes);
delete from docentes.docente where identificacion in ($docentes);
delete from docentes.registro_cambio where momento >= '$inicio' and usuario in ('datos.demo', 'vicerrectorado.demo');
delete from academico.asignatura_paralelo where periodo in ($periodos);
delete from academico.asignatura where carrera in ($carreras);
delete from academico.malla where carrera in ($carreras);
delete from academico.carrera where codigo in ($carreras);
delete from academico.periodo_academico where codigo in ($periodos);
delete from academico.unidad_organica where codigo in ($unidades);
delete from academico.registro_cambio where momento >= '$inicio' and usuario in ('datos.demo', 'vicerrectorado.demo');
delete from normativa.parametro_regla where version_id in (select id from normativa.version_normativa where codigo = '$version');
delete from normativa.regla where version_id in (select id from normativa.version_normativa where codigo = '$version');
delete from normativa.fila_carga_horaria where version_id in (select id from normativa.version_normativa where codigo = '$version');
delete from normativa.version_normativa where codigo = '$version';
delete from normativa.registro_cambio where momento >= '$inicio' and usuario in ('datos.demo', 'vicerrectorado.demo');
delete from cargas.historial_carga where momento >= '$inicio';
delete from roles.unidad_de_gestor;
insert into roles.asignacion_rol (nombre_usuario, rol_id, asignado_en, asignado_por)
    select '$GESTOR', id, now(), 'sistema' from roles.rol where identificador = 'GESTOR_UNIDAD'
    on conflict (nombre_usuario, rol_id) do nothing;
delete from roles.registro_cambio where momento >= '$inicio' and usuario = 'admin.demo';
delete from roles.periodo_conocido where codigo in ($periodos);
delete from roles.registro_cambio where detalle ->> 'periodo' in ($periodos);
delete from roles.evento_recibido where id_evento in (select (serialized_event::jsonb ->> 'idEvento')::uuid
    from eventos_datos.event_publication where serialized_event::jsonb -> 'contenido' ->> 'codigo' in ($periodos));
delete from eventos_datos.event_publication where serialized_event::jsonb -> 'contenido' ->> 'codigo' in ($periodos);" >/dev/null 2>&1 \
        || echo "AVISO  No se pudo borrar lo creado por el script"
    rm -rf "$carpeta"
}

# --- 0. La base no tiene estructura, carreras, docentes ni proyectos de prueba ---
ya_estan=$(consultar_base "select (select count(*) from academico.unidad_organica where activa or codigo in ($unidades))
    + (select count(*) from academico.carrera where estado = 'VIGENTE' or codigo in ($carreras))
    + (select count(*) from academico.periodo_academico where codigo in ($periodos))
    + (select count(*) from docentes.docente where identificacion in ($docentes))
    + (select count(*) from docentes.proyecto where codigo in ($proyectos))
    + (select count(*) from roles.unidad_de_gestor)")
if [[ $ya_estan != 0 ]]; then
    echo "FALLA  0. La base ya tiene $ya_estan unidades, carreras, datos de prueba o unidades de gestores: no se tocan."
    rm -rf "$carpeta"
    exit 1
fi
trap limpiar EXIT

iniciar datos.demo
if [[ -z $token ]]; then
    echo "FALLA  0. datos.demo no inicia sesión: ¿está levantado el perfil?"
    exit 1
fi
echo "OK     0. La base no tiene estructura ni proyectos; la política entra como la versión $version"

# Las cargas, en orden.
cargar() {
    local i archivo huella
    for i in "${!CARGAS[@]}"; do
        archivo=$(printf '%s/%02d_%s.csv' "$carpeta" $((i + 1)) "${CARGAS[$i]}")
        subir "${CARGAS[$i]}" "$archivo"
        huella=$(jq -r '.vistaPrevia.huella // empty' <<<"$cuerpo")
        [[ $estado == 200 && $(jq -r '.errores' <<<"$cuerpo") == 0 && -n $huella ]] \
            || { echo "       ${CARGAS[$i]}: la vista previa falló" >&2; return 1; }
        confirmar "${CARGAS[$i]}" "$archivo" "$huella"
        [[ $estado == 200 && $(jq -r '.resultado' <<<"$cuerpo") == APLICADA ]] \
            || { echo "       ${CARGAS[$i]}: la confirmación falló" >&2; return 1; }
    done
}

lista() {  # lista [periodo]: con el token de $token
    pedir GET "$GATEWAY/api/docentes/proyectos${1:+?periodo=$1}" "Bearer $token"
}

indicar() {  # indicar <usuario> <unidad>: con el token de $token
    pedir PUT "$GATEWAY/api/roles/usuarios/$1/unidad" "Bearer $token" "{\"unidad\":\"$2\"}"
}

codigos_iguales_a() {  # codigos_iguales_a <archivo con los valores>
    [[ $estado == 200 ]] && diff <(jq -r '.[].codigo' <<<"$cuerpo" | sort) "$1" >/dev/null
}

# Las entradas de la bitácora que llegaron desde que empezó el script y cumplen la condición SQL.
entradas() {  # entradas <condición>
    consultar_base "select count(*) from usuarios.bitacora where recibida_en >= '$inicio' and ($1)"
}

hasta_que_llegue() {  # hasta_que_llegue <condición>: espera la entrada hasta $ESPERA s
    local limite=$(($(date +%s) + ESPERA))
    until [[ $(entradas "$1") -ge 1 ]]; do
        (($(date +%s) >= limite)) && return 1
        sleep 2
    done
}

sin_unidad() {
    iniciar "$GESTOR"
    lista
    es_codigo 403 COMUN_UNIDAD_SIN_INDICAR || return 1
    [[ $cuerpo != *'"codigo":"INV-'* ]] || return 1
    pedir GET "$GATEWAY/api/docentes/proyectos/INV-2025-01" "Bearer $token"
    es_codigo 403 COMUN_UNIDAD_SIN_INDICAR || return 1
    # Las referencias sí: con ellas elige el periodo (research §6).
    pedir GET "$GATEWAY/api/docentes/referencias" "Bearer $token"
    [[ $estado == 200 ]]
}

reglas_al_indicar() {
    iniciar "$GESTOR"
    indicar "$GESTOR" "$INVESTIGACION"
    [[ $estado == 403 ]] || return 1
    iniciar admin.demo
    indicar docente.demo "$INVESTIGACION"
    es_codigo 409 ROLES_UNIDAD_SIN_ROL || return 1
    indicar "$GESTOR" 'unidad mal'
    es_codigo 400 COMUN_SOLICITUD_INVALIDA || return 1
    pedir DELETE "$GATEWAY/api/roles/usuarios/$GESTOR/unidad" "Bearer $token"
    es_codigo 404 ROLES_USUARIO_SIN_UNIDAD
}

indicada() {
    iniciar admin.demo
    indicar "$GESTOR" "$INVESTIGACION"
    [[ $estado == 200 ]] || return 1
    pedir GET "$GATEWAY/api/roles/usuarios" "Bearer $token"
    jq -e --arg u "$GESTOR" --arg c "$INVESTIGACION" \
        'any(.[]; .usuario == $u and .unidad == $c)' <<<"$cuerpo" >/dev/null || return 1
    hasta_que_llegue "accion = 'INDICAR_UNIDAD' and servicio = 'roles'
        and nuevo ->> 'unidad' = '$INVESTIGACION' and objeto ->> 'usuario' = '$GESTOR'"
}

solo_su_unidad() {
    iniciar "$GESTOR"
    lista 2026-I
    codigos_iguales_a "$carpeta/investigacion.valores" || return 1
    jq -e 'all(.[]; (.participantes | length) > 0 and all(.participantes[]; .nombre != null))' \
        <<<"$cuerpo" >/dev/null
}

ajeno_como_inexistente() {
    local ajeno
    pedir GET "$GATEWAY/api/docentes/proyectos/VIN-2026-01" "Bearer $token"
    [[ $estado == 404 ]] || return 1
    ajeno=$cuerpo
    pedir GET "$GATEWAY/api/docentes/proyectos/NO-EXISTE" "Bearer $token"
    [[ $estado == 404 && $(jq -c 'del(.idIncidente)' <<<"$cuerpo") == $(jq -c 'del(.idIncidente)' <<<"$ajeno") ]]
}

no_escribe() {
    local datos
    datos=$(jq -cn '{codigo: "INV-2099-01", nombre: "No se registra", tipo: "INVESTIGACION",
        carreras: ["550613A01-P-0301"], resolucionOcs: "RES-X", fechaResolucion: "2026-01-01",
        estado: "APROBADO", vigenciaInicio: "2026-01-01", vigenciaFin: "2026-12-31",
        director: "0109990200", participantes: [{docente: "0109990200", rol: "DIRECTOR", horas: 1}],
        horasAprobadas: 1}')
    pedir POST "$GATEWAY/api/docentes/proyectos" "Bearer $token" "$datos"
    [[ $estado == 403 ]] || return 1
    pedir PUT "$GATEWAY/api/docentes/proyectos/INV-2025-01" "Bearer $token" "$(jq -c 'del(.codigo)' <<<"$datos")"
    [[ $estado == 403 ]]
}

# Con la sesión abierta, el cambio vale al renovarla (D-62).
cambiar_y_renovar() {
    local suyo=$token
    iniciar admin.demo
    indicar "$GESTOR" "$VINCULACION"
    [[ $estado == 200 ]] || return 1
    token=$suyo
    lista
    codigos_iguales_a "$carpeta/investigacion.valores" || return 1
    pedir POST "$GATEWAY/api/usuarios/sesion/renovacion" "Bearer $suyo"
    token=$(jq -r '.token // empty' <<<"$cuerpo")
    lista
    codigos_iguales_a "$carpeta/vinculacion.valores"
}

# La condición de asignable en 2026-II, igual a la que ve quien lee todo (SC-003).
misma_asignabilidad() {
    local suya
    lista 2026-II
    [[ $estado == 200 ]] || return 1
    suya=$(jq -c '[.[] | {codigo, asignable, motivos}] | sort_by(.codigo)' <<<"$cuerpo")
    jq -e '([.[] | select(.asignable == false)] | length) == 7
        and all(.[] | select(.asignable == false); .motivos == ["VIGENCIA"]
            and (.codigo | startswith("PPP-")))' <<<"$suya" >/dev/null || return 1
    iniciar vicerrectorado.demo
    lista 2026-II
    [[ $(jq -c --argjson suya "$suya" '[.[] | select(.codigo as $c | $suya | any(.codigo == $c))
        | {codigo, asignable, motivos}] | sort_by(.codigo)' <<<"$cuerpo") == "$suya" ]]
}

unidad_no_valida() {
    iniciar admin.demo
    indicar "$GESTOR" "$OTRA_GESTION"
    [[ $estado == 200 ]] || return 1
    iniciar "$GESTOR"
    lista
    es_codigo 409 DOCENTES_UNIDAD_NO_VALIDA
}

# La lista de su unidad en menos de $SEGUNDOS_DE_LA_LISTA segundos (SC-007); consultar no deja
# entradas (SC-006, FR-014).
tarda_poco_y_no_registra() {
    local antes
    iniciar admin.demo
    indicar "$GESTOR" "$VINCULACION"
    iniciar "$GESTOR"
    antes=$(consultar_base "select count(*) from docentes.registro_cambio")
    lista 2026-II
    echo "       la lista de su unidad tardó $segundos s"
    [[ $estado == 200 ]] || return 1
    awk -v s="$segundos" -v m="$SEGUNDOS_DE_LA_LISTA" 'BEGIN { exit !(s < m) }' || return 1
    pedir GET "$GATEWAY/api/docentes/proyectos/VIN-2026-01?periodo=2026-II" "Bearer $token"
    [[ $estado == 200 && $(consultar_base "select count(*) from docentes.registro_cambio") == "$antes" ]]
}

quitar_el_rol() {
    iniciar admin.demo
    pedir PUT "$GATEWAY/api/roles/usuarios/$GESTOR" "Bearer $token" '{"roles":["DOCENTE"]}'
    [[ $estado == 200 ]] || return 1
    [[ $(jq -r '.unidad // "sin unidad"' <<<"$cuerpo") == 'sin unidad' ]] || return 1
    pedir PUT "$GATEWAY/api/roles/usuarios/$GESTOR" "Bearer $token" '{"roles":["GESTOR_UNIDAD"]}'
    [[ $estado == 200 && $(consultar_base "select count(*) from roles.unidad_de_gestor") == 0 ]] || return 1
    iniciar "$GESTOR"
    lista
    es_codigo 403 COMUN_UNIDAD_SIN_INDICAR
}

verificar 1 "Las cargas 01 a 09 de prueba, subidas y confirmadas" cargar
verificar 2 "Sin unidad: 403 COMUN_UNIDAD_SIN_INDICAR en la lista y en un proyecto; las referencias, 200" sin_unidad
verificar 3 "Indicarla: 403 sin permiso, 409 sin el rol, 400 mal escrita y 404 al quitar la que no hay" reglas_al_indicar
verificar 4 "admin.demo indica $INVESTIGACION, se ve junto a sus roles y llega a la bitácora" indicada
verificar 5 "Con $INVESTIGACION ve los $de_investigacion proyectos de investigación, iguales al conteo aparte" solo_su_unidad
verificar 6 "Un proyecto de otra unidad responde como uno que no existe" ajeno_como_inexistente
verificar 7 "No registra ni corrige proyectos: 403" no_escribe
verificar 8 "Con $VINCULACION, la sesión abierta no cambia hasta renovarla; después, los $de_vinculacion restantes" cambiar_y_renovar
verificar 9 "En 2026-II las 7 prácticas no son asignables por su vigencia, igual que para vicerrectorado.demo" misma_asignabilidad
verificar 10 "Con $OTRA_GESTION: 409 DOCENTES_UNIDAD_NO_VALIDA" unidad_no_valida
verificar 11 "La lista tarda menos de $SEGUNDOS_DE_LA_LISTA s y consultar no deja entradas" tarda_poco_y_no_registra
verificar 12 "Quitar el rol borra la unidad" quitar_el_rol

if ((fallas > 0)); then
    echo "Los proyectos de la unidad del Gestor de punta a punta: $fallas paso(s) fallan."
    exit 1
fi
echo "Los proyectos de la unidad del Gestor de punta a punta: todos los pasos pasan."
