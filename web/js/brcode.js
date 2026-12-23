// BR Code estático do Pix, conforme o Manual de Padrões para Iniciação do Pix (Banco Central,
// versão 2.11.0, seção 2.6) e o Manual do BR Code (versão 2.0.1, tabela 1).
// Cada campo é ID (2 dígitos) + tamanho (2 dígitos) + valor, no padrão EMV.

/** Limites dos campos, em caracteres. */
export const LIMITES = {
  chave: 77, // 26-01: 99 do template - 22 de GUI e cabeçalhos (manual do Pix, nota 22)
  template26: 99,
  nome: 25, // 59 Merchant Name
  cidade: 15, // 60 Merchant City
  valor: 13, // 54 Transaction Amount
};

/** Tira acentos e tudo que não é ASCII visível, como o app já faz ao gravar. */
export function semAcentos(texto) {
  return String(texto)
    .normalize('NFD')
    .replace(/\p{M}/gu, '')
    .replace(/[^ -~]/g, '')
    .replace(/ +/g, ' ')
    .trim();
}

/** Um campo EMV: ID + tamanho com 2 dígitos + valor. */
export function campo(id, valor) {
  if (valor.length < 1 || valor.length > 99) throw new Error(`Campo ${id} com tamanho inválido: ${valor.length}`);
  return id + String(valor.length).padStart(2, '0') + valor;
}

/**
 * CRC16-CCITT-FFFF: polinômio 0x1021, valor inicial 0xFFFF, sobre o texto inteiro,
 * incluindo o "6304" do próprio campo do CRC. Devolve 4 dígitos hexadecimais maiúsculos.
 */
export function crc16(texto) {
  let crc = 0xffff;
  for (let i = 0; i < texto.length; i++) {
    crc ^= texto.charCodeAt(i) << 8;
    for (let bit = 0; bit < 8; bit++) {
      crc = crc & 0x8000 ? ((crc << 1) ^ 0x1021) & 0xffff : (crc << 1) & 0xffff;
    }
  }
  return crc.toString(16).toUpperCase().padStart(4, '0');
}

/** Centavos inteiros para o campo 54: 15000 → "150.00". */
export function valorBrCode(centavos) {
  if (!Number.isInteger(centavos) || centavos < 1) throw new Error('Valor inválido');
  const texto = `${Math.floor(centavos / 100)}.${String(centavos % 100).padStart(2, '0')}`;
  if (texto.length > LIMITES.valor) throw new Error('Valor grande demais');
  return texto;
}

/**
 * Monta o BR Code estático ("Pix copia e cola").
 * valorCentavos é opcional: sem ele, o banco pergunta o valor a quem paga.
 * O txid fica "***", que no QR estático quer dizer "sem identificador" (manual, nota 25).
 */
export function gerarBrCode({ chave, nome, cidade, valorCentavos = null }) {
  const nomeLimpo = semAcentos(nome);
  const cidadeLimpa = semAcentos(cidade);
  if (!chave || chave.length > LIMITES.chave) throw new Error('Chave Pix inválida');
  if (!nomeLimpo || nomeLimpo.length > LIMITES.nome) throw new Error('Nome do recebedor inválido');
  if (!cidadeLimpa || cidadeLimpa.length > LIMITES.cidade) throw new Error('Cidade inválida');

  const contaPix = campo('00', 'br.gov.bcb.pix') + campo('01', chave);
  if (contaPix.length > LIMITES.template26) throw new Error('Chave longa demais');

  const semCrc =
    campo('00', '01') + // Payload Format Indicator
    campo('26', contaPix) + // Merchant Account Information do Pix
    campo('52', '0000') + // Merchant Category Code: não informado
    campo('53', '986') + // moeda: real
    (valorCentavos == null ? '' : campo('54', valorBrCode(valorCentavos))) +
    campo('58', 'BR') +
    campo('59', nomeLimpo) +
    campo('60', cidadeLimpa) +
    campo('62', campo('05', '***')) +
    '6304';
  return semCrc + crc16(semCrc);
}
