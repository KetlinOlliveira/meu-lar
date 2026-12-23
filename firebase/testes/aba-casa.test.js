// Testes das regras usadas pela aba Casa: marcar, desfazer, descontar do guardado,
// itens manuais e cômodos. Rodam no Firebase Emulator: npm test.
import { after, before, beforeEach, describe, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { deleteDoc, doc, increment, setDoc, updateDoc, writeBatch, Timestamp } from 'firebase/firestore';

let ambiente;

before(async () => {
  ambiente = await initializeTestEnvironment({
    projectId: 'demo-meular-aba-casa',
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

const casa = (extra = {}) => ({
  donoId: 'ana', membros: ['ana'], fase: 'VOU_ME_MUDAR', comQuem: 'SOZINHO', uf: 'BA', dataMudanca: null,
  guardarPorMesCentavos: 90000, jaGuardadoCentavos: 100000, ultimoConvite: null,
  imovel: { pretende: 'ALUGAR', tipo: 'KITNET', mobilia: 'VAZIO', quartos: 1, banheiros: 1, usoQuartos: ['DORMIR'] },
  ...extra,
});

const item = (comodoId, catalogoId, extra = {}) => ({
  comodoId, catalogoId, nome: catalogoId ?? 'Manual', prioridade: 'ESSENCIAL', ordem: 1, situacao: 'FALTA',
  origem: catalogoId ? 'CATALOGO' : 'MANUAL', precoEstimadoCentavos: catalogoId ? 87000 : null,
  precoEditadoCentavos: null, valorPagoCentavos: null, descontadoDoGuardadoCentavos: 0, resolvidoEm: null,
  atualizadoPor: 'ana', ...extra,
});

async function preparar() {
  await ambiente.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'casas/c1'), casa());
    await setDoc(doc(db, 'casas/c1/comodos/cozinha'), { tipo: 'cozinha', nome: 'Cozinha', ordem: 0 });
    await setDoc(doc(db, 'casas/c1/itens/cozinha_fogao'), item('cozinha', 'fogao'));
    await setDoc(doc(db, 'casas/c1/itens/manual1'), item('cozinha', null));
  });
}

/** Marca o fogão como comprado, como o app faz: item e casa no mesmo lote. */
function comprei(db, { valorPago, desconto, descontoNaCasa = desconto }) {
  const lote = writeBatch(db);
  lote.update(doc(db, 'casas/c1/itens/cozinha_fogao'), {
    situacao: 'COMPREI', valorPagoCentavos: valorPago, descontadoDoGuardadoCentavos: desconto,
    resolvidoEm: Timestamp.now(), atualizadoPor: 'ana',
  });
  if (descontoNaCasa !== 0) lote.update(doc(db, 'casas/c1'), { jaGuardadoCentavos: increment(-descontoNaCasa) });
  return lote.commit();
}

describe('descontar do que já guardamos', () => {
  test('comprei descontando: item anota e a casa diminui na mesma gravação', async () => {
    await preparar();
    await assertSucceeds(comprei(ana(), { valorPago: 80000, desconto: 80000 }));
  });

  test('comprei sem descontar não mexe na casa', async () => {
    await preparar();
    await assertSucceeds(comprei(ana(), { valorPago: 80000, desconto: 0 }));
  });

  test('anotar desconto no item sem tirar da casa é recusado', async () => {
    await preparar();
    await assertFails(comprei(ana(), { valorPago: 80000, desconto: 80000, descontoNaCasa: 0 }));
  });

  test('tirar da casa um valor diferente do anotado é recusado', async () => {
    await preparar();
    await assertFails(comprei(ana(), { valorPago: 80000, desconto: 80000, descontoNaCasa: 50000 }));
  });

  test('descontar mais do que há guardado é recusado (o guardado ficaria negativo)', async () => {
    await preparar();
    await assertFails(comprei(ana(), { valorPago: 150000, desconto: 150000 }));
  });

  test('desfazer devolve o descontado para a casa', async () => {
    await preparar();
    await comprei(ana(), { valorPago: 80000, desconto: 80000 });
    const db = ana();
    const lote = writeBatch(db);
    lote.update(doc(db, 'casas/c1/itens/cozinha_fogao'), {
      situacao: 'FALTA', descontadoDoGuardadoCentavos: 0, resolvidoEm: null, atualizadoPor: 'ana',
    });
    lote.update(doc(db, 'casas/c1'), { jaGuardadoCentavos: increment(80000) });
    await assertSucceeds(lote.commit());
  });

  test('desfazer sem devolver é recusado', async () => {
    await preparar();
    await comprei(ana(), { valorPago: 80000, desconto: 80000 });
    await assertFails(updateDoc(doc(ana(), 'casas/c1/itens/cozinha_fogao'), {
      situacao: 'FALTA', descontadoDoGuardadoCentavos: 0, resolvidoEm: null, atualizadoPor: 'ana',
    }));
  });

  test('mudar o preço não pode mexer no guardado', async () => {
    await preparar();
    await assertSucceeds(updateDoc(doc(ana(), 'casas/c1/itens/cozinha_fogao'), { precoEditadoCentavos: 70000, atualizadoPor: 'ana' }));
    const db = ana();
    const lote = writeBatch(db);
    lote.update(doc(db, 'casas/c1/itens/cozinha_fogao'), { precoEditadoCentavos: 60000, atualizadoPor: 'ana' });
    lote.update(doc(db, 'casas/c1'), { jaGuardadoCentavos: increment(-1000) });
    await assertFails(lote.commit());
  });

  test('item novo com desconto já anotado é recusado', async () => {
    await preparar();
    await assertFails(setDoc(doc(ana(), 'casas/c1/itens/manual2'), item('cozinha', null, { descontadoDoGuardadoCentavos: 500 })));
  });
});

describe('itens manuais e do catálogo', () => {
  test('cria, edita e apaga item manual', async () => {
    await preparar();
    await assertSucceeds(setDoc(doc(ana(), 'casas/c1/itens/manual2'), item('cozinha', null, { nome: 'Ventilador de teto' })));
    await assertSucceeds(updateDoc(doc(ana(), 'casas/c1/itens/manual2'), { nome: 'Ventilador', prioridade: 'IMPORTANTE', atualizadoPor: 'ana' }));
    await assertSucceeds(deleteDoc(doc(ana(), 'casas/c1/itens/manual2')));
  });

  test('item do catálogo não é apagado sozinho', async () => {
    await preparar();
    await assertFails(deleteDoc(doc(ana(), 'casas/c1/itens/cozinha_fogao')));
  });

  test('item do catálogo não vira manual nem muda de cômodo', async () => {
    await preparar();
    await assertFails(updateDoc(doc(ana(), 'casas/c1/itens/cozinha_fogao'), { origem: 'MANUAL', catalogoId: null, atualizadoPor: 'ana' }));
    await assertFails(updateDoc(doc(ana(), 'casas/c1/itens/cozinha_fogao'), { comodoId: 'sala', atualizadoPor: 'ana' }));
  });

  test('outra pessoa não marca nem cria item', async () => {
    await preparar();
    await assertFails(updateDoc(doc(bia(), 'casas/c1/itens/cozinha_fogao'), { situacao: 'JA_TENHO', atualizadoPor: 'bia' }));
    await assertFails(setDoc(doc(bia(), 'casas/c1/itens/manual9'), item('cozinha', null, { atualizadoPor: 'bia' })));
  });
});

describe('cômodos', () => {
  test('cria e renomeia cômodo personalizado', async () => {
    await preparar();
    await assertSucceeds(setDoc(doc(ana(), 'casas/c1/comodos/varanda1'), { tipo: 'personalizado', nome: 'Varanda', ordem: 5 }));
    await assertSucceeds(updateDoc(doc(ana(), 'casas/c1/comodos/varanda1'), { nome: 'Área gourmet' }));
  });

  test('remover o cômodo leva junto os itens do catálogo e os manuais', async () => {
    await preparar();
    const db = ana();
    const lote = writeBatch(db);
    lote.delete(doc(db, 'casas/c1/comodos/cozinha'));
    lote.delete(doc(db, 'casas/c1/itens/cozinha_fogao'));
    lote.delete(doc(db, 'casas/c1/itens/manual1'));
    await assertSucceeds(lote.commit());
  });

  test('outra pessoa não remove cômodo', async () => {
    await preparar();
    await assertFails(deleteDoc(doc(bia(), 'casas/c1/comodos/cozinha')));
  });
});
