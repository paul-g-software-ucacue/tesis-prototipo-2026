// Un gráfico leído como tabla (FR-009): los mismos valores, con título y encabezados.
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';

export function TablaDelGrafico({
  titulo,
  columnas,
  filas,
}: {
  titulo: string;
  columnas: readonly string[];
  filas: readonly (readonly string[])[];
}) {
  return (
    <Table size="small" sx={{ my: 1 }}>
      <caption>{titulo}</caption>
      <TableHead>
        <TableRow>
          {columnas.map((columna) => (
            <TableCell key={columna} component="th" scope="col">
              {columna}
            </TableCell>
          ))}
        </TableRow>
      </TableHead>
      <TableBody>
        {filas.map((fila, indice) => (
          <TableRow key={`${String(indice)}-${fila[0] ?? ''}`}>
            {fila.map((celda, columna) =>
              columna === 0 ? (
                <TableCell key={columnas[columna]} component="th" scope="row">
                  {celda}
                </TableCell>
              ) : (
                <TableCell key={columnas[columna]}>{celda}</TableCell>
              ),
            )}
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}
