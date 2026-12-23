package web.restaurante.controller;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** O "voltar" depois do login nunca pode levar para outro site (open redirect). */
class AuthControllerTest {

    @Test
    void aceitaPaginasDoProprioSite() {
        assertThat(AuthController.destinoSeguro("/lista?status=JA_FUI")).isEqualTo("/lista?status=JA_FUI");
    }

    @Test
    void recusaOutrosSites() {
        assertThat(AuthController.destinoSeguro("https://malicioso.com")).isEqualTo("/");
        assertThat(AuthController.destinoSeguro("//malicioso.com")).isEqualTo("/");
        assertThat(AuthController.destinoSeguro("/\\malicioso.com")).isEqualTo("/");
        assertThat(AuthController.destinoSeguro(null)).isEqualTo("/");
    }
}
