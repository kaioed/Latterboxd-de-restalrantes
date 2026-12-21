-- Etapa 7: localização do usuário (raio de 20 km) e restaurantes importados do OpenStreetMap.

-- Onde o usuário está. Guardamos as coordenadas ARREDONDADAS (2 casas decimais, ~1 km),
-- nunca o ponto exato, e o nome da cidade só para mostrar ("Cambé/PR").
ALTER TABLE usuario
    ADD COLUMN latitude  DOUBLE PRECISION,
    ADD COLUMN longitude DOUBLE PRECISION,
    ADD COLUMN cidade    VARCHAR(120),
    ADD CONSTRAINT ck_usuario_localizacao CHECK ((latitude IS NULL) = (longitude IS NULL));

-- De onde veio o restaurante: cadastrado por um usuário ou importado do OpenStreetMap.
ALTER TABLE restaurante
    ADD COLUMN origem VARCHAR(20) NOT NULL DEFAULT 'USUARIO',
    -- Identificador no OSM (ex.: "node/123"). UNIQUE: o mesmo lugar nunca é importado duas vezes.
    ADD COLUMN osm_id VARCHAR(30),
    ADD CONSTRAINT ck_restaurante_origem CHECK (origem IN ('USUARIO', 'OSM')),
    ADD CONSTRAINT uk_restaurante_osm_id UNIQUE (osm_id);

-- Para buscar "restaurantes perto de mim" por faixa de latitude/longitude
CREATE INDEX ix_restaurante_lat_lng ON restaurante (latitude, longitude);

-- Cada círculo de 20 km que já foi (ou será) populado. Só existe onde há usuários.
CREATE TABLE zona_importacao (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    latitude      DOUBLE PRECISION NOT NULL,
    longitude     DOUBLE PRECISION NOT NULL,
    raio_km       INTEGER          NOT NULL,
    cidade        VARCHAR(120),
    status        VARCHAR(20)      NOT NULL,
    tentativas    INTEGER          NOT NULL DEFAULT 0,
    total         INTEGER          NOT NULL DEFAULT 0,
    erro          VARCHAR(500),
    criada_em     TIMESTAMPTZ      NOT NULL DEFAULT now(),
    importada_em  TIMESTAMPTZ,

    CONSTRAINT ck_zona_status CHECK (status IN ('PENDENTE', 'IMPORTANDO', 'OK', 'ERRO'))
);
