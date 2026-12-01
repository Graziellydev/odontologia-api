import test, { after, afterEach } from 'node:test';
import assert from 'node:assert/strict';
import { JSDOM } from 'jsdom';
import { createServer } from 'vite';
import react from '@vitejs/plugin-react';

const dom = new JSDOM('<!doctype html><html><body></body></html>', { url: 'http://localhost/' });
for (const name of ['window', 'document', 'navigator', 'HTMLElement', 'MutationObserver', 'getComputedStyle', 'localStorage']) {
  Object.defineProperty(globalThis, name, { configurable: true, value: dom.window[name] });
}
globalThis.IS_REACT_ACT_ENVIRONMENT = true;
const React = await import('react');
const { render, screen, within, cleanup, act, waitFor } = await import('@testing-library/react');
const { default: userEvent } = await import('@testing-library/user-event');
const vite = await createServer({ configFile: false, envDir: false, plugins: [react()], appType: 'custom', server: { middlewareMode: true, watch: null, hmr: false } });
const { default: axios } = await vite.ssrLoadModule('axios');
let enviado;
let naoEncontrado = false;
let catalogoEstado = 'pronto';
let buscaPendente = null;
let falharCadastro = false;
let filaDados = [];
axios.defaults.adapter = async (config) => {
  let data = [];
  if (config.url === '/fila-espera' && config.method === 'get') data = filaDados;
  if (config.url === '/fila-espera/catalogo-procedimentos') {
    if (catalogoEstado === 'erro') throw new Error('indisponível');
    data = catalogoEstado === 'vazio' ? [] : [{ id: 2, nome: 'Restauração', especialidade: 'Dentística' }];
  }
  if (config.url === '/pacientes/consulta-triagem') {
    assert.ok(config.params.termo);
    if (naoEncontrado) return { data: [], status: 200, statusText: 'OK', headers: {}, config };
    if (buscaPendente) await new Promise((resolve) => { buscaPendente.resolver = resolve; });
    data = [{ id: 7, nomeCompleto: 'Maria Teste', cpf: '12345678901', numeroProntuario: 'P-7' }, { id: 8, nomeCompleto: 'João Teste', cpf: '12399999999', numeroProntuario: null }];
  }
  if (config.url === '/fila-espera' && config.method === 'post') { enviado = JSON.parse(config.data); data = { id: 9 }; }
  if (config.url === '/api/pacientes' && config.method === 'post') {
    if (falharCadastro) throw { response: { status: 400, data: 'CPF já cadastrado' } };
    data = { id: 7, nomeCompleto: 'Maria Teste', cpf: '12345678901', numeroProntuario: null };
  }
  return { data, status: 200, statusText: 'OK', headers: {}, config };
};
const { default: FilaEspera } = await vite.ssrLoadModule('/src/FilaEspera.jsx');
const { default: CadastroPaciente } = await vite.ssrLoadModule('/src/Pacientes/CadastroPaciente.jsx');
const { default: Toast } = await vite.ssrLoadModule('/src/Toast.jsx');
afterEach(() => { cleanup(); filaDados = []; });
after(async () => { await vite.close(); dom.window.close(); });

test('preserva a ordem prioritária da fila retornada pela API', async () => {
  filaDados = [
    { id: 1, pacienteNome: 'Prioritario', nivelUrgencia: 'MEDIA', diasEspera: 1, prioridadeReagendamento: true, statusFila: 'AGUARDANDO' },
    { id: 2, pacienteNome: 'Mais antigo', nivelUrgencia: 'MEDIA', diasEspera: 30, prioridadeReagendamento: false, statusFila: 'AGUARDANDO' },
  ];
  render(React.createElement(FilaEspera, { usuario: { perfil: 'SECRETARIA' } }));
  await screen.findByText('Prioritario');
  const rows = Array.from(document.querySelectorAll('tbody tr')).map(row => row.textContent);
  assert.ok(rows.findIndex(row => row.includes('Prioritario')) < rows.findIndex(row => row.includes('Mais antigo')));
});

for (const tipo of ['cpf', 'prontuario']) {
  test(`busca por ${tipo}, seleciona procedimento e envia IDs numéricos`, async () => {
    enviado = undefined;
    naoEncontrado = false;
    catalogoEstado = 'pronto';
    const user = userEvent.setup({ document: dom.window.document });
    render(React.createElement(FilaEspera, { usuario: { nome: 'Secretaria', perfil: 'SECRETARIA' } }));
    await user.click(screen.getByRole('button', { name: /Nova triagem/ }));
    const modal = screen.getByRole('dialog', { name: 'Nova triagem' });
    await user.type(within(modal).getByLabelText('Identificação do paciente *'), tipo === 'cpf' ? '123' : 'P-7');
    await user.click(await within(modal).findByRole('option', { name: /Maria Teste/ }));
    await user.selectOptions(await within(modal).findByLabelText('Procedimento *'), '2');
    await user.click(within(modal).getByRole('button', { name: 'Salvar triagem' }));
    assert.equal(enviado.pacienteId, 7);
    assert.equal(enviado.procedimentoId, 2);
  });
}

test('mostra ausência e bloqueia envio sem paciente', async () => {
  naoEncontrado = true;
  catalogoEstado = 'pronto';
  const user = userEvent.setup({ document: dom.window.document });
  render(React.createElement(FilaEspera, { usuario: { perfil: 'SECRETARIA' } }));
  await user.click(screen.getByRole('button', { name: /Nova triagem/ }));
  const modal = screen.getByRole('dialog', { name: 'Nova triagem' });
  await user.type(within(modal).getByLabelText('Identificação do paciente *'), '123');
  assert.ok(await within(modal).findByText('Nenhum paciente encontrado.'));
  assert.equal(within(modal).getByRole('button', { name: 'Salvar triagem' }).disabled, true);
});

test('após cadastro permanece na página e confirma por toast', async () => {
  catalogoEstado = 'pronto';
  document.cookie = 'XSRF-TOKEN=teste; path=/';
  const user = userEvent.setup({ document: dom.window.document });
  render(React.createElement(FilaEspera, { usuario: { perfil: 'SECRETARIA' } }));
  await user.click(screen.getByRole('button', { name: 'Pacientes' }));
  for (const [nome, valor] of [
    [/Nome completo/, 'Maria Teste'], [/^CPF/, '12345678901'], [/Data de nascimento/, '1990-01-01'],
    [/Telefone principal/, '88999999999'], [/CEP/, '1234567'], [/Rua \/ Avenida/, 'Rua Um'],
    [/^Número \*/, '1'], [/Bairro/, 'Centro'], [/Cidade/, 'Quixadá'], [/Disponibilidade de horário/, 'Manhã'],
  ]) await user.type(screen.getByLabelText(nome), valor);
  await user.click(screen.getByRole('button', { name: 'Cadastrar paciente' }));
  assert.ok(await screen.findByText(/Paciente Maria Teste cadastrado com sucesso/));
  assert.equal(screen.queryByRole('button', { name: 'Seguir para triagem' }), null);
  assert.equal(screen.queryByRole('dialog', { name: 'Nova triagem' }), null);
});

for (const estado of ['vazio', 'erro']) {
  test(`catálogo ${estado} informa o problema e impede envio`, async () => {
    catalogoEstado = estado;
    const user = userEvent.setup({ document: dom.window.document });
    render(React.createElement(FilaEspera, { usuario: { perfil: 'SECRETARIA' } }));
    await user.click(screen.getByRole('button', { name: /Nova triagem/ }));
    const modal = screen.getByRole('dialog', { name: 'Nova triagem' });
    assert.ok(await within(modal).findByText(estado === 'vazio' ? /Nenhum procedimento ativo/ : /Não foi possível carregar os procedimentos/));
    assert.equal(within(modal).getByRole('button', { name: 'Salvar triagem' }).disabled, true);
  });
}

test('cadastro independente continua acessível sem callback de triagem', () => {
  render(React.createElement(CadastroPaciente, { nomeUsuario: 'Secretaria' }));
  assert.ok(screen.getByRole('button', { name: 'Cadastrar paciente' }));
  assert.equal(screen.queryByRole('button', { name: 'Seguir para triagem' }), null);
});

for (const integrado of [false, true]) {
  for (const falha of [false, true]) {
    test(`cadastro ${integrado ? 'integrado' : 'independente'} ${falha ? 'mostra erro' : 'confirma sem navegar'}`, async () => {
      falharCadastro = falha;
      document.cookie = 'XSRF-TOKEN=teste; path=/';
      const user = userEvent.setup({ document: dom.window.document });
      render(React.createElement(CadastroPaciente, { nomeUsuario: 'Secretaria', integrado }));
      for (const [nome, valor] of [
        [/Nome completo/, 'Maria Teste'], [/^CPF/, '12345678901'], [/Data de nascimento/, '1990-01-01'],
        [/Telefone principal/, '88999999999'], [/CEP/, '1234567'], [/Rua \/ Avenida/, 'Rua Um'],
        [/^Número \*/, '1'], [/Bairro/, 'Centro'], [/Cidade/, 'Quixadá'], [/Disponibilidade de horário/, 'Manhã'],
      ]) await user.type(screen.getByLabelText(nome), valor);
      await user.click(screen.getByRole('button', { name: 'Cadastrar paciente' }));
      assert.ok(await screen.findByText(falha ? 'CPF já cadastrado' : /Paciente Maria Teste cadastrado com sucesso/));
      assert.ok(screen.getByRole('button', { name: 'Cadastrar paciente' }));
      assert.equal(screen.queryByRole('button', { name: 'Seguir para triagem' }), null);
      falharCadastro = false;
    });
  }
}

test('ignora resposta de busca anterior após alterar o identificador', async () => {
  naoEncontrado = false;
  catalogoEstado = 'pronto';
  buscaPendente = {};
  const user = userEvent.setup({ document: dom.window.document });
  render(React.createElement(FilaEspera, { usuario: { perfil: 'SECRETARIA' } }));
  await user.click(screen.getByRole('button', { name: /Nova triagem/ }));
  const modal = screen.getByRole('dialog', { name: 'Nova triagem' });
  const campo = within(modal).getByLabelText('Identificação do paciente *');
  await user.type(campo, '12345678901');
  await new Promise((resolve) => setTimeout(resolve, 250));
  await user.clear(campo);
  await act(async () => { buscaPendente.resolver(); });
  assert.equal(within(modal).queryByRole('option', { name: /Maria Teste/ }), null);
  buscaPendente = null;
});

test('controles do modal possuem rótulos e são acessíveis pelo teclado', async () => {
  catalogoEstado = 'pronto';
  const user = userEvent.setup({ document: dom.window.document });
  render(React.createElement(FilaEspera, { usuario: { perfil: 'SECRETARIA' } }));
  await user.click(screen.getByRole('button', { name: /Nova triagem/ }));
  const modal = screen.getByRole('dialog', { name: 'Nova triagem' });
  const fechar = within(modal).getByRole('button', { name: 'Fechar' });
  fechar.focus();
  await user.tab();
  assert.equal(document.activeElement, within(modal).getByLabelText('Identificação do paciente *'));
});

test('lista todos os resultados, permite seleção por teclado e invalida ID ao editar', async () => {
  catalogoEstado = 'pronto'; naoEncontrado = false;
  const user = userEvent.setup({ document: dom.window.document });
  render(React.createElement(FilaEspera, { usuario: { perfil: 'SECRETARIA' } }));
  await user.click(screen.getByRole('button', { name: /Nova triagem/ }));
  const modal = screen.getByRole('dialog', { name: 'Nova triagem' });
  const campo = within(modal).getByRole('combobox', { name: 'Identificação do paciente *' });
  assert.equal(campo.placeholder, 'CPF ou número do prontuário');
  await user.type(campo, '123');
  const lista = await within(modal).findByRole('listbox');
  assert.equal(within(lista).getAllByRole('option').length, 2);
  await user.keyboard('{ArrowDown}{Enter}');
  assert.match(campo.value, /Maria Teste/);
  await user.selectOptions(within(modal).getByLabelText('Procedimento *'), '2');
  assert.equal(within(modal).getByRole('button', { name: 'Salvar triagem' }).disabled, false);
  await user.clear(campo);
  assert.equal(within(modal).getByRole('button', { name: 'Salvar triagem' }).disabled, true);
});

test('toast mostra nova confirmação e permite fechamento pelo teclado', async () => {
  const user = userEvent.setup({ document: dom.window.document });
  let fechado = false;
  const { rerender } = render(React.createElement(Toast, { key: 'um', mensagem: 'Primeira', aoFechar: () => { fechado = true; } }));
  assert.match(screen.getByRole('status').textContent, /Primeira/);
  rerender(React.createElement(Toast, { key: 'dois', mensagem: 'Segunda', aoFechar: () => { fechado = true; } }));
  assert.match(screen.getByRole('status').textContent, /Segunda/);
  const botao = screen.getByRole('button', { name: 'Fechar notificação' });
  botao.focus();
  await user.keyboard('{Enter}');
  await waitFor(() => assert.equal(fechado, true));
  assert.equal(screen.queryByRole('status'), null);
});

test('toast fecha automaticamente', async () => {
  let fechado = false;
  render(React.createElement(Toast, { mensagem: 'Concluído', aoFechar: () => { fechado = true; } }));
  await waitFor(() => assert.equal(fechado, true), { timeout: 6000 });
  assert.equal(screen.queryByRole('status'), null);
});
