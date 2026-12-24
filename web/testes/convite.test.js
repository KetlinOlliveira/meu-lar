// Testes da leitura do código no link do convite. Rodam com: npm test.
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { codigoDoCaminho } from '../js/convite.js';

test('lê o código no fim do caminho', () => {
  assert.equal(codigoDoCaminho('/convite/abcdefgh2345'), 'abcdefgh2345');
  assert.equal(codigoDoCaminho('/convite/abcdefgh2345/'), 'abcdefgh2345');
  assert.equal(codigoDoCaminho('/convite/ABCDEFGH2345'), 'abcdefgh2345');
});

test('recusa o que não é um código', () => {
  assert.equal(codigoDoCaminho('/convite/'), null);
  assert.equal(codigoDoCaminho('/convite/abc'), null);
  assert.equal(codigoDoCaminho('/convite/abcdefgh2345x'), null);
  assert.equal(codigoDoCaminho('/convite/%3Cscript%3Ealert1'), null);
  assert.equal(codigoDoCaminho('/convite/%E0%A4%A'), null);
});
