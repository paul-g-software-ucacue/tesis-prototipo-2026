-- El ajuste del Vicerrector en la revisión (F11-H01, D-127). El primer ajuste de cada revisión crea
-- una versión nueva con el motivo AJUSTE; la anterior queda como estaba. Cada ajuste queda en la
-- tabla ajuste, que no se copia a otra versión, con su motivo, y en la bitácora como
-- DISTRIBUTIVO_AJUSTADO.

-- El nombre del check es el que dejó V9.
alter table version_distributivo drop constraint version_distributivo_motivo_check;
alter table version_distributivo add constraint version_distributivo_motivo_check
    check (motivo in ('RECHAZO_EN_FIRMA', 'REFORMA', 'AJUSTE'));

create table ajuste (
    id           uuid         primary key,
    version_id   uuid         not null references version_distributivo (id),
    tipo         varchar(30)  not null check (tipo in ('PROPUESTA_GUARDADA', 'PROPUESTA_QUITADA',
                                                       'ACTIVIDAD_GUARDADA', 'ACTIVIDAD_QUITADA',
                                                       'INCONSISTENCIA_JUSTIFICADA')),
    carrera      varchar(20),
    unidad       varchar(20),
    docente      varchar(13),
    objeto       jsonb        not null,
    anterior     jsonb,
    nuevo        jsonb,
    motivo       varchar(500) not null
        check (char_length(motivo) between 10 and 500 and motivo = btrim(motivo)),
    ajustado_por varchar(64)  not null,
    ajustado_en  timestamptz  not null,
    -- Una propuesta es de una carrera; una actividad, de una carrera o de una unidad; una
    -- justificación, de ninguna.
    constraint ajuste_de_su_dueno check (
        case
            when tipo in ('PROPUESTA_GUARDADA', 'PROPUESTA_QUITADA')
                then carrera is not null and unidad is null
            when tipo in ('ACTIVIDAD_GUARDADA', 'ACTIVIDAD_QUITADA')
                then (carrera is null) <> (unidad is null)
            else carrera is null and unidad is null
        end)
);

create index ajuste_de_la_version on ajuste (version_id, ajustado_en);

-- Principio VII: un ajuste guardado no cambia ni se borra. El usuario de la aplicación pierde el
-- permiso, y el disparador lo cubre aunque se lo devuelvan.
revoke update, delete, truncate on ajuste from current_user;

create function ajuste_sin_cambios() returns trigger
    language plpgsql
as $$
begin
    raise exception 'Un ajuste del Vicerrector no se puede modificar ni borrar.'
        using errcode = 'insufficient_privilege';
end;
$$;

create trigger ajuste_sin_cambios
    before update or delete on ajuste
    for each row execute function ajuste_sin_cambios();

-- La lista es la de V6, la última que cambió este check.
alter table registro_cambio drop constraint registro_cambio_accion_check;
alter table registro_cambio add constraint registro_cambio_accion_check check (accion in (
    'DISTRIBUTIVO_CREADO', 'PROPUESTA_GUARDADA', 'PROPUESTA_QUITADA',
    'ACTIVIDAD_GUARDADA', 'ACTIVIDAD_QUITADA', 'INCONSISTENCIA_JUSTIFICADA',
    'DISTRIBUTIVO_CONSOLIDADO', 'INFORME_ADJUNTADO', 'DISTRIBUTIVO_AJUSTADO'));
