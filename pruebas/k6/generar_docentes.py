"""Genera un archivo de docentes ficticios para la importación medida del escenario de carga (D-135).

Uso: python3 -I pruebas/k6/generar_docentes.py <06_docentes.csv> <salida.csv> [cantidad=1000]

Cada fila copia, en ronda, una fila de los datos de prueba, que ya pasa la validación de la carga 06,
y cambia solo lo que identifica a la persona: pasaporte K6NNNN (no cédulas, que podrían ser de
personas reales; RNF-SEG-06), nombres de una lista fija, correo y teléfono. Lo demás (dedicación,
horas, carrera base, títulos, estado) queda igual. Solo usa la biblioteca estándar y es determinista:
la misma entrada da el mismo archivo. Termina con 0, o con 1 y un mensaje si la entrada no sirve.
"""

import csv
import sys

COLUMNAS = [
    "tipo_identificacion", "numero_identificacion", "primer_apellido", "segundo_apellido",
    "primer_nombre", "segundo_nombre", "correo_institucional", "telefono", "tipo_personal",
    "categoria_escalafon", "dedicacion", "horas_contratadas", "fecha_ingreso", "inicio_contrato",
    "fin_contrato", "condicion_especial", "codigo_carrera_base", "titulo_tercer_nivel",
    "registro_senescyt_3n", "campo_amplio_3n", "campo_especifico_3n", "titulos_cuarto_nivel",
    "cursos_capacitaciones", "experiencia_laboral", "asignaturas_afines_declaradas", "estado",
]

APELLIDOS = ["ALVAREZ", "BRAVO", "CABRERA", "DELGADO", "ESPINOZA", "FLORES", "GUERRERO", "HERRERA",
             "IÑIGUEZ", "JARAMILLO", "LEON", "MORENO", "NARVAEZ", "ORTIZ", "PAREDES", "QUIROGA",
             "RIVERA", "SALAZAR", "TORRES", "URGILES", "VEGA", "ZAMORA"]
NOMBRES = ["ANA", "BRUNO", "CARLA", "DIEGO", "ELENA", "FERNANDO", "GABRIELA", "HUGO", "ISABEL",
           "JORGE", "LUCIA", "MARIO", "NORA", "OSCAR", "PAULA", "RAUL", "SOFIA", "TOMAS"]
MAXIMO = 9999


def falla(mensaje):
    print(mensaje, file=sys.stderr)
    sys.exit(1)


def main(argumentos):
    if len(argumentos) not in (2, 3):
        falla("Uso: generar_docentes.py <06_docentes.csv> <salida.csv> [cantidad=1000]")
    entrada, salida = argumentos[0], argumentos[1]
    try:
        cantidad = int(argumentos[2]) if len(argumentos) == 3 else 1000
    except ValueError:
        falla("La cantidad debe ser un número.")
    if not 1 <= cantidad <= MAXIMO:
        falla(f"La cantidad debe estar entre 1 y {MAXIMO}.")

    try:
        with open(entrada, encoding="utf-8-sig", newline="") as archivo:
            filas = list(csv.DictReader(archivo))
            encabezado = list(filas[0].keys()) if filas else []
    except OSError as error:
        falla(f"No se puede leer {entrada}: {error.strerror}.")
    if encabezado != COLUMNAS:
        falla(f"{entrada} no tiene las 26 columnas de la carga 06, en su orden.")
    if not filas:
        falla(f"{entrada} no tiene filas.")

    with open(salida, "w", encoding="utf-8", newline="") as archivo:
        escritor = csv.DictWriter(archivo, fieldnames=COLUMNAS, lineterminator="\n")
        escritor.writeheader()
        for i in range(1, cantidad + 1):
            fila = dict(filas[(i - 1) % len(filas)])
            fila["tipo_identificacion"] = "PASAPORTE"
            fila["numero_identificacion"] = f"K6{i:04d}"
            fila["primer_apellido"] = APELLIDOS[i % len(APELLIDOS)]
            fila["segundo_apellido"] = APELLIDOS[(i // len(APELLIDOS)) % len(APELLIDOS)]
            fila["primer_nombre"] = NOMBRES[i % len(NOMBRES)]
            fila["segundo_nombre"] = NOMBRES[(i // len(NOMBRES) + 7) % len(NOMBRES)]
            fila["correo_institucional"] = f"k6.{i:04d}@instituto-prueba.edu.ec"
            fila["telefono"] = f"0991{i:06d}"
            escritor.writerow(fila)


if __name__ == "__main__":
    main(sys.argv[1:])
