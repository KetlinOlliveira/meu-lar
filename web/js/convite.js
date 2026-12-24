// Página do convite para quem ainda não tem o app: mostra o código do link e explica o que fazer.
// Não fala com o Firebase: o convite só é lido e aceito dentro do app, por quem está logado.

/** O código fica no fim do link: /convite/{codigo}. Mesmo formato que o app e as regras aceitam. */
export function codigoDoCaminho(caminho) {
  const pedaco = caminho.replace(/\/+$/, '').split('/').pop() ?? '';
  let codigo;
  try {
    codigo = decodeURIComponent(pedaco).toLowerCase();
  } catch {
    return null; // %xx quebrado no endereço
  }
  return /^[a-z0-9]{12}$/.test(codigo) ? codigo : null;
}

function iniciar() {
  const codigo = codigoDoCaminho(location.pathname);
  if (!codigo) {
    document.getElementById('sem-codigo').hidden = false;
    return;
  }
  // textContent, nunca innerHTML: o código vem do endereço, que qualquer um pode escrever.
  document.getElementById('codigo').textContent = codigo.match(/.{4}/g).join(' ');
  document.getElementById('com-codigo').hidden = false;

  const aviso = document.getElementById('copiado');
  document.getElementById('copiar').addEventListener('click', async () => {
    try {
      await navigator.clipboard.writeText(codigo);
      aviso.textContent = 'Código copiado.';
    } catch {
      aviso.textContent = 'Não deu para copiar. Selecione o código e copie à mão.';
    }
  });
}

if (typeof document !== 'undefined') iniciar();
