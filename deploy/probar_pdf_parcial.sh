#!/usr/bin/env bash
# Las condiciones se invocan a través de verificar y esperar; shellcheck no lo ve.
# shellcheck disable=SC2329
# El PDF del parcial de punta a punta sobre el perfil levantado, con los procesos reales (F09-H01,
# D-126; specs/066-pdf-parcial/contracts/demostracion.md). Uso, desde cualquier directorio:
# deploy/probar_pdf_parcial.sh
# Con una base sin estructura orgánica, carreras, distributivos ni los datos de prueba: carga las 10
# cargas de prueba (ficticias, RNF-SEG-06), abre 2026-I, crea el distributivo y propone un docente
# afín. Cada envío de un parcial genera su PDF/A sin firma: se descarga con su SHA-256, veraPDF lo da
# conforme y cada página tiene la versión, el hash del envío y la numeración. La bitácora tiene una
# entrada por PDF; consultar, descargar y pedirlo otra vez no suman. Otra carrera no lo ve. Con la
# carpeta de documentos sin escritura, el envío queda y el PDF falla; «Generar el PDF» lo genera.
# El último parcial también tiene su PDF. Un reenvío tiene otro PDF y el primero no cambia; si el
# parcial cambió, «Generar el PDF» responde 409. Si la base ya tiene alguno de esos datos, falla sin
# tocar nada. Al terminar, aunque un paso falle, borra lo que creó, también los PDF y sus archivos,
# salvo las entradas de la bitácora, que no se pueden borrar. Termina con 0 si todos los pasos pasan
# y con 1 si alguno falla. Nunca imprime una clave ni un token.
set -euo pipefail
cd "$(dirname "$0")/.."

readonly GATEWAY="${MDD_GATEWAY:-http://localhost:8080}"
readonly DATOS=backend/servicios/cargas/src/test/resources/cargas/datos-de-prueba
readonly CARGAS=(estructura_organica carreras ciclos_academicos asignaturas_malla oferta_periodo
    docentes politica_carga_horaria cargos_autoridades proyectos_practicas matriculados_carrera)
readonly COORDINADOR=coordinacion.demo
readonly PERIODO=2026-I
readonly RESPONSABLE=consolidacion.demo
readonly FLUJO="$GATEWAY/api/validacionocs/periodos/$PERIODO/flujo"
readonly DEVOLUCION="$GATEWAY/api/validacionocs/periodos/$PERIODO/devolucion"

readonly PDFS="$GATEWAY/api/firma/periodos/$PERIODO/parciales/pdf"
readonly OBSERVACION='Revisa el parcial antes de consolidar.'
readonly VERAPDF=verapdf/cli:v1.30.2
readonly DOCUMENTOS=/var/mdd/archivos/documentos
# SC-005: el PDF de un envío está en menos de 30 s.
readonly ESPERA_PDF=30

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


descargar() {  # descargar <url> <archivo>, con el token de $token; cabeceras en $carpeta/cabeceras
    estado=$(curl -s -D "$carpeta/cabeceras" -o "$2" -w '%{http_code}' \
        -H "Authorization: Bearer $token" "$1" || echo '000')
    cuerpo=''
}

cabecera() {  # cabecera <nombre>: su valor en la última descarga, sin el fin de línea
    grep -i "^$1:" "$carpeta/cabeceras" | head -1 | cut -d' ' -f2- | tr -d '\r'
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
# libre no se usa aquí; la carrera de la asignatura es la primera del orden: el bloque de datos es el de probar_devolucion.sh.
IFS=$'\t' read -r _carrera _libre asignatura paralelo <"$carpeta/datos.tsv"
read -r -a orden <"$carpeta/orden.lista"
primera=${orden[0]}
segunda=${orden[1]}

# La carpeta de documentos sin escritura para el proceso (uid 10001), y de vuelta con su modo.
modo_de_documentos=''
sin_escritura() {
    modo_de_documentos=$(docker compose exec -T -u 0 distributivo stat -c '%a' "$DOCUMENTOS" | tr -d '\r')
    docker compose exec -T -u 0 distributivo chmod a-w "$DOCUMENTOS"
}
con_escritura() {
    [[ -z $modo_de_documentos ]] && return 0
    docker compose exec -T -u 0 distributivo chmod "$modo_de_documentos" "$DOCUMENTOS"
    modo_de_documentos=''
}

limpiar() {
    con_escritura >/dev/null 2>&1 || echo "AVISO  No se pudo devolver la escritura a $DOCUMENTOS"
    consultar_base "delete from firma.pdf_parcial where periodo in ($periodos);
-- El proceso no puede cambiar los PDF del parcial (V8 de firma), así que tampoco pasa la verificación de la
-- clave foránea al borrar su generación; sin ellos ya, se borra sin los disparadores.
set session_replication_role = replica;
delete from firma.generacion_pdf_parcial where periodo in ($periodos);
set session_replication_role = origin;
delete from generacion.actividad_no_lectiva where version_id in (select v.id from generacion.version_distributivo v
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
        + (select count(*) from generacion.registro_cambio where momento >= '$inicio')
        + (select count(*) from validacionocs.proceso_aprobacion where periodo in ($periodos))
        + (select count(*) from firma.generacion_pdf_parcial where periodo in ($periodos))
        + (select count(*) from firma.pdf_parcial where periodo in ($periodos))
        + (select count(*) from docentes.docente where identificacion in ($docentes))
        + (select count(*) from academico.periodo_academico where codigo in ($periodos))" 2>/dev/null || echo '?')
    [[ $quedan == 0 ]] || echo "AVISO  Quedaron $quedan filas creadas por el script"
    docker compose exec -T distributivo sh -c 'rm -rf /var/mdd/archivos/*' >/dev/null 2>&1 \
        || echo "AVISO  No se pudo vaciar el almacén de archivos"
    local archivos
    archivos=$(docker compose exec -T distributivo sh -c 'ls -A /var/mdd/archivos | wc -l' 2>/dev/null | tr -d '\r' || echo '?')
    [[ $archivos == 0 ]] || echo "AVISO  Quedaron $archivos archivos en el almacén"
    rm -rf "$carpeta"
}

# --- 0. La base no tiene estructura, carreras, distributivos, PDF del parcial ni los datos de prueba ---
ya_estan=$(consultar_base "select (select count(*) from academico.unidad_organica where activa or codigo in ($unidades))
    + (select count(*) from academico.carrera where estado = 'VIGENTE' or codigo in ($carreras))
    + (select count(*) from academico.periodo_academico where codigo in ($periodos))
    + (select count(*) from docentes.docente where identificacion in ($docentes))
    + (select count(*) from docentes.proyecto where codigo in ($proyectos))
    + (select count(*) from roles.carrera_de_coordinador)
    + (select count(*) from generacion.distributivo)
    + (select count(*) from validacionocs.proceso_aprobacion where periodo in ($periodos))
    + (select count(*) from firma.generacion_pdf_parcial where periodo in ($periodos))")
if [[ $ya_estan != 0 ]]; then
    echo "FALLA  0. La base ya tiene $ya_estan unidades, carreras, datos de prueba, carreras de coordinadores, distributivos o PDF del parcial: no se tocan."
    rm -rf "$carpeta"
    exit 1
fi
if ! command -v pdftotext >/dev/null || ! command -v pdfinfo >/dev/null; then
    echo "FALLA  0. Faltan pdftotext y pdfinfo (poppler-utils)."
    rm -rf "$carpeta"
    exit 1
fi
trap limpiar EXIT

iniciar datos.demo
if [[ -z $token ]]; then
    echo "FALLA  0. datos.demo no inicia sesión: ¿está levantado el perfil?"
    exit 1
fi
echo "OK     0. La base no tiene estructura, distributivos, procesos de aprobación ni PDF del parcial"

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

# devolver <cuerpo json>, con el token de $token.
devolver() {
    pedir POST "$DEVOLUCION" "Bearer $token" "$1"
}

# una <carrera> <observación>: el cuerpo de una devolución de una carrera.
una() {
    jq -cn --arg c "$1" --arg o "$2" '{devoluciones: [{carrera: $c, observacion: $o}]}'
}

id_del_envio() {  # id_del_envio <carrera>: su último envío, en el cuerpo del flujo
    jq -r --arg c "$1" '.parciales[] | select(.carrera == $c) | .ultimoEnvio.id // empty' <<<"$cuerpo"
}

pdf_es() {  # pdf_es <envío> <estado>: pide la lista con el token de $token y la deja en $cuerpo
    pedir GET "$PDFS" "Bearer $token"
    [[ $estado == 200 && $(jq -r --arg e "$1" '.envios[] | select(.envio == $e) | .estado' <<<"$cuerpo") == "$2" ]]
}

campo_del_pdf() {  # campo_del_pdf <envío> <campo>: de la última lista
    jq -r --arg e "$1" --arg f "$2" '.envios[] | select(.envio == $e) | .[$f] // empty' <<<"$cuerpo"
}

readonly GENERADOS="servicio = 'firma' and accion = 'PDF_DEL_PARCIAL_GENERADO'"

# --- 1. El coordinador envía su parcial: el PDF está GENERADA en menos de 30 s, y la transición, con_pdf ---
envio1=''
sha1=''
hash1=''
version1=''
primer_envio() {
    local afin numero desde
    cargar || return 1
    iniciar vicerrectorado.demo
    numero=$(consultar_base "select numero from normativa.version_normativa where codigo = '$version'")
    pedir PUT "$GATEWAY/api/academico/periodos/$PERIODO/normativa" "Bearer $token" "{\"version\":${numero:-0}}"
    [[ $estado == 200 ]] || return 1
    pedir POST "$GATEWAY/api/generacion/periodos/$PERIODO/distributivo" "Bearer $token"
    [[ $estado == 201 ]] || return 1
    como_coordinador_de "$primera" || return 1
    pedir GET "$GATEWAY/api/generacion/periodos/$PERIODO/oferta/$asignatura/$paralelo/sugerencia" "Bearer $token"
    afin=$(jq -r '[.candidatos[] | select(.motivoParaNoProponer == null)][0].identificacion // empty' <<<"$cuerpo")
    [[ -n $afin ]] || { echo "       sin docente afín para $asignatura/$paralelo" >&2; return 1; }
    pedir PUT "$GATEWAY/api/generacion/periodos/$PERIODO/oferta/$asignatura/$paralelo/propuesta" "Bearer $token" \
        "$(jq -cn --arg d "$afin" '{docente: $d}')"
    [[ $estado == 200 && $(jq -r '.guardada' <<<"$cuerpo") == true ]] || return 1
    enviar_parcial "$primera"
    [[ $estado == 200 ]] || { echo "       envío: $estado" >&2; return 1; }
    desde=$(date +%s)
    envio1=$(id_del_envio "$primera")
    [[ -n $envio1 && $(jq -r --arg c "$primera" '.parciales[] | select(.carrera == $c) | .ultimoEnvio.conPdf' \
        <<<"$cuerpo") == true ]] || return 1
    esperar "$ESPERA_PDF" pdf_es "$envio1" GENERADA \
        || { echo "       el PDF no está GENERADA en $ESPERA_PDF s" >&2; return 1; }
    echo "       SC-005: el PDF estuvo en $(($(date +%s) - desde)) s"
    sha1=$(campo_del_pdf "$envio1" sha256)
    hash1=$(campo_del_pdf "$envio1" hashParcial)
    version1=$(campo_del_pdf "$envio1" version)
    [[ $(consultar_base "select con_pdf from validacionocs.transicion where id = '$envio1'") == t ]] || return 1
    [[ $hash1 == $(consultar_base "select hash from validacionocs.transicion where id = '$envio1'") ]]
}

# --- 2. La descarga: el SHA-256 de la lista y del ETag, el nombre y el archivo del volumen ---
descarga() {
    local nombre="filename=\"parcial-$PERIODO-$primera-v$version1-[0-9]{8}T[0-9]{6}Z\\.pdf\""
    descargar "$PDFS/$envio1/archivo" "$carpeta/parcial.pdf"
    [[ $estado == 200 && $(cabecera Content-Type) == application/pdf* ]] || return 1
    [[ $(cabecera ETag) == "\"$sha1\"" && $(cabecera Cache-Control) == *no-store* ]] || return 1
    [[ $(cabecera Content-Disposition) =~ $nombre ]] || { echo "       $(cabecera Content-Disposition)" >&2; return 1; }
    [[ $(sha256sum "$carpeta/parcial.pdf" | cut -d' ' -f1) == "$sha1" ]] || return 1
    [[ $(consultar_base "select archivo from firma.pdf_parcial where envio = '$envio1'") == "documentos/$sha1.pdf" ]] \
        || return 1
    docker compose cp "distributivo:$DOCUMENTOS/$sha1.pdf" "$carpeta/volumen.pdf" >/dev/null 2>&1 || return 1
    cmp -s "$carpeta/parcial.pdf" "$carpeta/volumen.pdf"
}

# --- 3. veraPDF lo da conforme, sin campos de firma; cada página tiene la versión, el hash y su número ---
conforme() {
    local pdf="$carpeta/verapdf" paginas pagina texto
    # Solo el PDF, legible para el usuario de la imagen; el resto de $carpeta tiene tokens.
    mkdir -p "$pdf" && cp "$carpeta/parcial.pdf" "$pdf/" && chmod 755 "$pdf" && chmod 644 "$pdf/parcial.pdf"
    docker run --rm -v "$pdf":/datos:ro,z "$VERAPDF" --flavour 2b \
        -x interactiveFormField,signature /datos/parcial.pdf >"$carpeta/verapdf.xml" 2>&1 || true
    if ! grep -q 'isCompliant="true"' "$carpeta/verapdf.xml"; then
        echo "       veraPDF: no conforme" >&2
        { grep -o '<rule [^>]*status="failed"[^>]*>' "$carpeta/verapdf.xml" || head -5 "$carpeta/verapdf.xml"; } \
            | head -5 | sed 's/^/       /' >&2
        return 1
    fi
    ! grep -q '<fullyQualifiedName>\|<signature[ >]' "$carpeta/verapdf.xml" \
        || { echo "       tiene campos de firma" >&2; return 1; }
    paginas=$(pdfinfo "$carpeta/parcial.pdf" | awk '/^Pages:/ {print $2}')
    [[ $paginas =~ ^[0-9]+$ && $paginas == $(consultar_base "select paginas from firma.pdf_parcial where envio = '$envio1'") ]] \
        || return 1
    for ((pagina = 1; pagina <= paginas; pagina++)); do
        texto=$(pdftotext -f "$pagina" -l "$pagina" "$carpeta/parcial.pdf" - | tr -s '[:space:]' ' ')
        [[ $texto == *"Versión $version1"* && $texto == *"$hash1"* && $texto == *"Página $pagina de $paginas"* ]] \
            || { echo "       la página $pagina no tiene el pie" >&2; return 1; }
    done
    echo "       $paginas página(s) con el pie"
    # Sin grep -q en la tubería (pipefail); la ligadura «ﬁ» del PDF se lee como «fi».
    texto=$(pdftotext "$carpeta/parcial.pdf" - | sed 's/ﬁ/fi/g' | tr -s '[:space:]' ' ')
    [[ $texto == *'No lleva firma'* ]] || { echo "       sin el aviso: ${texto:0:160}" >&2; return 1; }
}

# --- 4. Una entrada PDF_DEL_PARCIAL_GENERADO con sus datos; consultar y descargar no suman ---
una_entrada() {
    esperar 15 hay_entradas 1 "$GENERADOS" || return 1
    [[ $(entradas "$GENERADOS and periodo = '$PERIODO' and usuario = '$COORDINADOR'
        and objeto ->> 'carrera' = '$primera' and objeto ->> 'envio' = '$envio1'
        and (objeto ->> 'version')::int = $version1 and objeto ->> 'hashParcial' = '$hash1'
        and objeto ->> 'sha256' = '$sha1'") == 1 ]] || return 1
    pedir GET "$PDFS" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    descargar "$PDFS/$envio1/archivo" "$carpeta/otra-vez.pdf"
    [[ $estado == 200 ]] || return 1
    sleep 3
    hay_entradas 1 "$GENERADOS"
}

# --- 5. «Generar el PDF» del mismo envío: GENERADA, sin otra fila ni otra entrada ---
idempotente() {
    pedir POST "$PDFS/$envio1/generacion" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.estado' <<<"$cuerpo") == GENERADA && $(jq -r '.sha256' <<<"$cuerpo") == "$sha1" ]] \
        || return 1
    [[ $(consultar_base "select count(*) from firma.pdf_parcial where periodo = '$PERIODO'") == 1 ]] || return 1
    sleep 3
    hay_entradas 1 "$GENERADOS"
}

# --- 6. El coordinador de otra carrera no lo ve: 403 en la descarga y el reintento; el Responsable sí ---
otra_carrera() {
    como_coordinador_de "$segunda" || return 1
    pedir GET "$PDFS" "Bearer $token"
    [[ $estado == 200 && $(jq --arg e "$envio1" '[.envios[] | select(.envio == $e)] | length' <<<"$cuerpo") == 0 ]] \
        || return 1
    pedir GET "$PDFS/$envio1/archivo" "Bearer $token"
    es_codigo 403 SEGURIDAD_ACCESO_NO_AUTORIZADO || { echo "       descarga: $estado" >&2; return 1; }
    pedir POST "$PDFS/$envio1/generacion" "Bearer $token"
    es_codigo 403 SEGURIDAD_ACCESO_NO_AUTORIZADO || { echo "       reintento: $estado" >&2; return 1; }
    iniciar "$RESPONSABLE"
    pedir GET "$PDFS" "Bearer $token"
    [[ $(campo_del_pdf "$envio1" sha256) == "$sha1" ]] || return 1
    descargar "$PDFS/$envio1/archivo" "$carpeta/responsable.pdf"
    [[ $estado == 200 && $(sha256sum "$carpeta/responsable.pdf" | cut -d' ' -f1) == "$sha1" ]]
}

# --- 7. Con la carpeta de documentos sin escritura, el envío queda y el PDF falla; «Generar el PDF» ---
envio2=''
la_falla() {
    como_coordinador_de "$segunda" || return 1
    sin_escritura || return 1
    enviar_parcial "$segunda"
    [[ $estado == 200 && $(jq -r --arg c "$segunda" '.parciales[] | select(.carrera == $c) | .enviado' \
        <<<"$cuerpo") == true ]] || { echo "       envío: $estado" >&2; con_escritura; return 1; }
    envio2=$(id_del_envio "$segunda")
    esperar "$ESPERA_PDF" pdf_es "$envio2" FALLIDA || { echo "       no quedó FALLIDA" >&2; con_escritura; return 1; }
    con_escritura || return 1
    echo "       motivo: $(campo_del_pdf "$envio2" motivo)"
    [[ -n $(campo_del_pdf "$envio2" motivo) ]] || return 1
    [[ $(jq -c --arg e "$envio2" '.envios[] | select(.envio == $e) | .acciones' <<<"$cuerpo") == '["GENERAR"]' ]] \
        || return 1
    pedir POST "$PDFS/$envio2/generacion" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.estado' <<<"$cuerpo") == GENERADA ]] || { echo "       reintento: $estado" >&2; return 1; }
    esperar 15 hay_entradas 1 "$GENERADOS and objeto ->> 'envio' = '$envio2' and usuario = '$COORDINADOR'"
}

# --- 8. Las demás carreras envían; el último parcial mueve la etapa y su PDF también está ---
ultimo_parcial() {
    local una_carrera envio=''
    for una_carrera in "${orden[@]:2}"; do
        como_coordinador_de "$una_carrera" || return 1
        enviar_parcial "$una_carrera"
        [[ $estado == 200 ]] || { echo "       $una_carrera: $estado" >&2; return 1; }
        envio=$(id_del_envio "$una_carrera")
    done
    [[ -n $envio && $(jq -r '.etapa' <<<"$cuerpo") != BORRADOR_CARRERA ]] || return 1
    esperar "$ESPERA_PDF" pdf_es "$envio" GENERADA || return 1
    pedir GET "$FLUJO" "Bearer $token"
    avanzar_la_unidad
}

# --- 9. Devuelto y reenviado sin cambios: otro PDF del mismo hash; el primero, con su huella ---
reenvio() {
    local envio3
    iniciar "$RESPONSABLE"
    devolver "$(una "$primera" "$OBSERVACION")"
    [[ $estado == 200 && $(jq -r '.etapa' <<<"$cuerpo") == BORRADOR_CARRERA ]] || return 1
    como_coordinador_de "$primera" || return 1
    enviar_parcial "$primera"
    [[ $estado == 200 ]] || return 1
    envio3=$(id_del_envio "$primera")
    [[ -n $envio3 && $envio3 != "$envio1" ]] || return 1
    esperar "$ESPERA_PDF" pdf_es "$envio3" GENERADA || return 1
    [[ $(campo_del_pdf "$envio3" hashParcial) == "$hash1" && $(campo_del_pdf "$envio3" sha256) != "$sha1" ]] || return 1
    [[ $(jq -r --arg c "$primera" '[.envios[] | select(.carrera == $c) | .envio] | join(" ")' <<<"$cuerpo") \
        == "$envio3 $envio1" ]] || return 1
    descargar "$PDFS/$envio1/archivo" "$carpeta/primero.pdf"
    [[ $estado == 200 && $(sha256sum "$carpeta/primero.pdf" | cut -d' ' -f1) == "$sha1" ]] || return 1
    pedir GET "$FLUJO" "Bearer $token"
    avanzar_la_unidad
}

# --- 10. Un PDF fallido de un parcial que después cambió: «Generar el PDF» responde 409 ---
parcial_cambiado() {
    local envio4
    iniciar "$RESPONSABLE"
    devolver "$(una "$primera" "$OBSERVACION")"
    [[ $estado == 200 ]] || return 1
    como_coordinador_de "$primera" || return 1
    sin_escritura || return 1
    enviar_parcial "$primera"
    [[ $estado == 200 ]] || { con_escritura; return 1; }
    envio4=$(id_del_envio "$primera")
    esperar "$ESPERA_PDF" pdf_es "$envio4" FALLIDA || { con_escritura; return 1; }
    con_escritura || return 1
    pedir GET "$FLUJO" "Bearer $token"
    avanzar_la_unidad || return 1
    iniciar "$RESPONSABLE"
    devolver "$(una "$primera" "$OBSERVACION")"
    [[ $estado == 200 ]] || return 1
    como_coordinador_de "$primera" || return 1
    pedir DELETE "$GATEWAY/api/generacion/periodos/$PERIODO/oferta/$asignatura/$paralelo/propuesta" "Bearer $token"
    [[ $estado == 200 || $estado == 204 ]] || { echo "       quitar la propuesta: $estado" >&2; return 1; }
    pedir POST "$PDFS/$envio4/generacion" "Bearer $token"
    es_codigo 409 FIRMA_PARCIAL_CAMBIADO || { echo "       reintento: $estado" >&2; return 1; }
    pdf_es "$envio4" FALLIDA || return 1
    [[ $(campo_del_pdf "$envio4" motivo) == 'El parcial cambió después de este envío.' ]]
}

# --- 11. Las cuentas: un PDF y una entrada por envío generado; las generaciones, una por envío ---
cuentas() {
    local generados=$((${#orden[@]} + 1)) envios=$((${#orden[@]} + 2))
    [[ $(consultar_base "select count(*) from firma.pdf_parcial where periodo = '$PERIODO'") == "$generados" ]] \
        || return 1
    [[ $(consultar_base "select count(*) from firma.generacion_pdf_parcial where periodo = '$PERIODO'") == "$envios" ]] \
        || return 1
    [[ $(consultar_base "select count(*) from validacionocs.transicion where periodo = '$PERIODO'
        and tipo = 'ENVIO_PARCIAL' and con_pdf") == "$envios" ]] || return 1
    hay_entradas "$generados" "$GENERADOS"
}

verificar 1 "$COORDINADOR envía el parcial de $primera: el PDF está GENERADA en menos de $ESPERA_PDF s y la transición, con_pdf" primer_envio
verificar 2 "La descarga: el SHA-256 de la lista y del ETag, su nombre y el archivo del volumen" descarga
verificar 3 "veraPDF lo da conforme con PDF/A-2b, sin campos de firma; cada página tiene la versión, el hash y «Página n de m»" conforme
verificar 4 "Una entrada PDF_DEL_PARCIAL_GENERADO con sus datos; consultar y descargar no suman" una_entrada
verificar 5 "«Generar el PDF» del mismo envío: GENERADA, sin otra fila ni otra entrada" idempotente
verificar 6 "El coordinador de $segunda no lo ve y recibe 403; $RESPONSABLE lo ve y lo descarga" otra_carrera
verificar 7 "Sin escritura en los documentos, el envío de $segunda queda y su PDF falla; «Generar el PDF» lo genera" la_falla
verificar 8 "Las demás carreras envían; el último parcial mueve la etapa y tiene su PDF" ultimo_parcial
verificar 9 "$primera devuelto y reenviado sin cambios: otro PDF; el primero se descarga con su huella" reenvio
verificar 10 "Un PDF fallido de un parcial que después cambió: 409 FIRMA_PARCIAL_CAMBIADO" parcial_cambiado
verificar 11 "Un PDF y una entrada por envío generado, y una generación por envío" cuentas

if ((fallas > 0)); then
    echo "El PDF del parcial de punta a punta: $fallas paso(s) fallan."
    exit 1
fi
echo "El PDF del parcial de punta a punta: todos los pasos pasan."
