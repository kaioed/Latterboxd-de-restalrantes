-- Etapa 5: tipos de conta (papéis) e exclusões feitas pelo administrador.

-- Toda conta nasce como USUARIO. O ADMIN só é criado pelo AdminInicial, a partir do .env.
-- ESTABELECIMENTO fica para uma próxima etapa (basta uma nova migration ampliando o CHECK).
ALTER TABLE usuario
    ADD COLUMN papel VARCHAR(20) NOT NULL DEFAULT 'USUARIO',
    ADD CONSTRAINT ck_usuario_papel CHECK (papel IN ('USUARIO', 'ADMIN'));

-- O admin pode apagar um restaurante: os itens de lista que apontam para ele vão junto.
ALTER TABLE lista_item
    DROP CONSTRAINT lista_item_restaurante_id_fkey,
    ADD CONSTRAINT lista_item_restaurante_id_fkey
        FOREIGN KEY (restaurante_id) REFERENCES restaurante (id) ON DELETE CASCADE;

-- O admin pode apagar uma conta: os restaurantes que ela cadastrou ficam, mas sem autor.
ALTER TABLE restaurante
    DROP CONSTRAINT restaurante_criado_por_id_fkey,
    ADD CONSTRAINT restaurante_criado_por_id_fkey
        FOREIGN KEY (criado_por_id) REFERENCES usuario (id) ON DELETE SET NULL;
