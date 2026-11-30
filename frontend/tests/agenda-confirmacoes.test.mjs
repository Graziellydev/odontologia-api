import test, { after, afterEach, beforeEach } from 'node:test'
import assert from 'node:assert/strict'
import { JSDOM } from 'jsdom'
import { createServer } from 'vite'
import react from '@vitejs/plugin-react'

const dom = new JSDOM('<!doctype html><html><body></body></html>', { url: 'http://localhost/' })
for (const name of ['window', 'document', 'navigator', 'HTMLElement', 'MutationObserver', 'getComputedStyle', 'localStorage']) {
  Object.defineProperty(globalThis, name, { configurable: true, value: dom.window[name] })
}
globalThis.IS_REACT_ACT_ENVIRONMENT = true
const React = await import('react')
const { render, screen, within, cleanup } = await import('@testing-library/react')
const { default: userEvent } = await import('@testing-library/user-event')
const vite = await createServer({ configFile: false, envDir: false, plugins: [react()], appType: 'custom', server: { middlewareMode: true, watch: null, hmr: false } })
const { default: AgendaConsultas } = await vite.ssrLoadModule('/src/Secretaria/AgendaConsultas.jsx')
const { default: Turnos } = await vite.ssrLoadModule('/src/Secretaria/TurnosDisponiveisSecretaria.jsx')
const { default: axios } = await vite.ssrLoadModule('axios')
axios.defaults.adapter = async (config) => {
  if (config.method === 'post' && falhar) throw { response: { status: 500 } }
  const data = config.url === '/consultas/faltas' ? [{ consultaId: 77, data: dia, ausencia: 'PACIENTE', vinculoPaciente: 'Paciente ausente' }] : {}
  return { data, status: 200, statusText: 'OK', headers: {}, config }
}
const { default: Agenda } = await vite.ssrLoadModule('/src/Secretaria/AgendaSecretaria.jsx')
const data = new Date(); data.setDate(data.getDate() + 7)
const dia = data.toLocaleDateString('en-CA')
let falhar, chamadas, user
const resposta = (status, body) => ({ ok: status >= 200 && status < 300, status, json: async () => body, text: async () => JSON.stringify(body) })
globalThis.fetch = async (url, options = {}) => {
  const parsed = new URL(String(url), 'http://localhost')
  const method = options.method || 'GET'
  chamadas.push({ path: parsed.pathname, method })
  if (method !== 'GET' && falhar) return resposta(500, { message: 'Falha simulada' })
  if (parsed.pathname === '/api/consultas/fila-disponivel') return resposta(200, [{ filaEsperaId: 2, paciente: 'Paciente teste', procedimento: 'Restauração', statusFila: 'AGUARDANDO' }])
  if (parsed.pathname === '/api/consultas/alunos-elegiveis') return resposta(200, [{ alunoId: 3, turmaId: 4, aluno: 'Aluno teste', turma: 'Turma A' }])
  if (parsed.pathname === '/api/consultas/disponibilidade') return resposta(200, [{ data: dia, turno: 'TARDE', vagasDisponiveis: 1 }])
  if (parsed.pathname === '/api/vagas/grade') return resposta(200, [{ data: dia, turno: 'TARDE', situacao: 'LIVRE', cadeiraId: 5, cadeiraNumero: '05', vagaId: 6 }, { data: parsed.searchParams.get('inicio'), turno: 'MANHA', situacao: 'LIVRE', cadeiraId: 10, cadeiraNumero: '10', vagaId: 11 }, { data: parsed.searchParams.get('inicio'), turno: 'TARDE', situacao: 'BLOQUEADA', cadeiraId: 12, cadeiraNumero: '12', vagaId: 13 }])
  if (parsed.pathname === '/api/consultas' && method === 'GET') return resposta(200, [{ id: 9, paciente: 'Paciente teste', aluno: 'Aluno teste', alunoId: 3, filaEsperaId: 2, data: dia, turno: 'MANHA', status: 'AGENDADO' }])
  if (parsed.pathname === '/api/consultas' || parsed.pathname.startsWith('/api/consultas/9/')) return resposta(200, { id: 9, paciente: 'Paciente teste', aluno: 'Aluno teste', data: dia, turno: 'TARDE', status: 'AGENDADO' })
  if (parsed.pathname.startsWith('/api/vagas')) return resposta(200, { criadas: 1, jaExistentes: 0 })
  throw new Error(`Requisição não prevista: ${method} ${parsed.pathname}`)
}

for (const falha of [false, true]) {
  test(`registro de falta ${falha ? 'falho' : 'confirmado'} pela agenda`, async () => {
    falhar = falha
    render(React.createElement(Agenda))
    await user.type(screen.getByLabelText('ID da consulta'), '77')
    await user.selectOptions(screen.getByLabelText('Quem faltou?'), 'PACIENTE')
    await user.click(screen.getByRole('button', { name: 'Registrar falta' }))
    if (falha) { assert.ok(await screen.findByRole('alert')); assert.equal(screen.queryByText(/Falta da consulta #77 registrada com sucesso/), null) }
    else assert.ok(await screen.findByText('Falta da consulta #77 registrada com sucesso.'))
  })
  test(`reagendamento por falta ${falha ? 'falho' : 'confirmado'} pela agenda`, async () => {
    falhar = falha
    render(React.createElement(Agenda))
    await user.click(await screen.findByRole('button', { name: 'Reagendar' }))
    await user.type(screen.getByLabelText('Nova Vaga ID'), '15')
    await user.click(screen.getByRole('button', { name: 'Confirmar reagendamento' }))
    if (falha) { assert.ok(await screen.findByRole('alert')); assert.equal(screen.queryByText(/Reagendamento da consulta #77 concluído/), null) }
    else assert.ok(await screen.findByText('Reagendamento da consulta #77 concluído com sucesso.'))
  })
}

for (const operacao of ['bloquear', 'desbloquear', 'remover']) {
  for (const falha of [false, true]) {
    test(`${operacao} turno ${falha ? 'sem sucesso falso' : 'confirma'}`, async () => {
      falhar = falha
      render(React.createElement(Turnos))
      if (operacao === 'bloquear') {
        await user.click(await screen.findByRole('button', { name: 'Bloquear' }))
        await user.type(screen.getByLabelText('Motivo'), 'Manutenção')
        await user.click(screen.getByRole('button', { name: 'Salvar bloqueio' }))
      } else await user.click(await screen.findByRole('button', { name: operacao === 'desbloquear' ? 'Desbloquear' : 'Excluir' }))
      const texto = operacao === 'bloquear' ? 'Turno bloqueado.' : operacao === 'desbloquear' ? 'Turno desbloqueado.' : 'Turno removido. O espaço continua livre na grade.'
      if (falha) { assert.ok(await screen.findByRole('alert')); assert.equal(screen.queryByText(texto), null) }
      else assert.ok(await screen.findByText(texto))
    })
  }
}
beforeEach(() => { falhar = false; chamadas = []; user = userEvent.setup({ document: dom.window.document }); document.cookie = 'XSRF-TOKEN=teste; path=/'; dom.window.confirm = () => true })
afterEach(() => cleanup())
after(async () => { await vite.close(); dom.window.close() })

for (const falha of [false, true]) {
  test(`cancelamento de consulta ${falha ? 'falho' : 'confirmado'}`, async () => {
    falhar = falha
    render(React.createElement(AgendaConsultas))
    await screen.findByText('Consulta #9')
    await user.click(screen.getByTitle('Cancelar consulta'))
    if (falha) { assert.ok(await screen.findByRole('alert')); assert.equal(screen.queryByText('Consulta cancelada com sucesso.'), null) }
    else assert.ok(await screen.findByText('Consulta cancelada com sucesso.'))
    assert.ok(chamadas.some((c) => c.path === '/api/consultas/9/cancelar' && c.method === 'PATCH'))
  })
}

for (const falha of [false, true]) {
  test(`criação de agendamento ${falha ? 'falha' : 'preserva comprovante'}`, async () => {
    falhar = falha
    render(React.createElement(AgendaConsultas))
    const form = document.getElementById('novo-agendamento-form')
    await user.selectOptions(await within(form).findByLabelText('Paciente da fila'), '2')
    await user.type(within(form).getByLabelText('Data'), dia)
    await user.selectOptions(within(form).getByLabelText('Turno'), 'TARDE')
    const aluno = within(form).getByLabelText('Aluno responsável')
    await within(form).findByRole('option', { name: /Aluno teste/ })
    await user.selectOptions(aluno, '3:4')
    await user.click(within(form).getByRole('button', { name: /Agendar consulta/ }))
    if (falha) { assert.ok(await within(form).findByRole('alert')); assert.equal(screen.queryByText('Consulta adicionada à agenda com sucesso.'), null) }
    else { assert.ok(await screen.findByText('Consulta adicionada à agenda com sucesso.')); assert.ok(screen.getByRole('heading', { name: 'Comprovante da consulta' })) }
    assert.ok(chamadas.some((c) => c.path === '/api/consultas' && c.method === 'POST'))
  })
}

for (const falha of [false, true]) {
  test(`remarcação ${falha ? 'falha' : 'preserva comprovante'}`, async () => {
    falhar = falha
    render(React.createElement(AgendaConsultas))
    await screen.findByText('Consulta #9')
    await user.click(screen.getByTitle('Remarcar'))
    const form = screen.getByRole('heading', { name: 'Remarcar consulta' }).closest('form')
    await user.type(within(form).getByLabelText('Nova data'), dia)
    await within(form).findByRole('option', { name: 'Tarde' })
    await user.selectOptions(within(form).getByLabelText('Novo turno'), 'TARDE')
    await within(form).findByRole('option', { name: 'Cadeira 05' })
    await user.selectOptions(within(form).getByLabelText('Nova cadeira'), '5')
    await user.click(within(form).getByRole('button', { name: 'Confirmar remarcação' }))
    if (falha) { assert.ok(await within(form).findByRole('alert')); assert.equal(screen.queryByText('Consulta remarcada com sucesso.'), null) }
    else { assert.ok(await screen.findByText('Consulta remarcada com sucesso.')); assert.ok(screen.getByRole('heading', { name: 'Comprovante da consulta' })) }
    assert.ok(chamadas.some((c) => c.path === '/api/consultas/9/remarcar' && c.method === 'POST'))
  })
}

for (const falha of [false, true]) {
  test(`criação de turnos ${falha ? 'falha' : 'confirmada'}`, async () => {
    falhar = falha
    render(React.createElement(Turnos))
    await user.click(screen.getByText('Gerar turnos'))
    await user.click(screen.getByRole('button', { name: 'Confirmar geração' }))
    if (falha) { assert.ok(await screen.findByRole('alert')); assert.equal(screen.queryByText(/turnos criados/), null) }
    else assert.ok(await screen.findByText(/1 turnos criados/))
    assert.ok(chamadas.some((c) => c.path === '/api/vagas/geracoes' && c.method === 'POST'))
  })
}
