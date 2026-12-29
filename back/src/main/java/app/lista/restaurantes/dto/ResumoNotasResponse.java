package app.lista.restaurantes.dto;

import java.util.List;

/**
 * O resumo das notas de um restaurante.
 * media: de 1 a 5 com uma casa decimal, ou null se ninguém avaliou ainda.
 * avaliacoes: quantas pessoas marcaram "Já fui"; queremIr: quantas marcaram "Quero ir".
 * porNota: quantas avaliações com cada nota, da nota 1 (posição 0) à nota 5 (posição 4).
 */
public record ResumoNotasResponse(Double media, long avaliacoes, long queremIr, List<Long> porNota) {
}
