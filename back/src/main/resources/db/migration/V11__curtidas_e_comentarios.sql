-- Curtidas e comentários nas avaliações ("Já fui") da lista.
-- Apagar a avaliação ou a conta de quem curtiu/comentou apaga junto.

CREATE TABLE curtida (
    id             BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id     BIGINT      NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    lista_item_id  BIGINT      NOT NULL REFERENCES lista_item (id) ON DELETE CASCADE,
    criada_em      TIMESTAMPTZ NOT NULL DEFAULT now(),

    -- Cada pessoa curte uma avaliação uma vez só
    CONSTRAINT uk_curtida_usuario_item UNIQUE (usuario_id, lista_item_id)
);

-- Contar as curtidas de várias avaliações de uma vez (feed)
CREATE INDEX ix_curtida_item ON curtida (lista_item_id);

CREATE TABLE comentario (
    id             BIGINT        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id     BIGINT        NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    lista_item_id  BIGINT        NOT NULL REFERENCES lista_item (id) ON DELETE CASCADE,
    texto          VARCHAR(500)  NOT NULL,
    criado_em      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT ck_comentario_texto CHECK (length(trim(texto)) > 0)
);

-- Os comentários de uma avaliação, na ordem em que foram feitos
CREATE INDEX ix_comentario_item ON comentario (lista_item_id, id);
