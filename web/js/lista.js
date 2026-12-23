// Página pública da lista de presentes. Lê só listas/{slug} e os itens dela, nunca a casa.
// Quem visita entra com login anônimo, sem perceber, só para as regras saberem quem reservou.
// Todo texto vindo do banco entra com textContent: nunca vira HTML.
import { initializeApp } from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-app.js';
import {
  browserLocalPersistence, connectAuthEmulator, indexedDBLocalPersistence, initializeAuth, signInAnonymously,
} from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-auth.js';
import {
  addDoc, collection, connectFirestoreEmulator, doc, getFirestore, onSnapshot, writeBatch,
} from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js';
import { configFirebase } from './config.js';
import { gerarBrCode } from './brcode.js';
import qrcode from './vendor/qrcode.mjs';

const NOME_MAXIMO = 60;
const RECADO_MAXIMO = 280;
const VALOR_MAXIMO_CENTAVOS = 10_000_000; // R$ 100.000,00, como nas regras
const ICONE_PADRAO = 'geral_caixa';

const $ = (id) => document.getElementById(id);
const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const moedaRedonda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 });

const app = initializeApp(configFirebase);
// Sem o resolvedor de pop-up: login anônimo não precisa, e assim nenhum iframe é carregado.
const auth = initializeAuth(app, { persistence: [indexedDBLocalPersistence, browserLocalPersistence] });
const db = getFirestore(app);

// Aberta no computador (ou no emulador do Android) durante os testes: usa o Firebase Emulator.
const host = location.hostname;
if (['localhost', '127.0.0.1', '10.0.2.2'].includes(host)) {
  connectAuthEmulator(auth, `http://${host}:9099`, { disableWarnings: true });
  connectFirestoreEmulator(db, host, 8080);
}

const estado = { slug: null, lista: null, itens: [], itemAtual: null, valorCentavos: null };

function mostrar(secao) {
  for (const id of ['carregando', 'indisponivel', 'erro-conexao', 'lista']) $(id).hidden = id !== secao;
}

/** O slug vem de /l/{slug}. Também aceita ?l={slug}, para testar sem o redirecionamento do Hosting. */
function lerSlug() {
  const doCaminho = location.pathname.match(/^\/l\/([a-z0-9]{12})\/?$/);
  const daBusca = new URLSearchParams(location.search).get('l');
  const slug = doCaminho?.[1] ?? daBusca;
  return slug && /^[a-z0-9]{12}$/.test(slug) ? slug : null;
}

/** "1.234,56", "150" ou "R$ 99,9" em centavos inteiros; null se não for um valor. */
function lerReais(texto) {
  let limpo = String(texto).replace(/R\$|\s/g, '');
  if (limpo.includes(',')) limpo = limpo.replace(/\./g, '').replace(',', '.');
  if (!/^\d{1,9}(\.\d{1,2})?$/.test(limpo)) return null;
  const [reais, centavos = ''] = limpo.split('.');
  return Number(reais) * 100 + Number(centavos.padEnd(2, '0'));
}

function caminhoImagem(icone) {
  return `/img/${/^[a-z0-9_]{1,60}$/.test(icone ?? '') ? icone : ICONE_PADRAO}.webp`;
}

// ---------- lista e itens ----------

function desenharLista() {
  const { lista } = estado;
  document.title = `${lista.titulo} · Lista de presentes`;
  $('titulo').textContent = lista.titulo;
  $('mensagem').textContent = lista.mensagem ?? '';
  $('mensagem').hidden = !lista.mensagem;
  $('pix-geral').hidden = !lista.pix;
  desenharItens();
}

function desenharItens() {
  const ul = $('itens');
  const modelo = $('modelo-item');
  ul.replaceChildren();
  // Disponíveis primeiro, depois por nome.
  const itens = [...estado.itens].sort((a, b) => (a.reservado - b.reservado) || a.nome.localeCompare(b.nome, 'pt-BR'));
  $('sem-itens').hidden = itens.length > 0;

  for (const item of itens) {
    const li = modelo.content.firstElementChild.cloneNode(true);
    const img = li.querySelector('.item-imagem');
    img.src = caminhoImagem(item.icone);
    img.addEventListener('error', () => { if (!img.src.endsWith(`${ICONE_PADRAO}.webp`)) img.src = caminhoImagem(ICONE_PADRAO); }, { once: true });
    li.querySelector('.item-nome').textContent = item.nome;
    li.querySelector('.item-preco').textContent = Number.isInteger(item.precoCentavos)
      ? `Preço aproximado: ${moedaRedonda.format(item.precoCentavos / 100)}`
      : 'Sem preço aproximado';
    const estadoItem = li.querySelector('.item-estado');
    const reservar = li.querySelector('.acao-reservar');
    const pix = li.querySelector('.acao-pix');
    if (item.reservado) {
      li.classList.add('reservado');
      estadoItem.textContent = 'Já reservado';
      reservar.remove();
      pix.remove();
    } else {
      estadoItem.textContent = 'Disponível';
      reservar.addEventListener('click', () => abrirReserva(item));
      reservar.setAttribute('aria-label', `Vou dar: ${item.nome}`);
      if (estado.lista?.pix) {
        pix.addEventListener('click', () => abrirPix(item));
        pix.setAttribute('aria-label', `Contribuir com Pix para: ${item.nome}`);
      } else {
        pix.remove();
      }
    }
    ul.append(li);
  }
}

// ---------- diálogos ----------

function prepararFechar(dialogo) {
  for (const botao of dialogo.querySelectorAll('.fechar')) botao.addEventListener('click', () => dialogo.close());
}

function textoOpcional(valor) {
  const limpo = valor.trim();
  return limpo ? limpo.slice(0, RECADO_MAXIMO) : null;
}

function mensagemDeErro(erro, padrao) {
  return erro?.code === 'permission-denied' ? padrao : 'Não deu para salvar. Confira a internet e tente de novo.';
}

// Reserva: cria a reserva e marca o item no mesmo lote. As regras recusam se alguém já reservou.
function abrirReserva(item) {
  estado.itemAtual = item;
  $('reserva-item').textContent = item.nome;
  $('form-reserva').reset();
  $('reserva-erro').hidden = true;
  $('reserva-ok').hidden = true;
  $('reserva-enviar').hidden = false;
  $('reserva-enviar').disabled = false;
  $('dialogo-reserva').showModal();
  $('reserva-nome').focus();
}

async function enviarReserva(evento) {
  evento.preventDefault();
  const item = estado.itemAtual;
  const nome = $('reserva-nome').value.trim();
  const erro = $('reserva-erro');
  if (!nome || nome.length > NOME_MAXIMO) {
    erro.textContent = 'Escreva seu nome, para os donos saberem quem vai dar.';
    erro.hidden = false;
    $('reserva-nome').focus();
    return;
  }
  erro.hidden = true;
  $('reserva-enviar').disabled = true;
  try {
    const lote = writeBatch(db);
    lote.set(doc(db, 'listas', estado.slug, 'reservas', item.id), {
      nome, mensagem: textoOpcional($('reserva-recado').value), uid: auth.currentUser.uid,
    });
    lote.update(doc(db, 'listas', estado.slug, 'itens', item.id), { reservado: true });
    await lote.commit();
    $('reserva-ok').textContent = `Pronto! ${item.nome} ficou reservado. Os donos da lista vão ver seu nome.`;
    $('reserva-ok').hidden = false;
    $('reserva-enviar').hidden = true;
  } catch (e) {
    erro.textContent = mensagemDeErro(e, 'Alguém acabou de reservar este item, ou a lista foi pausada.');
    erro.hidden = false;
    $('reserva-enviar').disabled = false;
  }
}

// Pix: valor livre ou o preço do item → QR Code e copia e cola → "Já fiz o Pix".
function passoPix(nome) {
  for (const id of ['pix-passo-valor', 'pix-passo-codigo', 'pix-passo-aviso', 'pix-passo-fim']) $(id).hidden = id !== nome;
}

function abrirPix(item = null) {
  const { pix } = estado.lista;
  estado.itemAtual = item;
  $('pix-para').textContent = item ? `Para: ${item.nome}` : 'Valor livre';
  $('pix-valor').value = item && Number.isInteger(item.precoCentavos)
    ? moeda.format(item.precoCentavos / 100).replace(/R\$\s?/, '')
    : '';
  $('pix-valor-erro').hidden = true;
  $('pix-aviso-erro').hidden = true;
  $('pix-copiado').hidden = true;
  $('pix-passo-aviso').reset();
  $('pix-avisar').disabled = false;
  $('pix-titulo').textContent = `Pix para ${pix.nome}`;
  passoPix('pix-passo-valor');
  $('dialogo-pix').showModal();
  $('pix-valor').focus();
}

function gerarCodigo(evento) {
  evento.preventDefault();
  const centavos = lerReais($('pix-valor').value);
  const erro = $('pix-valor-erro');
  if (centavos == null || centavos < 1 || centavos > VALOR_MAXIMO_CENTAVOS) {
    erro.textContent = 'Digite um valor entre R$ 0,01 e R$ 100.000,00.';
    erro.hidden = false;
    return;
  }
  const { pix } = estado.lista;
  let codigo;
  try {
    codigo = gerarBrCode({ chave: pix.chave, nome: pix.nome, cidade: pix.cidade, valorCentavos: centavos });
  } catch {
    erro.textContent = 'Os dados do Pix desta lista estão incompletos. Avise os donos.';
    erro.hidden = false;
    return;
  }
  estado.valorCentavos = centavos;
  $('pix-resumo').textContent = `${moeda.format(centavos / 100)} para ${pix.nome} (${pix.cidade})`;
  $('pix-copia-cola').value = codigo;
  desenharQr($('pix-qr'), codigo);
  passoPix('pix-passo-codigo');
  $('pix-copiar').focus();
}

/** Desenha o QR Code no canvas, módulo por módulo, com a margem de 4 módulos que a norma pede. */
function desenharQr(canvas, texto) {
  const qr = qrcode(0, 'M');
  qr.addData(texto, 'Byte');
  qr.make();
  const modulos = qr.getModuleCount();
  const margem = 4;
  const escala = 8;
  const lado = (modulos + margem * 2) * escala;
  canvas.width = lado;
  canvas.height = lado;
  const ctx = canvas.getContext('2d');
  ctx.fillStyle = '#fff';
  ctx.fillRect(0, 0, lado, lado);
  ctx.fillStyle = '#000';
  for (let linha = 0; linha < modulos; linha++) {
    for (let coluna = 0; coluna < modulos; coluna++) {
      if (qr.isDark(linha, coluna)) ctx.fillRect((coluna + margem) * escala, (linha + margem) * escala, escala, escala);
    }
  }
}

async function copiarCodigo() {
  const campo = $('pix-copia-cola');
  try {
    await navigator.clipboard.writeText(campo.value);
  } catch {
    campo.select();
    document.execCommand('copy');
  }
  $('pix-copiado').hidden = false;
}

async function avisarPix(evento) {
  evento.preventDefault();
  const nome = $('pix-nome').value.trim();
  const erro = $('pix-aviso-erro');
  if (!nome || nome.length > NOME_MAXIMO) {
    erro.textContent = 'Escreva seu nome, para os donos saberem quem fez o Pix.';
    erro.hidden = false;
    $('pix-nome').focus();
    return;
  }
  erro.hidden = true;
  $('pix-avisar').disabled = true;
  try {
    await addDoc(collection(db, 'listas', estado.slug, 'contribuicoes'), {
      nome,
      valorCentavos: estado.valorCentavos,
      mensagem: textoOpcional($('pix-recado').value),
      situacao: 'INFORMADA',
      uid: auth.currentUser.uid,
    });
    passoPix('pix-passo-fim');
  } catch (e) {
    erro.textContent = mensagemDeErro(e, 'A lista foi pausada pelos donos. Seu Pix continua valendo: avise quem enviou o link.');
    erro.hidden = false;
    $('pix-avisar').disabled = false;
  }
}

// ---------- início ----------

function ligarEventos() {
  prepararFechar($('dialogo-reserva'));
  prepararFechar($('dialogo-pix'));
  $('form-reserva').addEventListener('submit', enviarReserva);
  $('pix-passo-valor').addEventListener('submit', gerarCodigo);
  $('pix-copiar').addEventListener('click', copiarCodigo);
  $('pix-ja-fiz').addEventListener('click', () => { passoPix('pix-passo-aviso'); $('pix-nome').focus(); });
  $('pix-passo-aviso').addEventListener('submit', avisarPix);
  $('contribuir-livre').addEventListener('click', () => abrirPix(null));
}

async function iniciar() {
  ligarEventos();
  estado.slug = lerSlug();
  if (!estado.slug) {
    mostrar('indisponivel');
    return;
  }
  try {
    await signInAnonymously(auth);
  } catch {
    mostrar('erro-conexao');
    return;
  }

  // Lista inexistente ou pausada: as regras negam a leitura, e a página mostra a mesma mensagem.
  onSnapshot(doc(db, 'listas', estado.slug), (foto) => {
    if (!foto.exists()) {
      mostrar('indisponivel');
      return;
    }
    estado.lista = foto.data();
    desenharLista();
    mostrar('lista');
  }, () => mostrar('indisponivel'));

  onSnapshot(collection(db, 'listas', estado.slug, 'itens'), (foto) => {
    estado.itens = foto.docs.map((d) => ({ id: d.id, ...d.data() }));
    if (estado.lista) desenharItens();
  }, () => {});
}

iniciar();
