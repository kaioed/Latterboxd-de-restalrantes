-- Fotos que a pessoa tirou no restaurante, presas a uma avaliação ("Já fui") da lista dela.
-- Até 4 por avaliação (a regra fica na API). Apagar o item da lista apaga as fotos junto.
-- Como na foto de perfil, a API guarda a imagem já tratada: no máximo 1600 px no lado maior,
-- em JPEG e sem metadados (a localização GPS da câmera some).
CREATE TABLE foto_avaliacao (
    id             BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    lista_item_id  BIGINT      NOT NULL REFERENCES lista_item (id) ON DELETE CASCADE,
    imagem         BYTEA       NOT NULL,
    criada_em      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- As fotos de um item, na ordem em que foram enviadas
CREATE INDEX ix_foto_avaliacao_item ON foto_avaliacao (lista_item_id, id);
