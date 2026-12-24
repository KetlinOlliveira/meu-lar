// Testes das regras do cofrinho. Rodam no Firebase Emulator: npm test.
import { after, before, beforeEach, describe, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import {
  collection, deleteDoc, doc, getDocs, increment, setDoc, Timestamp, updateDoc, writeBatch,
} from 'firebase/firestore';

let ambiente;

before(async () => {
  ambiente = await initializeTestEnvironment({
    projectId: 'demo-meular-cofrinho',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});
after(() => ambiente.cleanup());

const comSenha = (uid) =>
  ambiente.authenticatedContext(uid, { email: `${uid}@exemplo.com`, firebase: { sign_in_provider: 'password' } })
    .firestore();
const anonimo = () =>
  ambiente.authenticatedContext('ana', { firebase: { sign_in_provider: 'anonymous' } }).firestore();
const ana = () => comSenha('ana');
const bia = () => comSenha('bia');
const caio = () => comSenha('caio');

// Sem metaCofrinhoCentavos: é como estão gravadas as casas criadas antes do cofrinho.
const casa = (extra = {}) => ({
  donoId: 'ana', membros: ['ana', 'bia'], fase: 'VOU_ME_MUDAR', comQuem: 'PARCEIRO', uf: 'BA', dataMudanca: null,
  guardarPorMesCentavos: 90000, jaGuardadoCentavos: 50000, ultimoConvite: null,
  imovel: { pretende: 'ALUGAR', tipo: 'APARTAMENTO', mobilia: 'VAZIO', quartos: 1, banheiros: 1, usoQuartos: ['DORMIR'] },
  ...extra,
});

const valor = (extra = {}) => ({ uid: 'ana', valorCentavos: 80000, criadoEm: Timestamp.now(), ...extra });

beforeEach(async () => {
  await ambiente.clearFirestore();
  await ambiente.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), 'casas/c1'), casa());
    await setDoc(doc(ctx.firestore(), 'casas/c1/guardados/da_ana'), valor({ valorCentavos: 20000 }));
    await setDoc(doc(ctx.firestore(), 'casas/c1/guardados/da_bia'), valor({ uid: 'bia', valorCentavos: 10000 }));
  });
});

/** O lote do app: grava o valor e soma no guardado da casa. */
function guardar(db, dados = valor(), somar = dados.valorCentavos) {
  const lote = writeBatch(db);
  lote.set(doc(db, 'casas/c1/guardados/novo'), dados);
  if (somar) lote.update(doc(db, 'casas/c1'), { jaGuardadoCentavos: increment(somar) });
  return lote.commit();
}

function apagar(db, id, tirar) {
  const lote = writeBatch(db);
  lote.delete(doc(db, `casas/c1/guardados/${id}`));
  if (tirar) lote.update(doc(db, 'casas/c1'), { jaGuardadoCentavos: increment(-tirar) });
  return lote.commit();
}

describe('guardar', () => {
  test('cada pessoa da casa guarda no próprio nome', async () => {
    await assertSucceeds(guardar(ana()));
  });
  test('a outra pessoa também', async () => {
    await assertSucceeds(guardar(bia(), valor({ uid: 'bia' })));
  });
  test('ninguém guarda em nome da outra pessoa', async () => {
    await assertFails(guardar(ana(), valor({ uid: 'bia' })));
  });
  test('quem não é da casa não guarda', async () => {
    await assertFails(guardar(caio(), valor({ uid: 'caio' })));
  });
  test('login anônimo não guarda', async () => {
    await assertFails(guardar(anonimo()));
  });
  test('sem somar no guardado da casa, ou somando outro valor, é recusado', async () => {
    await assertFails(guardar(ana(), valor(), 0));
    await assertFails(guardar(ana(), valor(), 90000));
  });
  test('valor zero, negativo, quebrado ou acima do limite é recusado', async () => {
    for (const v of [0, -100, 10.5, 10000001]) await assertFails(guardar(ana(), valor({ valorCentavos: v })));
  });
  test('campo a mais ou data no futuro é recusado', async () => {
    await assertFails(guardar(ana(), valor({ nota: 'x' })));
    await assertFails(guardar(ana(), valor({ criadoEm: Timestamp.fromMillis(Date.now() + 2 * 3600 * 1000) })));
  });
});

describe('ler, mudar e apagar', () => {
  test('só quem é da casa lê', async () => {
    await assertSucceeds(getDocs(collection(bia(), 'casas/c1/guardados')));
    await assertFails(getDocs(collection(caio(), 'casas/c1/guardados')));
  });
  test('um valor gravado não muda', async () => {
    await assertFails(updateDoc(doc(ana(), 'casas/c1/guardados/da_ana'), { valorCentavos: 1 }));
  });
  test('apaga o próprio valor, tirando do guardado', async () => {
    await assertSucceeds(apagar(ana(), 'da_ana', 20000));
  });
  test('não apaga sem tirar do guardado', async () => {
    await assertFails(deleteDoc(doc(ana(), 'casas/c1/guardados/da_ana')));
    await assertFails(apagar(ana(), 'da_ana', 5000));
  });
  test('não apaga o valor da outra pessoa', async () => {
    await assertFails(apagar(ana(), 'da_bia', 10000));
  });
  test('não apaga o que já foi gasto', async () => {
    await ambiente.withSecurityRulesDisabled((ctx) =>
      updateDoc(doc(ctx.firestore(), 'casas/c1'), { jaGuardadoCentavos: 5000 }));
    await assertFails(apagar(ana(), 'da_ana', 20000));
  });
});

describe('meta', () => {
  const mudarMeta = (db, metaCofrinhoCentavos) => updateDoc(doc(db, 'casas/c1'), { metaCofrinhoCentavos });
  test('as duas pessoas definem, mudam e tiram a meta', async () => {
    await assertSucceeds(mudarMeta(ana(), 1000000));
    await assertSucceeds(mudarMeta(bia(), 1500000));
    await assertSucceeds(mudarMeta(ana(), null));
  });
  test('meta zero, negativa ou em texto é recusada', async () => {
    for (const m of [0, -1, '10000']) await assertFails(mudarMeta(ana(), m));
  });
  test('quem não é da casa não muda a meta', async () => {
    await assertFails(mudarMeta(caio(), 1000000));
  });
});
