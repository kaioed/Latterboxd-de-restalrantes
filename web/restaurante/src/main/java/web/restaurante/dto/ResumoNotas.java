package web.restaurante.dto;

import java.util.List;

/**
 * O resumo das notas de um restaurante (veja ResumoNotasResponse na API).
 * porNota: quantas avaliações com cada nota, da nota 1 (posição 0) à nota 5 (posição 4).
 */
public record ResumoNotas(Double media, long avaliacoes, long queremIr, List<Long> porNota) {

    public ResumoNotas {
        porNota = porNota == null || porNota.size() != 5 ? List.of(0L, 0L, 0L, 0L, 0L) : List.copyOf(porNota);
    }

    public boolean temAvaliacao() {
        return avaliacoes > 0;
    }

    /** A média com vírgula, do jeito brasileiro: 4.3 -> "4,3". */
    public String mediaTexto() {
        return media == null ? "" : String.format(java.util.Locale.of("pt", "BR"), "%.1f", media);
    }

    /** Quantas estrelas cheias desenhar (a média arredondada). */
    public int estrelas() {
        return media == null ? 0 : (int) Math.round(media);
    }

    /** Quantas avaliações deram esta nota (1 a 5). */
    public long quantos(int nota) {
        return porNota.get(nota - 1);
    }

    /** Largura da barra desta nota, em %, comparada com a nota mais dada (que fica com 100%). */
    public int largura(int nota) {
        long maior = porNota.stream().mapToLong(Long::longValue).max().orElse(0);
        return maior == 0 ? 0 : (int) Math.round(quantos(nota) * 100.0 / maior);
    }
}
