#!/usr/bin/env bash
# Las condiciones se invocan a través de verificar y esperar; shellcheck no lo ve.
# shellcheck disable=SC2329
# El estado del periodo, de punta a punta sobre el perfil levantado, con los procesos reales (F02-H03,
# D-17, D-130; specs/069-estado-periodo/contracts/demostracion.md). Uso, desde cualquier directorio:
# deploy/probar_estado_periodo.sh
# Con una base sin estructura orgánica, carreras, distributivos ni los datos de prueba. Primero,
# 2026-II sin distributivo: creado en false y sin secciones. Después prepara 2026-I como
# probar_rechazo_en_firma.sh (las 10 cargas de prueba, ficticias, RNF-SEG-06; el consolidado listo,
# enviado a revisión y aprobado por vicerrectorado.demo, con docente.demo designado), espera el
# documento generado y docente.demo firma F1 con el certificado ficticio de la CA de prueba. Con F2 en
# turno: la vista del Vicerrector dice CONGELADO_EN_FIRMA, F1 firmada, F2 en turno, F3 pendiente y
# faltan 2, sin secciones sin cargar; la etapa, la versión, los pasos y las inconsistencias abiertas
# son los del flujo, el documento firmable y el panel (SC-002, SC-003); el Rector ve lo mismo; el
# Coordinador recibe 403 y sin token, 401; y las consultas no dejan entradas en la bitácora (FR-010).
# Después, el recorrido del tablero (D-132; specs/070-tablero-visual/contracts/demostracion.md):
# 2026-II sin distributivo; los tramos de 2026-I en orden, solo el último sin salida; los eventos
# iguales a las transiciones del flujo, con el rol del coordinador en cada envío y el nombre del
# Vicerrector en lugar de su cuenta; las firmas de la versión 1; el Coordinador, 403, y sin token,
# 401; y tampoco dejan entradas en la bitácora. Al final, el avance por carrera (D-133): 2026-II sin
# distributivo; los parciales iguales a los del flujo; las inconsistencias por carrera, que suman las
# abiertas del panel; el Coordinador, 403, y sin token, 401; y sin entradas en la bitácora. Y la
# carga docente (D-134): 2026-II sin distributivo; un docente con las cifras de sus totales; la suma
# por carrera igual a la de las horas asignadas; el Coordinador, 403, y sin token, 401; y sin
# entradas en la bitácora.
# Si la base ya tiene alguno de esos datos, falla sin tocar nada. Al terminar, aunque un paso falle,
# borra lo que creó (también los archivos del volumen), salvo las entradas de la bitácora, que no se
# pueden borrar. Termina con 0 si todos los pasos pasan y con 1 si alguno falla. Nunca imprime una
# clave ni un token.
set -euo pipefail
cd "$(dirname "$0")/.."

readonly GATEWAY="${MDD_GATEWAY:-http://localhost:8080}"
readonly DATOS=backend/servicios/cargas/src/test/resources/cargas/datos-de-prueba
readonly CARGAS=(estructura_organica carreras ciclos_academicos asignaturas_malla oferta_periodo
    docentes politica_carga_horaria cargos_autoridades proyectos_practicas matriculados_carrera)
readonly COORDINADOR=coordinacion.demo
readonly PERIODO=2026-I
readonly RESPONSABLE=consolidacion.demo
# El designado del periodo, cuyo nombre firma primero; en los datos de demostración, un DOCENTE.
readonly DESIGNADO=docente.demo
readonly CONSOLIDADO="$GATEWAY/api/generacion/periodos/$PERIODO/consolidado"
readonly PANEL="$GATEWAY/api/generacion/periodos/$PERIODO/inconsistencias"
readonly TEXTO='Aceptada por la coordinación académica para este periodo'
readonly VICERRECTOR=vicerrectorado.demo
readonly APROBACION="$GATEWAY/api/validacionocs/periodos/$PERIODO/aprobacion"
readonly DOCUMENTO="$GATEWAY/api/firma/periodos/$PERIODO/documento"
readonly PENDIENTES="$GATEWAY/api/firma/pendientes"
readonly FLUJO="$GATEWAY/api/validacionocs/periodos/$PERIODO/flujo"
readonly RECTOR=rectorado.demo
# F02-H03: la vista del Dashboard, de 2026-I y de un periodo sin distributivo.
readonly ESTADO="$GATEWAY/api/dashboard/periodos/$PERIODO/estado"
readonly SIN_DISTRIBUTIVO=2026-II
# D-132: el recorrido del tablero.
readonly RECORRIDO="$GATEWAY/api/dashboard/periodos/$PERIODO/recorrido"
readonly AVANCE="$GATEWAY/api/dashboard/periodos/$PERIODO/avance"
readonly CARGA="$GATEWAY/api/dashboard/periodos/$PERIODO/carga"
# La firma de prueba (F14-H02): la imagen con la que se compilan los procesos, los certificados
# ficticios de la CA de prueba y su contraseña ficticia (ca-prueba/generar.sh).
readonly TEMURIN=eclipse-temurin:25-jdk
readonly CA_PRUEBA=backend/servicios/firma/src/test/resources/ca-prueba
readonly CLAVE_P12=cambiar-en-local-firma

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
delete from firma.validacion_firma where periodo in ($periodos);
delete from firma.firmante_esperado where periodo in ($periodos);
delete from firma.documento_firmable where periodo in ($periodos);
delete from firma.rechazo_en_firma where periodo in ($periodos);
delete from firma.anulacion_de_firmas where periodo in ($periodos);
-- El proceso no puede cambiar los documentos, sus firmantes, sus validaciones, el rechazo ni la anulación (V2 a V7 de firma), así que tampoco
-- pasa la verificación de la clave foránea al borrar su generación; sin ellos ya, se borra sin los
-- disparadores.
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
delete from roles.designacion_responsable where periodo in ($periodos);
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
        + (select count(*) from generacion.registro_cambio where momento >= '$inicio')
        + (select count(*) from validacionocs.proceso_aprobacion where periodo in ($periodos))
        + (select count(*) from firma.generacion_documento where periodo in ($periodos))
        + (select count(*) from firma.firmante_esperado where periodo in ($periodos))
        + (select count(*) from firma.validacion_firma where periodo in ($periodos))
        + (select count(*) from firma.rechazo_en_firma where periodo in ($periodos))
        + (select count(*) from firma.anulacion_de_firmas where periodo in ($periodos))
        + (select count(*) from validacionocs.rechazo_en_firma r join validacionocs.transicion t
            on t.id = r.transicion_id where t.periodo in ($periodos))
        + (select count(*) from roles.designacion_responsable where periodo in ($periodos))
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
    + (select count(*) from firma.rechazo_en_firma where periodo in ($periodos))
    + (select count(*) from firma.anulacion_de_firmas where periodo in ($periodos))
    + (select count(*) from roles.designacion_responsable where periodo in ($periodos))")
if [[ $ya_estan != 0 ]]; then
    echo "FALLA  0. La base ya tiene $ya_estan unidades, carreras, datos de prueba, carreras de coordinadores o distributivos: no se tocan."
    rm -rf "$carpeta"
    exit 1
fi
# --- La firma de prueba (F14-H02): FirmarDePrueba.java con las bibliotecas del proceso ---
# Una carpeta propia, sin tokens: la herramienta, los certificados ficticios y las bibliotecas de
# /app/BOOT-INF/lib del contenedor distributivo (las mismas versiones de PDFBox y Bouncy Castle).
firmador="$carpeta/firmador"
preparar_firmador() {
    [[ -d $firmador/lib ]] && return 0
    mkdir -p "$firmador"
    cp deploy/herramientas/FirmarDePrueba.java "$CA_PRUEBA"/firmante-[123].p12 \
        "$CA_PRUEBA"/firmante-vencido.p12 "$firmador/"
    if ! docker compose cp distributivo:/app/BOOT-INF/lib "$firmador/lib" >/dev/null 2>&1 \
        || ! compgen -G "$firmador/lib/bcpkix-*.jar" >/dev/null; then
        echo "       no se pudieron copiar PDFBox y Bouncy Castle del contenedor distributivo" >&2
        return 1
    fi
    chmod -R a+rX "$firmador"
}

# firmar <entrada> <salida> <firmante 1|2|3|vencido> <campo|-> [--ca-ajena] [--alterar]
# [--momento=<instante>]: en $firmador.
firmar() {
    local entrada=$1 salida=$2 numero=$3 campo=$4
    shift 4
    preparar_firmador || return 1
    cp "$entrada" "$firmador/entrada.pdf"
    MDD_CLAVE_P12=$CLAVE_P12 docker run --rm -u "$(id -u):$(id -g)" -e MDD_CLAVE_P12 \
        -v "$firmador":/t:z -w /t "$TEMURIN" java -cp 'lib/*' FirmarDePrueba.java firmar \
        entrada.pdf salida.pdf "firmante-$numero.p12" "$campo" "$@" >"$carpeta/firmador.log" 2>&1 \
        || { sed 's/^/       /' "$carpeta/firmador.log" | tail -3 >&2; return 1; }
    mv "$firmador/salida.pdf" "$salida"
}

# subir <archivo>: el PDF al documento del periodo, con el token de $token.
subir() {
    enviar POST "$GATEWAY/api/firma/documentos/$(id_del_documento)/firmas" \
        -F "archivo=@$1;type=application/pdf"
}

# vigente_de <usuario>: lo descarga a $carpeta/descargado.pdf; falla si no está en turno.
vigente_de() {
    iniciar "$1"
    descargar "$GATEWAY/api/firma/documentos/$(id_del_documento)/archivo"
    [[ $estado == 200 ]]
}

# turno_de <usuario> <orden> <rótulo>: su única firma pendiente del periodo es ese paso.
turno_de() {
    iniciar "$1"
    pedir GET "$PENDIENTES" "Bearer $token"
    [[ $estado == 200 && $(jq -c --arg p "$PERIODO" '[.[] | select(.periodo == $p) | [.orden, .rotulo]]' \
        <<<"$cuerpo") == "[[$2,\"$3\"]]" ]]
}

sin_pendientes() {  # sin_pendientes <usuario>
    iniciar "$1"
    pedir GET "$PENDIENTES" "Bearer $token"
    [[ $estado == 200 && $(jq -c --arg p "$PERIODO" '[.[] | select(.periodo == $p)]' <<<"$cuerpo") == '[]' ]]
}

# aceptada: un 201 con las siete comprobaciones aprobadas y el certificado.
aceptada() {
    [[ $estado == 201 && $(jq -r '.aceptada' <<<"$cuerpo") == true ]] \
        && [[ $(jq -c '[.comprobaciones[].resultado] | unique' <<<"$cuerpo") == '["APROBADA"]' ]] \
        && [[ -n $(jq -r '.certificado.nombre // empty' <<<"$cuerpo") ]]
}

trap limpiar EXIT

iniciar datos.demo
if [[ -z $token ]]; then
    echo "FALLA  0. datos.demo no inicia sesión: ¿está levantado el perfil?"
    exit 1
fi
echo "OK     0. La base no tiene estructura, distributivos ni procesos de aprobación"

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

# Lo del envío, de la aprobación y del documento, para los pasos siguientes.
hash_del_envio=''
huella_enviada=''
hash_congelado=''
aprobado_en=0
sha=''

listo_y_en_revision() {
    completo && en_consolidacion && enviado
}

# --- 2. Listo, enviado a revisión y aprobado por el Vicerrector: CONGELADO_EN_FIRMA ---
aprobado_y_congelado() {
    listo_y_en_revision || return 1
    iniciar "$VICERRECTOR"
    # El Responsable firma primero: su nombre sale de la designación del periodo (research §5).
    esperar 15 designa "$DESIGNADO" || { echo "       no se pudo designar al Responsable" >&2; return 1; }
    aprobado_en=$(date +%s)
    pedir POST "$APROBACION" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.etapa' <<<"$cuerpo") == CONGELADO_EN_FIRMA ]] || return 1
    hash_congelado=$(jq -r '.congelacion.hash' <<<"$cuerpo")
    [[ $hash_congelado == "$hash_del_envio" ]]
}

designa() {  # designa <usuario>, con el token de $token
    pedir PUT "$GATEWAY/api/roles/responsables/$PERIODO" "Bearer $token" \
        "$(jq -cn --arg u "$1" '{usuario: $u}')"
    [[ $estado == 200 ]]
}

documento_generado() {  # con el token de $token
    pedir GET "$DOCUMENTO" "Bearer $token"
    [[ $estado == 200 && $(jq -r '.estado' <<<"$cuerpo") == GENERADO ]]
}

# --- 2. Generado solo, en menos de 30 s, por el sistema y con el hash de la congelación ---
generado_solo() {
    iniciar "$RESPONSABLE"
    esperar 30 documento_generado || return 1
    echo "       generado unos $(($(date +%s) - aprobado_en)) s después de aprobar"
    [[ $(jq -r '.documento.generadoPor' <<<"$cuerpo") == sistema ]] || return 1
    [[ $(jq -r '.documento.hashContenido' <<<"$cuerpo") == "$hash_congelado" ]] || return 1
    [[ $(jq -c '.acciones' <<<"$cuerpo") == '[]' ]] || return 1
    sha=$(jq -r '.documento.sha256' <<<"$cuerpo")
    [[ $sha =~ ^[0-9a-f]{64}$ ]]
}

# descargar <url>: el archivo en $carpeta/descargado.pdf y las cabeceras en $carpeta/cabeceras, con
# el token de $token; deja el estado en $estado.
descargar() {
    estado=$(curl -s -D "$carpeta/cabeceras" -o "$carpeta/descargado.pdf" -w '%{http_code}' \
        -H "Authorization: Bearer $token" "$1" || echo '000')
}

cabecera() {  # cabecera <nombre>: su valor en la última descarga, sin el fin de línea
    grep -i "^$1:" "$carpeta/cabeceras" | head -1 | cut -d' ' -f2- | tr -d '\r'
}

id_del_documento() {  # del documento de la versión 1
    consultar_base "select id from firma.documento_firmable where periodo = '$PERIODO' and version = 1"
}

# --- 2. Aprobado por el Vicerrector y el documento generado por el sistema ---
en_firma() {
    aprobado_y_congelado && generado_solo
}

# --- 2. docente.demo firma F1 con el certificado ficticio de la CA de prueba: F2 en turno ---
# F16-H02 (D-110): la cadena de firmas que ve vicerrectorado.demo, con los estados separados por
# comas; vacía si el documento tiene las firmas anuladas.
cadena_es() {
    iniciar "$VICERRECTOR"
    pedir GET "$DOCUMENTO" "Bearer $token"
    [[ $estado == 200 && $(jq -r '[.cadena[].estado] | join(",")' <<<"$cuerpo") == "$1" ]] \
        || { echo "       cadena: $(jq -c '[.cadena[].estado]' <<<"$cuerpo" 2>/dev/null)" >&2; return 1; }
}

f1_aceptada() {
    vigente_de "$DESIGNADO" || return 1
    firmar "$carpeta/descargado.pdf" "$carpeta/f1.pdf" 1 firma-1-RESPONSABLE_CONSOLIDACION || return 1
    iniciar "$DESIGNADO"
    subir "$carpeta/f1.pdf"
    aceptada || { echo "       F1: $estado" >&2; return 1; }
    turno_de "$VICERRECTOR" 2 "Revisado por" || return 1
    cadena_es "FIRMADO,EN_TURNO,PENDIENTE"
}

# --- La vista del Dashboard ---
# vista <usuario> [periodo]: la vista, con su token; deja el estado en $estado y el cuerpo en $cuerpo.
vista() {
    iniciar "$1"
    pedir GET "$GATEWAY/api/dashboard/periodos/${2:-$PERIODO}/estado" "Bearer $token"
}

# --- 1. Un periodo sin distributivo: creado en false y sin secciones ---
sin_distributivo() {
    vista "$VICERRECTOR" "$SIN_DISTRIBUTIVO"
    [[ $estado == 200 ]] \
        && [[ $(jq -c '[.creado, .seccionesSinCargar, has("distributivo"), has("firmas"), has("inconsistencias")]' \
            <<<"$cuerpo") == '[false,[],false,false,false]' ]]
}

# --- 2. En firma con F1 firmada ---
en_firma_con_f1() {
    en_firma && f1_aceptada
}

# --- 3. La vista del Vicerrector: la etapa, F1 firmada, F2 en turno, F3 pendiente y faltan 2 ---
vista_del_issue=''
vista_del_vicerrector() {
    vista "$VICERRECTOR"
    [[ $estado == 200 ]] || return 1
    vista_del_issue=$cuerpo
    [[ $(jq -c '[.creado, .seccionesSinCargar, .distributivo.etapa, [.firmas.cadena[].estado], .firmas.pendientes]' \
        <<<"$cuerpo") == '[true,[],"CONGELADO_EN_FIRMA",["FIRMADO","EN_TURNO","PENDIENTE"],2]' ]] \
        || { echo "       vista: $(jq -c '[.creado, .seccionesSinCargar, .distributivo.etapa, .firmas.pendientes]' <<<"$cuerpo" 2>/dev/null)" >&2; return 1; }
    # El firmante de F1, con su fecha; los demás sin ella.
    [[ $(jq -c '[.firmas.cadena[] | has("firmadoEn")]' <<<"$cuerpo") == '[true,false,false]' ]]
}

# --- 4. Lo mismo que las pantallas de origen: el panel, el flujo y el documento firmable ---
igual_que_el_origen() {
    iniciar "$VICERRECTOR"
    pedir GET "$PANEL" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    [[ $(jq -c '[.version, .abiertas.duras, .abiertas.blandas]' <<<"$cuerpo") \
        == "$(jq -c '[.inconsistencias.version, .inconsistencias.duras, .inconsistencias.blandas]' <<<"$vista_del_issue")" ]] \
        || { echo "       el panel: $(jq -c '.abiertas' <<<"$cuerpo")" >&2; return 1; }
    pedir GET "$FLUJO" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    [[ $(jq -c '[.etapa, .version]' <<<"$cuerpo") \
        == "$(jq -c '[.distributivo.etapa, .distributivo.version]' <<<"$vista_del_issue")" ]] \
        || { echo "       el flujo: $(jq -c '[.etapa, .version]' <<<"$cuerpo")" >&2; return 1; }
    pedir GET "$DOCUMENTO" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    [[ $(jq -c '[.version, [.cadena[] | [.orden, .rotulo, .estado]]]' <<<"$cuerpo") \
        == "$(jq -c '[.firmas.version, [.firmas.cadena[] | [.orden, .rotulo, .estado]]]' <<<"$vista_del_issue")" ]] \
        || { echo "       el documento: $(jq -c '[.cadena[].estado]' <<<"$cuerpo")" >&2; return 1; }
}

# --- 5. El Rector ve los mismos totales ---
el_rector_ve_lo_mismo() {
    vista "$RECTOR"
    [[ $estado == 200 ]] \
        && [[ $(jq -c '[.distributivo.etapa, .firmas.pendientes, .inconsistencias.total, .seccionesSinCargar]' <<<"$cuerpo") \
            == "$(jq -c '[.distributivo.etapa, .firmas.pendientes, .inconsistencias.total, .seccionesSinCargar]' <<<"$vista_del_issue")" ]]
}

# --- 6. El Coordinador, que lee solo su carrera: 403 ---
el_coordinador_no() {
    vista "$COORDINADOR"
    es_codigo 403 SEGURIDAD_ACCESO_NO_AUTORIZADO
}

# --- 7. Sin token: 401 ---
sin_token() {
    pedir GET "$ESTADO"
    [[ $estado == 401 ]]
}

# --- 8. Las consultas no dejan entradas en la bitácora (FR-010) ---
# La cuenta de la bitácora desde que empezó el script, cuando deja de cambiar por 3 s: la firma de F1
# llega a la bitácora por eventos.
entradas_quietas=''
quieta() {
    local antes
    antes=$(entradas "true")
    sleep 3
    entradas_quietas=$(entradas "true")
    [[ $antes == "$entradas_quietas" ]]
}

sin_bitacora() {
    local despues
    sleep 3
    despues=$(entradas "true")
    [[ $despues == "$antes_de_la_vista" ]] \
        || { echo "       $((despues - antes_de_la_vista)) entradas nuevas" >&2; return 1; }
    hay_entradas 0 "servicio = 'dashboard'"
}

# --- El recorrido del tablero (D-132) ---
# recorrido <usuario> [periodo]: el recorrido, con su token; deja el estado en $estado y el cuerpo en
# $cuerpo.
recorrido() {
    iniciar "$1"
    pedir GET "$GATEWAY/api/dashboard/periodos/${2:-$PERIODO}/recorrido" "Bearer $token"
}

# --- 9. Un periodo sin distributivo: creado en false, sin tramos ni secciones ---
recorrido_sin_distributivo() {
    recorrido "$VICERRECTOR" "$SIN_DISTRIBUTIVO"
    [[ $estado == 200 ]] \
        && [[ $(jq -c '[.creado, .seccionesSinCargar, has("tramos")]' <<<"$cuerpo") == '[false,[],false]' ]]
}

# --- 10. Los tramos en orden, solo el último sin salida ---
recorrido_del_issue=''
tramos_en_orden() {
    recorrido "$VICERRECTOR"
    [[ $estado == 200 ]] || return 1
    recorrido_del_issue=$cuerpo
    [[ $(jq -c '[.creado, .seccionesSinCargar, [.tramos[].etapa], [.tramos[] | has("salida")]]' <<<"$cuerpo") \
        == '[true,[],["BORRADOR_CARRERA","BORRADOR_UNIDADES","EN_CONSOLIDACION","EN_REVISION_VRA","CONGELADO_EN_FIRMA"],[true,true,true,true,false]]' ]] \
        || { echo "       tramos: $(jq -c '[.seccionesSinCargar, [.tramos[] | [.etapa, has("salida")]]]' <<<"$cuerpo" 2>/dev/null)" >&2; return 1; }
}

# --- 11. Los eventos, iguales a las transiciones del flujo ---
# Una devolución del flujo es un evento por carrera: se comparan los distintos [tipo, quién, momento],
# con el momento al segundo.
eventos_del_flujo() {
    iniciar "$VICERRECTOR"
    pedir GET "$FLUJO" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    local del_flujo del_recorrido
    del_flujo=$(jq -c '[.transiciones[] | [.tipo, .quien, .momento[0:19]]] | unique' <<<"$cuerpo")
    del_recorrido=$(jq -c '[.eventos[] | [.tipo, .quien, .momento[0:19]]] | unique' <<<"$recorrido_del_issue")
    [[ $del_flujo == "$del_recorrido" ]] \
        || { echo "       flujo: $del_flujo; recorrido: $del_recorrido" >&2; return 1; }
    # Cada envío de una carrera lleva el rol del coordinador.
    [[ $(jq -c '[.eventos[] | select(.tipo == "ENVIO_PARCIAL") | .rol] | unique' <<<"$recorrido_del_issue") \
        == '["COORDINADOR_CARRERA"]' ]] || return 1
    # El Vicerrector, con su nombre y no con la cuenta.
    jq -e --arg cuenta "$VICERRECTOR" \
        'any(.eventos[]; .quien == $cuenta and .nombre != $cuenta and .rol == "VICERRECTOR")' \
        <<<"$recorrido_del_issue" >/dev/null
}

# --- 12. Las firmas de la versión 1: F1 firmada con firmante y fecha, F2 en turno, F3 pendiente ---
firmas_de_la_version() {
    if [[ $(jq -c '[.firmas[] | select(.version == 1) | .pasos[] | [.orden, .estado, has("firmadoEn")]]' \
        <<<"$recorrido_del_issue") != '[[1,"FIRMADO",true],[2,"EN_TURNO",false],[3,"PENDIENTE",false]]' ]]; then
        echo "       firmas: $(jq -c '[.firmas[] | [.version, [.pasos[].estado]]]' <<<"$recorrido_del_issue" 2>/dev/null)" >&2
        return 1
    fi
    jq -e '.firmas[] | select(.version == 1) | .pasos[0].firmante | length > 0' <<<"$recorrido_del_issue" >/dev/null
}

# --- 13. El Coordinador, 403, y sin token, 401 ---
recorrido_sin_permiso() {
    recorrido "$COORDINADOR"
    es_codigo 403 SEGURIDAD_ACCESO_NO_AUTORIZADO || return 1
    pedir GET "$RECORRIDO"
    [[ $estado == 401 ]]
}

# --- El avance por carrera del tablero (D-133) ---
# avance <usuario> [periodo]: el avance, con su token; deja el estado en $estado y el cuerpo en $cuerpo.
avance() {
    iniciar "$1"
    pedir GET "$GATEWAY/api/dashboard/periodos/${2:-$PERIODO}/avance" "Bearer $token"
}

# --- 15. Un periodo sin distributivo: creado en false, sin parciales ni inconsistencias ---
avance_sin_distributivo() {
    avance "$VICERRECTOR" "$SIN_DISTRIBUTIVO"
    [[ $estado == 200 ]] \
        && [[ $(jq -c '[.creado, .seccionesSinCargar, has("parciales"), has("inconsistencias")]' <<<"$cuerpo") \
            == '[false,[],false,false]' ]]
}

# --- 16. Los parciales, iguales a los del flujo ---
avance_del_issue=''
parciales_del_flujo() {
    avance "$VICERRECTOR"
    [[ $estado == 200 ]] || return 1
    avance_del_issue=$cuerpo
    [[ $(jq -c '.seccionesSinCargar' <<<"$cuerpo") == '[]' ]] || return 1
    local del_avance del_flujo
    del_avance=$(jq -c '[.parciales[] | [.carrera, .estado == "ENVIADO"]] | sort' <<<"$cuerpo")
    pedir GET "$FLUJO" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    del_flujo=$(jq -c '[.parciales[] | [.carrera, .enviado]] | sort' <<<"$cuerpo")
    [[ $del_avance == "$del_flujo" ]] \
        || { echo "       avance: $del_avance; flujo: $del_flujo" >&2; return 1; }
}

# --- 17. Las inconsistencias por carrera suman las abiertas del panel; 403 y 401 ---
inconsistencias_que_suman_el_panel() {
    iniciar "$VICERRECTOR"
    pedir GET "$PANEL" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    local del_panel por_carrera
    del_panel=$(jq -c '[.version, .abiertas.duras, .abiertas.blandas]' <<<"$cuerpo")
    por_carrera=$(jq -c '[.inconsistencias.version, ([.inconsistencias.carreras[].duras] | add // 0),
        ([.inconsistencias.carreras[].blandas] | add // 0)]' <<<"$avance_del_issue")
    [[ $por_carrera == "$del_panel" ]] \
        || { echo "       panel: $del_panel; por carrera: $por_carrera" >&2; return 1; }
    avance "$COORDINADOR"
    es_codigo 403 SEGURIDAD_ACCESO_NO_AUTORIZADO || return 1
    pedir GET "$AVANCE"
    [[ $estado == 401 ]]
}

# --- La carga docente del tablero (D-134) ---
# carga <usuario> [periodo]: la carga, con su token; deja el estado en $estado y el cuerpo en $cuerpo.
carga() {
    iniciar "$1"
    pedir GET "$GATEWAY/api/dashboard/periodos/${2:-$PERIODO}/carga" "Bearer $token"
}

# --- 19. Un periodo sin distributivo: creado en false, sin carga ---
carga_sin_distributivo() {
    carga "$VICERRECTOR" "$SIN_DISTRIBUTIVO"
    [[ $estado == 200 ]] \
        && [[ $(jq -c '[.creado, .seccionesSinCargar, has("carga")]' <<<"$cuerpo") == '[false,[],false]' ]]
}

# --- 20. Un docente con propuestas, con las cifras de sus totales ---
carga_del_issue=''
igual_que_sus_totales() {
    carga "$VICERRECTOR"
    [[ $estado == 200 ]] || return 1
    carga_del_issue=$cuerpo
    [[ $(jq -c '.seccionesSinCargar' <<<"$cuerpo") == '[]' ]] || return 1
    jq -e '[.carga.docentes[] | has("identificacion")] | any | not' <<<"$cuerpo" >/dev/null || return 1
    local docente totales en_la_carga
    docente=$(consultar_base "select docente from generacion.propuesta order by docente limit 1")
    [[ -n $docente ]] || return 1
    iniciar "$RESPONSABLE"
    pedir GET "$GATEWAY/api/generacion/periodos/$PERIODO/docentes/$docente/carga-horaria" "Bearer $token"
    [[ $estado == 200 ]] || return 1
    totales=$(jq -c '[.nombreDocente, .horasContratadas, .asignadas, .disponibles, .exceso]' <<<"$cuerpo")
    en_la_carga=$(jq -c --arg n "$(jq -r '.nombreDocente' <<<"$cuerpo")" \
        '.carga.docentes[] | select(.nombre == $n) | [.nombre, .horasContratadas, .asignadas, .faltan, .sobran]' \
        <<<"$carga_del_issue")
    [[ $en_la_carga == "$totales" ]] \
        || { echo "       totales: $totales; carga: $en_la_carga" >&2; return 1; }
}

# --- 21. La suma por carrera es la de las horas asignadas; 403 y 401 ---
carga_que_suma() {
    local por_carrera asignadas
    por_carrera=$(jq '[.carga.docentes[] | ([.clase[].horas] | add // 0) + .noLectivas] | add // 0' \
        <<<"$carga_del_issue")
    asignadas=$(jq '[.carga.docentes[].asignadas] | add // 0' <<<"$carga_del_issue")
    jq -en --argjson a "$por_carrera" --argjson b "$asignadas" '($a - $b) | fabs < 0.001' >/dev/null \
        || { echo "       por carrera: $por_carrera; asignadas: $asignadas" >&2; return 1; }
    carga "$COORDINADOR"
    es_codigo 403 SEGURIDAD_ACCESO_NO_AUTORIZADO || return 1
    pedir GET "$CARGA"
    [[ $estado == 401 ]]
}

verificar 1 "$SIN_DISTRIBUTIVO, sin distributivo: 200 con creado en false y sin secciones" sin_distributivo
verificar 2 "$PERIODO en CONGELADO_EN_FIRMA y $DESIGNADO firma F1; F2, de $VICERRECTOR, en turno" en_firma_con_f1
esperar 30 quieta || true
antes_de_la_vista=${entradas_quietas:-$(entradas "true")}
verificar 3 "La vista de $VICERRECTOR: CONGELADO_EN_FIRMA, F1 firmada, F2 en turno, F3 pendiente y faltan 2" vista_del_vicerrector
verificar 4 "La etapa, la versión, los pasos y las inconsistencias abiertas, iguales al flujo, el documento y el panel" igual_que_el_origen
verificar 5 "$RECTOR ve los mismos totales" el_rector_ve_lo_mismo
verificar 6 "$COORDINADOR, que lee solo su carrera: 403" el_coordinador_no
verificar 7 "Sin token: 401" sin_token
verificar 8 "Las consultas no dejan entradas en la bitácora" sin_bitacora
verificar 9 "El recorrido de $SIN_DISTRIBUTIVO, sin distributivo: 200 con creado en false" recorrido_sin_distributivo
verificar 10 "El recorrido de $PERIODO: los cinco tramos en orden, solo el último sin salida" tramos_en_orden
verificar 11 "Los eventos, iguales a las transiciones del flujo, con el rol y el nombre de quien actuó" eventos_del_flujo
verificar 12 "Las firmas de la versión 1: F1 firmada, F2 en turno, F3 pendiente" firmas_de_la_version
verificar 13 "El recorrido: $COORDINADOR, 403, y sin token, 401" recorrido_sin_permiso
verificar 14 "El recorrido no deja entradas en la bitácora" sin_bitacora
verificar 15 "El avance de $SIN_DISTRIBUTIVO, sin distributivo: 200 con creado en false" avance_sin_distributivo
verificar 16 "El avance de $PERIODO: los parciales, iguales a los del flujo" parciales_del_flujo
verificar 17 "Las inconsistencias por carrera suman las del panel; $COORDINADOR, 403, y sin token, 401" inconsistencias_que_suman_el_panel
verificar 18 "El avance tampoco deja entradas en la bitácora" sin_bitacora
verificar 19 "La carga de $SIN_DISTRIBUTIVO, sin distributivo: 200 con creado en false" carga_sin_distributivo
verificar 20 "La carga de $PERIODO: un docente con las mismas horas, faltan y sobran que sus totales" igual_que_sus_totales
verificar 21 "La carga por carrera suma las horas asignadas; $COORDINADOR, 403, y sin token, 401" carga_que_suma
verificar 22 "La carga tampoco deja entradas en la bitácora" sin_bitacora

if ((fallas > 0)); then
    echo "El estado del periodo de punta a punta: $fallas paso(s) fallan."
    exit 1
fi
echo "El estado del periodo de punta a punta: todos los pasos pasan."
