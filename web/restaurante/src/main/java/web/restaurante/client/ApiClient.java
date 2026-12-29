package web.restaurante.client;

import lombok.RequiredArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;
import web.restaurante.dto.AmigoResponse;
import web.restaurante.dto.ErroResponse;
import web.restaurante.dto.AvaliacoesRestaurante;
import web.restaurante.dto.ComentarioResponse;
import web.restaurante.dto.InteracaoResponse;
import web.restaurante.dto.NotificacaoResponse;
import web.restaurante.dto.FeedItemResponse;
import web.restaurante.dto.ListaItemAtualizacaoRequest;
import web.restaurante.dto.Localizacao;
import web.restaurante.dto.ZonaAdmin;
import web.restaurante.dto.ListaItemRequest;
import web.restaurante.dto.PesquisaRestaurante;
import web.restaurante.dto.ListaItemResponse;
import web.restaurante.dto.PaginaResponse;
import web.restaurante.dto.PerfilResponse;
import web.restaurante.dto.RestauranteResponse;
import web.restaurante.dto.StatusLista;
import web.restaurante.dto.SugestaoRestaurante;
import web.restaurante.dto.TipoComida;
import web.restaurante.dto.TokenResponse;
import web.restaurante.dto.UsuarioAdmin;
import web.restaurante.dto.UsuarioResumo;
import web.restaurante.form.CadastroForm;
import web.restaurante.form.LoginForm;
import web.restaurante.form.RestauranteForm;
import web.restaurante.sessao.Sessao;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Todas as chamadas à API do back-end ficam aqui. Os controllers só chamam estes métodos.
 * Se houver alguém logado, o token vai no cabeçalho "Authorization: Bearer ...".
 */
@Component
@RequiredArgsConstructor
public class ApiClient {

    private final RestClient api; // configurado em ApiConfig, já com o endereço da API
    private final Sessao sessao;

    // ---------- Restaurantes ----------

    public List<RestauranteResponse> listarRestaurantes(TipoComida tipo, String busca) {
        return enviar(api.get().uri(u -> u.path("/restaurantes")
                .queryParamIfPresent("tipo", Optional.ofNullable(tipo))
                .queryParamIfPresent("busca", Optional.ofNullable(busca))
                .build()), new ParameterizedTypeReference<>() {});
    }

    /**
     * Busca por nome que ignora maiúsculas e acentos e tolera erros de digitação.
     * Com a localização, os mais perto vêm primeiro (dentro de cada grupo de semelhança).
     */
    public List<SugestaoRestaurante> sugestoes(String texto, Localizacao perto, int limite) {
        return enviar(api.get().uri(u -> u.path("/restaurantes/sugestoes")
                .queryParam("q", texto)
                .queryParamIfPresent("lat", Optional.ofNullable(perto).map(Localizacao::latitude))
                .queryParamIfPresent("lng", Optional.ofNullable(perto).map(Localizacao::longitude))
                .queryParam("limite", limite)
                .build()), new ParameterizedTypeReference<>() {});
    }

    /** Só os restaurantes no círculo (perto de mim), do mais perto para o mais longe. */
    public List<RestauranteResponse> listarPerto(TipoComida tipo, String busca, Localizacao perto) {
        return enviar(api.get().uri(u -> u.path("/restaurantes")
                .queryParamIfPresent("tipo", Optional.ofNullable(tipo))
                .queryParamIfPresent("busca", Optional.ofNullable(busca))
                .queryParam("lat", perto.latitude()).queryParam("lng", perto.longitude())
                .queryParam("raioKm", perto.raioKm())
                .build()), new ParameterizedTypeReference<>() {});
    }

    public RestauranteResponse buscarRestaurante(Long id) {
        return enviar(api.get().uri("/restaurantes/{id}", id), new ParameterizedTypeReference<>() {});
    }

    public RestauranteResponse criarRestaurante(RestauranteForm dados) {
        return enviar(api.post().uri("/restaurantes").contentType(MediaType.APPLICATION_JSON).body(dados),
                new ParameterizedTypeReference<>() {});
    }

    public RestauranteResponse atualizarRestaurante(Long id, RestauranteForm dados) {
        return enviar(api.put().uri("/restaurantes/{id}", id).contentType(MediaType.APPLICATION_JSON).body(dados),
                new ParameterizedTypeReference<>() {});
    }

    /** Só o admin consegue (a API devolve 403 para os outros). */
    public void excluirRestaurante(Long id) {
        enviar(api.delete().uri("/restaurantes/{id}", id), null);
    }

    // ---------- Localização ----------

    public Localizacao definirLocalizacao(double latitude, double longitude) {
        return enviar(api.put().uri("/me/localizacao").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("latitude", latitude, "longitude", longitude)), new ParameterizedTypeReference<>() {});
    }

    public Localizacao definirCidade(String cidade, String uf) {
        return enviar(api.put().uri("/me/localizacao/cidade").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("cidade", cidade, "uf", uf)), new ParameterizedTypeReference<>() {});
    }

    // ---------- Admin ----------

    public List<ZonaAdmin> adminZonas() {
        return enviar(api.get().uri("/admin/zonas"), new ParameterizedTypeReference<>() {});
    }

    /** Admin: descobre no OpenStreetMap o resto dos dados de um restaurante a partir do nome e do endereço. */
    public PesquisaRestaurante pesquisarRestaurante(String nome, String endereco) {
        return enviar(api.get().uri(u -> u.path("/admin/restaurantes/pesquisa")
                .queryParam("nome", nome).queryParam("endereco", endereco)
                .build()), new ParameterizedTypeReference<>() {});
    }

    public void adminImportarZona(Long id) {
        enviar(api.post().uri("/admin/zonas/{id}/importar", id), null);
    }


    public List<UsuarioAdmin> adminUsuarios() {
        return enviar(api.get().uri("/admin/usuarios"), new ParameterizedTypeReference<>() {});
    }

    public void adminExcluirUsuario(Long id) {
        enviar(api.delete().uri("/admin/usuarios/{id}", id), null);
    }

    // ---------- Minha lista ----------

    public List<ListaItemResponse> minhaLista(StatusLista status, TipoComida tipo) {
        return enviar(api.get().uri(filtrosDeLista("/me/lista", status, tipo)), new ParameterizedTypeReference<>() {});
    }

    public ListaItemResponse adicionarNaLista(ListaItemRequest dados) {
        return enviar(api.post().uri("/me/lista").contentType(MediaType.APPLICATION_JSON).body(dados),
                new ParameterizedTypeReference<>() {});
    }

    public void atualizarItem(Long itemId, ListaItemAtualizacaoRequest dados) {
        enviar(api.put().uri("/me/lista/{id}", itemId).contentType(MediaType.APPLICATION_JSON).body(dados), null);
    }

    public void removerItem(Long itemId) {
        enviar(api.delete().uri("/me/lista/{id}", itemId), null);
    }

    // ---------- Notificações ----------

    public PaginaResponse<NotificacaoResponse> notificacoes(int pagina, int tamanho) {
        return enviar(api.get().uri(u -> u.path("/me/notificacoes")
                .queryParam("pagina", pagina).queryParam("tamanho", tamanho).build()),
                new ParameterizedTypeReference<>() {});
    }

    /** Quantas notificações eu ainda não li (o número do sininho). */
    public long notificacoesNaoLidas() {
        java.util.Map<String, Long> resposta = enviar(api.get().uri("/me/notificacoes/nao-lidas"),
                new ParameterizedTypeReference<>() {});
        return resposta == null ? 0 : resposta.getOrDefault("total", 0L);
    }

    public void marcarNotificacoesComoLidas() {
        enviar(api.post().uri("/me/notificacoes/lidas"), null);
    }

    // ---------- Curtidas e comentários ----------

    /** Uma avaliação ("Já fui") sozinha, com fotos, curtidas e comentários. 404 se não existe ou é "Quero ir". */
    public FeedItemResponse avaliacao(Long itemId) {
        return enviar(api.get().uri("/avaliacoes/{id}", itemId), new ParameterizedTypeReference<>() {});
    }

    public InteracaoResponse curtir(Long itemId, boolean curtir) {
        var pedido = curtir ? api.put() : api.delete();
        return enviar(pedido.uri("/avaliacoes/{id}/curtida", itemId), new ParameterizedTypeReference<>() {});
    }

    public List<ComentarioResponse> comentarios(Long itemId) {
        return enviar(api.get().uri("/avaliacoes/{id}/comentarios", itemId), new ParameterizedTypeReference<>() {});
    }

    public void comentar(Long itemId, String texto) {
        enviar(api.post().uri("/avaliacoes/{id}/comentarios", itemId).contentType(MediaType.APPLICATION_JSON)
                .body(java.util.Map.of("texto", texto)), null);
    }

    public void apagarComentario(Long itemId, Long comentarioId) {
        enviar(api.delete().uri("/avaliacoes/{id}/comentarios/{comentarioId}", itemId, comentarioId), null);
    }

    // ---------- Fotos da avaliação ----------

    /** Envia fotos (JPEG, PNG...) para um item da minha lista, todas no mesmo pedido. */
    public void enviarFotosAvaliacao(Long itemId, List<byte[]> imagens) {
        LinkedMultiValueMap<String, Object> corpo = new LinkedMultiValueMap<>();
        imagens.forEach(imagem -> corpo.add("fotos", arquivo(imagem)));
        enviar(api.post().uri("/me/lista/{id}/fotos", itemId).contentType(MediaType.MULTIPART_FORM_DATA).body(corpo),
                null);
    }

    public void removerFotoAvaliacao(Long itemId, Long fotoId) {
        enviar(api.delete().uri("/me/lista/{id}/fotos/{fotoId}", itemId, fotoId), null);
    }

    /** Os bytes (JPEG) de uma foto de avaliação. ApiException 404 se não existe. */
    public byte[] fotoAvaliacao(Long fotoId) {
        return enviar(api.get().uri("/avaliacoes/fotos/{id}", fotoId), new ParameterizedTypeReference<>() {});
    }

    // ---------- Pessoas e feed ----------

    /** Nota média e avaliações de um restaurante (com login, as dos amigos vêm separadas). */
    public AvaliacoesRestaurante avaliacoesDoRestaurante(Long restauranteId, int pagina, int tamanho) {
        return enviar(api.get().uri(u -> u.path("/restaurantes/{id}/avaliacoes")
                .queryParam("pagina", pagina).queryParam("tamanho", tamanho).build(restauranteId)),
                new ParameterizedTypeReference<>() {});
    }

    public PaginaResponse<FeedItemResponse> feed(int pagina, int tamanho) {
        return enviar(api.get().uri(u -> u.path("/feed")
                .queryParam("pagina", pagina).queryParam("tamanho", tamanho).build()),
                new ParameterizedTypeReference<>() {});
    }

    public List<UsuarioResumo> buscarUsuarios(String busca) {
        return enviar(api.get().uri(u -> u.path("/usuarios").queryParam("busca", busca).build()),
                new ParameterizedTypeReference<>() {});
    }

    /** Todas as pessoas do app (menos eu e o admin), quem eu sigo primeiro. */
    public List<AmigoResponse> todosUsuarios() {
        return enviar(api.get().uri("/usuarios/todos"), new ParameterizedTypeReference<>() {});
    }

    public PerfilResponse perfil(Long id) {
        return enviar(api.get().uri("/usuarios/{id}", id), new ParameterizedTypeReference<>() {});
    }

    public List<ListaItemResponse> listaDoUsuario(Long id, StatusLista status, TipoComida tipo) {
        return enviar(api.get().uri(filtrosDeLista("/usuarios/" + id + "/lista", status, tipo)),
                new ParameterizedTypeReference<>() {});
    }

    // ---------- Foto de perfil ----------

    /** Envia a foto como multipart (campo "foto"). A API trata a imagem e devolve meu novo resumo. */
    public UsuarioResumo enviarFoto(byte[] imagem) {
        LinkedMultiValueMap<String, Object> corpo = new LinkedMultiValueMap<>();
        corpo.add("foto", arquivo(imagem));
        return enviar(api.post().uri("/me/foto").contentType(MediaType.MULTIPART_FORM_DATA).body(corpo),
                new ParameterizedTypeReference<>() {});
    }

    /** Uma parte de arquivo de um envio multipart. */
    private static HttpEntity<ByteArrayResource> arquivo(byte[] imagem) {
        // O nome do arquivo (getFilename) é o que faz a parte ir como arquivo, e não como texto
        ByteArrayResource arquivo = new ByteArrayResource(imagem) {
            @Override
            public String getFilename() {
                return "foto";
            }
        };
        HttpHeaders cabecalhos = new HttpHeaders();
        cabecalhos.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        return new HttpEntity<>(arquivo, cabecalhos);
    }

    public void removerFoto() {
        enviar(api.delete().uri("/me/foto"), null);
    }

    /** Os bytes (JPEG) da foto de alguém. ApiException 404 se a pessoa não tem foto. */
    public byte[] foto(Long usuarioId) {
        return enviar(api.get().uri("/usuarios/{id}/foto", usuarioId), new ParameterizedTypeReference<>() {});
    }

    public void seguir(Long id) {
        enviar(api.post().uri("/usuarios/{id}/seguir", id), null);
    }

    public void deixarDeSeguir(Long id) {
        enviar(api.delete().uri("/usuarios/{id}/seguir", id), null);
    }

    // ---------- Login ----------

    public TokenResponse login(LoginForm dados) {
        return enviar(api.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON).body(dados),
                new ParameterizedTypeReference<>() {});
    }

    /** A API responde 204 sempre, exista o e-mail ou não. */
    public void esqueciSenha(String email) {
        enviar(api.post().uri("/auth/esqueci-senha").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", email)), null);
    }

    public void redefinirSenha(String token, String novaSenha) {
        enviar(api.post().uri("/auth/redefinir-senha").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("token", token, "novaSenha", novaSenha)), null);
    }

    public TokenResponse registrar(CadastroForm dados) {
        return enviar(api.post().uri("/auth/registro").contentType(MediaType.APPLICATION_JSON).body(dados),
                new ParameterizedTypeReference<>() {});
    }

    // ---------- Ajudantes ----------

    private Function<UriBuilder, URI> filtrosDeLista(String caminho, StatusLista status, TipoComida tipo) {
        return u -> u.path(caminho)
                .queryParamIfPresent("status", Optional.ofNullable(status))
                .queryParamIfPresent("tipo", Optional.ofNullable(tipo))
                .build();
    }

    /**
     * Põe o token (se houver), executa a requisição e converte a resposta.
     * Resposta de erro vira ApiException. tipo == null: não esperamos corpo (DELETE, seguir...).
     */
    private <T> T enviar(RestClient.RequestHeadersSpec<?> requisicao, ParameterizedTypeReference<T> tipo) {
        String token = sessao.getToken();
        if (token != null) {
            requisicao.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return requisicao.exchange((req, resposta) -> {
            int status = resposta.getStatusCode().value();
            if (resposta.getStatusCode().isError()) {
                ErroResponse erro = null;
                try {
                    erro = resposta.bodyTo(ErroResponse.class);
                } catch (Exception corpoNaoEraJson) {
                    // fica sem detalhes; usamos uma mensagem genérica
                }
                // Sem o JSON de erro da nossa API: provavelmente outro programa está nesse endereço
                String mensagem = erro != null && erro.mensagem() != null ? erro.mensagem()
                        : "Erro " + status + ": a resposta não veio da API do Mordida. "
                          + "Confira se ela está rodando e se api.url aponta para ela.";
                throw new ApiException(status, mensagem, erro != null ? erro.campos() : null);
            }
            if (tipo == null || status == 204) {
                return null;
            }
            return resposta.bodyTo(tipo);
        });
    }
}
