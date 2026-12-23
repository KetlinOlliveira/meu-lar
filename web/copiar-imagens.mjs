// Copia as imagens dos itens (item_*) e as gerais (geral_*) do app para web/img.
// A página usa o campo icone da lista, que já é o nome do arquivo. Rode depois de pôr imagem nova no app.
import { copyFileSync, mkdirSync, readdirSync } from 'node:fs';

const origem = new URL('../app/src/main/res/drawable-nodpi/', import.meta.url);
const destino = new URL('./img/', import.meta.url);
mkdirSync(destino, { recursive: true });
const arquivos = readdirSync(origem).filter((nome) => /^(item|geral)_[a-z0-9_]+\.webp$/.test(nome));
for (const nome of arquivos) copyFileSync(new URL(nome, origem), new URL(nome, destino));
console.log(`${arquivos.length} imagens copiadas para web/img`);
