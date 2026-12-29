-- Foto de perfil. Fica numa tabela própria para não carregar os bytes da imagem
-- toda vez que um usuário é lido. A API guarda a foto já tratada: quadrada,
-- 320x320, em JPEG e sem metadados (a localização GPS da câmera some).
CREATE TABLE foto_usuario (
    usuario_id     BIGINT      PRIMARY KEY REFERENCES usuario (id) ON DELETE CASCADE,
    imagem         BYTEA       NOT NULL,
    atualizada_em  TIMESTAMPTZ NOT NULL
);
