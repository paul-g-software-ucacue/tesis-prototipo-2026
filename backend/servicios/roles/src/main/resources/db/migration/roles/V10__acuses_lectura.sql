-- D-123 (F21-H02): el seguimiento de los acuses de recibo. La funcionalidad «Acuses» (su permiso se
-- lee «Acuses: lectura») es nueva en la matriz D-16, así que va en una migración nueva (D-63). La
-- tienen el Vicerrector académico y Talento Humano, que da seguimiento a la publicación, y el
-- Administrador, que lee todo. El acuse lo registra el Docente con «Mi distributivo: escritura».
insert into funcionalidad (codigo, nombre, orden) values ('ACUSES', 'Acuses', 17);

insert into funcionalidad_tipo (funcionalidad, tipo) values ('ACUSES', 'LECTURA');

insert into rol_permiso (rol_id, funcionalidad, tipo, alcance)
select r.id, 'ACUSES', 'LECTURA', 'TODO'
from rol r
where r.identificador in ('VICERRECTOR', 'OPERADOR_DATOS', 'ADMINISTRADOR');
