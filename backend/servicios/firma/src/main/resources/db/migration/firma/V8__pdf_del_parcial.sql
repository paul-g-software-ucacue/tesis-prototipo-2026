-- El PDF del parcial de cada envío (F09-H01, D-126): sin firma, uno por envío. La clave es el id de
-- la transición ENVIO_PARCIAL de Aprobación, sin referencia: es de otro módulo (principio V).

-- generacion_pdf_parcial: el estado de la generación del PDF de un envío. Cambia de estado como
-- generacion_documento (V2): EN_CURSO, FALLIDA (con su motivo) o GENERADA.
create table generacion_pdf_parcial (
    envio          uuid        primary key,
    periodo        varchar(20) not null check (periodo ~ '^[A-Za-z0-9._-]{1,20}$'),
    carrera        varchar(20) not null check (carrera ~ '^[0-9A-Z_-]{1,20}$'),
    version        integer     not null check (version >= 1),
    hash_parcial   char(64)    not null check (hash_parcial ~ '^[0-9a-f]{64}$'),
    enviado_por    varchar(64) not null,
    enviado_en     timestamptz not null,
    estado         varchar(20) not null check (estado in ('EN_CURSO', 'FALLIDA', 'GENERADA')),
    motivo         varchar(200),
    pedida_por     varchar(64) not null,
    actualizada_en timestamptz not null,
    check ((estado = 'FALLIDA') = (motivo is not null))
);

create index generacion_pdf_parcial_por_carrera on generacion_pdf_parcial (periodo, carrera, enviado_en);

-- pdf_parcial: el PDF/A registrado, a lo sumo uno por envío. El archivo está fuera de la base
-- (RNF-POR-01, D-88), nombrado por su SHA-256.
create table pdf_parcial (
    envio        uuid        primary key references generacion_pdf_parcial,
    periodo      varchar(20) not null,
    carrera      varchar(20) not null,
    version      integer     not null check (version >= 1),
    hash_parcial char(64)    not null check (hash_parcial ~ '^[0-9a-f]{64}$'),
    sha256       char(64)    not null check (sha256 ~ '^[0-9a-f]{64}$'),
    archivo      varchar(80) not null,
    tamano       integer     not null check (tamano > 0),
    paginas      integer     not null check (paginas > 0),
    generado_en  timestamptz not null
);

-- No cambia (principio VII): el rol del proceso solo inserta y lee.
revoke update, delete, truncate on pdf_parcial from current_user;
