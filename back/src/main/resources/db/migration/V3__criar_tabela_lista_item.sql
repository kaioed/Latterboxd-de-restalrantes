-- Etapa 3: listas "Já fui" e "Quero ir" de cada usuário.

CREATE TABLE lista_item (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- Se a conta for apagada, os itens dela vão junto
    usuario_id      BIGINT       NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    restaurante_id  BIGINT       NOT NULL REFERENCES restaurante (id),
    status          VARCHAR(10)  NOT NULL,
    nota            INTEGER,
    comentario      VARCHAR(1000),
    data_visita     DATE,
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    -- Cada restaurante aparece no máximo uma vez na lista de cada usuário
    CONSTRAINT uk_lista_item_usuario_restaurante UNIQUE (usuario_id, restaurante_id),
    CONSTRAINT ck_lista_item_status CHECK (status IN ('JA_FUI', 'QUERO_IR')),
    CONSTRAINT ck_lista_item_nota   CHECK (nota BETWEEN 1 AND 5),
    -- "Já fui" exige nota; "Quero ir" não pode ter nota nem data de visita
    CONSTRAINT ck_lista_item_ja_fui   CHECK (status <> 'JA_FUI'   OR nota IS NOT NULL),
    CONSTRAINT ck_lista_item_quero_ir CHECK (status <> 'QUERO_IR' OR (nota IS NULL AND data_visita IS NULL))
);

-- "Minha lista filtrada por status", a consulta mais comum
CREATE INDEX ix_lista_item_usuario_status ON lista_item (usuario_id, status);
-- Para o feed da etapa 4 (avaliações recentes)
CREATE INDEX ix_lista_item_atualizado_em ON lista_item (atualizado_em DESC);
