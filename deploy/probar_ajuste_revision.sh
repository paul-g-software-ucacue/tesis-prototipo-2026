#!/usr/bin/env bash
# Las condiciones se invocan a través de verificar y esperar; shellcheck no lo ve.
# shellcheck disable=SC2329
# El ajuste del Vicerrector en la revisión, de punta a punta sobre el perfil levantado, con los
# procesos reales (F11-H01, D-127; specs/067-ajustar-consolidado/contracts/demostracion.md). Uso,
# desde cualquier directorio: deploy/probar_ajuste_revision.sh
# Con una base sin estructura orgánica, carreras, distributivos ni los datos de prueba: carga las 10
# cargas de prueba (ficticias, RNF-SEG-06), arma el consolidado como probar_aprobacion.sh y lo envía a
# revisión. Antes del envío, en EN_CONSOLIDACION, un ajuste responde 409 fuera de la revisión. En la
# revisión, vicerrectorado.demo ajusta con un motivo: el primer ajuste crea la versión N+1 y deja la N
# como estaba; los demás van a la N+1. El motivo inválido, las reglas de horas y RN-19, la unidad,
# los demás usuarios (403), el consolidado con los ajustes, aprobar con una dura (409) y aprobar
# corregido, que congela la N+1; congelada, un ajuste responde 409. Mide SC-001 y SC-006. Si la base
# ya tiene alguno de esos datos, falla sin tocar nada. Al terminar, aunque un paso falle, borra lo
# que creó, también los ajustes, salvo las entradas de la bitácora, que no se pueden borrar. Termina
# con 0 si todos los pasos pasan y con 1 si alguno falla. Nunca imprime una clave ni un token.
set -euo pipefail
cd "$(dirname "$0")/.."

readonly GATEWAY="${MDD_GATEWAY:-http://localhost:8080}"
readonly DATOS=backend/servicios/cargas/src/test/resources/cargas/datos-de-prueba
readonly CARGAS=(estructura_organica carreras ciclos_academicos asignaturas_malla oferta_periodo
    docentes politica_carga_horaria cargos_autoridades proyectos_practicas matriculados_carrera)
readonly COORDINADOR=coordinacion.demo
readonly PERIODO=2026-I
readonly RESPONSABLE=consolidacion.demo
readonly CONSOLIDADO="$GATEWAY/api/generacion/periodos/$PERIODO/consolidado"
readonly PANEL="$GATEWAY/api/generacion/periodos/$PERIODO/inconsistencias"
readonly TEXTO='Aceptada por la coordinación académica para este periodo'
readonly VICERRECTOR=vicerrectorado.demo
readonly FLUJO="$GATEWAY/api/validacionocs/periodos/$PERIODO/flujo"
readonly APROBACION="$GATEWAY/api/validacionocs/periodos/$PERIODO/aprobacion"
# El Responsable de consolidación que firma primero el documento firmable (research §5 de F09-H03).
readonly DESIGNADO=docente.demo
readonly AJUSTES="$GATEWAY/api/generacion/periodos/$PERIODO/ajustes"
readonly UNIDAD=G-INV
# Los proyectos y participantes de 09_proyectos_practicas.csv (ficticios).
readonly PROYECTO=INV-2026-02
readonly INVESTIGADORES=(0109990234 0109990218)
readonly MOTIVO_1='El Consejo Académico pidió otro docente para este paralelo'
readonly MOTIVO_2='Planificación de clases acordada con el Vicerrectorado'
readonly MOTIVO_4='Excepción aceptada en la revisión del Vicerrectorado'
readonly MOTIVO_5='Horas de investigación acordadas con la unidad'
readonly MOTIVO_8='El paralelo queda sin docente mientras se resuelve'
readonly MOTIVO_9='Se devuelve el docente acordado al paralelo'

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
           '09_proyectos_practicas', '10_matriculados_carrera']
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
primera = sorted(por_carrera[carrera], key=lambda u: (u['codigo_asignatura'], u['paralelo']))[0]
with open(f'{carpeta}/datos.tsv', 'w') as salida:
    salida.write('\t'.join([carrera, libre['numero_identificacion'], primera['codigo_asignatura'],
                             primera['paralelo']]) + '\n')
# Cada asignatura-paralelo, por carrera, para proponer en todos (paso 1).
with open(f'{carpeta}/paralelos.tsv', 'w') as salida:
    for c in sorted(por_carrera):
        for u in sorted(por_carrera[c], key=lambda u: (u['codigo_asignatura'], u['paralelo'])):
            salida.write('\t'.join([c, u['codigo_asignatura'], u['paralelo']]) + '\n')
# La primera asignatura-paralelo de la tercera carrera, que no se devuelve (paso 7).
ordenadas = sorted(por_carrera, key=lambda c: (len(por_carrera[c]), c))
otra = sorted(por_carrera[ordenadas[2]], key=lambda u: (u['codigo_asignatura'], u['paralelo']))[0]
with open(f'{carpeta}/otra.tsv', 'w') as salida:
    salida.write('\t'.join([ordenadas[2], otra['codigo_asignatura'], otra['paralelo']]) + '\n')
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
-- F11-H01: el proceso no puede borrar los ajustes (V13 de generacion, principio VII); se borran con el
-- superusuario y sin los disparadores, antes que sus versiones.
set session_replication_role = replica;
delete from generacion.ajuste where version_id in (select v.id from generacion.version_distributivo v
    join generacion.distributivo d on d.id = v.distributivo_id where d.periodo in ($periodos));
set session_replication_role = origin;
delete from generacion.actividad_no_lectiva where version_id in (select v.id from generacion.version_distributivo v
    join generacion.distributivo d on d.id = v.distributivo_id where d.periodo in ($periodos));
-- La planificación de la unidad, después de sus actividades (actividad_de_planificacion).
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
delete from roles.designacion_responsable where periodo in ($periodos);
delete from firma.validacion_firma where periodo in ($periodos);
delete from firma.firmante_esperado where periodo in ($periodos);
delete from firma.documento_firmable where periodo in ($periodos);
-- El proceso no puede cambiar los documentos (V2 de firma), así que tampoco pasa la verificación de
-- la clave foránea al borrar su generación; sin documentos ya, se borra sin los disparadores.
set session_replication_role = replica;
delete from firma.generacion_documento where periodo in ($periodos);
set session_replication_role = origin;
delete from generacion.registro_cambio where momento >= '$inicio';
delete from docentes.proyecto where codigo in ($proyectos);
delete from docentes.cargo where docente in ($docentes);
delete from docentes.docente where identificacion in ($docentes);
delete from docentes.registro_cambio where momento >= '$inicio';
delete from academico.matricula where periodo in ($periodos);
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
delete from roles.registro_cambio where momento >= '$inicio';
delete from roles.periodo_conocido where codigo in ($periodos);
delete from roles.evento_recibido where id_evento in (select (serialized_event::jsonb ->> 'idEvento')::uuid
    from eventos_datos.event_publication where serialized_event::jsonb -> 'contenido' ->> 'codigo' in ($periodos));
delete from eventos_datos.event_publication where serialized_event::jsonb -> 'contenido' ->> 'codigo' in ($periodos);" >/dev/null 2>&1 \
        || echo "AVISO  No se pudo borrar lo creado por el script"
    local quedan
    quedan=$(consultar_base "select (select count(*) from generacion.distributivo)
        + (select count(*) from generacion.ajuste)
        + (select count(*) from roles.designacion_responsable where periodo in ($periodos))
        + (select count(*) from firma.generacion_pdf_parcial where periodo in ($periodos))
        + (select count(*) from firma.pdf_parcial where periodo in ($periodos))
        + (select count(*) from generacion.registro_cambio where momento >= '$inicio')
        + (select count(*) from validacionocs.proceso_aprobacion where periodo in ($periodos))
        + (select count(*) from firma.generacion_documento where periodo in ($periodos))
        + (select count(*) from firma.firmante_esperado where periodo in ($periodos))
        + (select count(*) from firma.validacion_firma where periodo in ($periodos))
        + (select count(*) from docentes.docente where identificacion in ($docentes))
        + (select count(*) from academico.periodo_academico where codigo in ($periodos))" 2>/dev/null || echo '?')
    [[ $quedan == 0 ]] || echo "AVISO  Quedaron $quedan filas creadas por el script"
    docker compose exec -T distributivo sh -c 'rm -rf /var/mdd/archivos/*' >/dev/null 2>&1 \
        || echo "AVISO  No se pudo vaciar el almacén de archivos"
    rm -rf "$carpeta"
}


# --- 0. La base no tiene estructura, carreras, distributivos ni los datos de prueba ---
ya_estan=$(consultar_base "select (select count(*) from academico.unidad_organica where activa or codigo in ($unidades))
    + (select count(*) from academico.carrera where estado = 'VIGENTE' or codigo in ($carreras))
    + (select count(*) from academico.periodo_academico where codigo in ($periodos))
    + (select count(*) from docentes.docente where identificacion in ($docentes))
    + (select count(*) from docentes.proyecto where codigo in ($proyectos))
    + (select count(*) from roles.carrera_de_coordinador)
    + (select count(*) from generacion.distributivo)
    + (select count(*) from validacionocs.proceso_aprobacion where periodo in ($periodos))
    + (select count(*) from firma.generacion_documento where periodo in ($periodos))
    + (select count(*) from firma.firmante_esperado where periodo in ($periodos))
    + (select count(*) from firma.validacion_firma where periodo in ($periodos))
    + (select count(*) from roles.designacion_responsable where periodo in ($periodos))")
if [[ $ya_estan != 0 ]]; then
    echo "FALLA  0. La base ya tiene $ya_estan unidades, carreras, datos de prueba, carreras de coordinadores o distributivos: no se tocan."
    rm -rf "$carpeta"
    exit 1
fi
trap limpiar EXIT
iniciar datos.demo
if [[ -z $token ]]; then
    echo "FALLA  0. datos.demo no inicia sesión: ¿está levantado el perfil?"
    exit 1
fi
echo "OK     0. La base no tiene estructura, distributivos ni procesos de aprobación"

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

# F08-H02, D-125: el último parcial deja BORRADOR_UNIDADES; gestion.demo la avanza a EN_CONSOLIDACION.
# Usa el cuerpo de la última respuesta, la del envío del último parcial.
avanzar_la_unidad() {
    [[ $(jq -r '.etapa' <<<"$cuerpo") == BORRADOR_UNIDADES ]] \
        || { echo "       el último parcial no dejó BORRADOR_UNIDADES" >&2; return 1; }
    iniciar gestion.demo
    pedir POST "$GATEWAY/api/validacionocs/periodos/$PERIODO/avance" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.etapa' <<<"$cuerpo") == EN_CONSOLIDACION ]] \
        || { echo "       gestion.demo avanza: $estado" >&2; return 1; }
}



proponer() {  # proponer <asignatura> <paralelo> <docente> [texto], con el token de $token
    local datos
    if [[ -n ${4:-} ]]; then
        datos=$(jq -cn --arg d "$3" --arg t "$4" '{docente: $d, texto: $t}')
    else
        datos=$(jq -cn --arg d "$3" '{docente: $d}')
    fi
    pedir PUT "$GATEWAY/api/generacion/periodos/$PERIODO/oferta/$1/$2/propuesta" "Bearer $token" "$datos"
}

consolidar() {  # con el token de $token
    pedir POST "$CONSOLIDADO" "Bearer $token"
}

adjuntar() {  # adjuntar <archivo>, con el token de $token; deja la respuesta en $cuerpo
    estado=$(curl -s -o "$carpeta/adjunto" -w '%{http_code}' -X PUT -H "Authorization: Bearer $token" \
        -F "archivo=@$1;type=application/pdf;filename=informe.pdf" "$CONSOLIDADO/informe" || echo '000')
    cuerpo=$(cat "$carpeta/adjunto")
}

justificar() {  # justificar <tipo> <objeto> <texto>, con el token de $token
    pedir PUT "$PANEL/justificacion" "Bearer $token" \
        "$(jq -cn --arg t "$1" --arg o "$2" --arg x "$3" '{tipo: $t, objeto: $o, texto: $x}')"
}

# --- (paso 1) Todos los paralelos con un docente de la sugerencia: el panel sin duras ---
completo() {
    local c a p actual='' elegidos elegido d sin=0
    declare -A con_clase=()
    cargar || return 1
    iniciar vicerrectorado.demo
    local numero
    numero=$(consultar_base "select numero from normativa.version_normativa where codigo = '$version'")
    pedir PUT "$GATEWAY/api/academico/periodos/$PERIODO/normativa" "Bearer $token" "{\"version\":${numero:-0}}"
    [[ $estado == 200 ]] || return 1
    pedir POST "$GATEWAY/api/generacion/periodos/$PERIODO/distributivo" "Bearer $token"
    [[ $estado == 201 ]] || return 1
    while IFS=$'\t' read -r c a p; do
        if [[ $c != "$actual" ]]; then
            como_coordinador_de "$c" || return 1
            actual=$c
        fi
        pedir GET "$GATEWAY/api/generacion/periodos/$PERIODO/oferta/$a/$p/sugerencia" "Bearer $token"
        elegidos=$(jq -r '[.candidatos[] | select(.motivoParaNoProponer == null and .horasSuficientes)] | .[].identificacion' <<<"$cuerpo")
        elegido=''
        for d in $elegidos; do
            [[ -z ${con_clase[$d]:-} ]] && { elegido=$d; break; }
        done
        [[ -n $elegido ]] || elegido=$(head -1 <<<"$elegidos")
        [[ -n $elegido ]] || elegido=$(jq -r '[.candidatos[] | select(.motivoParaNoProponer == null)][0].identificacion // empty' <<<"$cuerpo")
        [[ -n $elegido ]] || { sin=$((sin + 1)); continue; }
        proponer "$a" "$p" "$elegido"
        if [[ $estado == 200 && $(jq -r '.guardada' <<<"$cuerpo") == false ]]; then
            proponer "$a" "$p" "$elegido" "$TEXTO"
        fi
        if [[ $estado == 200 && $(jq -r '.guardada' <<<"$cuerpo") == true ]]; then
            con_clase[$elegido]=1
        else
            sin=$((sin + 1))
        fi
    done <"$carpeta/paralelos.tsv"
    iniciar "$RESPONSABLE"
    pedir GET "$PANEL" "Bearer $token"
    echo "       $sin paralelos sin propuesta; el panel: $(jq -r '.abiertas.duras' <<<"$cuerpo") duras y $(jq -r '.abiertas.blandas' <<<"$cuerpo") blandas"
    [[ $sin == 0 && $(jq -r '.abiertas.duras' <<<"$cuerpo") == 0 && $(jq -r '.enRevision' <<<"$cuerpo") == false ]]
}

# --- (paso 1) Los parciales enviados, consolidado y con el informe ---
en_consolidacion() {
    local una_carrera
    for una_carrera in "${orden[@]}"; do
        como_coordinador_de "$una_carrera" || return 1
        enviar_parcial "$una_carrera"
        [[ $estado == 200 ]] || return 1
    done
    avanzar_la_unidad || return 1
    iniciar "$RESPONSABLE"
    consolidar
    [[ $estado == 200 && $(jq -r '.enRevision' <<<"$cuerpo") == false ]] || return 1
    printf '%%PDF-1.7\n%% el informe enviado\n%%%%EOF\n' >"$carpeta/informe.pdf"
    adjuntar "$carpeta/informe.pdf"
    [[ $estado == 200 ]] || return 1
    huella_enviada=$(jq -r '.huella' <<<"$cuerpo")
    [[ -n $huella_enviada ]]
}

# --- (paso 1) Justifica las blandas y envía a revisión: pasa ---
enviado() {
    local una
    pedir GET "$PANEL" "Bearer $token"
    while read -r una; do
        justificar "$(jq -r '.[0]' <<<"$una")" "$(jq -r '.[1]' <<<"$una")" "$TEXTO"
        [[ $estado == 200 ]] || { echo "       justificar: $estado" >&2; return 1; }
    done < <(jq -c '.inconsistencias[] | select(.estado == "ABIERTA" and .severidad == "BLANDA") | [.tipo, .objeto.clave]' <<<"$cuerpo")
    pedir POST "$GATEWAY/api/validacionocs/periodos/$PERIODO/revision" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.etapa' <<<"$cuerpo") == EN_REVISION_VRA ]] || return 1
    hash_del_envio=$(jq -r '[.transiciones[] | select(.tipo == "PASO_DE_ETAPA" and .desde == "EN_CONSOLIDACION")] | last | .hash' <<<"$cuerpo")
    [[ $hash_del_envio =~ ^[0-9a-f]{64}$ ]]
}

# --- Lo del ajuste ---

# ajustar_propuesta <asignatura> <paralelo> <docente> <motivo> [texto], con el token de $token.
ajustar_propuesta() {
    pedir PUT "$AJUSTES/oferta/$1/$2/propuesta" "Bearer $token" \
        "$(jq -cn --arg d "$3" --arg m "$4" --arg t "${5:-}" '{docente: $d, motivo: $m} + (if $t == "" then {} else {texto: $t} end)')"
}

# ajustar_actividad <carrera> <docente> <actividad> <horas> <motivo>, con el token de $token.
ajustar_actividad() {
    pedir PUT "$AJUSTES/parciales/$1/docentes/$2/actividades/$3" "Bearer $token" \
        "$(jq -cn --argjson h "$4" --arg m "$5" '{horas: $h, motivo: $m}')"
}

ajustes_guardados() {
    consultar_base "select count(*) from generacion.ajuste a join generacion.version_distributivo v on v.id = a.version_id
        join generacion.distributivo d on d.id = v.distributivo_id where d.periodo = '$PERIODO'"
}

versiones() {
    consultar_base "select count(*) from generacion.version_distributivo v
        join generacion.distributivo d on d.id = v.distributivo_id where d.periodo = '$PERIODO'"
}

estado_de_la_version() {  # estado_de_la_version <número>
    consultar_base "select v.estado from generacion.version_distributivo v
        join generacion.distributivo d on d.id = v.distributivo_id where d.periodo = '$PERIODO' and v.numero = $1"
}

docente_en() {  # docente_en <número de versión> <asignatura> <paralelo>
    consultar_base "select p.docente from generacion.propuesta p
        join generacion.version_distributivo v on v.id = p.version_id
        join generacion.distributivo d on d.id = v.distributivo_id
        where d.periodo = '$PERIODO' and v.numero = $1 and p.asignatura = '$2' and p.paralelo = '$3'"
}

designa() {  # designa <usuario>, con el token de $token
    pedir PUT "$GATEWAY/api/roles/responsables/$PERIODO" "Bearer $token" "$(jq -cn --arg u "$1" '{usuario: $u}')"
    [[ $estado == 200 ]]
}

clase_de() {  # clase_de <docente>: las horas de clase de su carga horaria, con el token de $token
    pedir GET "$GATEWAY/api/generacion/periodos/$PERIODO/docentes/$1/carga-horaria" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    jq -r '.totales.clase' <<<"$cuerpo"
}

milisegundos() {  # milisegundos <desde, en ns>
    echo $((($(date +%s%N) - $1) / 1000000))
}

# Lo que se usa entre pasos.
enviada=''       # N, la versión que se envió a revisión (verificar ya usa «numero»)
carrera=''
libre=''
asignatura=''
paralelo=''
anterior=''      # el docente del paralelo en la N
nuevo=''         # el que pone el primer ajuste
fuera_de_la_revision=''

# --- (paso 0) Antes del envío, en EN_CONSOLIDACION: el ajuste responde 409 fuera de la revisión ---
fuera_antes_del_envio() {
    local antes
    antes=$(ajustes_guardados)
    iniciar "$VICERRECTOR"
    ajustar_actividad "$carrera" "$libre" 140-b 2 "$MOTIVO_2"
    if es_codigo 409 GENERACION_FUERA_DE_LA_REVISION \
        && [[ $(jq -r '.detalles[] | select(.campo == "etapa") | .descripcion' <<<"$cuerpo") == EN_CONSOLIDACION \
        && $(ajustes_guardados) == "$antes" && $(versiones) == 1 ]]; then
        fuera_de_la_revision=ok
    else
        fuera_de_la_revision="$estado ${cuerpo:0:160}"
    fi
    iniciar "$RESPONSABLE"
}

preparado() {
    IFS=$'\t' read -r carrera libre asignatura paralelo <"$carpeta/datos.tsv"
    completo && en_consolidacion && fuera_antes_del_envio && enviado || return 1
    iniciar "$VICERRECTOR"
    pedir GET "$FLUJO" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.etapa' <<<"$cuerpo") == EN_REVISION_VRA \
        && $(jq -r '.acciones | index("AJUSTAR")' <<<"$cuerpo") != null ]] || return 1
    enviada=$(jq -r '.version' <<<"$cuerpo")
    [[ $enviada =~ ^[0-9]+$ ]]
}

# --- 1. El primer ajuste: otro docente para un paralelo; crea la N+1 y la N queda como estaba ---
primer_ajuste() {
    local antes ms clase_antes clase_despues
    anterior=$(docente_en "$enviada" "$asignatura" "$paralelo")
    iniciar "$VICERRECTOR"
    pedir GET "$GATEWAY/api/generacion/periodos/$PERIODO/oferta/$asignatura/$paralelo/sugerencia" "Bearer $token"
    nuevo=$(jq -r --arg a "$anterior" '[.candidatos[] | select(.identificacion != $a and .motivoParaNoProponer == null and .horasSuficientes)][0].identificacion // empty' <<<"$cuerpo")
    [[ -n $nuevo ]] || { echo "       no hay otro candidato para $asignatura $paralelo" >&2; return 1; }
    clase_antes=$(clase_de "$nuevo") || return 1
    antes=$(date +%s%N)
    ajustar_propuesta "$asignatura" "$paralelo" "$nuevo" "$MOTIVO_1"
    ms=$(milisegundos "$antes")
    echo "       SC-001: el primer ajuste tardó $ms ms por la API"
    [[ $estado == 200 && $(jq -r '.guardada' <<<"$cuerpo") == true ]] || return 1
    [[ $(jq -r '.ajuste.versionCreada' <<<"$cuerpo") == true \
        && $(jq -r '.ajuste.version' <<<"$cuerpo") == $((enviada + 1)) ]] || return 1
    [[ $(estado_de_la_version "$enviada") == EDITABLE ]] || { echo "       la N no quedó EDITABLE" >&2; return 1; }
    [[ $(docente_en "$enviada" "$asignatura" "$paralelo") == "$anterior" ]] || return 1
    [[ $(docente_en $((enviada + 1)) "$asignatura" "$paralelo") == "$nuevo" ]] || return 1
    # SC-006 y FR-005: la validación y los totales del docente, sobre la N+1, en menos de 2 s.
    antes=$(date +%s%N)
    pedir GET "$PANEL" "Bearer $token"
    ms=$(milisegundos "$antes")
    echo "       SC-006: el panel tardó $ms ms"
    [[ $estado == 200 && $(jq -r '.version' <<<"$cuerpo") == $((enviada + 1)) && $ms -lt 2000 ]] || return 1
    antes=$(date +%s%N)
    clase_despues=$(clase_de "$nuevo") || return 1
    ms=$(milisegundos "$antes")
    echo "       SC-006: la carga horaria tardó $ms ms; clase de $clase_antes h a $clase_despues h"
    [[ $ms -lt 2000 ]] && jq -en --argjson a "$clase_antes" --argjson d "$clase_despues" '$d > $a' >/dev/null || return 1
    esperar 15 hay_entradas 1 "accion = 'DISTRIBUTIVO_AJUSTADO' and objeto ->> 'motivo' = '$MOTIVO_1'
        and anterior ->> 'docente' = '$anterior' and nuevo ->> 'docente' = '$nuevo'
        and (objeto ->> 'versionCreada')::boolean"
}

# --- 2. El segundo ajuste: una actividad; queda en la N+1, sin otra versión ---
segundo_ajuste() {
    iniciar "$VICERRECTOR"
    ajustar_actividad "$carrera" "$libre" 140-b 2 "$MOTIVO_2"
    [[ $estado == 200 && $(jq -r '.ajuste.versionCreada' <<<"$cuerpo") == false \
        && $(jq -r '.ajuste.version' <<<"$cuerpo") == $((enviada + 1)) ]] || return 1
    [[ $(versiones) == $((enviada + 1)) ]]
}

# --- 3. El motivo: de 9 caracteres o solo espacios, 400; no se guarda nada ---
motivo_invalido() {
    local antes motivo
    antes=$(ajustes_guardados)
    iniciar "$VICERRECTOR"
    for motivo in 'Nueve car' '            '; do
        ajustar_actividad "$carrera" "$libre" 140-b 3 "$motivo"
        es_codigo 400 GENERACION_MOTIVO_INVALIDO || es_codigo 400 COMUN_SOLICITUD_INVALIDA \
            || { echo "       «$motivo»: $estado" >&2; return 1; }
    done
    [[ $(ajustes_guardados) == "$antes" ]]
}

# --- 4. Las reglas: unas horas que no caben, 409; RN-19 blanda advierte y con el texto guarda ---
reglas() {
    local antes a p c d
    antes=$(ajustes_guardados)
    iniciar "$VICERRECTOR"
    ajustar_actividad "$carrera" "$libre" 143-k 40 "$MOTIVO_4"
    es_codigo 409 GENERACION_HORAS_EXCEDIDAS || { echo "       horas: $estado" >&2; return 1; }
    [[ $(ajustes_guardados) == "$antes" ]] || return 1
    # Un docente bajo el mínimo que se pueda proponer, en el primer paralelo que lo tenga.
    while IFS=$'\t' read -r c a p; do
        [[ $a == "$asignatura" && $p == "$paralelo" ]] && continue
        pedir GET "$GATEWAY/api/generacion/periodos/$PERIODO/oferta/$a/$p/sugerencia" "Bearer $token"
        d=$(jq -r '[.bajoElMinimo[] | select(.motivoParaNoProponer == null and .horasSuficientes)][0].identificacion // empty' <<<"$cuerpo")
        [[ -n $d ]] && break
    done <"$carpeta/paralelos.tsv"
    [[ -n $d ]] || { echo "       no hay un docente bajo el mínimo que se pueda proponer" >&2; return 1; }
    ajustar_propuesta "$a" "$p" "$d" "$MOTIVO_4"
    [[ $estado == 200 && $(jq -r '.guardada' <<<"$cuerpo") == false \
        && $(jq -r '.advertencia.regla' <<<"$cuerpo") == RN-19 && $(jq -r '.ajuste // empty' <<<"$cuerpo") == '' ]] \
        || { echo "       sin texto: $estado" >&2; return 1; }
    [[ $(ajustes_guardados) == "$antes" ]] || return 1
    ajustar_propuesta "$a" "$p" "$d" "$MOTIVO_4" "$TEXTO"
    [[ $estado == 200 && $(jq -r '.guardada' <<<"$cuerpo") == true \
        && $(jq -r '.ajuste.version' <<<"$cuerpo") == $((enviada + 1)) ]]
}

# --- 5. La unidad: una actividad de investigación de G-INV, con su proyecto y su unidad ---
unidad() {
    local investigador
    iniciar "$VICERRECTOR"
    for investigador in "${INVESTIGADORES[@]}"; do
        pedir PUT "$AJUSTES/unidades/$UNIDAD/docentes/$investigador/actividades/141-a" "Bearer $token" \
            "$(jq -cn --arg p "$PROYECTO" --arg m "$MOTIVO_5" '{horas: 2, proyecto: $p, motivo: $m}')"
        [[ $estado == 200 ]] && break
        echo "       $investigador: $estado $(jq -r '.codigo' <<<"$cuerpo" 2>/dev/null)" >&2
    done
    [[ $estado == 200 && $(jq -r '.ajuste.version' <<<"$cuerpo") == $((enviada + 1)) ]] || return 1
    [[ $(consultar_base "select count(*) from generacion.ajuste a join generacion.version_distributivo v on v.id = a.version_id
        join generacion.distributivo d on d.id = v.distributivo_id where d.periodo = '$PERIODO'
        and a.unidad = '$UNIDAD' and a.carrera is null and a.motivo = '$MOTIVO_5'") == 1 ]]
}

# --- 6. Quién: los demás usuarios, 403 con el mismo cuerpo; el coordinador, el 409 de siempre ---
quien() {
    local antes usuario primero='' este
    antes=$(ajustes_guardados)
    for usuario in admin.demo datos.demo coordinacion.demo docente.coordinador.demo consolidacion.demo gestion.demo \
        rectorado.demo ocs.demo secretaria.demo docente.demo; do
        iniciar "$usuario"
        [[ -n $token ]] || { echo "       $usuario no inicia sesión" >&2; return 1; }
        ajustar_actividad "$carrera" "$libre" 140-b 3 "$MOTIVO_2"
        es_codigo 403 SEGURIDAD_ACCESO_NO_AUTORIZADO || { echo "       $usuario: $estado" >&2; return 1; }
        este=$(jq -c '{codigo, titulo, descripcion}' <<<"$cuerpo")
        [[ -z $primero ]] && primero=$este
        [[ $este == "$primero" ]] || { echo "       $usuario: otro cuerpo" >&2; return 1; }
    done
    como_coordinador_de "$carrera" || return 1
    pedir PUT "$GATEWAY/api/generacion/periodos/$PERIODO/parciales/$carrera/docentes/$libre/actividades/140-b" \
        "Bearer $token" '{"horas":3}'
    [[ $estado == 409 ]] || { echo "       el coordinador: $estado" >&2; return 1; }
    [[ $(ajustes_guardados) == "$antes" ]]
}

# --- 7. El consolidado: la N+1 con su motivo, los cuatro ajustes del más reciente, sin desactualizar ---
consolidado() {
    iniciar "$VICERRECTOR"
    pedir GET "$CONSOLIDADO" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.version' <<<"$cuerpo") == $((enviada + 1)) \
        && $(jq -r '.motivoDeVersion' <<<"$cuerpo") == AJUSTE && $(jq -r '.desactualizado' <<<"$cuerpo") == false ]] \
        || return 1
    pedir GET "$AJUSTES" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.version' <<<"$cuerpo") == $((enviada + 1)) && $(jq -r '.motivo' <<<"$cuerpo") == AJUSTE ]] \
        || return 1
    [[ $(jq -c '[.ajustes[].motivo]' <<<"$cuerpo") \
        == "$(jq -cn --arg a "$MOTIVO_5" --arg b "$MOTIVO_4" --arg c "$MOTIVO_2" --arg d "$MOTIVO_1" '[$a, $b, $c, $d]')" ]] \
        || { echo "       los ajustes: $(jq -c '[.ajustes[].tipo]' <<<"$cuerpo")" >&2; return 1; }
    [[ $(jq -r '.ajustes | map(.en) | . == (sort | reverse)' <<<"$cuerpo") == true ]]
}

# --- 8. Aprobar con una dura: quita una propuesta; 409 con la dura en el detalle; no se congela ---
aprobar_con_una_dura() {
    iniciar "$VICERRECTOR"
    pedir POST "$AJUSTES/oferta/$asignatura/$paralelo/propuesta/retiro" "Bearer $token" \
        "$(jq -cn --arg m "$MOTIVO_8" '{motivo: $m}')"
    [[ $estado == 200 && $(jq -r '.version' <<<"$cuerpo") == $((enviada + 1)) ]] || return 1
    pedir POST "$APROBACION" "Bearer $token"
    es_codigo 409 VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS || return 1
    [[ $(jq -r '.detalles[].descripcion' <<<"$cuerpo") =~ [1-9][0-9]*\ dura ]] \
        || { echo "       el detalle: $(jq -c '.detalles' <<<"$cuerpo")" >&2; return 1; }
    [[ $(estado_de_la_version $((enviada + 1))) == EDITABLE ]]
}

# --- 9. Corregir y aprobar: el docente vuelve; las blandas se justifican; CONGELADO_EN_FIRMA con la N+1 ---
corregir_y_aprobar() {
    local una version_del_documento
    iniciar "$VICERRECTOR"
    ajustar_propuesta "$asignatura" "$paralelo" "$nuevo" "$MOTIVO_9"
    [[ $estado == 200 && $(jq -r '.guardada' <<<"$cuerpo") == true ]] || return 1
    pedir GET "$PANEL" "Bearer $token"
    [[ $(jq -r '.abiertas.duras' <<<"$cuerpo") == 0 ]] || { echo "       quedan duras" >&2; return 1; }
    while read -r una; do
        pedir PUT "$AJUSTES/inconsistencias/justificacion" "Bearer $token" \
            "$(jq -cn --arg t "$(jq -r '.[0]' <<<"$una")" --arg o "$(jq -r '.[1]' <<<"$una")" --arg x "$TEXTO" '{tipo: $t, objeto: $o, texto: $x}')"
        [[ $estado == 200 ]] || { echo "       justificar: $estado" >&2; return 1; }
    done < <(jq -c '.inconsistencias[] | select(.estado == "ABIERTA" and .severidad == "BLANDA" and .tipo != "EXCEPCION_DE_AFINIDAD") | [.tipo, .objeto.clave]' <<<"$cuerpo")
    # El documento firmable lleva el nombre del Responsable: se designa antes de aprobar.
    esperar 15 designa "$DESIGNADO" || { echo "       no se pudo designar al Responsable" >&2; return 1; }
    pedir POST "$APROBACION" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.etapa' <<<"$cuerpo") == CONGELADO_EN_FIRMA \
        && $(jq -r '.congelacion.version' <<<"$cuerpo") == $((enviada + 1)) ]] || return 1
    # El hash es el del contenido ajustado, no el del envío a revisión.
    [[ $(jq -r '.congelacion.hash' <<<"$cuerpo") =~ ^[0-9a-f]{64}$ \
        && $(jq -r '.congelacion.hash' <<<"$cuerpo") != "$hash_del_envio" ]] || return 1
    [[ $(estado_de_la_version $((enviada + 1))) == CONGELADA && $(estado_de_la_version "$enviada") == EDITABLE ]] || return 1
    documento() {
        pedir GET "$GATEWAY/api/firma/periodos/$PERIODO/documento" "Bearer $token"
        [[ $estado == 200 && $(jq -r '.estado' <<<"$cuerpo") == GENERADO ]]
    }
    esperar 60 documento || { echo "       el documento firmable no se generó" >&2; return 1; }
    version_del_documento=$(jq -r '.version' <<<"$cuerpo")
    [[ $version_del_documento == $((enviada + 1)) ]]
}

# --- 10. Otra etapa: congelada, 409 GENERACION_VERSION_CONGELADA; antes del envío, fuera de la revisión ---
otra_etapa() {
    local antes
    antes=$(ajustes_guardados)
    iniciar "$VICERRECTOR"
    ajustar_actividad "$carrera" "$libre" 140-b 3 "$MOTIVO_2"
    es_codigo 409 GENERACION_VERSION_CONGELADA || return 1
    [[ $(ajustes_guardados) == "$antes" ]] || return 1
    [[ $fuera_de_la_revision == ok ]] || { echo "       en EN_CONSOLIDACION: $fuera_de_la_revision" >&2; return 1; }
}

verificar 0 "El consolidado enviado a revisión: EN_REVISION_VRA, y vicerrectorado.demo tiene AJUSTAR" preparado
if ((fallas > 0)); then
    echo "Ajustar el consolidado de punta a punta: no se llegó a la revisión."
    exit 1
fi
verificar 1 "El primer ajuste crea la versión N+1, la N queda EDITABLE, y el panel y los totales usan la N+1" primer_ajuste
verificar 2 "El segundo ajuste, una actividad, queda en la misma versión" segundo_ajuste
verificar 3 "Un motivo de 9 caracteres o de espacios: 400, sin guardar nada" motivo_invalido
verificar 4 "Las horas que no caben: 409; RN-19 blanda advierte sin guardar y con el texto guarda" reglas
verificar 5 "Una actividad de la unidad G-INV se ajusta con su proyecto y queda con su unidad" unidad
verificar 6 "Los demás usuarios: 403 con el mismo cuerpo; el coordinador, el 409 de siempre" quien
verificar 7 "El consolidado: la N+1 con su motivo, los cuatro ajustes del más reciente, sin desactualizar" consolidado
verificar 8 "Aprobar con una dura: 409 VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS, y no se congela" aprobar_con_una_dura
verificar 9 "Corregido, aprobar congela la N+1 con su hash, y el documento firmable es de esa versión" corregir_y_aprobar
verificar 10 "Congelada, un ajuste: 409 GENERACION_VERSION_CONGELADA; en EN_CONSOLIDACION, fuera de la revisión" otra_etapa
echo "       (11. La limpieza, al salir, borra también los ajustes y comprueba que no queda nada.)"

if ((fallas > 0)); then
    echo "Ajustar el consolidado de punta a punta: $fallas paso(s) fallan."
    exit 1
fi
echo "Ajustar el consolidado de punta a punta: todos los pasos pasan."
