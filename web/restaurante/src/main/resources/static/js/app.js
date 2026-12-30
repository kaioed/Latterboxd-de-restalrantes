// O pouco de JavaScript do site: as páginas são montadas no servidor (Thymeleaf);
// aqui só ficam o mapa e pequenos detalhes de tela. Tudo funciona por atributos data-*.

const CENTRO_PADRAO = [-14.235, -51.925]; // centro do Brasil, quando não há pinos
const ZOOM_PADRAO = 4;
// Região do usuário: o mapa abre no centro da cidade (zoom 13), não no raio inteiro.
// Ao filtrar, enquadra só os pinos até NUCLEO_KM do centro e nunca afasta além de ZOOM_MINIMO_CIDADE.
const ZOOM_CIDADE = 13;
const ZOOM_MINIMO_CIDADE = 12;
const NUCLEO_KM = 6;
// Mesmas cores do estilo.css: vermelho = já fui, âmbar = quero ir, cinza = fora da lista
const CORES = { JA_FUI: '#e11d2e', QUERO_IR: '#f59e0b', padrao: '#9ca3af' };

function criarMapa(elemento) {
  // zoomControl: false tira os botões + e − do canto superior esquerdo (padrão do Leaflet)...
  const mapa = L.map(elemento, { zoomControl: false }).setView(CENTRO_PADRAO, ZOOM_PADRAO);
  // ...e aqui eles voltam no canto inferior direito
  L.control.zoom({ position: 'bottomright', zoomInTitle: 'Aproximar', zoomOutTitle: 'Afastar' }).addTo(mapa);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
  }).addTo(mapa);
  return mapa;
}

// Pino em forma de gota, com o ícone do tipo de comida dentro (desenho do static/img/tipos.svg).
// A cor da gota vem do status: vermelho = já fui, âmbar = quero ir, escuro = fora da lista.
function iconePino(tipo, status, sprite) {
  // Só aceita nomes de enum (PIZZA, FRUTOS_DO_MAR...) e um caminho do próprio site,
  // porque este texto vira HTML
  const desenho = /^[A-Z_]+$/.test(tipo ?? '') && /^\/[\w\/.-]*$/.test(sprite ?? '')
    ? `<svg aria-hidden="true"><use href="${sprite}#${tipo}"></use></svg>` : '';
  const cor = status === 'JA_FUI' || status === 'QUERO_IR' ? status : 'FORA';
  return L.divIcon({
    className: 'pino-caixa', // tira o fundo branco padrão do Leaflet
    html: `<span class="pino pino-${cor}">${desenho}</span>`,
    iconSize: [34, 42], iconAnchor: [17, 41], popupAnchor: [0, -36],
  });
}

// Balão do pino. Monta com textContent (nunca innerHTML) para não executar HTML vindo dos dados.
function conteudoPopup(el) {
  const caixa = document.createElement('div');
  const nome = document.createElement('strong');
  const destino = el.href || el.dataset.href;
  if (destino) {
    const link = document.createElement('a');
    link.href = destino;
    link.textContent = el.dataset.nome;
    nome.append(link);
  } else {
    nome.textContent = el.dataset.nome;
  }
  caixa.append(nome);
  if (el.dataset.tipo) caixa.append(document.createElement('br'), el.dataset.tipo);
  return caixa;
}

// <div class="mapa" data-pinos="seletor">: um pino para cada elemento com data-lat/data-lng.
// Sem data-pinos: o próprio <div> tem as coordenadas (página do restaurante).
function mapaDePinos(el) {
  const mapa = criarMapa(el);
  const elementos = el.dataset.pinos ? document.querySelectorAll(el.dataset.pinos) : [el];
  const pontos = [];
  for (const p of elementos) {
    const lat = parseFloat(p.dataset.lat);
    const lng = parseFloat(p.dataset.lng);
    if (!Number.isFinite(lat) || !Number.isFinite(lng)) continue;
    // Página do restaurante (um pino só, sem status): gota vermelha da marca
    const status = p.dataset.status || (el.dataset.pinos ? '' : 'JA_FUI');
    L.marker([lat, lng], { icon: iconePino(p.dataset.tipoCodigo, status, el.dataset.sprite), title: p.dataset.nome })
      .bindPopup(conteudoPopup(p)).addTo(mapa);
    pontos.push([lat, lng]);
  }
  if (pontos.length === 1) mapa.setView(pontos[0], 15);
  else if (pontos.length > 1) mapa.fitBounds(pontos, { padding: [30, 30], maxZoom: 15 });
}

// <div class="mapa" data-escolher>: clicar no mapa preenche os campos latitude e longitude.
function mapaDeEscolha(el) {
  const mapa = criarMapa(el);
  const campoLat = document.getElementById('latitude');
  const campoLng = document.getElementById('longitude');
  let marcador = null;

  function marcar(lat, lng, centralizar) {
    if (marcador) marcador.setLatLng([lat, lng]);
    else marcador = L.marker([lat, lng]).addTo(mapa);
    if (centralizar) mapa.setView([lat, lng], 16);
  }
  function definir(lat, lng, centralizar = false) {
    campoLat.value = lat.toFixed(6);
    campoLng.value = lng.toFixed(6);
    marcar(lat, lng, centralizar);
  }
  function lerCampos() {
    const lat = parseFloat(campoLat.value);
    const lng = parseFloat(campoLng.value);
    if (Number.isFinite(lat) && Number.isFinite(lng)) marcar(lat, lng, true);
  }

  lerCampos(); // editando: já mostra onde está
  mapa.on('click', (e) => definir(e.latlng.lat, e.latlng.lng));
  campoLat.addEventListener('change', lerCampos);
  campoLng.addEventListener('change', lerCampos);

  document.querySelector('[data-localizacao]')?.addEventListener('click', () => {
    navigator.geolocation?.getCurrentPosition(
      (pos) => definir(pos.coords.latitude, pos.coords.longitude, true),
      () => alert('Não consegui pegar sua localização. Clique no mapa.'),
    );
  });
}

// Página /explorar (mapa em tela cheia): <div data-mapa-busca="seletor dos itens">. Cada item da lista ao lado vira um pino.
// A busca e os filtros escondem itens e pinos sem recarregar; clicar num item leva até o pino.
function mapaDeBusca(el) {
  const mapa = criarMapa(el);
  const camada = L.featureGroup().addTo(mapa); // só os pinos visíveis ficam nela
  const campoBusca = document.getElementById('busca-mapa');
  const campoStatus = document.getElementById('filtro-status');
  const campoTipo = document.getElementById('filtro-tipo');
  const contagem = document.getElementById('contagem');
  const botaoContagem = document.querySelector('.abrir-painel-contagem');
  const avisoFiltro = document.querySelector('.vazio-filtro');
  const limparBusca = document.querySelector('.limpar-busca');

  // Liga cada <li> ao seu pino
  const itens = [];
  for (const li of document.querySelectorAll(el.dataset.mapaBusca)) {
    const lat = parseFloat(li.dataset.lat);
    const lng = parseFloat(li.dataset.lng);
    if (!Number.isFinite(lat) || !Number.isFinite(lng)) continue;
    const pino = L.marker([lat, lng], {
      icon: iconePino(li.dataset.tipoCodigo, li.dataset.status, el.dataset.sprite),
      title: li.dataset.nome,
    }).bindPopup(conteudoPopup(li));
    // Texto em que a busca procura: nome + endereço + tipo, sem acentos
    const texto = semAcento(`${li.dataset.nome} ${li.dataset.endereco} ${li.dataset.tipo}`);
    const item = { li, pino, texto };
    pino.on('click', () => destacar(item, false));
    li.querySelector('button').addEventListener('click', () => destacar(item, true));
    itens.push(item);
  }

  function destacar(item, irAtePino) {
    itens.forEach((i) => {
      i.li.classList.toggle('selecionado', i === item);
      i.pino.getElement()?.classList.toggle('selecionado', i === item); // pino maior
      if (i === item) i.pino.setZIndexOffset(1000); else i.pino.setZIndexOffset(0);
    });
    if (irAtePino) {
      mapa.flyTo(item.pino.getLatLng(), Math.max(mapa.getZoom(), 16), { duration: 0.6 });
      item.pino.openPopup();
      // Se outra animação do mapa fechar o balão no meio do voo, abre de novo ao chegar
      mapa.once('moveend', () => item.pino.openPopup());
    } else {
      item.li.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
    }
  }

  // Região do usuário (cidade + raio). Quando existe, o mapa abre nela (sem desenhar o círculo do raio).
  const centroLat = parseFloat(el.dataset.centroLat);
  const centroLng = parseFloat(el.dataset.centroLng);
  const raioKm = parseFloat(el.dataset.raioKm);
  const regiao = Number.isFinite(centroLat) && Number.isFinite(centroLng) && Number.isFinite(raioKm);
  // Centro da cidade: o quadrado de NUCLEO_KM em volta do usuário (toBounds recebe o lado, em metros)
  const centroCidade = regiao ? L.latLng(centroLat, centroLng) : null;
  const nucleo = regiao ? centroCidade.toBounds(Math.min(NUCLEO_KM, raioKm) * 2000) : null;

  function filtrar(enquadrar = true) {
    const busca = semAcento(campoBusca?.value.trim() ?? '');
    const status = campoStatus?.value ?? '';
    const tipo = campoTipo?.value ?? '';
    let visiveis = 0;
    for (const { li, pino, texto } of itens) {
      const ok = (!busca || texto.includes(busca))
        && (!tipo || li.dataset.tipoCodigo === tipo)
        && (!status || (status === 'FORA' ? !li.dataset.status : li.dataset.status === status));
      li.hidden = !ok;
      if (ok) { camada.addLayer(pino); visiveis++; } else { camada.removeLayer(pino); }
    }
    // Contagem, ordem da animação de entrada (--i) e a mensagem "nada encontrado com esses filtros"
    const filtrando = Boolean(busca || status || tipo);
    const plural = (n) => `${n} restaurante${n === 1 ? '' : 's'}`;
    if (contagem) contagem.textContent = filtrando ? `${visiveis} de ${plural(itens.length)}` : plural(itens.length);
    if (botaoContagem) botaoContagem.textContent = visiveis;
    let ordem = 0;
    for (const { li } of itens) if (!li.hidden) li.style.setProperty('--i', ordem++);
    if (avisoFiltro) avisoFiltro.hidden = !(itens.length && !visiveis);
    if (limparBusca) limparBusca.hidden = !campoBusca.value;
    if (!enquadrar) return;
    // Enquadra os pinos visíveis; com região, só os do centro da cidade
    // (os mais longe e os de outras cidades continuam no mapa: é só afastar o zoom)
    const alvo = camada.getLayers().map((p) => p.getLatLng())
      .filter((ll) => !nucleo || nucleo.contains(ll));
    if (alvo.length === 1) {
      mapa.setView(alvo[0], 15);
    } else if (alvo.length > 1) {
      const limites = L.latLngBounds(alvo);
      // O zoom que caberia todos os pinos, mas sem afastar além do nível da cidade
      let zoom = Math.min(mapa.getBoundsZoom(limites, false, L.point(80, 80)), 15);
      if (nucleo) zoom = Math.max(zoom, ZOOM_MINIMO_CIDADE);
      mapa.setView(limites.getCenter(), zoom);
    } else if (centroCidade) {
      mapa.setView(centroCidade, ZOOM_CIDADE); // nada para mostrar: fica na cidade do usuário
    }
  }

  // Na busca, espera a pessoa parar de digitar (300 ms) antes de mexer no mapa
  let espera;
  campoBusca?.addEventListener('input', () => {
    filtrar(false);
    clearTimeout(espera);
    espera = setTimeout(() => filtrar(true), 300);
  });
  campoStatus?.addEventListener('change', () => filtrar());
  campoTipo?.addEventListener('change', () => filtrar());

  // Botões de tipo (pizza, japonesa...): marca o clicado e guarda o tipo no campo escondido
  const chips = document.querySelectorAll('.painel-mapa .chips-tipo .chip');
  chips.forEach((chip) => chip.addEventListener('click', () => {
    chips.forEach((c) => {
      c.classList.toggle('ativo', c === chip);
      c.setAttribute('aria-pressed', String(c === chip));
    });
    if (campoTipo) campoTipo.value = chip.value;
    chip.scrollIntoView({ block: 'nearest', inline: 'nearest', behavior: 'smooth' });
    filtrar();
  }));
  // Na linha de tipos, a rodinha do mouse rola para o lado
  const linhaChips = document.querySelector('.painel-mapa .chips-tipo');
  linhaChips?.addEventListener('wheel', (e) => {
    if (Math.abs(e.deltaY) <= Math.abs(e.deltaX)) return;
    linhaChips.scrollLeft += e.deltaY;
    e.preventDefault();
  }, { passive: false });

  // Botões de status (Já fui, Quero ir, Fora): mesmo esquema, guardam no campo escondido
  const botoesStatus = document.querySelectorAll('.filtro-status button');
  const escolherStatus = (botao) => {
    botoesStatus.forEach((b) => {
      b.classList.toggle('ativo', b === botao);
      b.setAttribute('aria-pressed', String(b === botao));
    });
    if (campoStatus) campoStatus.value = botao?.dataset.status ?? '';
  };
  botoesStatus.forEach((b) => b.addEventListener('click', () => { escolherStatus(b); filtrar(); }));

  limparBusca?.addEventListener('click', () => {
    campoBusca.value = '';
    filtrar();
    campoBusca.focus();
  });
  document.querySelector('.limpar-filtros')?.addEventListener('click', () => {
    if (campoBusca) campoBusca.value = '';
    escolherStatus(botoesStatus[0]);
    if (chips[0]) chips[0].click(); else filtrar(); // "Todos" (o clique já chama filtrar)
  });

  filtrar();
}

// "Pão de Açúcar" vira "pao de acucar", para a busca ignorar acentos e maiúsculas
function semAcento(texto) {
  return texto.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
}

document.querySelectorAll('.mapa').forEach((el) => {
  if (el.hasAttribute('data-escolher')) mapaDeEscolha(el);
  else if (el.dataset.mapaBusca) mapaDeBusca(el);
  else mapaDePinos(el);
});

// Tela "Onde você está?": o botão pede a localização ao navegador e envia o formulário.
// O navegador sempre pergunta antes; se a pessoa negar, ela pode digitar a cidade.
document.querySelectorAll('form[data-geolocalizacao]').forEach((form) => {
  const botao = form.querySelector('button');
  const status = form.querySelector('[data-status-geo]');
  botao.addEventListener('click', () => {
    if (!navigator.geolocation) {
      status.textContent = 'Seu navegador não informa a localização. Digite a cidade abaixo.';
      return;
    }
    botao.disabled = true;
    status.textContent = 'Pegando sua localização…';
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        form.elements.latitude.value = pos.coords.latitude;
        form.elements.longitude.value = pos.coords.longitude;
        status.textContent = 'Descobrindo sua cidade…';
        form.submit();
      },
      () => {
        botao.disabled = false;
        status.textContent = 'Não foi possível pegar a localização (permissão negada?). Digite a cidade abaixo.';
      },
      { enableHighAccuracy: false, timeout: 15000, maximumAge: 600000 },
    );
  });
});

// <select data-auto-enviar>: filtra assim que escolhe, sem precisar de botão
document.querySelectorAll('[data-auto-enviar]').forEach((campo) => {
  campo.addEventListener('change', () => campo.form.submit());
});

// <button data-carregando="Pesquisando…">: depois de enviar, o botão mostra o texto e fica desligado
// (a pesquisa pode levar alguns segundos). Se a validação barrou o envio, não mexe.
document.querySelectorAll('button[data-carregando]').forEach((botao) => {
  botao.form?.addEventListener('submit', (e) => {
    if (e.defaultPrevented) return;
    botao.textContent = botao.dataset.carregando;
    setTimeout(() => { botao.disabled = true; }, 0); // desligar antes do envio cancelaria o envio do valor
  });
});

// ---------- "Adicionar à minha lista": opções aparecem enquanto a pessoa digita ----------
// <input data-sugestoes="/lista/adicionar/sugestoes">: 250 ms depois da última tecla, pede as opções
// (JSON) e troca os cartões de #resultados, sem recarregar a página. A busca ignora maiúsculas e
// acentos e tolera erros de digitação (quem faz isso é a API, no banco).
document.querySelectorAll('input[data-sugestoes]').forEach((campo) => {
  const lista = document.getElementById('resultados');
  const nada = document.getElementById('nada-encontrado');
  const nomeNada = document.getElementById('nome-nao-encontrado');
  const contagem = document.getElementById('contagem-resultados');
  let espera;
  let controle; // para cancelar a busca anterior se a pessoa continuar digitando
  let ultimo = campo.value.trim();

  campo.addEventListener('input', () => {
    clearTimeout(espera);
    espera = setTimeout(buscar, 250);
  });

  async function buscar() {
    const texto = campo.value.trim();
    if (texto === ultimo) return;
    ultimo = texto;
    // A URL acompanha o que foi digitado: F5 ou voltar mostram a mesma busca
    const url = new URL(location.href);
    if (texto) url.searchParams.set('nome', texto); else url.searchParams.delete('nome');
    history.replaceState(null, '', url);

    controle?.abort();
    if (texto.length < 2) {
      lista.replaceChildren();
      nada.hidden = true;
      contagem.textContent = '';
      return;
    }
    controle = new AbortController();
    // Se a resposta demorar mais que 150 ms, mostra cartões "fantasma" no lugar
    const esqueleto = setTimeout(() => lista.replaceChildren(...cartoesEsqueleto(3)), 150);
    try {
      const resp = await fetch(`${campo.dataset.sugestoes}?q=${encodeURIComponent(texto)}`,
        { signal: controle.signal, headers: { Accept: 'application/json' } });
      // Sessão expirou: o servidor redireciona para o login; recarregar leva a pessoa até lá
      if (resp.redirected) { location.reload(); return; }
      if (!resp.ok) return;
      const opcoes = await resp.json();
      if (texto !== campo.value.trim()) return; // chegou atrasada: a pessoa já digitou outra coisa
      lista.replaceChildren(...opcoes.map((o) => cartaoOpcao(o, texto, lista.dataset)));
      nada.hidden = opcoes.length > 0;
      nomeNada.textContent = texto;
      contagem.textContent = opcoes.length ? `${opcoes.length} opção(ões)` : '';
    } catch (e) {
      if (e.name !== 'AbortError') console.warn('Busca de restaurantes falhou', e);
    } finally {
      clearTimeout(esqueleto);
    }
  }
});

// ---------- "Onde você está?": sugestões de cidade enquanto a pessoa digita ----------
// <select data-uf-cidade> + <input data-cidades="/localizacao/cidades">: ao escolher o estado, pede a lista
// de municípios dele (vem do IBGE, pelo servidor) uma vez só; depois filtra aqui mesmo, a cada tecla,
// ignorando maiúsculas e acentos ("sao jose" acha "São José dos Pinhais"). Primeiro as que começam com o
// que foi digitado, depois as que têm uma palavra começando assim, depois as que contêm o texto.
// Setas sobem e descem, Enter escolhe, Esc fecha. Sem JavaScript, o campo continua sendo texto livre.
document.querySelectorAll('input[data-cidades]').forEach((campo) => {
  const form = campo.form;
  const uf = form.querySelector('select[data-uf-cidade]');
  const caixa = document.getElementById(campo.getAttribute('aria-controls'));
  const MAXIMO = 8;
  const listas = new Map(); // UF -> [{ nome, chave }] (a chave é o nome sem acento, para comparar)
  let opcoes = [];
  let ativa = -1;

  async function cidadesDe(sigla) {
    if (!listas.has(sigla)) {
      listas.set(sigla, fetch(`${campo.dataset.cidades}?uf=${encodeURIComponent(sigla)}`,
        { headers: { Accept: 'application/json' } })
        .then((r) => (r.ok && !r.redirected ? r.json() : []))
        .then((nomes) => nomes.map((nome) => ({ nome, chave: semAcento(nome) })))
        .catch(() => []));
    }
    const lista = await listas.get(sigla);
    if (!lista.length) listas.delete(sigla); // falhou ou veio vazia: tenta de novo na próxima vez
    return lista;
  }

  function filtrar(lista, texto) {
    const t = semAcento(texto.trim());
    if (!t) return [];
    const comeca = [], palavra = [], contem = [];
    for (const c of lista) {
      if (c.chave.startsWith(t)) comeca.push(c);
      else if (c.chave.includes(' ' + t)) palavra.push(c);
      else if (c.chave.includes(t)) contem.push(c);
      if (comeca.length >= MAXIMO) break;
    }
    return [...comeca, ...palavra, ...contem].slice(0, MAXIMO);
  }

  // O pedaço digitado fica em destaque (<mark>), montado com textContent: nunca vira HTML
  function opcaoComDestaque(cidade, texto, i) {
    const op = elemento('span', 'sugestao');
    op.id = `${caixa.id}-${i}`;
    op.setAttribute('role', 'option');
    op.setAttribute('aria-selected', 'false');
    const t = semAcento(texto.trim());
    const inicio = cidade.chave.indexOf(t); // sem acento o tamanho é o mesmo, então os índices batem
    if (inicio < 0 || !t) op.textContent = cidade.nome;
    else op.append(cidade.nome.slice(0, inicio), elemento('mark', null, cidade.nome.slice(inicio, inicio + t.length)),
      cidade.nome.slice(inicio + t.length));
    op.addEventListener('mousedown', (e) => { e.preventDefault(); escolher(i); }); // mousedown: antes do blur
    return op;
  }

  function aviso(texto) {
    caixa.replaceChildren(elemento('span', 'sugestao-aviso', texto));
    abrir(true);
  }

  function abrir(sim) {
    caixa.hidden = !sim;
    campo.setAttribute('aria-expanded', sim ? 'true' : 'false');
    if (!sim) { ativa = -1; campo.removeAttribute('aria-activedescendant'); }
  }

  function marcar(i) {
    const itens = caixa.querySelectorAll('[role="option"]');
    if (!itens.length) return;
    ativa = (i + itens.length) % itens.length; // passa do fim volta ao começo, e vice-versa
    itens.forEach((el, n) => el.setAttribute('aria-selected', n === ativa ? 'true' : 'false'));
    campo.setAttribute('aria-activedescendant', itens[ativa].id);
    itens[ativa].scrollIntoView({ block: 'nearest' });
  }

  // irParaOBotao: com clique ou Enter, o foco vai para "Usar esta cidade"; com Tab, o navegador segue sozinho
  function escolher(i, irParaOBotao = true) {
    const cidade = opcoes[i];
    if (!cidade) return;
    campo.value = cidade.nome;
    abrir(false);
    campo.dispatchEvent(new Event('input', { bubbles: true })); // apaga o erro "digite a cidade", se tinha
    if (irParaOBotao) form.querySelector('button[type="submit"]')?.focus();
  }

  let pedido = 0;
  async function atualizar() {
    const texto = campo.value;
    if (!texto.trim()) { opcoes = []; abrir(false); return; }
    if (!uf.value) { opcoes = []; aviso('Escolha o estado ao lado para ver as sugestões'); return; }
    const meu = ++pedido;
    const lista = await cidadesDe(uf.value);
    if (meu !== pedido || document.activeElement !== campo) return; // a pessoa já digitou outra coisa ou saiu
    if (!lista.length) { opcoes = []; abrir(false); return; } // IBGE fora do ar: segue como texto livre
    opcoes = filtrar(lista, texto);
    // Já está escrito exatamente o nome de uma cidade: não precisa sugerir
    if (opcoes.length === 1 && semAcento(opcoes[0].nome) === semAcento(texto.trim())) { abrir(false); return; }
    if (!opcoes.length) { aviso(`Nenhuma cidade de ${uf.value} com esse nome`); return; }
    caixa.replaceChildren(...opcoes.map((c, i) => opcaoComDestaque(c, texto, i)));
    abrir(true);
    marcar(0);
  }

  campo.addEventListener('input', (e) => { if (e.isTrusted) atualizar(); });
  campo.addEventListener('focus', atualizar);
  campo.addEventListener('blur', () => abrir(false));
  uf.addEventListener('change', () => {
    if (uf.value) cidadesDe(uf.value); // já vai buscando enquanto a pessoa vai para o campo da cidade
    if (campo.value.trim()) { campo.focus(); atualizar(); }
  });
  if (uf.value) cidadesDe(uf.value);

  campo.addEventListener('keydown', (e) => {
    const aberta = !caixa.hidden && opcoes.length;
    if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
      if (!aberta) { atualizar(); e.preventDefault(); return; }
      e.preventDefault();
      marcar(ativa + (e.key === 'ArrowDown' ? 1 : -1));
    } else if (e.key === 'Enter' && aberta && ativa >= 0) {
      e.preventDefault(); // escolhe a cidade em vez de enviar o formulário
      escolher(ativa);
    } else if (e.key === 'Escape' && !caixa.hidden) {
      e.preventDefault();
      abrir(false);
    } else if (e.key === 'Tab' && aberta && ativa >= 0) {
      escolher(ativa, false); // Tab completa com a sugestão marcada e segue para o próximo campo
    }
  });
});

// Cartões cinza com brilho passando, no formato dos cartões de verdade, enquanto carrega
function cartoesEsqueleto(quantos) {
  return Array.from({ length: quantos }, () => {
    const cartao = elemento('div', 'cartao cartao-esqueleto');
    cartao.setAttribute('aria-hidden', 'true');
    const linhas = elemento('div', 'linhas');
    linhas.append(elemento('span', 'esqueleto linha longa'), elemento('span', 'esqueleto linha curta'));
    cartao.append(elemento('span', 'esqueleto icone'), linhas);
    return cartao;
  });
}

// Cria um elemento com classe e texto (o texto vai por textContent: nunca vira HTML)
function elemento(tag, classe, texto) {
  const el = document.createElement(tag);
  if (classe) el.className = classe;
  if (texto != null) el.textContent = texto;
  return el;
}

// O mesmo cartão que o lista-adicionar.html monta no servidor: se mudar um, mude o outro
function cartaoOpcao(o, texto, { sprite, base }) {
  const cartao = elemento('article', 'cartao cartao-com-icone resultado');

  const icone = elemento('span', 'icone-tipo');
  icone.title = o.tipoRotulo;
  icone.setAttribute('role', 'img');
  icone.setAttribute('aria-label', o.tipoRotulo);
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  svg.setAttribute('aria-hidden', 'true');
  const use = document.createElementNS('http://www.w3.org/2000/svg', 'use');
  use.setAttribute('href', `${sprite}#${o.tipoComida}`);
  svg.append(use);
  icone.append(svg);

  const corpo = elemento('div', 'cartao-corpo');
  const titulo = elemento('a', 'titulo-resultado');
  titulo.href = `${base}restaurantes/${o.id}`;
  titulo.append(elemento('strong', null, o.nome));
  const meta = elemento('div', 'linha-meta');
  meta.append(elemento('span', 'selo selo-tipo', o.tipoRotulo), elemento('span', 'discreto', o.endereco));
  corpo.append(titulo, meta);
  if (o.distanciaKm != null) {
    const km = o.distanciaKm.toLocaleString('pt-BR', { minimumFractionDigits: 1, maximumFractionDigits: 1 });
    corpo.append(elemento('small', o.perto ? 'distancia perto-de-voce' : 'distancia',
      o.perto ? `Perto de você · ${km} km` : `${km} km de você`));
  }

  const acoes = elemento('div', 'acoes-resultado');
  if (o.status) {
    const selo = elemento('a', `selo selo-${o.status}`, `${o.statusRotulo} ✓`);
    selo.href = `${base}restaurantes/${o.id}`;
    selo.title = 'Já está na sua lista';
    acoes.append(selo);
  } else {
    // "Já fui" leva à página do restaurante, onde a pessoa dá a nota
    const jaFui = elemento('a', 'botao', 'Já fui');
    jaFui.href = `${base}restaurantes/${o.id}?status=JA_FUI#minha-lista`;
    // "Quero ir" adiciona direto
    const form = elemento('form');
    form.method = 'post';
    form.action = `${base}lista/adicionar`;
    // _csrf: o mesmo token que o servidor põe nos formulários dele (vem do <meta name="csrf">)
    const csrf = document.querySelector('meta[name="csrf"]')?.content ?? '';
    for (const [nome, valor] of [['restauranteId', o.id], ['nome', texto], ['_csrf', csrf]]) {
      const campo = elemento('input');
      campo.type = 'hidden';
      campo.name = nome;
      campo.value = valor;
      form.append(campo);
    }
    const botao = elemento('button', 'botao secundario', 'Quero ir');
    botao.type = 'submit';
    form.append(botao);
    acoes.append(jaFui, form);
  }

  cartao.append(icone, corpo, acoes);
  return cartao;
}

// Micro-interação dos botões (.botao): uma "onda" sai do ponto clicado (o CSS anima o <span class="onda">)
document.addEventListener('pointerdown', (e) => {
  const botao = e.target.closest('.botao');
  if (!botao || e.button !== 0 || botao.disabled) return;
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
  const caixa = botao.getBoundingClientRect();
  const onda = document.createElement('span');
  onda.className = 'onda';
  onda.style.left = `${e.clientX - caixa.left}px`;
  onda.style.top = `${e.clientY - caixa.top}px`;
  // Grande o bastante para cobrir o botão inteiro a partir de qualquer ponto (a onda tem 12px)
  onda.style.setProperty('--tamanho-onda', String(Math.ceil((Math.hypot(caixa.width, caixa.height) * 2) / 12)));
  botao.append(onda);
  onda.addEventListener('animationend', () => onda.remove());
});

// Filtros, abas e o botão flutuante dão um "pulo" ao serem clicados (a animação está no CSS, classe .clicado)
document.addEventListener('click', (e) => {
  const alvo = e.target.closest('.chip, .botao-flutuante, .abas a, .segmentos a, .filtro-status button');
  if (!alvo) return;
  alvo.classList.remove('clicado');
  void alvo.offsetWidth; // força o navegador a "esquecer" a animação, para ela rodar de novo
  alvo.classList.add('clicado');
});
document.addEventListener('animationend', (e) => e.target.classList?.remove('clicado'));

// <form data-confirmar="pergunta">: pede confirmação antes de enviar
document.querySelectorAll('form[data-confirmar]').forEach((form) => {
  form.addEventListener('submit', (e) => {
    if (!confirm(form.dataset.confirmar)) e.preventDefault();
  });
});

// Estrelas da nota: ao lado delas mostra "4 de 5" (ou "Sem nota" antes de clicar)
document.querySelectorAll('.estrelas-opcoes').forEach((grupo) => {
  const texto = grupo.querySelector('.nota-texto');
  const atualizar = () => {
    const marcada = grupo.querySelector('input:checked');
    texto.textContent = marcada ? `${marcada.value} de 5` : 'Sem nota';
  };
  grupo.addEventListener('change', atualizar);
  atualizar();
});

// Formulário da lista: a nota e as fotos só aparecem em "Já fui"
document.querySelectorAll('form[data-avaliacao]').forEach((form) => {
  const blocos = form.querySelectorAll('.so-ja-fui');
  const atualizar = () => {
    const jaFui = form.querySelector('input[name="status"]:checked')?.value === 'JA_FUI';
    blocos.forEach((bloco) => { bloco.hidden = !jaFui; });
  };
  form.querySelectorAll('input[name="status"]').forEach((r) => r.addEventListener('change', atualizar));
  atualizar();
});

// Avisos ("Salvo!") somem sozinhos
setTimeout(() => document.querySelectorAll('.aviso').forEach((a) => a.remove()), 4000);

// ---------- Validação dos formulários ----------
// Antes de enviar, confere cada campo pelas regras escritas no próprio HTML:
//   required, minlength, maxlength, type="email", type="number" (min/max), type="date" (max),
//   pattern, data-igual-a="outroCampo" e data-obrigatorio-se="campo=VALOR".
// Campo errado: mensagem vermelha embaixo dele, borda vermelha, e o formulário NÃO é enviado.
// (O servidor confere tudo de novo: isto aqui só evita a viagem e mostra o erro na hora.)

const EMAIL_VALIDO = /^[^@\s]+@[^@\s]+\.[^@\s]+$/;

function valorDoCampo(form, nome) {
  const campos = form.elements[nome];
  if (!campos) return '';
  if (campos instanceof RadioNodeList) return campos.value; // grupo de radios: o marcado
  return campos.value;
}

// Devolve a mensagem de erro do campo, ou '' se estiver tudo certo
function erroDoCampo(campo) {
  const form = campo.form;
  const valor = campo.type === 'radio' ? valorDoCampo(form, campo.name) : campo.value.trim();
  const msg = (nome, padrao) => campo.dataset[nome] || padrao;

  let obrigatorio = campo.required;
  if (campo.dataset.obrigatorioSe) { // ex.: "status=JA_FUI": nota obrigatória só em "Já fui"
    const [outro, esperado] = campo.dataset.obrigatorioSe.split('=');
    obrigatorio = valorDoCampo(form, outro) === esperado;
  }
  if (!valor) {
    // Campo de número com texto inválido (ex.: "abc") chega vazio para o JS, mas não está vazio
    if (campo.type === 'number' && campo.validity.badInput) return 'Digite um número válido';
    return obrigatorio ? msg('msgObrigatorio', 'Preencha este campo') : '';
  }
  if (campo.type === 'email' && !EMAIL_VALIDO.test(valor)) return msg('msgFormato', 'E-mail inválido');
  if (campo.minLength > 0 && valor.length < campo.minLength) {
    return msg('msgCurto', `Mínimo de ${campo.minLength} caracteres`);
  }
  if (campo.maxLength > 0 && valor.length > campo.maxLength) return `Máximo de ${campo.maxLength} caracteres`;
  if (campo.type === 'number') {
    const n = Number(valor);
    if (!Number.isFinite(n)) return 'Digite um número válido';
    if (campo.min !== '' && n < Number(campo.min) || campo.max !== '' && n > Number(campo.max)) {
      return `Digite um número entre ${campo.min} e ${campo.max}`;
    }
  }
  if (campo.type === 'date' && campo.max && valor > campo.max) return 'A data não pode estar no futuro';
  if (campo.pattern && !new RegExp(`^(?:${campo.pattern})$`).test(valor)) return msg('msgFormato', 'Formato inválido');
  if (campo.dataset.igualA && valor !== valorDoCampo(form, campo.dataset.igualA)) {
    return msg('msgIgual', 'Os valores não são iguais');
  }
  return '';
}

// Onde a mensagem aparece: data-erro-alvo, ou dentro do <label> do campo, ou depois do grupo de radios
function lugarDoErro(campo) {
  if (campo.dataset.erroAlvo) return { alvo: document.querySelector(campo.dataset.erroAlvo), proprio: true };
  const grupo = campo.type === 'radio' ? campo.closest('fieldset') : null;
  if (grupo) return { depoisDe: grupo };
  const label = campo.closest('label');
  return label ? { dentro: label } : { depoisDe: campo };
}

function mostrarErro(campo, mensagem) {
  const lugar = lugarDoErro(campo);
  campo.classList.toggle('invalido', !!mensagem);
  campo.setAttribute('aria-invalid', mensagem ? 'true' : 'false');
  if (lugar.proprio) { // elemento fixo da página (ex.: busca de pessoas)
    if (lugar.alvo) lugar.alvo.textContent = mensagem;
    return;
  }
  const base = lugar.dentro ?? lugar.depoisDe;
  let aviso = lugar.dentro
    ? base.querySelector(':scope > small[data-erro-js]')
    : base.nextElementSibling?.matches('small[data-erro-js]') ? base.nextElementSibling : null;
  if (!mensagem) { aviso?.remove(); return; }
  if (!aviso) {
    aviso = document.createElement('small');
    aviso.className = 'erro-campo';
    aviso.setAttribute('data-erro-js', '');
    aviso.setAttribute('role', 'alert');
    if (lugar.dentro) base.append(aviso); else base.after(aviso);
  }
  aviso.textContent = mensagem; // textContent: nunca interpreta HTML
}

// Campos que têm alguma regra (os escondidos, desligados e botões ficam de fora)
function camposComRegra(form) {
  return [...form.elements].filter((c) => c.name && !c.disabled && c.type !== 'hidden'
    && !c.closest('[hidden]') && ['INPUT', 'SELECT', 'TEXTAREA'].includes(c.tagName));
}

function validarFormulario(form) {
  let primeiroErrado = null;
  const radiosVistos = new Set();
  for (const campo of camposComRegra(form)) {
    if (campo.type === 'radio') { // um grupo de radios é conferido uma vez só
      if (radiosVistos.has(campo.name)) continue;
      radiosVistos.add(campo.name);
    }
    const erro = erroDoCampo(campo);
    mostrarErro(campo, erro);
    if (erro && !primeiroErrado) primeiroErrado = campo;
  }
  // As mensagens de campo do servidor (de um envio anterior) saem: agora valem as conferidas agora
  form.querySelectorAll('small.erro-campo:not([data-erro-js])').forEach((m) => m.remove());
  if (primeiroErrado) primeiroErrado.focus();
  return !primeiroErrado;
}

document.querySelectorAll('form[novalidate]').forEach((form) => {
  // "true" = fase de captura: roda ANTES de outros "submit" (ex.: a confirmação data-confirmar)
  form.addEventListener('submit', (e) => {
    if (!validarFormulario(form)) {
      e.preventDefault();
      e.stopImmediatePropagation();
    }
  }, true);

  // Depois do primeiro erro, a mensagem some assim que o campo fica certo
  form.addEventListener('input', (e) => {
    const campo = e.target;
    if (campo.classList?.contains('invalido') || campo.type === 'radio') {
      const alvo = campo.type === 'radio' ? form.querySelector(`[name="${campo.name}"]`) : campo;
      mostrarErro(alvo, erroDoCampo(alvo));
    }
  });
  form.addEventListener('change', (e) => {
    // Mudou o status para "Quero ir": a nota deixa de ser obrigatória e o erro dela some
    form.querySelectorAll('[data-obrigatorio-se].invalido').forEach((c) => mostrarErro(c, erroDoCampo(c)));
    if (e.target.classList?.contains('invalido')) mostrarErro(e.target, erroDoCampo(e.target));
  });
});

// ---------- Filtros sem recarregar a página ----------
// Num bloco <... data-parcial id="...">, clicar numa aba, num tipo de comida, em "Buscar" (ou digitar na
// busca) NÃO recarrega a página: o JS pede a mesma página com os filtros novos, pega o bloco de mesmo id
// e troca só ele. A URL muda junto (history.pushState), então "voltar" e "atualizar" continuam funcionando.
// Se algo der errado (ex.: sessão expirou), cai no jeito normal: abre a URL.
(() => {
  let pedido = null; // só a última troca vale (AbortController cancela a anterior)

  async function trocar(regiao, url, empilhar) {
    pedido?.abort();
    const meu = new AbortController();
    pedido = meu;
    regiao.classList.add('carregando');
    try {
      const resp = await fetch(url, { signal: meu.signal, headers: { Accept: 'text/html' } });
      // Redirecionou (ex.: para /entrar) ou deu erro: deixa o navegador abrir do jeito normal
      if (!resp.ok || resp.redirected) { location.href = url; return; }
      const doc = new DOMParser().parseFromString(await resp.text(), 'text/html');
      const nova = doc.getElementById(regiao.id);
      if (!nova) { location.href = url; return; }

      // Quem está digitando na busca não pode perder o foco nem o cursor: guardamos e devolvemos
      // (o texto é o de agora, que pode ter mais letras do que o que foi pesquisado)
      const ativo = document.activeElement;
      const digitando = ativo?.name && regiao.contains(ativo) && ativo.matches('input[type="search"], input[type="text"]')
        ? { nome: ativo.name, valor: ativo.value, ini: ativo.selectionStart, fim: ativo.selectionEnd } : null;
      regiao.replaceChildren(...nova.childNodes);
      if (digitando) {
        const campo = regiao.querySelector(`input[name="${digitando.nome}"]`);
        if (campo) {
          campo.value = digitando.valor;
          campo.focus({ preventScroll: true });
          campo.setSelectionRange(digitando.ini, digitando.fim);
        }
      }
      if (empilhar) history.pushState({ parcial: regiao.id }, '', url);
      document.title = doc.title;
      regiao.classList.remove('trocado');
      void regiao.offsetWidth; // reinicia a animação de entrada dos cartões
      regiao.classList.add('trocado');
    } catch (e) {
      if (e.name !== 'AbortError') location.href = url;
    } finally {
      if (pedido === meu) regiao.classList.remove('carregando');
    }
  }

  // URL de um formulário GET com o botão clicado (ex.: o chip "Pizza" manda tipo=PIZZA); campos vazios saem
  function urlDoFormulario(form, botao) {
    const dados = new FormData(form, botao ?? undefined);
    const params = new URLSearchParams();
    for (const [nome, valor] of dados) if (String(valor).trim() !== '') params.append(nome, valor);
    const destino = new URL(form.getAttribute('action') || location.pathname, location.href);
    destino.search = params.toString();
    return destino.pathname + destino.search;
  }

  // Marca o chip clicado como ativo na hora (antes da resposta chegar), para o clique parecer instantâneo
  function marcarChip(botao) {
    const grupo = botao?.closest('.chips-tipo');
    if (!grupo) return;
    grupo.querySelectorAll('.chip').forEach((c) => {
      c.classList.toggle('ativo', c === botao);
      c.setAttribute('aria-pressed', String(c === botao));
    });
  }

  document.addEventListener('click', (e) => {
    if (e.defaultPrevented || e.button !== 0 || e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) return;
    const link = e.target.closest('[data-parcial] .abas a[href], [data-parcial] a[data-dinamico]');
    if (!link) return;
    e.preventDefault();
    link.closest('.abas')?.querySelectorAll('a').forEach((a) => a.classList.toggle('ativa', a === link));
    trocar(link.closest('[data-parcial]'), link.getAttribute('href'), true);
  });

  document.addEventListener('submit', (e) => {
    const form = e.target;
    const regiao = form.closest('[data-parcial]');
    if (e.defaultPrevented || !regiao || (form.method || 'get').toLowerCase() !== 'get') return;
    e.preventDefault();
    marcarChip(e.submitter);
    trocar(regiao, urlDoFormulario(form, e.submitter), true);
  });

  // Busca enquanto digita: 350 ms depois da última tecla (1 letra só é pouco: espera a 2ª, ou vazio)
  let espera;
  document.addEventListener('input', (e) => {
    const campo = e.target;
    if (!campo.matches?.('[data-parcial] input[data-buscar-ao-digitar]')) return;
    clearTimeout(espera);
    const texto = campo.value.trim();
    if (texto.length === 1) return;
    espera = setTimeout(() => {
      // Mantém o tipo escolhido: o botão "Buscar" carrega o tipo atual (th:value), igual ao Enter
      const botao = campo.form.querySelector('button[type="submit"]:not(.chip)');
      const url = urlDoFormulario(campo.form, botao);
      // Digitando, troca a URL sem encher o histórico (cada letra não vira um "voltar")
      history.replaceState({ parcial: campo.closest('[data-parcial]').id }, '', url);
      trocar(campo.closest('[data-parcial]'), url, false);
    }, 350);
  });

  // Botões voltar/avançar: recarrega o bloco com a URL da vez
  window.addEventListener('popstate', () => {
    const regiao = document.querySelector('[data-parcial]');
    if (regiao) trocar(regiao, location.pathname + location.search, false);
  });
  // A primeira entrada do histórico também precisa do estado, senão "voltar" até ela não troca nada
  if (document.querySelector('[data-parcial]')) history.replaceState({ parcial: true }, '', location.href);
})();

// ---------- Explorar: gaveta com a lista de restaurantes por cima do mapa ----------
// Começa fechada (a tela é o mapa). O botão "Lista de restaurantes" abre; o "×" e o Esc fecham.
// Trocar de aba recarrega a página: guardamos no sessionStorage se estava aberta, para continuar.
document.querySelectorAll('.pagina-mapa').forEach((pagina) => {
  const painel = pagina.querySelector('.painel-mapa');
  const abrir = pagina.querySelector('.abrir-painel');
  if (!painel || !abrir) return;
  const CHAVE = 'explorar.painelAberto';
  const celular = window.matchMedia('(max-width: 700px)');

  const mostrar = (aberto, focar) => {
    pagina.classList.toggle('painel-aberto', aberto);
    abrir.setAttribute('aria-expanded', String(aberto));
    painel.inert = !aberto; // fechada: o Tab do teclado não entra na lista escondida
    try { sessionStorage.setItem(CHAVE, aberto ? '1' : ''); } catch { /* modo privado */ }
    if (focar) (aberto ? painel.querySelector('#busca-mapa') : abrir)?.focus({ preventScroll: true });
  };

  let lembrado = false;
  try { lembrado = sessionStorage.getItem(CHAVE) === '1'; } catch { /* modo privado */ }
  mostrar(lembrado, false);

  abrir.addEventListener('click', () => mostrar(true, true));
  pagina.querySelector('.fechar-painel')?.addEventListener('click', () => mostrar(false, true));
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && pagina.classList.contains('painel-aberto')) mostrar(false, true);
  });
  // No celular a gaveta cobre o mapa: ao escolher um restaurante, fecha para mostrar o pino
  painel.addEventListener('click', (e) => {
    if (celular.matches && e.target.closest('.item-mapa')) mostrar(false, false);
  });
});

// ---------- Foto de perfil ----------
// <form data-foto>: escolher o arquivo já envia. Antes, o navegador recorta a foto no centro e
// reduz para 640x640 em JPEG: o envio fica leve (uma foto de celular tem 3 a 10 MB) e a foto sai
// em pé (o navegador já aplica a rotação da câmera). A API trata a imagem de novo de qualquer jeito.
document.querySelectorAll('form[data-foto]').forEach((form) => {
  const campo = form.querySelector('input[type=file]');
  const caixa = form.closest('.perfil-foto');
  const LADO = 640;

  const reduzir = async (arquivo) => {
    const imagem = await createImageBitmap(arquivo, { imageOrientation: 'from-image' });
    const lado = Math.min(imagem.width, imagem.height);
    const tela = document.createElement('canvas');
    tela.width = tela.height = Math.min(LADO, lado);
    const ctx = tela.getContext('2d');
    ctx.fillStyle = '#18181B'; // fundo para PNG transparente
    ctx.fillRect(0, 0, tela.width, tela.height);
    ctx.drawImage(imagem, (imagem.width - lado) / 2, (imagem.height - lado) / 2, lado, lado, 0, 0, tela.width, tela.height);
    imagem.close();
    const blob = await new Promise((ok) => tela.toBlob(ok, 'image/jpeg', 0.9));
    return blob && new File([blob], 'foto.jpg', { type: 'image/jpeg' });
  };

  const previa = (arquivo) => {
    const atual = caixa?.querySelector('.avatar');
    if (!atual) return;
    const img = document.createElement('img');
    img.className = atual.className;
    img.alt = '';
    img.src = URL.createObjectURL(arquivo);
    atual.replaceWith(img);
  };

  campo.addEventListener('change', async () => {
    const original = campo.files[0];
    if (!original) return;
    if (!original.type.startsWith('image/')) {
      alert('Escolha um arquivo de imagem (JPG, PNG, GIF ou WebP).');
      campo.value = '';
      return;
    }
    caixa?.classList.add('enviando');
    let enviar = original;
    try {
      const menor = await reduzir(original);
      if (menor) enviar = menor;
    } catch { /* navegador sem suporte ao formato: manda o original, a API decide */ }
    if (enviar.size > 5 * 1024 * 1024) {
      caixa?.classList.remove('enviando');
      alert('Foto grande demais. Escolha uma de até 5 MB.');
      campo.value = '';
      return;
    }
    if (enviar !== original) {
      const troca = new DataTransfer();
      troca.items.add(enviar);
      campo.files = troca.files;
    }
    previa(enviar);
    form.submit();
  });
});

// ---------- Topo: pílula que desliza no menu ----------
// A pílula (.menu-indicador) fica sobre a página atual. Com o mouse em cima de outro link, ela
// desliza até ele e volta quando o mouse sai. Ao trocar de página, ela sai do link da página
// anterior e desliza até o da nova (a posição antiga fica guardada no sessionStorage).
(() => {
  const trilho = document.querySelector('.menu-links');
  if (!trilho) return;
  const pilula = trilho.querySelector('.menu-indicador');
  const atual = trilho.querySelector('a[aria-current="page"]');
  const CHAVE = 'menu.pilula';
  const comMouse = window.matchMedia('(hover: hover)').matches;

  const mover = (link, animar = true) => {
    if (!link) {
      pilula.classList.remove('visivel');
      return;
    }
    pilula.classList.toggle('sem-animacao', !animar);
    pilula.classList.toggle('so-apontando', link !== atual);
    pilula.style.left = link.offsetLeft + 'px';
    pilula.style.width = link.offsetWidth + 'px';
    pilula.classList.add('visivel');
    if (!animar) void pilula.offsetWidth; // aplica já, sem animar, antes da próxima mudança
  };

  // Onde a pílula estava na página anterior (só quando não é o navegador que anima a troca)
  let anterior = null;
  try { anterior = JSON.parse(sessionStorage.getItem(CHAVE) || 'null'); } catch { /* modo privado */ }
  const navegadorAnima = document.documentElement.classList.contains('vt');
  if (atual && anterior && !navegadorAnima) {
    pilula.classList.add('sem-animacao', 'visivel');
    pilula.style.left = anterior.left + 'px';
    pilula.style.width = anterior.width + 'px';
    void pilula.offsetWidth;
    requestAnimationFrame(() => mover(atual));
  } else {
    mover(atual, false);
  }
  // Rolar o trilho (celular) até a página atual, se ela estiver escondida para o lado
  atual?.scrollIntoView({ block: 'nearest', inline: 'nearest' });

  if (comMouse) {
    trilho.querySelectorAll('a').forEach((link) => link.addEventListener('mouseenter', () => mover(link)));
    trilho.addEventListener('mouseleave', () => mover(atual));
  }
  // As fontes terminam de carregar e a largura dos links muda: reposiciona
  document.fonts?.ready.then(() => mover(atual, false));
  window.addEventListener('resize', () => mover(atual, false));

  // Ao sair da página, guarda onde a pílula está (o link da página atual), para a próxima continuar dali
  window.addEventListener('pagehide', () => {
    try {
      sessionStorage.setItem(CHAVE, atual ? JSON.stringify({ left: atual.offsetLeft, width: atual.offsetWidth }) : 'null');
    } catch { /* modo privado */ }
  });
})();

// ---------- Topo: encolhe ao rolar ----------
(() => {
  const topo = document.querySelector('.topo');
  if (!topo) return;
  let agendado = false;
  const conferir = () => { topo.classList.toggle('rolou', window.scrollY > 8); agendado = false; };
  window.addEventListener('scroll', () => {
    if (!agendado) { agendado = true; requestAnimationFrame(conferir); }
  }, { passive: true });
  conferir();
})();

// ---------- Troca de página ----------
// Chrome, Edge e Safari animam sozinhos (CSS @view-transition). Nos outros, ao clicar num link do
// próprio site, a página atual some de leve e uma barrinha corre no topo até a próxima chegar.
// Não atrasamos a navegação: o navegador já vai buscando a próxima página enquanto isso acontece.
(() => {
  const navegadorAnima = 'onpagereveal' in window && CSS.supports?.('view-transition-name: a');
  const semMovimento = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  let barra = null;
  let desistir = null;

  const limpar = () => {
    document.body.classList.remove('saindo');
    document.querySelectorAll('.botao.carregando').forEach((b) => b.classList.remove('carregando'));
    barra?.remove();
    barra = null;
    clearTimeout(desistir);
  };

  const comecar = () => {
    if (!barra) {
      barra = document.createElement('div');
      barra.className = 'barra-carregando';
      document.body.append(barra);
      void barra.offsetWidth;
      barra.classList.add('ativa');
    }
    if (!navegadorAnima && !semMovimento) document.body.classList.add('saindo');
    // Se por algum motivo a página não trocar (download, erro de rede), volta ao normal
    clearTimeout(desistir);
    desistir = setTimeout(limpar, 8000);
  };

  document.addEventListener('click', (e) => {
    // Outro código já tratou o clique (abas sem recarregar, gaveta do mapa...): não é troca de página
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    const link = e.target.closest('a[href]');
    if (!link || link.target && link.target !== '_self' || link.hasAttribute('download')) return;
    const destino = new URL(link.href, location.href);
    if (destino.origin !== location.origin) return;
    // Mesmo endereço só com #âncora: não troca de página
    if (destino.pathname === location.pathname && destino.search === location.search
        && link.getAttribute('href').includes('#')) return;
    comecar();
  });
  // Formulários normais (busca, salvar...) também trocam de página
  document.addEventListener('submit', (e) => {
    if (e.defaultPrevented || e.target.target === '_blank') return;
    // O botão que enviou mostra o círculo girando até a próxima página chegar
    if (e.submitter?.classList.contains('botao')) e.submitter.classList.add('carregando');
    comecar();
  });
  // Voltou pelo botão "voltar" e o navegador reaproveitou a página da memória: tira o efeito
  window.addEventListener('pageshow', (e) => { if (e.persisted) limpar(); });
})();

// ---------- Amigos: a busca filtra a lista na hora ----------
// Todos já estão na página; escondemos os cartões cujo nome não bate (sem acentos e maiúsculas),
// e os grupos que ficarem vazios. A URL guarda o texto (?busca=), para "atualizar" manter o filtro.
(() => {
  const campo = document.getElementById('busca-amigos');
  if (!campo) return;
  const cartoes = [...document.querySelectorAll('.grade-amigos li')];
  const nenhum = document.querySelector('.vazio-amigos');
  const filtrar = () => {
    const busca = semAcento(campo.value.trim());
    let visiveis = 0;
    for (const li of cartoes) {
      li.hidden = Boolean(busca) && !semAcento(li.dataset.nome).includes(busca);
      if (!li.hidden) visiveis++;
    }
    document.querySelectorAll('.grupo-amigos').forEach((g) => {
      g.hidden = !g.querySelector('.grade-amigos li:not([hidden])');
    });
    if (nenhum) nenhum.hidden = !(cartoes.length && !visiveis);
    const url = new URL(location.href);
    if (busca) url.searchParams.set('busca', campo.value.trim()); else url.searchParams.delete('busca');
    history.replaceState(history.state, '', url);
  };
  campo.addEventListener('input', filtrar);
  filtrar();
})();

// ---------- Fotos da avaliação ----------
// <fieldset data-fotos>: a pessoa escolhe até 4 fotos. Cada uma é reduzida no navegador
// (lado maior de 1600 px, JPEG): uma foto de celular de 5 MB vira uns 300 KB, o envio fica
// rápido e a foto sai em pé (o navegador aplica a rotação da câmera). As que já estão salvas
// têm um "×": clicar marca para remover (e clicar de novo desmarca).
document.querySelectorAll('[data-fotos]').forEach((campo) => {
  const MAXIMO = Number(campo.dataset.maximo) || 4;
  const LADO = 1600;
  const entrada = campo.querySelector('[data-arquivos-fotos]');
  const botaoAdicionar = campo.querySelector('[data-adicionar-foto]');
  const previas = campo.querySelector('.previas-fotos');
  const dica = campo.querySelector('[data-dica-fotos]');
  const dicaPadrao = dica.textContent;
  const form = campo.closest('form');
  let novas = []; // File[] já reduzidos, na ordem escolhida
  let trabalhando = 0;

  const reduzir = async (arquivo) => {
    const imagem = await createImageBitmap(arquivo, { imageOrientation: 'from-image' });
    const escala = Math.min(1, LADO / Math.max(imagem.width, imagem.height));
    const tela = document.createElement('canvas');
    tela.width = Math.round(imagem.width * escala);
    tela.height = Math.round(imagem.height * escala);
    const ctx = tela.getContext('2d');
    ctx.fillStyle = '#18181B'; // fundo para PNG transparente
    ctx.fillRect(0, 0, tela.width, tela.height);
    ctx.drawImage(imagem, 0, 0, tela.width, tela.height);
    imagem.close();
    const blob = await new Promise((ok) => tela.toBlob(ok, 'image/jpeg', 0.85));
    return blob && new File([blob], 'foto.jpg', { type: 'image/jpeg' });
  };

  const mantidas = () => campo.querySelectorAll('.previa-foto.existente:not(.removida)').length;
  const vagas = () => MAXIMO - mantidas() - novas.length;

  // O input de arquivo do formulário passa a ter exatamente as fotos novas (já reduzidas)
  const sincronizar = () => {
    const troca = new DataTransfer();
    novas.forEach((f) => troca.items.add(f));
    entrada.files = troca.files;
    botaoAdicionar.hidden = vagas() <= 0;
    if (!trabalhando) dica.textContent = vagas() <= 0 ? `Limite de ${MAXIMO} fotos.` : dicaPadrao;
  };

  const mostrarNova = (arquivo) => {
    const caixa = document.createElement('div');
    caixa.className = 'previa-foto nova';
    const img = document.createElement('img');
    img.alt = '';
    img.src = URL.createObjectURL(arquivo);
    const tirar = document.createElement('button');
    tirar.type = 'button';
    tirar.className = 'tirar-foto';
    tirar.setAttribute('aria-label', 'Tirar esta foto');
    tirar.textContent = '×';
    tirar.addEventListener('click', () => {
      novas = novas.filter((f) => f !== arquivo);
      URL.revokeObjectURL(img.src);
      caixa.remove();
      sincronizar();
    });
    caixa.append(img, tirar);
    previas.insertBefore(caixa, botaoAdicionar);
  };

  entrada.addEventListener('change', async () => {
    const escolhidas = [...entrada.files].filter((f) => f.type.startsWith('image/'));
    const recusadas = entrada.files.length - escolhidas.length;
    const cabem = escolhidas.slice(0, Math.max(0, vagas()));
    const sobraram = escolhidas.length - cabem.length;
    sincronizar(); // devolve ao input só as que já estavam (o change trocou tudo)
    if (!cabem.length) {
      if (sobraram) dica.textContent = `Cada avaliação pode ter no máximo ${MAXIMO} fotos.`;
      return;
    }
    trabalhando++;
    const salvar = form.querySelector('button[type="submit"]');
    salvar.disabled = true;
    dica.textContent = 'Preparando as fotos…';
    for (const original of cabem) {
      let pronta = original;
      try {
        pronta = (await reduzir(original)) || original;
      } catch { /* formato que o navegador não abre: manda o original, a API decide */ }
      if (pronta.size > 5 * 1024 * 1024) continue; // nem reduzida ficou leve: a API recusaria
      novas.push(pronta);
      mostrarNova(pronta);
    }
    trabalhando--;
    salvar.disabled = false;
    sincronizar();
    if (sobraram) dica.textContent = `Só cabem ${MAXIMO} fotos: ${sobraram} ficou de fora.`;
    else if (recusadas) dica.textContent = 'Alguns arquivos não eram imagens e ficaram de fora.';
  });

  // Fotos já salvas: o checkbox (escondido) é marcado ao clicar na foto
  campo.querySelectorAll('[data-remover-foto]').forEach((caixa) => {
    caixa.addEventListener('change', () => {
      // Desmarcar a remoção só se ainda houver vaga
      if (!caixa.checked && vagas() <= 0) {
        caixa.checked = true;
        dica.textContent = `Tire uma foto nova antes: o limite é ${MAXIMO}.`;
        return;
      }
      caixa.closest('.previa-foto').classList.toggle('removida', caixa.checked);
      sincronizar();
    });
  });

  sincronizar();
});

// ---------- Visor de fotos ----------
// Clicar numa foto de avaliação abre ela grande, por cima da página. Setas (ou deslizar no
// celular) passam para as outras fotos da mesma avaliação; Esc ou clicar fora fecha.
(() => {
  if (!document.querySelector('[data-ampliar]')) return;
  const visor = document.createElement('dialog');
  visor.className = 'visor-foto';
  visor.innerHTML = `
    <img alt="">
    <button type="button" class="visor-fechar" aria-label="Fechar">×</button>
    <button type="button" class="visor-anterior" aria-label="Foto anterior">‹</button>
    <button type="button" class="visor-proxima" aria-label="Próxima foto">›</button>
    <span class="visor-contador"></span>`;
  document.body.append(visor);
  const img = visor.querySelector('img');
  const contador = visor.querySelector('.visor-contador');
  let fotos = [];
  let atual = 0;

  const mostrar = (i) => {
    atual = (i + fotos.length) % fotos.length;
    img.src = fotos[atual];
    contador.textContent = fotos.length > 1 ? `${atual + 1} / ${fotos.length}` : '';
    visor.classList.toggle('uma-so', fotos.length < 2);
  };

  document.addEventListener('click', (e) => {
    const link = e.target.closest('[data-ampliar]');
    if (!link) return;
    e.preventDefault();
    const galeria = link.closest('[data-galeria]');
    const links = galeria ? [...galeria.querySelectorAll('[data-ampliar]')] : [link];
    fotos = links.map((a) => a.href);
    mostrar(links.indexOf(link));
    visor.showModal();
  });
  visor.querySelector('.visor-fechar').addEventListener('click', () => visor.close());
  visor.querySelector('.visor-anterior').addEventListener('click', () => mostrar(atual - 1));
  visor.querySelector('.visor-proxima').addEventListener('click', () => mostrar(atual + 1));
  visor.addEventListener('click', (e) => { if (e.target === visor) visor.close(); }); // fora da foto
  visor.addEventListener('keydown', (e) => {
    if (e.key === 'ArrowLeft') mostrar(atual - 1);
    if (e.key === 'ArrowRight') mostrar(atual + 1);
  });
  let inicioX = null;
  visor.addEventListener('touchstart', (e) => { inicioX = e.touches[0].clientX; }, { passive: true });
  visor.addEventListener('touchend', (e) => {
    if (inicioX === null || fotos.length < 2) return;
    const dx = e.changedTouches[0].clientX - inicioX;
    if (Math.abs(dx) > 50) mostrar(atual + (dx < 0 ? 1 : -1));
    inicioX = null;
  });
})();

// ---------- Curtidas e comentários ----------
// Os formulários funcionam sem JavaScript (recarregando a página). Aqui eles viram pedidos em
// segundo plano com o cabeçalho X-Parcial: o servidor responde só com o pedaço que muda.
// O "true" no fim (fase de captura) faz estes handlers rodarem antes dos outros "submit" da página
// (a troca de página e o data-confirmar), e o stopPropagation impede que eles rodem.
(() => {
  const PARCIAL = { 'X-Parcial': '1' };
  const pedir = (url, opcoes = {}) => fetch(url, { ...opcoes, headers: { ...PARCIAL, ...opcoes.headers } })
    .then((r) => { if (!r.ok) throw new Error(r.status); return r; });
  const avisar = (texto) => {
    const caixa = document.getElementById('avisos');
    if (!caixa) return;
    const aviso = document.createElement('div');
    aviso.className = 'aviso';
    aviso.textContent = texto;
    caixa.append(aviso);
    setTimeout(() => aviso.remove(), 4000);
  };

  // Curtir: o coração muda na hora (antes da resposta) e volta se der erro
  const mostrarCurtida = (form, curti, total) => {
    const botao = form.querySelector('.curtir');
    botao.classList.toggle('ativo', curti);
    botao.setAttribute('aria-pressed', String(curti));
    botao.setAttribute('aria-label', curti ? 'Descurtir' : 'Curtir');
    botao.querySelector('.contador').textContent = total;
    form.elements.curtir.value = String(!curti);
  };

  document.addEventListener('submit', async (e) => {
    const form = e.target;
    if (!form.matches('form[data-curtir]')) return;
    e.preventDefault();
    e.stopPropagation();
    const contador = form.querySelector('.contador');
    const antes = { curti: form.elements.curtir.value === 'false', total: Number(contador.textContent) };
    const curtir = !antes.curti;
    const dados = new FormData(form); // antes de mostrarCurtida, que já troca o campo para o próximo clique
    mostrarCurtida(form, curtir, antes.total + (curtir ? 1 : -1));
    const botao = form.querySelector('.curtir');
    if (curtir) {
      botao.classList.remove('pulsar');
      void botao.offsetWidth;
      botao.classList.add('pulsar');
    }
    try {
      const r = await pedir(form.action, { method: 'POST', body: dados });
      const resposta = await r.json();
      mostrarCurtida(form, resposta.euCurti, resposta.curtidas);
    } catch {
      mostrarCurtida(form, antes.curti, antes.total);
      avisar('Não deu para curtir agora. Tente de novo.');
    }
  }, true);

  // Comentários: o link abre (e fecha) a conversa embaixo do cartão, buscando-a na primeira vez
  const atualizarContador = (interacao) => {
    const conversa = interacao.querySelector('.conversa');
    const link = interacao.querySelector('[data-abrir-conversa]');
    if (!conversa || !link) return;
    const total = conversa.dataset.total;
    link.querySelector('.contador').textContent = total;
    link.setAttribute('aria-label', `Comentários (${total})`);
  };

  document.addEventListener('click', async (e) => {
    const link = e.target.closest('[data-abrir-conversa]');
    if (!link || e.button !== 0 || e.metaKey || e.ctrlKey) return;
    // Na página da avaliação a conversa já está aberta: o link (#comentarios) só desce até ela
    if (document.querySelector('.conversa-pagina')) return;
    e.preventDefault();
    const interacao = link.closest('[data-interacao]');
    const caixa = interacao.querySelector('[data-conversa]');
    const abrir = caixa.hidden;
    link.setAttribute('aria-expanded', String(abrir));
    link.classList.toggle('ativo', abrir);
    if (!abrir) {
      caixa.hidden = true;
      return;
    }
    caixa.hidden = false;
    if (!caixa.dataset.carregado) {
      caixa.innerHTML = '<p class="discreto carregando-conversa">Carregando comentários…</p>';
      try {
        const r = await pedir(link.dataset.url);
        caixa.innerHTML = await r.text();
        caixa.dataset.carregado = '1';
        atualizarContador(interacao);
      } catch {
        caixa.innerHTML = '<p class="erro-campo">Não deu para carregar os comentários.</p>';
        return;
      }
    }
    caixa.querySelector('textarea')?.focus({ preventScroll: true });
  }, true); // captura: antes do código da troca de página, que veria um link e mostraria a barra

  // Comentar e apagar: a resposta é a conversa inteira de novo, já atualizada
  document.addEventListener('submit', async (e) => {
    const form = e.target;
    if (!form.matches('form[data-comentar], form[data-apagar-comentario]')) return;
    e.preventDefault();
    e.stopPropagation();
    if (form.matches('[data-apagar-comentario]') && !confirm('Apagar este comentário?')) return;
    if (form.matches('[data-comentar]') && !form.elements.texto.value.trim()) {
      form.elements.texto.focus();
      return;
    }
    const conversa = form.closest('.conversa');
    const lugar = conversa.parentElement;
    const botao = form.querySelector('button');
    botao.disabled = true;
    try {
      const r = await pedir(form.action, { method: 'POST', body: new FormData(form) });
      conversa.outerHTML = await r.text();
      const interacao = lugar.closest('[data-interacao]');
      const nova = lugar.querySelector('.conversa');
      if (interacao) {
        atualizarContador(interacao);
      } else if (nova) {
        // Página da avaliação: a conversa fica fora do cartão, então atualiza o contador do cartão
        document.querySelectorAll('[data-abrir-conversa] .contador').forEach((c) => { c.textContent = nova.dataset.total; });
      }
      nova?.querySelector('.comentario-item:last-child')?.classList.add('novo');
      if (form.matches('[data-comentar]')) nova?.querySelector('textarea')?.focus({ preventScroll: true });
    } catch {
      botao.disabled = false;
      avisar('Não deu para enviar agora. Tente de novo.');
    }
  }, true);

  // Enter envia; Shift+Enter quebra a linha. A caixa cresce conforme o texto.
  document.addEventListener('keydown', (e) => {
    const campo = e.target;
    if (!campo.matches?.('.form-comentario textarea') || e.key !== 'Enter' || e.shiftKey || e.isComposing) return;
    e.preventDefault();
    campo.form.requestSubmit();
  });
  document.addEventListener('input', (e) => {
    const campo = e.target;
    if (!campo.matches?.('.form-comentario textarea')) return;
    campo.style.height = 'auto';
    campo.style.height = `${Math.min(campo.scrollHeight, 160)}px`;
  });
})();

// ---------- Sininho das notificações ----------
// Pergunta ao servidor quantas notificações não lidas existem ao abrir a página, a cada minuto
// e quando a aba volta a ficar visível. Se o número aumentou, o sino balança.
(() => {
  const sino = document.querySelector('[data-sininho]');
  if (!sino) return;
  const numero = sino.querySelector('.sininho-numero');
  const naPagina = sino.getAttribute('aria-current') === 'page'; // abrir a página já marca tudo como lido
  let anterior = null;

  const mostrar = (total) => {
    const tem = total > 0 && !naPagina;
    numero.hidden = !tem;
    numero.textContent = total > 99 ? '99+' : String(total);
    sino.classList.toggle('tem-novas', tem);
    sino.setAttribute('aria-label', tem ? `Notificações (${total} novas)` : 'Notificações');
    if (tem && anterior !== null && total > anterior) {
      sino.classList.remove('tocar');
      void sino.offsetWidth;
      sino.classList.add('tocar');
    }
    anterior = total;
  };

  const atualizar = async () => {
    if (document.hidden) return;
    try {
      const r = await fetch(sino.dataset.contagem, { headers: { Accept: 'application/json' } });
      if (r.ok) mostrar((await r.json()).total);
    } catch { /* sem rede: tenta de novo no próximo minuto */ }
  };

  if (!naPagina) atualizar();
  setInterval(atualizar, 60_000);
  document.addEventListener('visibilitychange', () => { if (!document.hidden) atualizar(); });
  sino.addEventListener('animationend', () => sino.classList.remove('tocar'));
})();
