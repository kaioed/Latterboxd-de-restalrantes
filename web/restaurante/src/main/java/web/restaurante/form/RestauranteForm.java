package web.restaurante.form;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import web.restaurante.dto.PesquisaRestaurante;
import web.restaurante.dto.RestauranteResponse;
import web.restaurante.dto.TipoComida;

/**
 * Campos do formulário de cadastrar/editar restaurante. É uma classe com getters e setters
 * (o @Data do Lombok cria) porque o th:field do Thymeleaf precisa deles.
 * As anotações são conferidas aqui (@Valid) e de novo pela API, que também limpa o Instagram.
 */
@Data
public class RestauranteForm {

    @NotBlank(message = "Digite o nome do restaurante")
    @Size(max = 120, message = "O nome pode ter no máximo 120 caracteres")
    private String nome;

    @NotBlank(message = "Digite o endereço")
    @Size(max = 255, message = "O endereço pode ter no máximo 255 caracteres")
    private String endereco;

    @NotNull(message = "Escolha o tipo de comida")
    private TipoComida tipoComida;

    @Size(max = 100, message = "Instagram muito longo")
    @Pattern(regexp = Regras.INSTAGRAM, message = "Instagram inválido: use @usuario ou o link do perfil")
    private String instagram;

    @NotNull(message = "Marque o local no mapa ou digite a latitude")
    @DecimalMin(value = "-90", message = "A latitude deve estar entre -90 e 90")
    @DecimalMax(value = "90", message = "A latitude deve estar entre -90 e 90")
    private Double latitude;

    @NotNull(message = "Marque o local no mapa ou digite a longitude")
    @DecimalMin(value = "-180", message = "A longitude deve estar entre -180 e 180")
    @DecimalMax(value = "180", message = "A longitude deve estar entre -180 e 180")
    private Double longitude;

    /**
     * Preenchido pela pesquisa do admin quando o lugar foi achado no OpenStreetMap ("node/123").
     * Vai escondido no formulário; a API guarda para não importar o mesmo lugar de novo.
     */
    @Pattern(regexp = "(node|way|relation)/\\d{1,19}", message = "Identificador do OpenStreetMap inválido")
    private String osmId;

    /** Preenche o formulário com o resultado da pesquisa no OpenStreetMap. */
    public static RestauranteForm de(PesquisaRestaurante p) {
        RestauranteForm f = new RestauranteForm();
        f.setNome(p.nome());
        f.setEndereco(p.endereco());
        f.setTipoComida(p.tipoComida());
        f.setInstagram(p.instagram());
        f.setLatitude(p.latitude());
        f.setLongitude(p.longitude());
        // Se já está cadastrado, não manda o osmId (a API recusaria): o admin decide o que fazer
        f.setOsmId(p.jaCadastradoId() == null ? p.osmId() : null);
        return f;
    }

    /** Preenche o formulário com o que já está salvo (tela de editar). */
    public static RestauranteForm de(RestauranteResponse r) {
        RestauranteForm f = new RestauranteForm();
        f.setNome(r.nome());
        f.setEndereco(r.endereco());
        f.setTipoComida(r.tipoComida());
        f.setInstagram(r.instagram());
        f.setLatitude(r.latitude());
        f.setLongitude(r.longitude());
        return f;
    }
}
