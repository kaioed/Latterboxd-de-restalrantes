package app.lista.restaurantes.controller;

import app.lista.restaurantes.dto.AvaliacoesRestauranteResponse;
import app.lista.restaurantes.dto.RestauranteRequest;
import app.lista.restaurantes.dto.RestauranteResponse;
import app.lista.restaurantes.dto.SugestaoRestauranteResponse;
import app.lista.restaurantes.entity.TipoComida;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.security.UsuarioLogado;
import app.lista.restaurantes.service.AvaliacoesRestauranteService;
import app.lista.restaurantes.service.RestauranteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/** Só recebe a requisição HTTP, chama o service e devolve a resposta. Sem regra de negócio aqui. */
@RestController
@RequestMapping("/restaurantes")
@RequiredArgsConstructor
public class RestauranteController {

    private final RestauranteService service;
    private final AvaliacoesRestauranteService avaliacoesService;

    // GET /restaurantes?tipo=PIZZA&busca=forno
    // GET /restaurantes?lat=-23.31&lng=-51.16&raioKm=20   (só os de perto, do mais perto ao mais longe)
    @GetMapping
    public List<RestauranteResponse> listar(@RequestParam(required = false) TipoComida tipo,
                                            @RequestParam(required = false) String busca,
                                            @RequestParam(required = false) Double lat,
                                            @RequestParam(required = false) Double lng,
                                            @RequestParam(required = false) Double raioKm) {
        if (raioKm != null && (raioKm <= 0 || raioKm > 100)) {
            throw new RegraNegocioException("raioKm deve estar entre 0 e 100");
        }
        conferirBusca(busca);
        conferirCoordenadas(lat, lng);
        if (raioKm != null && lat == null) {
            throw new RegraNegocioException("raioKm precisa de lat e lng");
        }
        return service.listar(tipo, busca, lat, lng, raioKm);
    }

    // GET /restaurantes/sugestoes?q=bouss&lat=-23.31&lng=-51.16&limite=8
    // Para o "autocompletar": ignora maiúsculas e acentos e tolera erros de digitação.
    // Não conflita com "/{id}": o Spring prefere o caminho fixo ao caminho com variável.
    @GetMapping("/sugestoes")
    public List<SugestaoRestauranteResponse> sugestoes(@RequestParam(defaultValue = "") String q,
                                                       @RequestParam(required = false) Double lat,
                                                       @RequestParam(required = false) Double lng,
                                                       @RequestParam(defaultValue = "8") int limite) {
        conferirBusca(q);
        conferirCoordenadas(lat, lng);
        if (limite < 1 || limite > 30) {
            throw new RegraNegocioException("limite deve estar entre 1 e 30");
        }
        return service.sugestoes(q, lat, lng, limite);
    }

    private static void conferirBusca(String busca) {
        if (busca != null && busca.length() > 100) {
            throw new RegraNegocioException("Texto da busca longo demais (máximo 100 caracteres)");
        }
    }

    /** lat e lng vêm juntas ou nenhuma, e dentro do mapa (antes, só uma delas era ignorada em silêncio). */
    private static void conferirCoordenadas(Double lat, Double lng) {
        if ((lat == null) != (lng == null)) {
            throw new RegraNegocioException("Informe lat e lng juntas");
        }
        if (lat != null && (!Double.isFinite(lat) || !Double.isFinite(lng) || Math.abs(lat) > 90 || Math.abs(lng) > 180)) {
            throw new RegraNegocioException("lat deve estar entre -90 e 90, e lng entre -180 e 180");
        }
    }

    @GetMapping("/{id}")
    public RestauranteResponse buscar(@PathVariable Long id) {
        return service.buscarPorId(id);
    }

    // GET /restaurantes/5/avaliacoes?pagina=0&tamanho=10  ->  nota média, avaliações dos amigos e das outras pessoas.
    // Público. Com token, as avaliações de quem eu sigo vêm separadas (em "amigos") e as minhas ficam de fora.
    @GetMapping("/{id}/avaliacoes")
    public AvaliacoesRestauranteResponse avaliacoes(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "0") int pagina,
                                                    @RequestParam(defaultValue = "10") int tamanho,
                                                    @AuthenticationPrincipal Jwt jwt) {
        return avaliacoesService.buscar(id, jwt == null ? null : UsuarioLogado.id(jwt), pagina, tamanho);
    }

    // Devolve 201 Created com o cabeçalho Location apontando para o novo recurso
    @PostMapping
    // @AuthenticationPrincipal entrega o token já validado de quem fez a requisição
    public ResponseEntity<RestauranteResponse> criar(@Valid @RequestBody RestauranteRequest dados,
                                                     @AuthenticationPrincipal Jwt jwt) {
        RestauranteResponse criado = service.criar(dados, UsuarioLogado.id(jwt));
        URI local = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(local).body(criado);
    }

    @PutMapping("/{id}")
    public RestauranteResponse atualizar(@PathVariable Long id, @Valid @RequestBody RestauranteRequest dados,
                                         @AuthenticationPrincipal Jwt jwt) {
        return service.atualizar(id, dados, UsuarioLogado.id(jwt), UsuarioLogado.isAdmin(jwt));
    }

    // Só o admin (SecurityConfig). 204 No Content: deu certo e não há corpo.
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        service.excluir(id);
    }
}
