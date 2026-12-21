-- Etapa 6: "esqueci minha senha".
-- Cada pedido gera um token aleatório que vai no link do e-mail. No banco guardamos
-- só o HASH (SHA-256) dele: quem ler o banco não consegue montar um link válido.

CREATE TABLE redefinicao_senha (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id  BIGINT      NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL,
    expira_em   TIMESTAMPTZ NOT NULL,
    -- Preenchido quando o link é usado (ou anulado por um pedido mais novo): vale uma vez só
    usado_em    TIMESTAMPTZ,
    criado_em   TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT uk_redefinicao_senha_token UNIQUE (token_hash)
);

CREATE INDEX ix_redefinicao_senha_usuario ON redefinicao_senha (usuario_id, criado_em DESC);
