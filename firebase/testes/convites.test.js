// Testes das regras do convite: criar, cancelar, entrar na casa, sair e remover. Rodam no Firebase Emulator: npm test.
import { after, before, beforeEach, describe, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import {
  arrayUnion, collection, deleteDoc, doc, getDoc, getDocs, setDoc, updateDoc, writeBatch, Timestamp,
} from 'firebase/firestore';

let ambiente;

before(async () => {
  ambiente = await initializeTestEnvironment({
    projectId: 'demo-meular-convites',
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
const carla = () => comSenha('carla');
const anonimo = () =>
  ambiente.authenticatedContext('bia', { firebase: { sign_in_provider: 'anonymous' } }).firestore();

const casaDa = (uid, extra = {}) => ({
  donoId: uid,
  membros: [uid],
  fase: 'VOU_ME_MUDAR',
  comQuem: 'PARCEIRO',
  uf: 'BA',
  dataMudanca: null,
  guardarPorMesCentavos: null,
  jaGuardadoCentavos: 0,
  ultimoConvite: null,
  imovel: {
    pretende: 'ALUGAR', tipo: 'APARTAMENTO', mobilia: 'VAZIO', quartos: 1, banheiros: 1, usoQuartos: ['DORMIR'],
  },
  ...extra,
});

const usuarioDe = (uid, casaAtivaId = null) => ({ nome: uid, email: `${uid}@exemplo.com`, casaAtivaId });

const CODIGO = 'abcdefgh2345';
const OUTRO_CODIGO = 'zyxwvuts9876';
const DIA_MS = 24 * 60 * 60 * 1000;
const daqui = (ms) => Timestamp.fromMillis(Date.now() + ms);

async function preparar(caminho, dados) {
  await ambiente.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), caminho), dados));
}

/** Ana sozinha na casa dela, com um convite válido. Bia e Carla têm conta, sem casa. */
async function prepararConvite({ expiraEm = daqui(7 * DIA_MS), casaId = 'casaAna' } = {}) {
  await preparar('usuarios/ana', usuarioDe('ana', 'casaAna'));
  await preparar('usuarios/bia', usuarioDe('bia'));
  await preparar('usuarios/carla', usuarioDe('carla'));
  await preparar('casas/casaAna', casaDa('ana', { ultimoConvite: CODIGO }));
  await preparar('casas/casaCarla', casaDa('carla'));
  await preparar(`convites/${CODIGO}`, { casaId, criadoPor: 'ana', expiraEm });
}

/** O lote que o app manda ao aceitar: entra na casa, aponta casaAtivaId e apaga o convite usado. */
function loteEntrar(db, uid, { casaId = 'casaAna', codigo = CODIGO, extraCasa = {} } = {}) {
  const lote = writeBatch(db);
  lote.update(doc(db, `casas/${casaId}`), { membros: arrayUnion(uid), ultimoConvite: codigo, ...extraCasa });
  lote.update(doc(db, `usuarios/${uid}`), { casaAtivaId: casaId });
  lote.delete(doc(db, `convites/${codigo}`));
  return lote;
}

function loteCriarConvite(db, { codigo = CODIGO, casaId = 'casaAna', criadoPor = 'ana', expiraEm = daqui(7 * DIA_MS), extra = {} } = {}) {
  const lote = writeBatch(db);
  lote.set(doc(db, `convites/${codigo}`), { casaId, criadoPor, expiraEm, ...extra });
  lote.update(doc(db, `casas/${casaId}`), { ultimoConvite: codigo });
  return lote;
}

describe('criar e cancelar o convite', () => {
  beforeEach(async () => {
    await preparar('usuarios/ana', usuarioDe('ana', 'casaAna'));
    await preparar('casas/casaAna', casaDa('ana'));
  });

  test('membro cria o convite e aponta ultimoConvite no mesmo lote', async () => {
    await assertSucceeds(loteCriarConvite(ana()).commit());
  });

  test('convite sozinho, sem ultimoConvite da casa, é recusado', async () => {
    await assertFails(setDoc(doc(ana(), `convites/${CODIGO}`), { casaId: 'casaAna', criadoPor: 'ana', expiraEm: daqui(DIA_MS) }));
  });

  test('quem não é da casa não convida', async () => {
    await assertFails(loteCriarConvite(bia(), { criadoPor: 'bia' }).commit());
  });

  test('criadoPor de outra pessoa, código curto, campo a mais ou validade fora do prazo são recusados', async () => {
    await assertFails(loteCriarConvite(ana(), { criadoPor: 'bia' }).commit());
    await assertFails(loteCriarConvite(ana(), { codigo: 'abc123' }).commit());
    await assertFails(loteCriarConvite(ana(), { codigo: 'ABCDEFGH2345' }).commit());
    await assertFails(loteCriarConvite(ana(), { extra: { membros: ['bia'] } }).commit());
    await assertFails(loteCriarConvite(ana(), { expiraEm: daqui(8 * DIA_MS) }).commit());
    await assertFails(loteCriarConvite(ana(), { expiraEm: daqui(-60_000) }).commit());
  });

  test('convite novo apaga o anterior no mesmo lote, mesmo que ele já tenha sido usado', async () => {
    const db = ana();
    await preparar('casas/casaAna', casaDa('ana', { ultimoConvite: OUTRO_CODIGO }));
    const lote = loteCriarConvite(db);
    lote.delete(doc(db, `convites/${OUTRO_CODIGO}`));
    await assertSucceeds(lote.commit());
  });

  test('casa já com 2 pessoas não cria convite', async () => {
    await preparar('casas/casaAna', casaDa('ana', { membros: ['ana', 'bia'] }));
    await assertFails(loteCriarConvite(ana()).commit());
  });

  test('membro cancela: apaga o convite e ultimoConvite volta para null', async () => {
    await assertSucceeds(loteCriarConvite(ana()).commit());
    const db = ana();
    const lote = writeBatch(db);
    lote.delete(doc(db, `convites/${CODIGO}`));
    lote.update(doc(db, 'casas/casaAna'), { ultimoConvite: null });
    await assertSucceeds(lote.commit());
  });

  test('quem não é da casa não cancela nem altera o convite', async () => {
    await assertSucceeds(loteCriarConvite(ana()).commit());
    await assertFails(deleteDoc(doc(bia(), `convites/${CODIGO}`)));
    await assertFails(updateDoc(doc(ana(), `convites/${CODIGO}`), { expiraEm: daqui(DIA_MS) }));
  });

  test('ultimoConvite não aponta para convite de outra casa', async () => {
    await preparar('casas/casaCarla', casaDa('carla'));
    await preparar(`convites/${OUTRO_CODIGO}`, { casaId: 'casaCarla', criadoPor: 'carla', expiraEm: daqui(DIA_MS) });
    await assertFails(updateDoc(doc(ana(), 'casas/casaAna'), { ultimoConvite: OUTRO_CODIGO }));
  });
});

describe('ler convites', () => {
  test('quem tem o código lê o convite', async () => {
    await prepararConvite();
    await assertSucceeds(getDoc(doc(bia(), `convites/${CODIGO}`)));
  });

  test('ninguém lista os convites, nem quem é da casa', async () => {
    await prepararConvite();
    await assertFails(getDocs(collection(bia(), 'convites')));
    await assertFails(getDocs(collection(ana(), 'convites')));
  });

  test('login anônimo não lê convite', async () => {
    await prepararConvite();
    await assertFails(getDoc(doc(anonimo(), `convites/${CODIGO}`)));
  });
});

describe('entrar na casa pelo convite', () => {
  test('convidada entra sem ler a casa antes e passa a ler e editar', async () => {
    await prepararConvite();
    await assertFails(getDoc(doc(bia(), 'casas/casaAna')));
    await assertSucceeds(loteEntrar(bia(), 'bia').commit());
    await assertSucceeds(getDoc(doc(bia(), 'casas/casaAna')));
    await assertSucceeds(updateDoc(doc(bia(), 'casas/casaAna'), { uf: 'SP' }));
  });

  test('convite vencido é recusado', async () => {
    await prepararConvite({ expiraEm: daqui(-60_000) });
    await assertFails(loteEntrar(bia(), 'bia').commit());
  });

  test('convite de outra casa é recusado', async () => {
    await prepararConvite();
    await preparar(`convites/${OUTRO_CODIGO}`, { casaId: 'casaCarla', criadoPor: 'carla', expiraEm: daqui(DIA_MS) });
    await assertFails(loteEntrar(bia(), 'bia', { codigo: OUTRO_CODIGO }).commit());
  });

  test('código que não existe é recusado', async () => {
    await prepararConvite();
    await assertFails(loteEntrar(bia(), 'bia', { codigo: 'naoexiste234' }).commit());
  });

  test('terceira pessoa não entra', async () => {
    await prepararConvite();
    await preparar('casas/casaAna', casaDa('ana', { membros: ['ana', 'bia'], ultimoConvite: CODIGO }));
    await assertFails(loteEntrar(carla(), 'carla').commit());
  });

  test('não altera outro campo junto com a entrada', async () => {
    await prepararConvite();
    await assertFails(loteEntrar(bia(), 'bia', { extraCasa: { jaGuardadoCentavos: 999 } }).commit());
    await assertFails(loteEntrar(bia(), 'bia', { extraCasa: { donoId: 'bia' } }).commit());
  });

  test('só acrescenta o próprio uid e não tira ninguém', async () => {
    await prepararConvite();
    await assertFails(updateDoc(doc(bia(), 'casas/casaAna'), { membros: ['ana', 'carla'], ultimoConvite: CODIGO }));
    await assertFails(updateDoc(doc(bia(), 'casas/casaAna'), { membros: ['bia'], ultimoConvite: CODIGO }));
    await assertFails(updateDoc(doc(bia(), 'casas/casaAna'), { membros: ['ana', 'bia', 'carla'], ultimoConvite: CODIGO }));
  });

  test('login anônimo não entra', async () => {
    await prepararConvite();
    await assertFails(updateDoc(doc(anonimo(), 'casas/casaAna'), { membros: arrayUnion('bia'), ultimoConvite: CODIGO }));
  });

  test('o convite usado não serve de novo depois que a convidada sai', async () => {
    await prepararConvite();
    await assertSucceeds(loteEntrar(bia(), 'bia').commit());
    await assertSucceeds(updateDoc(doc(bia(), 'casas/casaAna'), { membros: ['ana'] }));
    await assertFails(loteEntrar(carla(), 'carla').commit());
  });
});

describe('sair e remover', () => {
  beforeEach(async () => {
    await preparar('usuarios/ana', usuarioDe('ana', 'casaAna'));
    await preparar('usuarios/bia', usuarioDe('bia', 'casaAna'));
    await preparar('casas/casaAna', casaDa('ana', { membros: ['ana', 'bia'] }));
  });

  test('a convidada sai da casa e casaAtivaId volta para null', async () => {
    const db = bia();
    const lote = writeBatch(db);
    lote.update(doc(db, 'casas/casaAna'), { membros: ['ana'] });
    lote.update(doc(db, 'usuarios/bia'), { casaAtivaId: null });
    await assertSucceeds(lote.commit());
    await assertFails(getDoc(doc(db, 'casas/casaAna')));
  });

  test('a dona sai e a casa passa para a outra pessoa', async () => {
    await assertSucceeds(updateDoc(doc(ana(), 'casas/casaAna'), { membros: ['bia'], donoId: 'bia' }));
  });

  test('a dona não sai deixando a casa sem dono', async () => {
    await assertFails(updateDoc(doc(ana(), 'casas/casaAna'), { membros: ['bia'] }));
  });

  test('quem está sozinho não sai', async () => {
    await preparar('casas/casaAna', casaDa('ana'));
    await assertFails(updateDoc(doc(ana(), 'casas/casaAna'), { membros: [] }));
  });

  test('a convidada não tira a dona nem vira dona', async () => {
    await assertFails(updateDoc(doc(bia(), 'casas/casaAna'), { membros: ['bia'] }));
    await assertFails(updateDoc(doc(bia(), 'casas/casaAna'), { membros: ['bia'], donoId: 'bia' }));
    await assertFails(updateDoc(doc(bia(), 'casas/casaAna'), { donoId: 'bia' }));
  });

  test('a dona remove a outra pessoa', async () => {
    await assertSucceeds(updateDoc(doc(ana(), 'casas/casaAna'), { membros: ['ana'] }));
    await assertFails(getDoc(doc(bia(), 'casas/casaAna')));
  });

  test('quem foi removida volta casaAtivaId para null', async () => {
    await assertSucceeds(updateDoc(doc(ana(), 'casas/casaAna'), { membros: ['ana'] }));
    await assertSucceeds(updateDoc(doc(bia(), 'usuarios/bia'), { casaAtivaId: null }));
  });
});

describe('nome de quem divide a casa', () => {
  test('quem divide a casa lê o documento da outra pessoa', async () => {
    await preparar('usuarios/ana', usuarioDe('ana', 'casaAna'));
    await preparar('usuarios/bia', usuarioDe('bia', 'casaAna'));
    await preparar('casas/casaAna', casaDa('ana', { membros: ['ana', 'bia'] }));
    await assertSucceeds(getDoc(doc(bia(), 'usuarios/ana')));
    await assertSucceeds(getDoc(doc(ana(), 'usuarios/bia')));
  });

  test('quem não divide a casa não lê', async () => {
    await preparar('usuarios/ana', usuarioDe('ana', 'casaAna'));
    await preparar('usuarios/carla', usuarioDe('carla', 'casaAna'));
    await preparar('casas/casaAna', casaDa('ana'));
    // Carla aponta casaAtivaId para a casa da Ana, mas não é membro dela.
    await assertFails(getDoc(doc(carla(), 'usuarios/ana')));
  });
});
