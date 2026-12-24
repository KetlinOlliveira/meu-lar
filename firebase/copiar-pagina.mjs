// O Firebase Hosting só publica pastas dentro desta, então copio a página de ../web para ./publico
// antes de publicar ou de subir o emulador. A pasta publico não vai para o Git.
import { cpSync, rmSync } from 'node:fs';
import { basename } from 'node:path';

const fora = new Set(['node_modules', 'testes', 'package.json', 'package-lock.json', 'copiar-imagens.mjs', 'config.exemplo.js']);

rmSync('publico', { recursive: true, force: true });
cpSync('../web', 'publico', {
  recursive: true,
  // Arquivos ocultos ficam de fora, menos .well-known: o assetlinks.json dele é o que deixa
  // o Android abrir o link do convite direto no app.
  filter: (origem) => {
    const nome = basename(origem);
    return !fora.has(nome) && (!nome.startsWith('.') || nome === '.well-known');
  },
});
console.log('Página copiada para firebase/publico');
