// Testes das regras de usuarios/{uid}. Rodam no Firebase Emulator: npm test (dentro de firebase/).
import { after, before, beforeEach, describe, test } from 'node:test';
import { readFileSync } from 'node:fs';
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing';
import { collection, deleteDoc, doc, getDoc, getDocs, setDoc, updateDoc } from 'firebase/firestore';

let ambiente;

before(async () => {
  ambiente = await initializeTestEnvironment({
    projectId: 'demo-meular',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});
after(() => ambiente.cleanup());
beforeEach(() => ambiente.clearFirestore());

// Pessoas de teste
const comSenha = (uid, email) =>
  ambiente.authenticatedContext(uid, { email, firebase: { sign_in_provider: 'password' } }).firestore();
const ana = () => comSenha('ana', 'ana@exemplo.com');
const bia = () => comSenha('bia', 'bia@exemplo.com');
const visitanteAnonimo = () =>
  ambiente.authenticatedContext('visitante', { firebase: { sign_in_provider: 'anonymous' } }).firestore();
const semLogin = () => ambiente.unauthenticatedContext().firestore();

const docAna = { nome: 'Ana', email: 'ana@exemplo.com', casaAtivaId: null };

/** Grava direto, ignorando as regras, para montar a situação do teste. */
async function prepararDocAna(dados = docAna) {
  await ambiente.withSecurityRulesDisabled((ctx) => setDoc(doc(ctx.firestore(), 'usuarios/ana'), dados));
}

describe('criar usuarios/{uid}', () => {
  test('dono cria o próprio documento', async () => {
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/ana'), docAna));
  });

  test('nome null é aceito (cadastro recuperado sem nome)', async () => {
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/ana'), { ...docAna, nome: null }));
  });

  test('não cria o documento de outra pessoa', async () => {
    await assertFails(setDoc(doc(bia(), 'usuarios/ana'), docAna));
  });

  test('sem login não cria', async () => {
    await assertFails(setDoc(doc(semLogin(), 'usuarios/ana'), docAna));
  });

  test('login anônimo não cria', async () => {
    await assertFails(
      setDoc(doc(visitanteAnonimo(), 'usuarios/visitante'), { nome: 'V', email: null, casaAtivaId: null }),
    );
  });

  test('e-mail diferente do login é recusado', async () => {
    await assertFails(setDoc(doc(ana(), 'usuarios/ana'), { ...docAna, email: 'outro@exemplo.com' }));
  });

  test('campo a mais é recusado', async () => {
    await assertFails(setDoc(doc(ana(), 'usuarios/ana'), { ...docAna, admin: true }));
  });

  test('campo faltando é recusado', async () => {
    await assertFails(setDoc(doc(ana(), 'usuarios/ana'), { nome: 'Ana', email: 'ana@exemplo.com' }));
  });

  test('casaAtivaId preenchido na criação é recusado', async () => {
    await assertFails(setDoc(doc(ana(), 'usuarios/ana'), { ...docAna, casaAtivaId: 'casa1' }));
  });

  test('nome vazio ou longo demais é recusado', async () => {
    await assertFails(setDoc(doc(ana(), 'usuarios/ana'), { ...docAna, nome: '' }));
    await assertFails(setDoc(doc(ana(), 'usuarios/ana'), { ...docAna, nome: 'a'.repeat(61) }));
  });
});

describe('ler usuarios/{uid}', () => {
  test('dono lê o próprio documento', async () => {
    await prepararDocAna();
    await assertSucceeds(getDoc(doc(ana(), 'usuarios/ana')));
  });

  test('outra pessoa não lê', async () => {
    await prepararDocAna();
    await assertFails(getDoc(doc(bia(), 'usuarios/ana')));
  });

  test('sem login e anônimo não leem', async () => {
    await prepararDocAna();
    await assertFails(getDoc(doc(semLogin(), 'usuarios/ana')));
    await assertFails(getDoc(doc(visitanteAnonimo(), 'usuarios/ana')));
  });

  test('ninguém lista a coleção de usuários', async () => {
    await prepararDocAna();
    await assertFails(getDocs(collection(ana(), 'usuarios')));
  });
});

describe('atualizar e apagar usuarios/{uid}', () => {
  test('dono muda o próprio nome', async () => {
    await prepararDocAna();
    await assertSucceeds(updateDoc(doc(ana(), 'usuarios/ana'), { nome: 'Ana Souza' }));
  });

  test('cadastro regravando o documento inteiro funciona (set sobre documento existente)', async () => {
    await prepararDocAna({ ...docAna, nome: null });
    await assertSucceeds(setDoc(doc(ana(), 'usuarios/ana'), docAna));
  });

  test('dono não muda o e-mail', async () => {
    await prepararDocAna();
    await assertFails(updateDoc(doc(ana(), 'usuarios/ana'), { email: 'novo@exemplo.com' }));
  });

  test('dono não acrescenta campos', async () => {
    await prepararDocAna();
    await assertFails(updateDoc(doc(ana(), 'usuarios/ana'), { admin: true }));
  });

  test('outra pessoa não altera', async () => {
    await prepararDocAna();
    await assertFails(updateDoc(doc(bia(), 'usuarios/ana'), { nome: 'Invasora' }));
  });

  test('ninguém apaga, nem o dono', async () => {
    await prepararDocAna();
    await assertFails(deleteDoc(doc(ana(), 'usuarios/ana')));
  });
});

describe('negado por padrão', () => {
  test('coleções sem regra são negadas, mesmo logado com senha', async () => {
    await assertFails(getDoc(doc(ana(), 'convidados/qualquer')));
    await assertFails(setDoc(doc(ana(), 'listas/qualquer'), { casaId: 'x' }));
    await assertFails(getDoc(doc(ana(), 'outra/coisa')));
  });
});
