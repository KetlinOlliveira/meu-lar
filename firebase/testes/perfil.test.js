// Testes das regras usadas pelo Perfil: editar as respostas, mudar o estado e refazer o plano.
// Rodam no Firebase Emulator: npm test.
import { after, before, beforeEach, describe, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { doc, setDoc, updateDoc, writeBatch } from 'firebase/firestore';

let ambiente;

before(async () => {
  ambiente = await initializeTestEnvironment({
    projectId: 'demo-meular-perfil',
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

const imovel = (extra = {}) => ({
  pretende: 'ALUGAR', tipo: 'APARTAMENTO', mobilia: 'VAZIO', quartos: 2, banheiros: 1, usoQuartos: ['DORMIR', 'VISITAS'],
  ...extra,
});

const casa = () => ({
  donoId: 'ana', membros: ['ana'], fase: 'VOU_ME_MUDAR', comQuem: 'SOZINHO', uf: 'BA', dataMudanca: null,
  guardarPorMesCentavos: 90000, jaGuardadoCentavos: 50000, ultimoConvite: null, imovel: imovel(),
});

const item = (comodoId, catalogoId, extra = {}) => ({
  comodoId, catalogoId, nome: catalogoId, prioridade: 'ESSENCIAL', ordem: 1, situacao: 'FALTA',
  origem: 'CATALOGO', precoEstimadoCentavos: 87000, precoEditadoCentavos: null, valorPagoCentavos: null,
  descontadoDoGuardadoCentavos: 0, resolvidoEm: null, atualizadoPor: 'ana', ...extra,
});

async function preparar() {
  await ambiente.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'casas/c1'), casa());
    await setDoc(doc(db, 'casas/c1/comodos/cozinha'), { tipo: 'cozinha', nome: 'Cozinha', ordem: 0 });
    await setDoc(doc(db, 'casas/c1/comodos/quarto_2'), { tipo: 'quarto', nome: 'Quarto 2', ordem: 1 });
    await setDoc(doc(db, 'casas/c1/itens/cozinha_fogao'), item('cozinha', 'fogao'));
    await setDoc(doc(db, 'casas/c1/itens/cozinha_geladeira'), item('cozinha', 'geladeira', {
      situacao: 'COMPREI', valorPagoCentavos: 200000, descontadoDoGuardadoCentavos: 50000,
    }));
    await setDoc(doc(db, 'casas/c1/itens/quarto_2_cama'), item('quarto_2', 'cama'));
    await setDoc(doc(db, 'casas/c1/itens/manual1'), item('cozinha', null, { origem: 'MANUAL', nome: 'Manual' }));
  });
}

describe('editar as respostas', () => {
  test('membro muda fase, com quem, data, valor por mês e guardado', async () => {
    await preparar();
    await assertSucceeds(updateDoc(doc(ana(), 'casas/c1'), {
      fase: 'JA_MORO', comQuem: 'PARCEIRO', dataMudanca: '2027-03-01', guardarPorMesCentavos: null, jaGuardadoCentavos: 0,
    }));
  });

  test('guardado negativo é recusado', async () => {
    await preparar();
    await assertFails(updateDoc(doc(ana(), 'casas/c1'), { jaGuardadoCentavos: -1 }));
  });

  test('outra pessoa não edita a casa', async () => {
    await preparar();
    await assertFails(updateDoc(doc(bia(), 'casas/c1'), { fase: 'JA_MORO' }));
  });
});

describe('mudar o estado', () => {
  test('estado e preços estimados mudam no mesmo lote', async () => {
    await preparar();
    const db = ana();
    const lote = writeBatch(db);
    lote.update(doc(db, 'casas/c1'), { uf: 'SP' });
    lote.update(doc(db, 'casas/c1/itens/cozinha_fogao'), { precoEstimadoCentavos: 95700, atualizadoPor: 'ana' });
    await assertSucceeds(lote.commit());
  });
});

describe('refazer o plano', () => {
  test('um lote cria cômodo e itens, atualiza a mobília e remove o cômodo vazio com os itens', async () => {
    await preparar();
    const db = ana();
    const lote = writeBatch(db);
    lote.update(doc(db, 'casas/c1'), { imovel: imovel({ quartos: 1, usoQuartos: ['DORMIR'], mobilia: 'SEMI' }) });
    lote.set(doc(db, 'casas/c1/comodos/banheiro_1'), { tipo: 'banheiro', nome: 'Banheiro', ordem: 1 });
    lote.set(doc(db, 'casas/c1/itens/banheiro_1_chuveiro'), item('banheiro_1', 'chuveiro'));
    lote.update(doc(db, 'casas/c1/itens/cozinha_fogao'), { origem: 'IMOVEL', situacao: 'JA_TENHO', atualizadoPor: 'ana' });
    lote.delete(doc(db, 'casas/c1/comodos/quarto_2'));
    lote.delete(doc(db, 'casas/c1/itens/quarto_2_cama'));
    await assertSucceeds(lote.commit());
  });

  test('a origem volta de IMOVEL para CATALOGO', async () => {
    await preparar();
    await ambiente.withSecurityRulesDisabled((ctx) =>
      updateDoc(doc(ctx.firestore(), 'casas/c1/itens/cozinha_fogao'), { origem: 'IMOVEL', situacao: 'JA_TENHO' }));
    await assertSucceeds(updateDoc(doc(ana(), 'casas/c1/itens/cozinha_fogao'), {
      origem: 'CATALOGO', situacao: 'FALTA', atualizadoPor: 'ana',
    }));
  });

  test('item manual não vira do catálogo nem do imóvel, e o contrário também não', async () => {
    await preparar();
    await assertFails(updateDoc(doc(ana(), 'casas/c1/itens/manual1'), { origem: 'IMOVEL', atualizadoPor: 'ana' }));
    await assertFails(updateDoc(doc(ana(), 'casas/c1/itens/cozinha_fogao'), { origem: 'MANUAL', atualizadoPor: 'ana' }));
  });

  test('refazer não pode mexer no guardado junto com os itens', async () => {
    await preparar();
    const db = ana();
    const lote = writeBatch(db);
    lote.update(doc(db, 'casas/c1'), { jaGuardadoCentavos: 10000 });
    lote.update(doc(db, 'casas/c1/itens/cozinha_fogao'), { precoEstimadoCentavos: 1, atualizadoPor: 'ana' });
    await assertFails(lote.commit());
  });
});
