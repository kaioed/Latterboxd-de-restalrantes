package app.lista.restaurantes.entity;

/**
 * Tipo de conta.
 * USUARIO: quem se cadastra pelo site.
 * ADMIN: só existe um, criado a partir do .env (veja AdminInicial).
 * ESTABELECIMENTO: virá numa próxima etapa.
 */
public enum Papel {
    USUARIO,
    ADMIN
}
