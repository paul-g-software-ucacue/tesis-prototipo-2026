-- Los acuses de recibo (F21-H02, RF-51, C-06, D-123): la constancia, con fecha, de que un docente
-- conoce su carga de una versión publicada. No es una aprobación. El docente es la identificación
-- de la cuenta (D-122) y la versión, la publicada vigente al registrarlo; el hash de la versión
-- queda como evidencia de qué versión conocía.
--
-- Uno por docente, periodo y versión: la restricción única lo garantiza aunque dos pedidos lleguen
-- a la vez (se inserta con on conflict do nothing). Se inserta en la misma transacción que la
-- entrada ACUSE_REGISTRADO de la bitácora. No se modifica ni se borra (principio VII).
create table acuse (
    id             uuid        primary key,
    periodo        varchar(20) not null check (periodo ~ '^[A-Za-z0-9._-]{1,20}$'),
    version        integer     not null check (version >= 1),
    hash_version   char(64)    not null check (hash_version ~ '^[0-9a-f]{64}$'),
    identificacion varchar(20) not null check (length(identificacion) > 0),
    usuario        varchar(64) not null check (length(usuario) > 0),
    registrado_en  timestamptz not null,
    unique (periodo, version, identificacion)
);

create index acuse_del_docente on acuse (periodo, identificacion, version desc);

create function acuse_sin_cambios() returns trigger
    language plpgsql
as $$
begin
    raise exception 'Un acuse de recibo no se puede modificar ni borrar.'
        using errcode = 'insufficient_privilege';
end;
$$;

create trigger acuse_sin_cambios
    before update or delete on acuse
    for each row execute function acuse_sin_cambios();
