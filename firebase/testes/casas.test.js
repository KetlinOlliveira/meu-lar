// Testes das regras de casas/{casaId}, cômodos e itens. Rodam no Firebase Emulator: npm test.
import { after, before, beforeEach, describe, test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import {
  collection, deleteDoc, doc, getDoc, getDocs, query, setDoc, updateDoc, where, writeBatch, Timestamp,
} from 'firebase/firestore';

let ambiente;

before(async () => {
  ambiente = await initializeTestEnvironment({
    // Projeto próprio: os arquivos de teste rodam em paralelo e um não apaga os dados do outro.
    projectId: 'demo-meular-casas',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});
after(() => ambiente.cleanup());
beforeEach(() => ambiente.clearFirestore());

const comSenha = (uid) =>
  ambiente.authenticatedContext(uid, { email: `${uid}@exemplo.com`, firebase: { sign_in_provider: 'password' } })
    .firestore();
const ana = () => comSenha('ana');
const bia = () => comSenha('bia');
const visitanteAnonimo = () =>
  ambiente.authenticatedContext('visitante', { firebase: { sign_in_provider: 'anonymous' } }).firestore();

const casaDa = (uid, extra = {}) => ({
  donoId: uid,
  membros: [uid],
  fase: 'VOU_ME_MUDAR',
  comQuem: 'PARCEIRO',
  uf: 'BA',
  dataMudanca: '2027-07-15',
  guardarPorMesCentavos: 90000,
  jaGuardadoCentavos: 0,
  ultimoConvite: null,
  imovel: {
    pretende: 'ALUGAR', tipo: 'APARTAMENTO', mobilia: 'VAZIO', quartos: 2, banheiros: 1,
    usoQuartos: ['DORMIR', 'ESCRITORIO'],
  },
  ...extra,
});

const comodo = (nome, ordem, tipo = 'cozinha') => ({ tipo, nome, ordem });

const itemDe = (uid, comodoId, catalogoId, extra = {}) => ({
  comodoId,
  catalogoId,
  nome: catalogoId,
  prioridade: 'ESSENCIAL',
  ordem: 1,
  situacao: 'FALTA',
  origem: 'CATALOGO',
  precoEstimadoCentavos: 10000,
  precoEditadoCentavos: null,
  valorPagoCentavos: null,
  descontadoDoGuardadoCentavos: 0,
  resolvidoEm: null,
  atualizadoPor: uid,
  ...extra,
});

const usuarioDe = (uid) => ({ nome: uid, email: `${uid}@exemplo.com`, casaAtivaId: null });

/** Grava direto, ignorando as regras, para montar a situação do teste. */
async function preparar(caminho, dados) {
  await ambiente.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), caminho), dados));
}

/** A casa da Ana já gravada, com um cômodo e um item. */
async function prepararCasaDaAna() {
  await preparar('usuarios/ana', { ...usuarioDe('ana'), casaAtivaId: 'casaAna' });
  await preparar('casas/casaAna', casaDa('ana'));
  await preparar('casas/casaAna/comodos/cozinha', comodo('Cozinha', 0));
  await preparar('casas/casaAna/itens/cozinha_fogao', itemDe('ana', 'cozinha', 'fogao'));
}

/**
 * O mesmo lote que o app grava ao concluir o questionário: casa, cômodos, itens e,
 * por último, casaAtivaId. tamanhoMaximo = o maior imóvel que o questionário aceita.
 */
function loteDoQuestionario(db, uid, casaId, { tamanhoMaximo = false } = {}) {
  const lote = writeBatch(db);
  const quartos = tamanhoMaximo ? 6 : 1;
  const banheiros = tamanhoMaximo ? 5 : 1;
  lote.set(doc(db, `casas/${casaId}`), casaDa(uid, {
    imovel: {
      pretende: 'COMPRAR', tipo: 'CASA', mobilia: 'SEMI', quartos, banheiros,
      usoQuartos: Array.from({ length: quartos }, () => 'DORMIR'),
    },
  }));

  const comodos = [['cozinha', 27], ['sala', 9], ['area_servico', 8]];
  for (let q = 1; q <= quartos; q++) comodos.push([`quarto_${q}`, 12]);
  for (let b = 1; b <= banheiros; b++) comodos.push([`banheiro_${b}`, 8]);

  comodos.forEach(([comodoId, quantidade], ordem) => {
    lote.set(doc(db, `casas/${casaId}/comodos/${comodoId}`), comodo(comodoId, ordem, comodoId.split('_')[0]));
    for (let n = 0; n < quantidade; n++) {
      const catalogoId = `item${n}`;
      lote.set(
        doc(db, `casas/${casaId}/itens/${comodoId}_${catalogoId}`),
        itemDe(uid, comodoId, catalogoId, n === 0 ? { situacao: 'JA_TENHO', origem: 'IMOVEL' } : {}),
      );
    }
  });

  lote.update(doc(db, `usuarios/${uid}`), { casaAtivaId: casaId });
  return lote;
}

describe('lote do questionário', () => {
  test('casa, cômodos, itens e casaAtivaId gravam juntos no mesmo lote', async () => {
    await preparar('usuarios/ana', usuarioDe('ana'));
    await assertSucceeds(loteDoQuestionario(ana(), 'ana', 'casaNova').commit());

    const db = ana();
    assert.equal((await getDoc(doc(db, 'usuarios/ana'))).data().casaAtivaId, 'casaNova');
    assert.equal((await getDocs(collection(db, 'casas/casaNova/itens'))).size, 64);
  });

  test('o maior imóvel aceito (6 quartos, 5 banheiros) cabe em um lote só', async () => {
    await preparar('usuarios/ana', usuarioDe('ana'));
    await assertSucceeds(loteDoQuestionario(ana(), 'ana', 'casaGrande', { tamanhoMaximo: true }).commit());
    assert.equal((await getDocs(collection(ana(), 'casas/casaGrande/itens'))).size, 156);
  });

  test('repetir o mesmo lote (dois toques em Concluir) não cria outra casa e não falha', async () => {
    await preparar('usuarios/ana', usuarioDe('ana'));
    await assertSucceeds(loteDoQuestionario(ana(), 'ana', 'casaNova').commit());
    await assertSucceeds(loteDoQuestionario(ana(), 'ana', 'casaNova').commit());
    const casas = await getDocs(query(collection(ana(), 'casas'), where('membros', 'array-contains', 'ana')));
    assert.equal(casas.size, 1);
  });

  test('sem a casa no lote, o item é recusado', async () => {
    await assertFails(setDoc(doc(ana(), 'casas/naoExiste/itens/cozinha_fogao'), itemDe('ana', 'cozinha', 'fogao')));
    await assertFails(setDoc(doc(ana(), 'casas/naoExiste/comodos/cozinha'), comodo('Cozinha', 0)));
  });

  test('lote com casa de outra pessoa como dono é recusado inteiro', async () => {
    await preparar('usuarios/ana', usuarioDe('ana'));
    const db = ana();
    const lote = writeBatch(db);
    lote.set(doc(db, 'casas/golpe'), casaDa('bia'));
    lote.set(doc(db, 'casas/golpe/itens/cozinha_fogao'), itemDe('ana', 'cozinha', 'fogao'));
    await assertFails(lote.commit());
    await ambiente.withSecurityRulesDisabled(async (ctx) => {
      assert.equal((await getDoc(doc(ctx.firestore(), 'casas/golpe/itens/cozinha_fogao'))).exists(), false);
    });
  });
});

describe('criar casas/{casaId}', () => {
  test('dono cria a própria casa', async () => {
    await assertSucceeds(setDoc(doc(ana(), 'casas/c1'), casaDa('ana')));
  });

  test('campos opcionais vazios são aceitos', async () => {
    await assertSucceeds(
      setDoc(doc(ana(), 'casas/c1'), casaDa('ana', { dataMudanca: null, guardarPorMesCentavos: null })),
    );
  });

  test('não cria casa em nome de outra pessoa nem com outro membro', async () => {
    await assertFails(setDoc(doc(ana(), 'casas/c1'), casaDa('bia')));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), casaDa('ana', { membros: ['ana', 'bia'] })));
  });

  test('login anônimo não cria casa', async () => {
    await assertFails(setDoc(doc(visitanteAnonimo(), 'casas/c1'), casaDa('visitante')));
  });

  test('valores fora da lista são recusados', async () => {
    await assertFails(setDoc(doc(ana(), 'casas/c1'), casaDa('ana', { fase: 'MUDANDO' })));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), casaDa('ana', { uf: 'XX' })));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), casaDa('ana', { guardarPorMesCentavos: 0 })));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), casaDa('ana', { jaGuardadoCentavos: null })));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), casaDa('ana', { jaGuardadoCentavos: 10.5 })));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), casaDa('ana', { dataMudanca: '15/07/2027' })));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), casaDa('ana', { ultimoConvite: 'abc' })));
  });

  test('imóvel fora dos limites é recusado', async () => {
    const imovel = casaDa('ana').imovel;
    const com = (mudanca) => casaDa('ana', { imovel: { ...imovel, ...mudanca } });
    await assertFails(setDoc(doc(ana(), 'casas/c1'), com({ quartos: 0, usoQuartos: [] })));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), com({ quartos: 7, usoQuartos: Array(7).fill('DORMIR') })));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), com({ banheiros: 0 })));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), com({ usoQuartos: ['ESCRITORIO', 'DORMIR'] })));
    await assertFails(setDoc(doc(ana(), 'casas/c1'), com({ usoQuartos: ['DORMIR'] })));
  });

  test('campo a mais é recusado', async () => {
    await assertFails(setDoc(doc(ana(), 'casas/c1'), casaDa('ana', { admin: true })));
  });
});

describe('ler a casa e o que está dentro dela', () => {
  test('membro lê casa, cômodos e itens', async () => {
    await prepararCasaDaAna();
    await assertSucceeds(getDoc(doc(ana(), 'casas/casaAna')));
    await assertSucceeds(getDocs(collection(ana(), 'casas/casaAna/comodos')));
    await assertSucceeds(getDocs(collection(ana(), 'casas/casaAna/itens')));
  });

  test('outra pessoa não lê a casa, os cômodos nem os itens', async () => {
    await prepararCasaDaAna();
    await assertFails(getDoc(doc(bia(), 'casas/casaAna')));
    await assertFails(getDoc(doc(bia(), 'casas/casaAna/comodos/cozinha')));
    await assertFails(getDoc(doc(bia(), 'casas/casaAna/itens/cozinha_fogao')));
    await assertFails(getDocs(collection(bia(), 'casas/casaAna/comodos')));
    await assertFails(getDocs(collection(bia(), 'casas/casaAna/itens')));
  });

  test('anônimo não lê', async () => {
    await prepararCasaDaAna();
    await assertFails(getDoc(doc(visitanteAnonimo(), 'casas/casaAna')));
    await assertFails(getDocs(collection(visitanteAnonimo(), 'casas/casaAna/itens')));
  });

  test('listar casas só filtrando pelas próprias', async () => {
    await prepararCasaDaAna();
    await assertSucceeds(getDocs(query(collection(ana(), 'casas'), where('membros', 'array-contains', 'ana'))));
    await assertFails(getDocs(collection(ana(), 'casas')));
    await assertFails(getDocs(collection(bia(), 'casas')));
  });

  test('o segundo membro também lê', async () => {
    await prepararCasaDaAna();
    await preparar('casas/casaAna', casaDa('ana', { membros: ['ana', 'bia'] }));
    await assertSucceeds(getDoc(doc(bia(), 'casas/casaAna')));
    await assertSucceeds(getDocs(collection(bia(), 'casas/casaAna/itens')));
  });
});

describe('alterar a casa e os itens', () => {
  test('membro muda o ritmo e o imóvel', async () => {
    await prepararCasaDaAna();
    await assertSucceeds(updateDoc(doc(ana(), 'casas/casaAna'), { guardarPorMesCentavos: 60000, uf: 'SP' }));
  });

  test('ninguém muda dono, membros ou convite por aqui', async () => {
    await prepararCasaDaAna();
    await assertFails(updateDoc(doc(ana(), 'casas/casaAna'), { donoId: 'bia', membros: ['bia'] }));
    await assertFails(updateDoc(doc(ana(), 'casas/casaAna'), { membros: ['ana', 'bia'] }));
    await assertFails(updateDoc(doc(ana(), 'casas/casaAna'), { ultimoConvite: 'abcdefghij' }));
  });

  test('outra pessoa não altera nem apaga', async () => {
    await prepararCasaDaAna();
    await assertFails(updateDoc(doc(bia(), 'casas/casaAna'), { uf: 'SP' }));
    await assertFails(updateDoc(doc(bia(), 'casas/casaAna/itens/cozinha_fogao'), { situacao: 'COMPREI' }));
    await assertFails(setDoc(doc(bia(), 'casas/casaAna/itens/cozinha_mixer'), itemDe('bia', 'cozinha', 'mixer')));
    await assertFails(deleteDoc(doc(bia(), 'casas/casaAna/itens/cozinha_fogao')));
    await assertFails(deleteDoc(doc(bia(), 'casas/casaAna/comodos/cozinha')));
  });

  test('ninguém apaga a casa, nem o dono', async () => {
    await prepararCasaDaAna();
    await assertFails(deleteDoc(doc(ana(), 'casas/casaAna')));
  });

  test('membro marca como comprado e informa o valor pago', async () => {
    await prepararCasaDaAna();
    await assertSucceeds(updateDoc(doc(ana(), 'casas/casaAna/itens/cozinha_fogao'), {
      situacao: 'COMPREI', valorPagoCentavos: 85000, resolvidoEm: Timestamp.now(), atualizadoPor: 'ana',
    }));
  });

  test('membro apaga o cômodo junto com os itens dele', async () => {
    await prepararCasaDaAna();
    const db = ana();
    const lote = writeBatch(db);
    lote.delete(doc(db, 'casas/casaAna/comodos/cozinha'));
    lote.delete(doc(db, 'casas/casaAna/itens/cozinha_fogao'));
    await assertSucceeds(lote.commit());
  });

  test('item do catálogo com id fora do padrão é recusado', async () => {
    await prepararCasaDaAna();
    await assertFails(setDoc(doc(ana(), 'casas/casaAna/itens/qualquer'), itemDe('ana', 'cozinha', 'mixer')));
    // Item manual não tem catalogoId e pode ter qualquer id.
    await assertSucceeds(setDoc(
      doc(ana(), 'casas/casaAna/itens/manual1'),
      itemDe('ana', 'cozinha', null, { nome: 'Ventilador de teto', origem: 'MANUAL', precoEstimadoCentavos: null }),
    ));
  });

  test('item inválido é recusado', async () => {
    await prepararCasaDaAna();
    const caminho = 'casas/casaAna/itens/cozinha_mixer';
    const com = (extra) => itemDe('ana', 'cozinha', 'mixer', extra);
    await assertFails(setDoc(doc(ana(), caminho), com({ atualizadoPor: 'bia' })));
    await assertFails(setDoc(doc(ana(), caminho), com({ situacao: 'TALVEZ' })));
    await assertFails(setDoc(doc(ana(), caminho), com({ precoEstimadoCentavos: -1 })));
    await assertFails(setDoc(doc(ana(), caminho), com({ precoEstimadoCentavos: 0.5 })));
    await assertFails(setDoc(doc(ana(), caminho), com({ nome: '' })));
    await assertFails(setDoc(doc(ana(), caminho), com({ extra: 1 })));
  });
});

describe('casaAtivaId em usuarios/{uid}', () => {
  test('aponta para uma casa da qual a pessoa é membro', async () => {
    await prepararCasaDaAna();
    await preparar('usuarios/ana', usuarioDe('ana'));
    await assertSucceeds(updateDoc(doc(ana(), 'usuarios/ana'), { casaAtivaId: 'casaAna' }));
  });

  test('não aponta para a casa de outra pessoa nem para casa que não existe', async () => {
    await prepararCasaDaAna();
    await preparar('usuarios/bia', usuarioDe('bia'));
    await assertFails(updateDoc(doc(bia(), 'usuarios/bia'), { casaAtivaId: 'casaAna' }));
    await assertFails(updateDoc(doc(bia(), 'usuarios/bia'), { casaAtivaId: 'naoExiste' }));
    await assertFails(updateDoc(doc(bia(), 'usuarios/bia'), { casaAtivaId: 42 }));
  });

  test('volta para null', async () => {
    await prepararCasaDaAna();
    await assertSucceeds(updateDoc(doc(ana(), 'usuarios/ana'), { casaAtivaId: null }));
  });
});
