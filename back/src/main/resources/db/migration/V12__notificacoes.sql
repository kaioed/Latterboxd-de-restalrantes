-- Notificações: "Fulano começou a seguir você", "curtiu sua avaliação", "comentou na sua avaliação"
-- e "respondeu numa conversa em que você comentou".
-- Apagar a conta, a avaliação ou o comentário apaga junto as notificações ligadas a eles.
CREATE TABLE notificacao (
    id              BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- Quem recebe
    destinatario_id BIGINT       NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    -- Quem fez a ação
    autor_id        BIGINT       NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    tipo            VARCHAR(12)  NOT NULL,
    lista_item_id   BIGINT       REFERENCES lista_item (id) ON DELETE CASCADE,
    comentario_id   BIGINT       REFERENCES comentario (id) ON DELETE CASCADE,
    lida            BOOLEAN      NOT NULL DEFAULT false,
    criada_em       TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT ck_notificacao_tipo CHECK (tipo IN ('SEGUIU', 'CURTIU', 'COMENTOU', 'RESPONDEU')),
    CONSTRAINT ck_notificacao_nao_para_si CHECK (destinatario_id <> autor_id)
);

-- As minhas, das mais novas para as mais antigas
CREATE INDEX ix_notificacao_destinatario ON notificacao (destinatario_id, criada_em DESC);
-- Contar as não lidas (o sininho do topo pergunta isso em toda página)
CREATE INDEX ix_notificacao_nao_lidas ON notificacao (destinatario_id) WHERE NOT lida;
