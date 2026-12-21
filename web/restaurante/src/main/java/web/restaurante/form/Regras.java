package web.restaurante.form;

/**
 * Regras repetidas em mais de um formulário. As mesmas regras estão nos atributos
 * HTML das páginas (required, minlength, pattern...), que o app.js confere no navegador.
 */
final class Regras {

    private Regras() {
    }

    /** algo@algo.algo, sem espaços. */
    static final String EMAIL = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    /** "usuario", "@usuario" ou um link do perfil (instagram.com/usuario). */
    static final String INSTAGRAM =
            "^(@|(https?://)?(www\\.)?instagram\\.com/)?[A-Za-z0-9._]{1,30}/?([?#].*)?$";
}
