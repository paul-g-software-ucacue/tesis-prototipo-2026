-- La planificación de la unidad (F08-H02, D-125): las horas que confirma el Gestor de
-- investigación o de vinculación, como actividades no lectivas cuyo dueño es la unidad. Una por
-- unidad que confirmó horas en la versión. La unidad es de Académico, en otro proceso: sin llave
-- foránea (principio V).

create table planificacion_unidad (
    version_id uuid not null references version_distributivo (id),
    unidad varchar(20) not null check (unidad ~ '^[A-Z0-9_-]{1,20}$'),
    primary key (version_id, unidad)
);

-- Una actividad tiene un solo dueño: la carrera de su parcial o la unidad de su planificación. La
-- de una unidad siempre tiene proyecto (RN-25).
alter table actividad_no_lectiva alter column carrera drop not null;
alter table actividad_no_lectiva add column unidad varchar(20);
alter table actividad_no_lectiva add constraint actividad_de_planificacion
    foreign key (version_id, unidad) references planificacion_unidad (version_id, unidad);
alter table actividad_no_lectiva add constraint actividad_con_un_dueno
    check ((carrera is null) <> (unidad is null));
alter table actividad_no_lectiva add constraint actividad_de_unidad_con_proyecto
    check (unidad is null or proyecto is not null);

drop index actividad_una_por_parcial;
create unique index actividad_una_por_dueno
    on actividad_no_lectiva (version_id, coalesce(carrera, ''), coalesce(unidad, ''), docente,
                             actividad, coalesce(proyecto, ''));
