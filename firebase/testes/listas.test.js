// Testes das regras da lista de presentes. Rodam no Firebase Emulator: npm test.
import { after, before, beforeEach, describe, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import {
  addDoc, collection, deleteDoc, doc, getDoc, getDocs, increment, setDoc, updateDoc, writeBatch,
} from 'firebase/firestore';

let ambiente;

before(async () => {
  ambiente = await initializeTestEnvironment({
    projectId: 'demo-meular-listas',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});
after(() => ambiente.cleanup());
beforeEach(() => ambiente.clearFirestore());

const comSenha = (uid) =>
  ambiente.authenticatedContext(uid, { email: `${uid}@exemplo.com`, firebase: { sign_in_provider: 'password' } })
    .firestore();
const anonimo = (uid = 'visitante1') =>
  ambiente.authenticatedContext(uid, { firebase: { sign_in_provider: 'anonymous' } }).firestore();
const ana = () => comSenha('ana');
const bia = () => comSenha('bia');

const SLUG = 'abcdefghijk2';

const casa = (dono = 'ana', extra = {}) => ({
  donoId: dono, membros: [dono], fase: 'VOU_ME_MUDAR', comQuem: 'SOZINHO', uf: 'BA', dataMudanca: null,
  guardarPorMesCentavos: 90000, jaGuardadoCentavos: 50000, ultimoConvite: null,
  imovel: { pretende: 'ALUGAR', tipo: 'APARTAMENTO', mobilia: 'VAZIO', quartos: 1, banheiros: 1, usoQuartos: ['DORMIR'] },
  ...extra,
});

const lista = (extra = {}) => ({
  casaId: 'c1', titulo: 'Chá da Ana', mensagem: 'Obrigada!', ativa: true,
  pix: { chave: '+5571999991234', nome: 'Ana Conceicao', cidade: 'Irece' },
  ...extra,
});

const itemLista = (extra = {}) => ({
  nome: 'Geladeira', icone: 'item_geladeira', precoCentavos: 250000, reservado: false, ...extra,
});

const reserva = (extra = {}) => ({ nome: 'Bia', mensagem: 'Com carinho', uid: 'visitante1', ...extra });

const contribuicao = (extra = {}) => ({
  nome: 'Caio', valorCentavos: 15000, mensagem: null, situacao: 'INFORMADA', uid: 'visitante1', ...extra,
});

/** Casa c1 da Ana com a lista aberta, geladeira livre e fogão reservado. */
async function preparar({ listaExtra = {}, comLista = true } = {}) {
  await ambiente.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'casas/c1'), casa('ana', comLista ? { listaSlug: SLUG } : {}));
    await setDoc(doc(db, 'casas/c2'), casa('caio'));
    if (!comLista) return;
    await setDoc(doc(db, `listas/${SLUG}`), lista(listaExtra));
    await setDoc(doc(db, `listas/${SLUG}/itens/geladeira`), itemLista());
    await setDoc(doc(db, `listas/${SLUG}/itens/fogao`), itemLista({ nome: 'Fogão', icone: 'item_fogao', reservado: true }));
    await setDoc(doc(db, `listas/${SLUG}/reservas/fogao`), reserva({ uid: 'visitante9' }));
    await setDoc(doc(db, `listas/${SLUG}/contribuicoes/p1`), contribuicao());
  });
}

/** O lote da página: cria a reserva e marca o item como reservado. */
function reservar(db, itemId, dados = reserva()) {
  const lote = writeBatch(db);
  lote.set(doc(db, `listas/${SLUG}/reservas/${itemId}`), dados);
  lote.update(doc(db, `listas/${SLUG}/itens/${itemId}`), { reservado: true });
  return lote.commit();
}

describe('ler a lista', () => {
  test('visitante anônimo lê a lista aberta e os itens pelo slug', async () => {
    await preparar();
    await assertSucceeds(getDoc(doc(anonimo(), `listas/${SLUG}`)));
    await assertSucceeds(getDocs(collection(anonimo(), `listas/${SLUG}/itens`)));
  });

  test('sem login não lê nada', async () => {
    await preparar();
    await assertFails(getDoc(doc(ambiente.unauthenticatedContext().firestore(), `listas/${SLUG}`)));
  });

  test('listar listas é negado, até para os donos', async () => {
    await preparar();
    await assertFails(getDocs(collection(anonimo(), 'listas')));
    await assertFails(getDocs(collection(ana(), 'listas')));
  });

  test('lista pausada: visitante não lê, dono lê', async () => {
    await preparar({ listaExtra: { ativa: false } });
    await assertFails(getDoc(doc(anonimo(), `listas/${SLUG}`)));
    await assertFails(getDocs(collection(anonimo(), `listas/${SLUG}/itens`)));
    await assertSucceeds(getDoc(doc(ana(), `listas/${SLUG}`)));
    await assertSucceeds(getDocs(collection(ana(), `listas/${SLUG}/itens`)));
  });

  test('lista que não existe é negada (a página mostra a mesma mensagem)', async () => {
    await preparar();
    await assertFails(getDoc(doc(anonimo(), 'listas/naoexiste123')));
  });

  test('nomes, recados e contribuições só os membros leem', async () => {
    await preparar();
    await assertFails(getDocs(collection(anonimo(), `listas/${SLUG}/reservas`)));
    await assertFails(getDoc(doc(anonimo('visitante9'), `listas/${SLUG}/reservas/fogao`)));
    await assertFails(getDocs(collection(anonimo(), `listas/${SLUG}/contribuicoes`)));
    await assertFails(getDocs(collection(bia(), `listas/${SLUG}/reservas`)));
    await assertSucceeds(getDocs(collection(ana(), `listas/${SLUG}/reservas`)));
    await assertSucceeds(getDocs(collection(ana(), `listas/${SLUG}/contribuicoes`)));
  });
});

describe('criar e editar a lista', () => {
  async function criar(db, slug = SLUG, dados = lista(), casaId = 'c1') {
    const lote = writeBatch(db);
    lote.set(doc(db, `listas/${slug}`), dados);
    lote.set(doc(db, `listas/${slug}/itens/geladeira`), itemLista());
    lote.update(doc(db, `casas/${casaId}`), { listaSlug: slug });
    return lote.commit();
  }

  test('membro cria a lista com itens e grava o slug na casa, num lote', async () => {
    await preparar({ comLista: false });
    await assertSucceeds(criar(ana()));
  });

  test('quem não é membro não cria lista para a casa', async () => {
    await preparar({ comLista: false });
    await assertFails(criar(bia()));
    await assertFails(criar(anonimo()));
  });

  test('slug curto ou com caracteres estranhos é recusado', async () => {
    await preparar({ comLista: false });
    await assertFails(criar(ana(), 'curto'));
    await assertFails(criar(ana(), 'ABCDEFGHIJK2'));
  });

  test('a casa não aponta para a lista de outra casa', async () => {
    await preparar({ comLista: false });
    await ambiente.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), 'listas/listadocaio1'), lista({ casaId: 'c2' })));
    await assertFails(updateDoc(doc(ana(), 'casas/c1'), { listaSlug: 'listadocaio1' }));
  });

  test('o slug da casa não troca depois de gravado', async () => {
    await preparar();
    await ambiente.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), 'listas/outralista12'), lista()));
    await assertFails(updateDoc(doc(ana(), 'casas/c1'), { listaSlug: 'outralista12' }));
  });

  test('casa nova não nasce com lista', async () => {
    await assertFails(setDoc(doc(ana(), 'casas/c9'), casa('ana', { listaSlug: SLUG })));
    await assertSucceeds(setDoc(doc(ana(), 'casas/c9'), casa('ana', { listaSlug: null })));
  });

  test('membro pausa, reabre, muda o texto e coloca o Pix depois', async () => {
    await preparar({ listaExtra: { pix: null } });
    await assertSucceeds(updateDoc(doc(ana(), `listas/${SLUG}`), { ativa: false }));
    await assertSucceeds(updateDoc(doc(ana(), `listas/${SLUG}`), { ativa: true, titulo: 'Chá novo' }));
    await assertSucceeds(updateDoc(doc(ana(), `listas/${SLUG}`), {
      pix: { chave: '12345678900', nome: 'Ana', cidade: 'Irece' },
    }));
  });

  test('limites de tamanho e tipo da lista', async () => {
    await preparar();
    const db = ana();
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { titulo: '' }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { titulo: 'a'.repeat(61) }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { mensagem: 'a'.repeat(281) }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { ativa: 'sim' }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { casaId: 'c2' }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { extra: 1 }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { pix: { chave: 'x', nome: 'a'.repeat(26), cidade: 'Irece' } }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { pix: { chave: 'x', nome: 'Ana', cidade: 'Feira de Santana' } }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { pix: { chave: 'x', nome: 'João', cidade: 'Irece' } }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { pix: { chave: 'a'.repeat(78), nome: 'Ana', cidade: 'Irece' } }));
  });

  test('visitante não muda título, mensagem, pausa nem Pix', async () => {
    await preparar();
    const db = anonimo();
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { titulo: 'Outro' }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { ativa: false }));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}`), { pix: { chave: 'golpe@x.com', nome: 'Golpe', cidade: 'X' } }));
    await assertFails(updateDoc(doc(bia(), `listas/${SLUG}`), { titulo: 'Outro' }));
  });

  test('membro tira item livre; item reservado não sai', async () => {
    await preparar();
    await assertSucceeds(deleteDoc(doc(ana(), `listas/${SLUG}/itens/geladeira`)));
    await assertFails(deleteDoc(doc(ana(), `listas/${SLUG}/itens/fogao`)));
    await assertFails(deleteDoc(doc(anonimo(), `listas/${SLUG}/itens/geladeira`)));
  });

  test('item da lista: limites e imagem só com nome de arquivo', async () => {
    await preparar();
    const db = ana();
    await assertSucceeds(setDoc(doc(db, `listas/${SLUG}/itens/panela`), itemLista({ precoCentavos: null })));
    await assertFails(setDoc(doc(db, `listas/${SLUG}/itens/a`), itemLista({ icone: '../x' })));
    await assertFails(setDoc(doc(db, `listas/${SLUG}/itens/b`), itemLista({ icone: '<img>' })));
    await assertFails(setDoc(doc(db, `listas/${SLUG}/itens/c`), itemLista({ nome: 'a'.repeat(81) })));
    await assertFails(setDoc(doc(db, `listas/${SLUG}/itens/d`), itemLista({ precoCentavos: -1 })));
    await assertFails(setDoc(doc(db, `listas/${SLUG}/itens/e`), itemLista({ precoCentavos: 10.5 })));
    await assertFails(setDoc(doc(db, `listas/${SLUG}/itens/f`), itemLista({ reservado: true })));
    await assertFails(setDoc(doc(anonimo(), `listas/${SLUG}/itens/g`), itemLista()));
  });
});

describe('reservar', () => {
  test('visitante reserva: reserva e item no mesmo lote', async () => {
    await preparar();
    await assertSucceeds(reservar(anonimo(), 'geladeira'));
  });

  test('recado é opcional', async () => {
    await preparar();
    await assertSucceeds(reservar(anonimo(), 'geladeira', reserva({ mensagem: null })));
  });

  test('só a reserva, sem marcar o item, é recusada', async () => {
    await preparar();
    await assertFails(setDoc(doc(anonimo(), `listas/${SLUG}/reservas/geladeira`), reserva()));
  });

  test('só marcar o item, sem a reserva, é recusado', async () => {
    await preparar();
    await assertFails(updateDoc(doc(anonimo(), `listas/${SLUG}/itens/geladeira`), { reservado: true }));
  });

  test('duas pessoas não reservam o mesmo item', async () => {
    await preparar();
    await assertSucceeds(reservar(anonimo('visitante1'), 'geladeira'));
    await assertFails(reservar(anonimo('visitante2'), 'geladeira', reserva({ uid: 'visitante2' })));
    // Item que já veio reservado também não.
    await assertFails(reservar(anonimo('visitante2'), 'fogao', reserva({ uid: 'visitante2' })));
  });

  test('não reserva em nome de outra pessoa', async () => {
    await preparar();
    await assertFails(reservar(anonimo('visitante1'), 'geladeira', reserva({ uid: 'outro' })));
  });

  test('lista pausada não aceita reserva', async () => {
    await preparar({ listaExtra: { ativa: false } });
    await assertFails(reservar(anonimo(), 'geladeira'));
  });

  test('limites da reserva', async () => {
    await preparar();
    await assertFails(reservar(anonimo(), 'geladeira', reserva({ nome: '' })));
    await assertFails(reservar(anonimo(), 'geladeira', reserva({ nome: 'a'.repeat(61) })));
    await assertFails(reservar(anonimo(), 'geladeira', reserva({ mensagem: 'a'.repeat(281) })));
    await assertFails(reservar(anonimo(), 'geladeira', reserva({ mensagem: 12 })));
    await assertFails(reservar(anonimo(), 'geladeira', { ...reserva(), extra: 'x' }));
  });

  test('ao reservar, o visitante não muda nome nem preço', async () => {
    await preparar();
    const db = anonimo();
    const lote = writeBatch(db);
    lote.set(doc(db, `listas/${SLUG}/reservas/geladeira`), reserva());
    lote.update(doc(db, `listas/${SLUG}/itens/geladeira`), { reservado: true, precoCentavos: 1 });
    await assertFails(lote.commit());
    await assertFails(updateDoc(doc(db, `listas/${SLUG}/itens/geladeira`), { nome: 'Outro' }));
  });

  test('visitante não cancela reserva', async () => {
    await preparar();
    const db = anonimo('visitante9');
    const lote = writeBatch(db);
    lote.delete(doc(db, `listas/${SLUG}/reservas/fogao`));
    lote.update(doc(db, `listas/${SLUG}/itens/fogao`), { reservado: false });
    await assertFails(lote.commit());
  });

  test('membro cancela: apaga a reserva e libera o item no mesmo lote', async () => {
    await preparar();
    const db = ana();
    await assertFails(deleteDoc(doc(db, `listas/${SLUG}/reservas/fogao`)));
    await assertFails(updateDoc(doc(db, `listas/${SLUG}/itens/fogao`), { reservado: false }));
    const lote = writeBatch(db);
    lote.delete(doc(db, `listas/${SLUG}/reservas/fogao`));
    lote.update(doc(db, `listas/${SLUG}/itens/fogao`), { reservado: false });
    await assertSucceeds(lote.commit());
  });
});

describe('contribuir com Pix', () => {
  const caminho = `listas/${SLUG}/contribuicoes`;

  test('"Já fiz o Pix" registra como INFORMADA', async () => {
    await preparar();
    await assertSucceeds(addDoc(collection(anonimo(), caminho), contribuicao()));
    await assertSucceeds(addDoc(collection(anonimo(), caminho), contribuicao({ mensagem: 'Felicidades!' })));
  });

  test('visitante não cria contribuição já confirmada', async () => {
    await preparar();
    await assertFails(addDoc(collection(anonimo(), caminho), contribuicao({ situacao: 'CONFIRMADA' })));
  });

  test('limites de valor, nome e recado', async () => {
    await preparar();
    const db = anonimo();
    await assertFails(addDoc(collection(db, caminho), contribuicao({ valorCentavos: 0 })));
    await assertFails(addDoc(collection(db, caminho), contribuicao({ valorCentavos: -100 })));
    await assertFails(addDoc(collection(db, caminho), contribuicao({ valorCentavos: 10000001 })));
    await assertFails(addDoc(collection(db, caminho), contribuicao({ valorCentavos: 10.5 })));
    await assertFails(addDoc(collection(db, caminho), contribuicao({ valorCentavos: '150' })));
    await assertFails(addDoc(collection(db, caminho), contribuicao({ nome: 'a'.repeat(61) })));
    await assertFails(addDoc(collection(db, caminho), contribuicao({ mensagem: 'a'.repeat(281) })));
    await assertFails(addDoc(collection(db, caminho), contribuicao({ uid: 'outro' })));
    await assertFails(addDoc(collection(db, caminho), { ...contribuicao(), extra: 1 }));
  });

  test('sem Pix na lista ou com a lista pausada, não aceita', async () => {
    await preparar({ listaExtra: { pix: null } });
    await assertFails(addDoc(collection(anonimo(), caminho), contribuicao()));
    await ambiente.withSecurityRulesDisabled((ctx) =>
      updateDoc(doc(ctx.firestore(), `listas/${SLUG}`), { pix: lista().pix, ativa: false }));
    await assertFails(addDoc(collection(anonimo(), caminho), contribuicao()));
  });

  test('visitante não confirma; membro confirma e soma ao guardado no mesmo lote', async () => {
    await preparar();
    await assertFails(updateDoc(doc(anonimo(), `${caminho}/p1`), { situacao: 'CONFIRMADA' }));
    const db = ana();
    const lote = writeBatch(db);
    lote.update(doc(db, `${caminho}/p1`), { situacao: 'CONFIRMADA' });
    lote.update(doc(db, 'casas/c1'), { jaGuardadoCentavos: increment(15000) });
    await assertSucceeds(lote.commit());
  });

  test('confirmar de novo é recusado inteiro: o valor não soma duas vezes', async () => {
    await preparar();
    const db = ana();
    const confirmarESomar = () => {
      const lote = writeBatch(db);
      lote.update(doc(db, `${caminho}/p1`), { situacao: 'CONFIRMADA' });
      lote.update(doc(db, 'casas/c1'), { jaGuardadoCentavos: increment(15000) });
      return lote.commit();
    };
    await assertSucceeds(confirmarESomar());
    await assertFails(confirmarESomar());
    let guardado;
    await ambiente.withSecurityRulesDisabled(async (ctx) => {
      guardado = (await getDoc(doc(ctx.firestore(), 'casas/c1'))).data().jaGuardadoCentavos;
    });
    if (guardado !== 65000) throw new Error(`guardado deveria ser 65000, veio ${guardado}`);
  });

  test('membro não muda valor nem nome da contribuição', async () => {
    await preparar();
    await assertFails(updateDoc(doc(ana(), `${caminho}/p1`), { valorCentavos: 1 }));
    await assertFails(updateDoc(doc(ana(), `${caminho}/p1`), { situacao: 'CONFIRMADA', nome: 'Outro' }));
  });
});

describe('a página nunca lê a casa', () => {
  test('visitante anônimo não lê a casa, os cômodos nem os itens', async () => {
    await preparar();
    await assertFails(getDoc(doc(anonimo(), 'casas/c1')));
    await assertFails(getDocs(collection(anonimo(), 'casas/c1/itens')));
  });
});
