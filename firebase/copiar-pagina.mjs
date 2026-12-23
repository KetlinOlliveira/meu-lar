// O Firebase Hosting só publica pastas dentro desta, então copio a página de ../web para ./publico
// antes de publicar ou de subir o emulador. A pasta publico não vai para o Git.
import { cpSync, rmSync } from 'node:fs';
import { basename } from 'node:path';

const fora = new Set(['node_modules', 'testes', 'package.json', 'package-lock.json', 'copiar-imagens.mjs', 'config.exemplo.js']);

rmSync('publico', { recursive: true, force: true });
cpSync('../web', 'publico', {
  recursive: true,
  filter: (origem) => !fora.has(basename(origem)) && !basename(origem).startsWith('.'),
});
console.log('Página copiada para firebase/publico');
