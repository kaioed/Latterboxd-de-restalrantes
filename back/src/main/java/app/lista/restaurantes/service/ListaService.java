package app.lista.restaurantes.service;

import app.lista.restaurantes.dto.ListaItemAtualizacaoRequest;
import app.lista.restaurantes.dto.ListaItemRequest;
import app.lista.restaurantes.dto.ListaItemResponse;
import app.lista.restaurantes.entity.ListaItem;
import app.lista.restaurantes.entity.StatusLista;
import app.lista.restaurantes.entity.TipoComida;
import app.lista.restaurantes.exception.ConflitoException;
import app.lista.restaurantes.exception.RecursoNaoEncontradoException;
import app.lista.restaurantes.exception.RegraNegocioException;
import app.lista.restaurantes.repository.ListaItemRepository;
import app.lista.restaurantes.repository.RestauranteRepository;
import app.lista.restaurantes.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ListaService {

    private final ListaItemRepository listaRepository;
    private final RestauranteRepository restauranteRepository;
    private final UsuarioRepository usuarioRepository;
    private final FotoAvaliacaoService fotoService;

    @Transactional(readOnly = true)
    public List<ListaItemResponse> listar(Long usuarioId, StatusLista status, TipoComida tipo) {
        List<ListaItem> itens = listaRepository.buscarDoUsuario(usuarioId, status, tipo);
        // As fotos de todos os itens num SELECT só (em vez de um por item)
        Map<Long, List<String>> fotos = fotoService.urls(itens.stream().map(ListaItem::getId).toList());
        return itens.stream()
                .map(i -> ListaItemResponse.de(i, fotos.get(i.getId())))
                .toList();
    }

    @Transactional
    public ListaItemResponse adicionar(Long usuarioId, ListaItemRequest dados) {
        var restaurante = restauranteRepository.findById(dados.restauranteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Restaurante " + dados.restauranteId() + " não encontrado"));

        if (listaRepository.existsByUsuarioIdAndRestauranteId(usuarioId, restaurante.getId())) {
            throw new ConflitoException("Este restaurante já está na sua lista. Edite o item existente.");
        }

        ListaItem item = new ListaItem();
        // O token pode continuar válido depois que o admin apaga a conta: com getReferenceById
        // o erro só aparecia no banco (chave estrangeira) e virava um 409 confuso.
        item.setUsuario(usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sua conta não existe mais. Entre de novo.")));
        item.setRestaurante(restaurante);
        aplicar(item, dados.status(), dados.nota(), dados.comentario(), dados.dataVisita());

        return ListaItemResponse.de(listaRepository.save(item), List.of()); // item novo: ainda sem fotos
    }

    @Transactional
    public ListaItemResponse atualizar(Long usuarioId, Long itemId, ListaItemAtualizacaoRequest dados) {
        ListaItem item = buscarDoUsuario(usuarioId, itemId);
        aplicar(item, dados.status(), dados.nota(), dados.comentario(), dados.dataVisita());
        if (item.getStatus() == StatusLista.QUERO_IR) {
            fotoService.removerTodas(itemId); // "Quero ir" não tem avaliação, então não tem fotos
        }
        // saveAndFlush força o UPDATE agora, para o atualizadoEm da resposta já vir novo
        ListaItem salvo = listaRepository.saveAndFlush(item);
        return ListaItemResponse.de(salvo, fotoService.urls(List.of(itemId)).get(itemId));
    }

    @Transactional
    public void remover(Long usuarioId, Long itemId) {
        listaRepository.delete(buscarDoUsuario(usuarioId, itemId));
    }

    /**
     * Item de outra pessoa responde 404, como se não existisse:
     * assim a API não revela quais ids existem.
     */
    private ListaItem buscarDoUsuario(Long usuarioId, Long itemId) {
        return listaRepository.findByIdAndUsuarioId(itemId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Item " + itemId + " não encontrado na sua lista"));
    }

    /** Regras que dependem do status. */
    private void aplicar(ListaItem item, StatusLista status, Integer nota, String comentario, LocalDate dataVisita) {
        if (status == StatusLista.JA_FUI && nota == null) {
            throw new RegraNegocioException("Para marcar como \"Já fui\" é preciso dar uma nota de 1 a 5");
        }
        if (status == StatusLista.QUERO_IR && (nota != null || dataVisita != null)) {
            throw new RegraNegocioException("Itens \"Quero ir\" não têm nota nem data de visita");
        }
        item.setStatus(status);
        item.setNota(nota);
        item.setComentario(comentario == null || comentario.isBlank() ? null : comentario.trim());
        item.setDataVisita(dataVisita);
    }
}
