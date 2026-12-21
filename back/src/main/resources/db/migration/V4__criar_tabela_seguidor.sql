-- Etapa 4: quem segue quem.

CREATE TABLE seguidor (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- Quem segue
    seguidor_id  BIGINT      NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    -- Quem é seguido
    seguido_id   BIGINT      NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    criado_em    TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT uk_seguidor_par UNIQUE (seguidor_id, seguido_id),
    CONSTRAINT ck_seguidor_nao_segue_a_si CHECK (seguidor_id <> seguido_id)
);

-- O UNIQUE acima já cria um índice começando por seguidor_id ("quem eu sigo").
-- Este cobre o sentido contrário ("quem me segue").
CREATE INDEX ix_seguidor_seguido ON seguidor (seguido_id);

-- O feed busca as avaliações de vários usuários, das mais recentes para as mais antigas
CREATE INDEX ix_lista_item_usuario_atualizado ON lista_item (usuario_id, atualizado_em DESC);
