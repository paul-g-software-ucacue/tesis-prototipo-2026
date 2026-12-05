-- La devolución desde la revisión (F11-H02, D-129): el rol de EN_REVISION_VRA devuelve el
-- distributivo a EN_CONSOLIDACION con una observación sobre el consolidado. La transición es de un
-- tipo propio; la observación va aparte, como el rechazo en firma (V5) y la reforma (V8). El nombre
-- del check es el que le dio V4. 'DEVOLUCION_DE_REVISION' tiene 22 caracteres: la columna crece como
-- en V5.
alter table transicion alter column tipo type varchar(30);
alter table transicion drop constraint transicion_tipo_check;
alter table transicion add constraint transicion_tipo_check
    check (tipo in ('ENVIO_PARCIAL', 'PASO_DE_ETAPA', 'DEVOLUCION', 'RECHAZO_EN_FIRMA',
                    'VERSION_NUEVA', 'REFORMA', 'DEVOLUCION_DE_REVISION'));

-- Solo de inserción (principio VII): una fila por devolución desde la revisión.
create table devolucion_de_revision (
    transicion_id uuid         primary key references transicion (id) on delete cascade,
    observacion   varchar(500) not null check (length(btrim(observacion)) between 10 and 500)
);
