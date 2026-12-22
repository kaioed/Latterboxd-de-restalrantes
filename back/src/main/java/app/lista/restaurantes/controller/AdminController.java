package app.lista.restaurantes.controller;

import app.lista.restaurantes.dto.PesquisaRestauranteResponse;
import app.lista.restaurantes.dto.UsuarioAdminResponse;
import app.lista.restaurantes.dto.ZonaResponse;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.service.AdminService;
import app.lista.restaurantes.service.PesquisaRestauranteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** /admin/** só aceita token de admin (veja SecurityConfig); os outros recebem 403. */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService service;
    private final PesquisaRestauranteService pesquisa;

    // GET /admin/restaurantes/pesquisa?nome=Bella Napoli&endereco=Rua Pará, 1000, Londrina
    // Procura o resto das informações no OpenStreetMap. Não salva nada: o admin confere e
    // depois cadastra com POST /restaurantes.
    @GetMapping("/restaurantes/pesquisa")
    public PesquisaRestauranteResponse pesquisarRestaurante(@RequestParam(defaultValue = "") String nome,
                                                            @RequestParam(defaultValue = "") String endereco) {
        if (nome.isBlank() || endereco.isBlank()) {
            throw new RegraNegocioException("Informe o nome e o endereço do restaurante");
        }
        if (nome.length() > 120 || endereco.length() > 255) {
            throw new RegraNegocioException("Nome ou endereço longo demais");
        }
        return pesquisa.pesquisar(nome, endereco);
    }

    @GetMapping("/usuarios")
    public List<UsuarioAdminResponse> usuarios() {
        return service.listarUsuarios();
    }

    @GetMapping("/zonas")
    public List<ZonaResponse> zonas() {
        return service.listarZonas();
    }

    // 202 Accepted: o pedido foi aceito, mas a importação continua em segundo plano
    @PostMapping("/zonas/{id}/importar")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void importarZona(@PathVariable Long id) {
        service.importarZona(id);
    }

    @DeleteMapping("/usuarios/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluirUsuario(@PathVariable Long id) {
        service.excluirUsuario(id);
    }
}
