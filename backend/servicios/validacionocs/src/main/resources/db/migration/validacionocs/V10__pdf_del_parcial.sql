-- Los envíos del parcial con PDF (F09-H01, D-126). Las transiciones que ya existen quedan en falso:
-- sus envíos no tienen PDF. Desde ahora, cada ENVIO_PARCIAL se inserta con verdadero. La tabla
-- sigue siendo de solo inserción: la columna no se actualiza.
alter table transicion add column con_pdf boolean not null default false;

alter table transicion add constraint transicion_con_pdf_solo_en_envios
    check (not con_pdf or tipo = 'ENVIO_PARCIAL');
