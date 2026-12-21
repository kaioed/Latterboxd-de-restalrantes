package web.restaurante.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum StatusLista {
    JA_FUI("Já fui"),
    QUERO_IR("Quero ir");

    private final String rotulo;
}
