package web.restaurante.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Mesmos valores do enum TipoComida do back-end (a API manda e recebe o nome, ex.: "PIZZA").
 * O rótulo é só para mostrar na tela. Se incluir um tipo no back, inclua aqui também.
 */
@Getter
@RequiredArgsConstructor
public enum TipoComida {
    PIZZA("Pizza"),
    JAPONESA("Japonesa"),
    HAMBURGUER("Hambúrguer"),
    BRASILEIRA("Brasileira"),
    ITALIANA("Italiana"),
    CHINESA("Chinesa"),
    MEXICANA("Mexicana"),
    ARABE("Árabe"),
    CHURRASCO("Churrasco"),
    FRUTOS_DO_MAR("Frutos do mar"),
    VEGETARIANA("Vegetariana"),
    LANCHES("Lanches"),
    CAFETERIA("Cafeteria"),
    DOCES("Doces"),
    BAR("Bar"),
    OUTRO("Outro");

    private final String rotulo;
}
