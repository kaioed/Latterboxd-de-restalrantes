// O pouco de JavaScript do site: as páginas são montadas no servidor (Thymeleaf);
// aqui só ficam o mapa e pequenos detalhes de tela. Tudo funciona por atributos data-*.

const CENTRO_PADRAO = [-14.235, -51.925]; // centro do Brasil, quando não há pinos
const ZOOM_PADRAO = 4;
// Região do usuário: o mapa abre no centro da cidade (zoom 13), não nos 20 km inteiros.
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

// Página /mapa: <div data-mapa-busca="seletor dos itens">. Cada item da lista ao lado vira um pino.
// A busca e os filtros escondem itens e pinos sem recarregar; clicar num item leva até o pino.
function mapaDeBusca(el) {
  const mapa = criarMapa(el);
  const camada = L.featureGroup().addTo(mapa); // só os pinos visíveis ficam nela
  const campoBusca = document.getElementById('busca-mapa');
  const campoStatus = document.getElementById('filtro-status');
  const campoTipo = document.getElementById('filtro-tipo');
  const contagem = document.getElementById('contagem');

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

  // Região do usuário (cidade + raio). Quando existe, o mapa abre nela e não sai dela sozinho.
  const centroLat = parseFloat(el.dataset.centroLat);
  const centroLng = parseFloat(el.dataset.centroLng);
  const raioKm = parseFloat(el.dataset.raioKm);
  const regiao = Number.isFinite(centroLat) && Number.isFinite(centroLng) && Number.isFinite(raioKm)
    ? L.circle([centroLat, centroLng], {
      radius: raioKm * 1000, color: CORES.JA_FUI, weight: 1.5, fillOpacity: 0.04, interactive: false,
    })
    : null;
  if (regiao && el.dataset.circulo === 'true') regiao.addTo(mapa); // desenha o raio só em "Perto de mim"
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
    if (contagem) contagem.textContent = `${visiveis} de ${itens.length} restaurante(s)`;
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
    filtrar();
  }));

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

// <form data-confirmar="pergunta">: pede confirmação antes de enviar
document.querySelectorAll('form[data-confirmar]').forEach((form) => {
  form.addEventListener('submit', (e) => {
    if (!confirm(form.dataset.confirmar)) e.preventDefault();
  });
});

// Formulário da lista: nota e data só aparecem em "Já fui"
document.querySelectorAll('form[data-avaliacao]').forEach((form) => {
  const bloco = form.querySelector('.so-ja-fui');
  const atualizar = () => {
    bloco.hidden = form.querySelector('input[name="status"]:checked')?.value !== 'JA_FUI';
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
