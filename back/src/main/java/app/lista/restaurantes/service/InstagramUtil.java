package app.lista.restaurantes.service;

import app.lista.restaurantes.exception.RegraNegocioException;

import java.util.regex.Pattern;

/**
 * Transforma o que o usuário digitou no nome de usuário puro do Instagram.
 * Aceita: "pizzaria.boa", "@pizzaria.boa", "https://www.instagram.com/pizzaria.boa/?hl=pt"
 * Devolve: "pizzaria.boa" (ou null se vier vazio).
 */
final class InstagramUtil {

    private static final Pattern USUARIO_VALIDO = Pattern.compile("^[a-z0-9._]{1,30}$");

    private InstagramUtil() {
    }

    static String normalizar(String entrada) {
        if (entrada == null || entrada.isBlank()) {
            return null;
        }
        String s = entrada.trim().toLowerCase();

        // Se for um link, fica só com o que vem depois de "instagram.com/"
        int i = s.indexOf("instagram.com/");
        if (i >= 0) {
            s = s.substring(i + "instagram.com/".length());
        }
        // Corta "?parametros", "#ancora" e "/" do final
        s = s.split("[?#]")[0];
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.startsWith("@")) {
            s = s.substring(1);
        }

        if (!USUARIO_VALIDO.matcher(s).matches()) {
            throw new RegraNegocioException(
                    "Instagram inválido: use só o nome de usuário (letras, números, ponto e _ , até 30 caracteres)");
        }
        return s;
    }
}
