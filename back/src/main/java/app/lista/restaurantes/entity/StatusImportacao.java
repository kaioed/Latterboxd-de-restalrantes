package app.lista.restaurantes.entity;

public enum StatusImportacao {
    PENDENTE,
    IMPORTANDO,
    OK,
    /** Deu errado (ex.: servidor do OSM ocupado). O agendador tenta de novo mais tarde. */
    ERRO
}
