// Testes do BR Code com o exemplo do próprio Manual de Padrões para Iniciação do Pix (2.11.0, seção 2.6.3).
// Rodam com: npm test (dentro de web/).
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { campo, crc16, gerarBrCode, semAcentos, valorBrCode } from '../js/brcode.js';

const EXEMPLO_DO_MANUAL =
  '00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-4266554400005204000053039865802BR' +
  '5913Fulano de Tal6008BRASILIA62070503***63041D3D';

test('reproduz o exemplo de QR estático do manual, caractere por caractere', () => {
  const codigo = gerarBrCode({
    chave: '123e4567-e12b-12d1-a456-426655440000',
    nome: 'Fulano de Tal',
    cidade: 'BRASILIA',
  });
  assert.equal(codigo, EXEMPLO_DO_MANUAL);
});

test('CRC16 do exemplo do manual é 1D3D, calculado incluindo "6304"', () => {
  assert.equal(crc16(EXEMPLO_DO_MANUAL.slice(0, -4)), '1D3D');
});

test('CRC16-CCITT-FFFF confere com o valor de referência "123456789" = 29B1', () => {
  assert.equal(crc16('123456789'), '29B1');
});

test('tamanhos dos campos do exemplo: 26 tem 58, GUI 14, chave 36, nome 13, cidade 8, 62 tem 7', () => {
  assert.ok(EXEMPLO_DO_MANUAL.includes('2658' + '0014br.gov.bcb.pix'));
  assert.ok(EXEMPLO_DO_MANUAL.includes('0136123e4567'));
  assert.ok(EXEMPLO_DO_MANUAL.includes('5913Fulano de Tal'));
  assert.ok(EXEMPLO_DO_MANUAL.includes('6008BRASILIA'));
  assert.ok(EXEMPLO_DO_MANUAL.includes('62070503***'));
});

test('com valor, entra o campo 54 antes do país, e o CRC muda', () => {
  const codigo = gerarBrCode({
    chave: '123e4567-e12b-12d1-a456-426655440000', nome: 'Fulano de Tal', cidade: 'BRASILIA', valorCentavos: 15000,
  });
  assert.ok(codigo.includes('5303986' + '5406150.00' + '5802BR'));
  assert.equal(codigo.slice(-4), crc16(codigo.slice(0, -4)));
  assert.notEqual(codigo.slice(-4), '1D3D');
});

test('valor do campo 54: centavos para reais com ponto', () => {
  assert.equal(valorBrCode(1), '0.01');
  assert.equal(valorBrCode(15000), '150.00');
  assert.equal(valorBrCode(123456), '1234.56');
  assert.throws(() => valorBrCode(0));
  assert.throws(() => valorBrCode(10.5));
  assert.throws(() => valorBrCode(10 ** 13));
});

test('nome até 25 e cidade até 15 (Manual do BR Code); acentos saem', () => {
  const base = { chave: '+5571999991234', valorCentavos: 100 };
  assert.ok(gerarBrCode({ ...base, nome: 'a'.repeat(25), cidade: 'Irecê' }).includes('6005Irece'));
  assert.throws(() => gerarBrCode({ ...base, nome: 'a'.repeat(26), cidade: 'Irece' }));
  assert.throws(() => gerarBrCode({ ...base, nome: 'Ana', cidade: 'Feira de Santana' }));
  assert.throws(() => gerarBrCode({ ...base, nome: '', cidade: 'Irece' }));
  assert.equal(semAcentos('São  João'), 'Sao Joao');
});

test('chave até 77 e template 26 até 99', () => {
  const ok = gerarBrCode({ chave: 'a'.repeat(77), nome: 'Ana', cidade: 'Irece' });
  assert.ok(ok.includes('2699'));
  assert.throws(() => gerarBrCode({ chave: 'a'.repeat(78), nome: 'Ana', cidade: 'Irece' }));
  assert.throws(() => campo('59', ''));
});
