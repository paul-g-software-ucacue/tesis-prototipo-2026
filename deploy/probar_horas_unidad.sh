#!/usr/bin/env bash
# Las condiciones se invocan a través de verificar y esperar; shellcheck no lo ve.
# shellcheck disable=SC2329
# La confirmación de las horas de los proyectos de la unidad de punta a punta sobre el perfil
# levantado, con los procesos reales (F08-H02, D-125; specs/065-confirmar-horas-proyectos/
# quickstart.md). Uso, desde cualquier directorio: deploy/probar_horas_unidad.sh
# Con una base sin estructura orgánica, carreras, distributivos, los datos de prueba ni unidades de
# gestores: carga las cargas de prueba 01 a 09 (ficticias, RNF-SEG-06), abre 2026-I, crea el
# distributivo e indica G-INV a gestion.demo. En BORRADOR_CARRERA, confirmar responde 409; una
# carrera asigna horas contra un proyecto y otras que llenan a un docente; al enviar todos los
# parciales, el distributivo queda en BORRADOR_UNIDADES y gestion.demo recibe el aviso hacia
# «Proyectos». gestion.demo confirma, sin entrada repetida con las mismas horas; choca con el tope
# (solo y con la carrera), con otra unidad y con una regla dura; la carga horaria y la planificación
# muestran lo confirmado; mide SC-007; avanza la etapa y ya no confirma ni quita. Al terminar,
# aunque un paso falle, borra lo que creó, salvo las entradas de la bitácora y las notificaciones,
# que no se pueden borrar. Termina con 0 si todos los pasos pasan y con 1 si alguno falla. Nunca
# imprime una clave ni un token.
set -euo pipefail
cd "$(dirname "$0")/.."

readonly GATEWAY="${MDD_GATEWAY:-http://localhost:8080}"
readonly DATOS=backend/servicios/cargas/src/test/resources/cargas/datos-de-prueba
readonly CARGAS=(estructura_organica carreras ciclos_academicos asignaturas_malla oferta_periodo
    docentes politica_carga_horaria cargos_autoridades proyectos_practicas)
readonly COORDINADOR=coordinacion.demo
readonly GESTOR=gestion.demo
readonly UNIDAD=G-INV
readonly PERIODO=2026-I
readonly ESPERA_ENTREGA=20
readonly FLUJO="$GATEWAY/api/validacionocs/periodos/$PERIODO/flujo"
readonly PLANIFICACION="$GATEWAY/api/generacion/periodos/$PERIODO/unidades/$UNIDAD/planificacion"
# Los proyectos y participantes de 09_proyectos_practicas.csv (ficticios).
readonly PROYECTO=INV-2026-02     # de G-INV, 24 h aprobadas
readonly INVESTIGADOR=0109990234  # 10 h aprobadas en INV-2026-02
readonly DIRECTOR=0109990218      # 14 h aprobadas en INV-2026-02
readonly OTRO_PROYECTO=INV-2025-01
readonly LLENO=0109990226         # 10 h aprobadas en INV-2025-01
readonly DE_VINCULACION=VIN-2026-01 # de G-VIN; INVESTIGADOR es su director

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

# Repite la condición cada segundo hasta que se cumpla o pasen los segundos indicados.
esperar() {  # esperar <segundos> <condición…>
    local limite=$(($(date +%s) + $1))
    shift
    until "$@"; do
        (($(date +%s) >= limite)) && return 1
        sleep 1
    done
}

# Deja el estado en $estado y el cuerpo en $cuerpo.
estado=''
cuerpo=''
pedir() {  # pedir <método> <url> [autorización] [cuerpo json]
    local archivo
    archivo=$(mktemp -p "$carpeta")
    local argumentos=(-s -o "$archivo" -w '%{http_code}' -X "$1" "$2")
    [[ -n ${3:-} ]] && argumentos+=(-H "Authorization: $3")
    [[ -n ${4:-} ]] && argumentos+=(-H 'Content-Type: application/json' --data "$4")
    estado=$(curl "${argumentos[@]}" || echo '000')
    cuerpo=$(cat "$archivo")
}

# enviar <método> <url> <campos de curl…>: un formulario multipart, con el token de $token.
enviar() {
    local archivo metodo=$1 url=$2
    shift 2
    archivo=$(mktemp -p "$carpeta")
    estado=$(curl -s -o "$archivo" -w '%{http_code}' -X "$metodo" -H "Authorization: Bearer $token" \
        "$@" "$url" || echo '000')
    cuerpo=$(cat "$archivo")
}

# iniciar <usuario>: deja el token en $token, o vacío si no entró.
iniciar() {
    pedir POST "$GATEWAY/api/usuarios/sesion" "" \
        "$(jq -cn --arg u "$1" --arg c "$(valor_de_entorno MDD_USUARIOS_DEMO_CLAVE)" '{usuario: $u, clave: $c}')"
    token=$(jq -r '.token // empty' <<<"$cuerpo" 2>/dev/null || true)
}

# psql en la base del perfil, con el superusuario; sin alineación ni encabezados.
consultar_base() {
    docker compose exec -T postgres psql -q -At -U postgres -d "$(valor_de_entorno POSTGRES_DB)" \
        -v ON_ERROR_STOP=1 -c "$1"
}

es_codigo() {  # es_codigo <estado> <código del catálogo>
    [[ $estado == "$1" && $(jq -r '.codigo' <<<"$cuerpo" 2>/dev/null) == "$2" ]]
}

# Las entradas que llegaron desde que empezó el script y cumplen la condición SQL.
entradas() {  # entradas <condición>
    consultar_base "select count(*) from usuarios.bitacora where recibida_en >= '$inicio' and ($1)"
}

hay_entradas() {  # hay_entradas <cantidad> <condición>
    [[ $(entradas "$2") == "$1" ]]
}

prefijo="P$(printf '%03d' $((RANDOM % 1000)))"
version="${prefijo}-POL-2024"

# --- Los archivos de prueba, con la política con el código nuevo, y un docente libre ---
python3 -I - "$DATOS" "$carpeta" "$version" <<'PY'
import csv, io, sys
datos, carpeta, version = sys.argv[1:]

def leer(nombre):
    with open(f'{datos}/{nombre}', encoding='utf-8-sig', newline='') as archivo:
        filas = list(csv.reader(archivo))
    return filas[0], filas[1:]

def lista(nombre, archivo, campo):
    encabezados, filas = leer(archivo)
    i = encabezados.index(campo)
    valores = sorted({fila[i] for fila in filas if fila[i]})
    with open(f'{carpeta}/{nombre}.lista', 'w') as salida:
        salida.write(','.join("'" + v + "'" for v in valores))

nombres = ['01_estructura_organica', '02_carreras', '03_ciclos_academicos', '04_asignaturas_malla',
           '05_oferta_periodo', '06_docentes', '07_politica_carga_horaria', '08_cargos_autoridades',
           '09_proyectos_practicas']
for nombre in nombres:
    encabezados, filas = leer(nombre + '.csv')
    if nombre.startswith('07'):
        i = encabezados.index('codigo_version_politica')
        for fila in filas:
            fila[i] = version
    salida = io.StringIO()
    csv.writer(salida, lineterminator='\r\n').writerows([encabezados, *filas])
    with open(f'{carpeta}/{nombre}.csv', 'w', encoding='utf-8', newline='') as archivo:
        archivo.write(salida.getvalue())

lista('unidades', '01_estructura_organica.csv', 'codigo_unidad')
lista('carreras', '02_carreras.csv', 'codigo_carrera')
lista('periodos', '03_ciclos_academicos.csv', 'codigo_periodo')
lista('docentes', '06_docentes.csv', 'numero_identificacion')
lista('proyectos', '09_proyectos_practicas.csv', 'codigo_proyecto')

encabezados, filas = leer('04_asignaturas_malla.csv')
asignaturas = {fila[encabezados.index('codigo_asignatura')]: dict(zip(encabezados, fila)) for fila in filas}
encabezados, filas = leer('05_oferta_periodo.csv')
por_carrera = {}
for fila in filas:
    una = dict(zip(encabezados, fila))
    por_carrera.setdefault(asignaturas[una['codigo_asignatura']]['codigo_carrera'], []).append(una)
carrera = sorted(por_carrera, key=lambda c: (len(por_carrera[c]), c))[0]

encabezados, filas = leer('06_docentes.csv')
docentes = [dict(zip(encabezados, fila)) for fila in filas]
encabezados, filas = leer('08_cargos_autoridades.csv')
con_cargo = {dict(zip(encabezados, fila))['numero_identificacion'] for fila in filas}
encabezados, filas = leer('09_proyectos_practicas.csv')
con_proyecto = {uno.strip().split('|')[0] for fila in filas
                for uno in dict(zip(encabezados, fila))['participantes'].split(';')}
libre = next(d for d in docentes if d['estado'] == 'ACTIVO' and d['dedicacion'] == 'TC'
             and d['numero_identificacion'] not in con_proyecto | con_cargo)
with open(f'{carpeta}/datos.tsv', 'w') as salida:
    salida.write('\t'.join([carrera, libre['numero_identificacion']]) + '\n')
# Las carreras con oferta, de la de menos asignaturas a la de más: la primera envía en el paso 2.
with open(f'{carpeta}/orden.lista', 'w') as salida:
    salida.write(' '.join(sorted(por_carrera, key=lambda c: (len(por_carrera[c]), c))) + '\n')
PY
unidades=$(cat "$carpeta/unidades.lista")
carreras=$(cat "$carpeta/carreras.lista")
periodos=$(cat "$carpeta/periodos.lista")
docentes=$(cat "$carpeta/docentes.lista")
proyectos=$(cat "$carpeta/proyectos.lista")
inicio=$(consultar_base "select now()")
read -r -a orden <"$carpeta/orden.lista"

limpiar() {
    # F09-H01: los PDF de los parciales enviados, antes que su generación (llave foránea).
    consultar_base "delete from firma.pdf_parcial where periodo in ($periodos);
-- El proceso no puede cambiar los PDF del parcial (V8 de firma), así que tampoco pasa la verificación de la
-- clave foránea al borrar su generación; sin ellos ya, se borra sin los disparadores.
set session_replication_role = replica;
delete from firma.generacion_pdf_parcial where periodo in ($periodos);
set session_replication_role = origin;
delete from generacion.actividad_no_lectiva where version_id in (select v.id from generacion.version_distributivo v
    join generacion.distributivo d on d.id = v.distributivo_id where d.periodo in ($periodos));
delete from generacion.planificacion_unidad where version_id in (select v.id from generacion.version_distributivo v
    join generacion.distributivo d on d.id = v.distributivo_id where d.periodo in ($periodos));
delete from generacion.propuesta where version_id in (select v.id from generacion.version_distributivo v
    join generacion.distributivo d on d.id = v.distributivo_id where d.periodo in ($periodos));
delete from generacion.parcial_carrera where version_id in (select v.id from generacion.version_distributivo v
    join generacion.distributivo d on d.id = v.distributivo_id where d.periodo in ($periodos));
-- F11-H01: el proceso no puede cambiar los ajustes (V13 de generacion), así que tampoco pasa la
-- verificación de la clave foránea al borrar sus versiones; se borran sin los disparadores. Sin ellos
-- tampoco corre el «on delete cascade»: lo que colgaba de la versión se borra antes.
delete from generacion.carga_congelada where version_id in (select id from generacion.version_distributivo where distributivo_id in (select id from generacion.distributivo where periodo in ($periodos)));
delete from generacion.contenido_congelado where version_id in (select id from generacion.version_distributivo where distributivo_id in (select id from generacion.distributivo where periodo in ($periodos)));
delete from generacion.informe_sustentado where version_id in (select id from generacion.version_distributivo where distributivo_id in (select id from generacion.distributivo where periodo in ($periodos)));
delete from generacion.consolidacion where version_id in (select id from generacion.version_distributivo where distributivo_id in (select id from generacion.distributivo where periodo in ($periodos)));
delete from generacion.justificacion_inconsistencia where version_id in (select id from generacion.version_distributivo where distributivo_id in (select id from generacion.distributivo where periodo in ($periodos)));
set session_replication_role = replica;
delete from generacion.version_distributivo where distributivo_id in (select id from generacion.distributivo where periodo in ($periodos));
set session_replication_role = origin;
delete from generacion.distributivo where periodo in ($periodos);
delete from validacionocs.proceso_aprobacion where periodo in ($periodos);
delete from validacionocs.plazo_vencido where periodo in ($periodos);
delete from generacion.registro_cambio where momento >= '$inicio';
delete from docentes.proyecto where codigo in ($proyectos);
delete from docentes.cargo where docente in ($docentes);
delete from docentes.docente where identificacion in ($docentes);
delete from docentes.registro_cambio where momento >= '$inicio';
delete from academico.asignatura_paralelo where periodo in ($periodos);
delete from academico.asignatura where carrera in ($carreras);
delete from academico.malla where carrera in ($carreras);
delete from academico.carrera where codigo in ($carreras);
delete from academico.periodo_academico where codigo in ($periodos);
delete from academico.unidad_organica where codigo in ($unidades);
delete from academico.registro_cambio where momento >= '$inicio';
delete from normativa.asignacion_normativa where periodo in ($periodos);
delete from normativa.parametro_regla where version_id in (select id from normativa.version_normativa where codigo = '$version');
delete from normativa.regla where version_id in (select id from normativa.version_normativa where codigo = '$version');
delete from normativa.fila_carga_horaria where version_id in (select id from normativa.version_normativa where codigo = '$version');
delete from normativa.version_normativa where codigo = '$version';
delete from normativa.registro_cambio where momento >= '$inicio';
delete from cargas.historial_carga where momento >= '$inicio';
delete from roles.carrera_de_coordinador;
delete from roles.unidad_de_gestor;
delete from roles.registro_cambio where momento >= '$inicio';
delete from roles.periodo_conocido where codigo in ($periodos);
delete from roles.evento_recibido where id_evento in (select (serialized_event::jsonb ->> 'idEvento')::uuid
    from eventos_datos.event_publication where serialized_event::jsonb -> 'contenido' ->> 'codigo' in ($periodos));
delete from eventos_datos.event_publication where serialized_event::jsonb -> 'contenido' ->> 'codigo' in ($periodos);" >/dev/null 2>&1 \
        || echo "AVISO  No se pudo borrar lo creado por el script"
    local quedan
    quedan=$(consultar_base "select (select count(*) from generacion.distributivo)
        + (select count(*) from firma.generacion_pdf_parcial where periodo in ($periodos))
        + (select count(*) from firma.pdf_parcial where periodo in ($periodos))
        + (select count(*) from generacion.planificacion_unidad)
        + (select count(*) from generacion.registro_cambio where momento >= '$inicio')
        + (select count(*) from validacionocs.proceso_aprobacion where periodo in ($periodos))
        + (select count(*) from docentes.docente where identificacion in ($docentes))
        + (select count(*) from roles.unidad_de_gestor)
        + (select count(*) from academico.periodo_academico where codigo in ($periodos))" 2>/dev/null || echo '?')
    [[ $quedan == 0 ]] || echo "AVISO  Quedaron $quedan filas creadas por el script"
    rm -rf "$carpeta"
}

# --- 0. La base no tiene estructura, carreras, distributivos, datos de prueba ni unidades de gestores ---
ya_estan=$(consultar_base "select (select count(*) from academico.unidad_organica where activa or codigo in ($unidades))
    + (select count(*) from academico.carrera where estado = 'VIGENTE' or codigo in ($carreras))
    + (select count(*) from academico.periodo_academico where codigo in ($periodos))
    + (select count(*) from docentes.docente where identificacion in ($docentes))
    + (select count(*) from docentes.proyecto where codigo in ($proyectos))
    + (select count(*) from roles.carrera_de_coordinador)
    + (select count(*) from roles.unidad_de_gestor)
    + (select count(*) from generacion.distributivo)
    + (select count(*) from validacionocs.proceso_aprobacion where periodo in ($periodos))")
if [[ $ya_estan != 0 ]]; then
    echo "FALLA  0. La base ya tiene $ya_estan unidades, carreras, datos de prueba, carreras o unidades asignadas o distributivos: no se tocan."
    rm -rf "$carpeta"
    exit 1
fi
trap limpiar EXIT

iniciar datos.demo
if [[ -z $token ]]; then
    echo "FALLA  0. datos.demo no inicia sesión: ¿está levantado el perfil?"
    exit 1
fi
echo "OK     0. La base no tiene estructura, distributivos ni unidades de gestores"

# subir <carga> <archivo> y confirmar <carga> <archivo> <huella>, con el token de $token.
cargar() {
    local i archivo huella
    for i in "${!CARGAS[@]}"; do
        archivo=$(printf '%s/%02d_%s.csv' "$carpeta" $((i + 1)) "${CARGAS[$i]}")
        enviar POST "$GATEWAY/api/cargas/plantillas/${CARGAS[$i]}/archivo" \
            -F "archivo=@$archivo;filename=$(basename "$archivo")"
        huella=$(jq -r '.vistaPrevia.huella // empty' <<<"$cuerpo")
        [[ $estado == 200 && $(jq -r '.errores' <<<"$cuerpo") == 0 && -n $huella ]] \
            || { echo "       ${CARGAS[$i]}: la vista previa falló" >&2; return 1; }
        enviar POST "$GATEWAY/api/cargas/plantillas/${CARGAS[$i]}/archivo/confirmacion" \
            -F "archivo=@$archivo;filename=$(basename "$archivo")" -F "huella=$huella"
        [[ $estado == 200 && $(jq -r '.resultado' <<<"$cuerpo") == APLICADA ]] \
            || { echo "       ${CARGAS[$i]}: la confirmación falló" >&2; return 1; }
    done
}

# como_coordinador_de <carrera>: le asigna esa carrera a $COORDINADOR y deja su token en $token.
como_coordinador_de() {
    iniciar admin.demo
    pedir PUT "$GATEWAY/api/roles/usuarios/$COORDINADOR/carrera" "Bearer $token" "{\"carrera\":\"$1\"}"
    [[ $estado == 200 ]] || return 1
    iniciar "$COORDINADOR"
    [[ -n $token ]]
}

enviar_parcial() {  # enviar_parcial <carrera>, con el token de $token
    pedir POST "$GATEWAY/api/validacionocs/periodos/$PERIODO/parciales/$1/envio" "Bearer $token"
}


enviar_parcial() {  # enviar_parcial <carrera>, con el token de $token
    pedir POST "$GATEWAY/api/validacionocs/periodos/$PERIODO/parciales/$1/envio" "Bearer $token"
}

# confirmar <docente> <actividad> <horas> [proyecto] [unidad]: con el token de $token.
confirmar() {
    pedir PUT "$GATEWAY/api/generacion/periodos/$PERIODO/unidades/${5:-$UNIDAD}/docentes/$1/actividades/$2" \
        "Bearer $token" "$(jq -cn --argjson h "$3" --arg p "${4:-$PROYECTO}" '{horas: $h, proyecto: $p}')"
}

quitar() {  # quitar <docente> <actividad> [proyecto]: con el token de $token
    pedir DELETE "$GATEWAY/api/generacion/periodos/$PERIODO/unidades/$UNIDAD/docentes/$1/actividades/$2?proyecto=${3:-$PROYECTO}" \
        "Bearer $token"
}

# asignar_en <carrera> <docente> <actividad> <horas> [proyecto]: con el token de $token.
asignar_en() {
    pedir PUT "$GATEWAY/api/generacion/periodos/$PERIODO/parciales/$1/docentes/$2/actividades/$3" \
        "Bearer $token" "$(jq -cn --argjson h "$4" --arg p "${5:-}" '{horas: $h} + (if $p == "" then {} else {proyecto: $p} end)')"
}

detalle() {  # detalle <campo>: la descripción de ese detalle en el cuerpo del error
    jq -r --arg c "$1" '.detalles[]? | select(.campo == $c) | .descripcion' <<<"$cuerpo"
}

guardadas() {  # guardadas <docente>: las entradas ACTIVIDAD_GUARDADA de G-INV para ese docente
    entradas "servicio = 'generacion' and accion = 'ACTIVIDAD_GUARDADA' and objeto ->> 'unidad' = '$UNIDAD'
        and objeto ->> 'docente' = '$1'"
}

# --- 1. Las cargas, 2026-I abierto, el distributivo y G-INV para gestion.demo ---
preparado() {
    local numero
    cargar || return 1
    iniciar vicerrectorado.demo
    numero=$(consultar_base "select numero from normativa.version_normativa where codigo = '$version'")
    pedir PUT "$GATEWAY/api/academico/periodos/$PERIODO/normativa" "Bearer $token" "{\"version\":${numero:-0}}"
    [[ $estado == 200 ]] || return 1
    pedir POST "$GATEWAY/api/generacion/periodos/$PERIODO/distributivo" "Bearer $token"
    [[ $estado == 201 ]] || return 1
    iniciar admin.demo
    pedir PUT "$GATEWAY/api/roles/usuarios/$GESTOR/unidad" "Bearer $token" "{\"unidad\":\"$UNIDAD\"}"
    [[ $estado == 200 ]] || return 1
    pedir GET "$FLUJO" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.etapa' <<<"$cuerpo") == BORRADOR_CARRERA ]] || return 1
    # La etapa de unidades viene activa por defecto (D-125).
    jq -e '[.etapas[].etapa] | index("BORRADOR_UNIDADES") != null' <<<"$cuerpo" >/dev/null
}

# --- 2. En BORRADOR_CARRERA, confirmar: 409 con la etapa ---
antes_de_la_etapa() {
    iniciar "$GESTOR"
    confirmar "$INVESTIGADOR" 141-a 4
    es_codigo 409 GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES || return 1
    [[ $(detalle etapa) == BORRADOR_CARRERA ]] || return 1
    pedir GET "$PLANIFICACION" "Bearer $token"
    [[ $estado == 200 ]] && jq -e '.creado and (.etapaAbierta | not) and (.confirmaciones | length) == 0' \
        <<<"$cuerpo" >/dev/null
}

# --- 3. Una carrera asigna 4 h contra el proyecto al director y llena a otro docente ---
las_carreras() {
    como_coordinador_de "${orden[0]}" || return 1
    asignar_en "${orden[0]}" "$DIRECTOR" 141-b 4 "$PROYECTO"
    [[ $estado == 200 ]] || { echo "       contra el proyecto: $estado" >&2; return 1; }
    asignar_en "${orden[0]}" "$LLENO" 140-b 36
    [[ $estado == 200 ]] || { echo "       llenar: $estado" >&2; return 1; }
}

# --- 4. Todos los parciales: BORRADOR_UNIDADES, y el aviso a gestion.demo hacia «Proyectos» ---
aviso_del_gestor() {
    [[ $(consultar_base "select count(*) from notificaciones.notificacion where destinatario = '$GESTOR'
        and periodo = '$PERIODO' and enlace = '/proyectos' and recibida_en >= '$inicio'") -ge 1 ]]
}

en_la_etapa() {
    local una
    for una in "${orden[@]}"; do
        como_coordinador_de "$una" || return 1
        enviar_parcial "$una"
        [[ $estado == 200 ]] || { echo "       $una: $estado" >&2; return 1; }
    done
    [[ $(jq -r '.etapa' <<<"$cuerpo") == BORRADOR_UNIDADES ]] || return 1
    esperar "$ESPERA_ENTREGA" aviso_del_gestor
}

# --- 5. gestion.demo confirma 10 h; la misma confirmación no deja otra entrada; SC-007 ---
confirma() {
    local antes despues
    iniciar "$GESTOR"
    antes=$(date +%s%N)
    confirmar "$INVESTIGADOR" 141-a 10
    despues=$(date +%s%N)
    echo "       confirmar respondió en $(((despues - antes) / 1000000)) ms (SC-007: menos de 2000)"
    [[ $estado == 200 && $(((despues - antes) / 1000000)) -lt 2000 ]] || return 1
    esperar "$ESPERA_ENTREGA" hay_entradas 1 "servicio = 'generacion' and accion = 'ACTIVIDAD_GUARDADA'
        and objeto ->> 'unidad' = '$UNIDAD' and objeto ->> 'docente' = '$INVESTIGADOR'
        and objeto ->> 'proyecto' = '$PROYECTO'" || return 1
    confirmar "$INVESTIGADOR" 141-a 10.00
    [[ $estado == 200 ]] || return 1
    sleep 3
    [[ $(guardadas "$INVESTIGADOR") == 1 ]]
}

# --- 6. La planificación y la carga horaria muestran lo confirmado ---
lo_muestran() {
    pedir GET "$PLANIFICACION" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    jq -e --arg d "$INVESTIGADOR" --arg p "$PROYECTO" --arg dir "$DIRECTOR" '.etapaAbierta
        and any(.confirmaciones[]; .docente == $d and .proyecto == $p and .horas == 10)
        and any(.deLasCarreras[]; .docente == $dir and .proyecto == $p and .horas == 4)' <<<"$cuerpo" >/dev/null \
        || return 1
    iniciar consolidacion.demo
    pedir GET "$GATEWAY/api/generacion/periodos/$PERIODO/docentes/$INVESTIGADOR/carga-horaria" "Bearer $token"
    [[ $estado == 200 ]] && jq -e '.totales.investigacion == 10' <<<"$cuerpo" >/dev/null
}

# --- 7. El tope: solo, 409 con 10 aprobadas y 0 asignadas; con la carrera, 409 con 4 asignadas ---
el_tope() {
    iniciar "$GESTOR"
    confirmar "$INVESTIGADOR" 141-a 12
    es_codigo 409 GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS || return 1
    [[ $(detalle aprobadas) == '10 h.' && $(detalle asignadas) == '0 h.' ]] || return 1
    confirmar "$DIRECTOR" 141-a 11
    es_codigo 409 GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS || return 1
    [[ $(detalle aprobadas) == '14 h.' && $(detalle asignadas) == '4 h.' ]] || return 1
    confirmar "$DIRECTOR" 141-a 10
    [[ $estado == 200 ]]
}

# --- 8. Otra unidad: un proyecto de G-VIN, 409; la ruta de G-VIN, 403 ---
otra_unidad() {
    confirmar "$INVESTIGADOR" 142-a 2 "$DE_VINCULACION"
    es_codigo 409 GENERACION_PROYECTO_NO_VALIDO || return 1
    confirmar "$INVESTIGADOR" 142-a 2 "$DE_VINCULACION" G-VIN
    es_codigo 403 SEGURIDAD_ACCESO_NO_AUTORIZADO
}

# --- 9. Una regla dura: el docente con 36 h de su carrera no recibe 6 h más ---
regla_dura() {
    confirmar "$LLENO" 141-a 6 "$OTRO_PROYECTO"
    es_codigo 409 GENERACION_HORAS_EXCEDIDAS || return 1
    [[ $(guardadas "$LLENO") == 0 ]]
}

# --- 10. gestion.demo avanza a EN_CONSOLIDACION; confirmar y quitar, 409; lo confirmado sigue ---
cerrada() {
    pedir POST "$GATEWAY/api/validacionocs/periodos/$PERIODO/avance" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.etapa' <<<"$cuerpo") == EN_CONSOLIDACION ]] || return 1
    confirmar "$INVESTIGADOR" 141-a 8
    es_codigo 409 GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES || return 1
    [[ $(detalle etapa) == EN_CONSOLIDACION ]] || return 1
    quitar "$INVESTIGADOR" 141-a
    es_codigo 409 GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES || return 1
    iniciar consolidacion.demo
    pedir GET "$GATEWAY/api/generacion/periodos/$PERIODO/actividades" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    jq -e --arg u "$UNIDAD" --arg d "$INVESTIGADOR" 'any(.unidades[]; .unidad == $u
        and any(.docentes[]; .docente == $d))' <<<"$cuerpo" >/dev/null
}

verificar 1 "Las cargas 01 a 09, $PERIODO abierto, el distributivo y $UNIDAD para $GESTOR" preparado
verificar 2 "En BORRADOR_CARRERA, confirmar: 409 GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES con la etapa" \
    antes_de_la_etapa
verificar 3 "Una carrera asigna 4 h contra $PROYECTO a $DIRECTOR y 36 h a $LLENO" las_carreras
verificar 4 "Todos los parciales: BORRADOR_UNIDADES, y el aviso a $GESTOR hacia /proyectos" en_la_etapa
verificar 5 "$GESTOR confirma 10 h en menos de 2 s; lo mismo otra vez no deja otra entrada" confirma
verificar 6 "La planificación y la carga horaria muestran lo confirmado y lo de la carrera" lo_muestran
verificar 7 "El tope: 409 con 10 aprobadas y 0 asignadas; con la carrera, 14 y 4; 10 h pasan" el_tope
verificar 8 "Otra unidad: un proyecto de G-VIN, 409 GENERACION_PROYECTO_NO_VALIDO; la ruta de G-VIN, 403" \
    otra_unidad
verificar 9 "Una regla dura: 409 GENERACION_HORAS_EXCEDIDAS, sin guardar" regla_dura
verificar 10 "$GESTOR avanza a EN_CONSOLIDACION; confirmar y quitar, 409; lo confirmado sigue" cerrada

if ((fallas > 0)); then
    echo "La confirmación de las horas de la unidad de punta a punta: $fallas paso(s) fallan."
    exit 1
fi
echo "La confirmación de las horas de la unidad de punta a punta: todos los pasos pasan."
