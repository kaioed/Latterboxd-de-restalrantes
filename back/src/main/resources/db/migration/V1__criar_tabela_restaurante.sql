-- Etapa 1: tabela de restaurantes.
-- A coluna criado_por (FK para usuario) entra na migração da etapa 2,
-- quando a tabela usuario existir.

CREATE TABLE restaurante (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome         VARCHAR(120)     NOT NULL,
    endereco     VARCHAR(255)     NOT NULL,
    latitude     DOUBLE PRECISION NOT NULL,
    longitude    DOUBLE PRECISION NOT NULL,
    tipo_comida  VARCHAR(30)      NOT NULL,
    instagram    VARCHAR(30),
    criado_em    TIMESTAMPTZ      NOT NULL DEFAULT now(),

    CONSTRAINT ck_restaurante_latitude  CHECK (latitude  BETWEEN -90  AND 90),
    CONSTRAINT ck_restaurante_longitude CHECK (longitude BETWEEN -180 AND 180),
    -- Só o nome de usuário: letras minúsculas, números, ponto e sublinhado
    CONSTRAINT ck_restaurante_instagram CHECK (instagram ~ '^[a-z0-9._]{1,30}$')
);

CREATE INDEX ix_restaurante_tipo_comida ON restaurante (tipo_comida);
