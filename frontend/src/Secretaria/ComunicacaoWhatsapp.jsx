import { useCallback, useEffect, useMemo, useState } from 'react'
import { CheckCircle2, ChevronLeft, ChevronRight, ExternalLink, MessageCircle, RefreshCw, Save, Send } from 'lucide-react'
import {
  atualizarAutomacaoWhatsapp, atualizarTemplateWhatsapp, ativarTemplateWhatsapp,
  listarAutomacoesWhatsapp, listarChamadasRapidas, listarHistoricoAutomacaoWhatsapp,
  listarNotificacoesWhatsApp, listarTemplatesWhatsapp, processarLembretes24h,
  simularRespostaWhatsapp,
} from '../services/agendamentoService.js'
import './ComunicacaoWhatsapp.css'

const POR_PAGINA = 6
const TIPOS = {
  LEMBRETE_24H: 'Lembrete 24h',
  AVISO_CANCELAMENTO: 'Cancelamento',
  AVISO_REMARCACAO: 'Remarcação',
  OFERTA_VAGA_DESISTENCIA: 'Chamada rápida',
  PESQUISA_SATISFACAO: 'Fim do tratamento',
  CONVITE_REAGENDAMENTO: 'Convite de remarcação',
  COMPROVANTE_AGENDAMENTO: 'Confirmação',
}

function dataHora(valor) {
  if (!valor) return 'Data não disponível'
  return new Date(valor).toLocaleString('pt-BR', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' })
}

function dataLonga(valor) {
  if (!valor) return 'Data não disponível'
  return new Date(valor).toLocaleDateString('pt-BR')
}

function telefoneMascarado(valor) {
  if (!valor) return 'Telefone indisponível'
  const digitos = String(valor).replace(/\D/g, '')
  return digitos.length < 4 ? '••••' : `•••••${digitos.slice(-4)}`
}

function statusTexto(item) {
  if (item.status === 'CONFIRMADO_RESPOSTA') {
    if (item.respostaRecebida === '1') return 'Confirmada · resposta 1'
    if (item.respostaRecebida === '2') return 'Cancelada · resposta 2'
    return 'Resposta recebida'
  }
  if (item.status === 'PENDENTE') return 'Pendente de envio'
  if (item.status === 'ERRO') return 'Falha de envio'
  return item.status || 'Status indisponível'
}

function previewModelo(conteudo) {
  return (conteudo || '').replace(/\{\{([A-Za-z][A-Za-z0-9_]*)}}/g, '⟦$1⟧')
}

function ComunicacaoWhatsapp() {
  const [aba, setAba] = useState('mensagens')
  const [inicio, setInicio] = useState('')
  const [fim, setFim] = useState('')
  const [tipo, setTipo] = useState('')
  const [status, setStatus] = useState('')
  const [itens, setItens] = useState([])
  const [selecionadaId, setSelecionadaId] = useState(null)
  const [pagina, setPagina] = useState(0)
  const [carregando, setCarregando] = useState(false)
  const [processando, setProcessando] = useState(false)
  const [erro, setErro] = useState('')
  const [aviso, setAviso] = useState('')
  const [atualizado, setAtualizado] = useState(null)
  const [automacoes, setAutomacoes] = useState([])
  const [modelos, setModelos] = useState([])
  const [edicoes, setEdicoes] = useState({})
  const [historicos, setHistoricos] = useState({})
  const [erroAutomacoes, setErroAutomacoes] = useState('')
  const [mensagemAutomacoes, setMensagemAutomacoes] = useState('')
  const [carregandoAutomacoes, setCarregandoAutomacoes] = useState(false)
  const [chamadas, setChamadas] = useState([])
  const [erroChamadas, setErroChamadas] = useState('')
  const [carregandoChamadas, setCarregandoChamadas] = useState(false)

  const consultar = useCallback(async () => {
    setCarregando(true)
    setErro('')
    try {
      const resultado = await listarNotificacoesWhatsApp({ inicio, fim, tipo, status })
      setItens(Array.isArray(resultado) ? resultado : [])
      setAtualizado(new Date())
      setPagina(0)
    } catch (falha) {
      setErro(falha?.message || 'Não foi possível carregar as notificações.')
      setItens([])
    } finally {
      setCarregando(false)
    }
  }, [inicio, fim, tipo, status])

  const consultarAutomacoes = useCallback(async () => {
    setCarregandoAutomacoes(true)
    setErroAutomacoes('')
    try {
      const [listaAutomacoes, listaModelos] = await Promise.all([
        listarAutomacoesWhatsapp(), listarTemplatesWhatsapp(),
      ])
      setAutomacoes(Array.isArray(listaAutomacoes) ? listaAutomacoes : [])
      setModelos(Array.isArray(listaModelos) ? listaModelos : [])
      setEdicoes({})
    } catch (falha) {
      setErroAutomacoes(falha?.message || 'Não foi possível carregar modelos e automações.')
      setAutomacoes([])
      setModelos([])
    } finally {
      setCarregandoAutomacoes(false)
    }
  }, [])

  const consultarChamadas = useCallback(async () => {
    setCarregandoChamadas(true)
    setErroChamadas('')
    try {
      const resultado = await listarChamadasRapidas()
      setChamadas(Array.isArray(resultado) ? resultado : [])
    } catch (falha) {
      setErroChamadas(falha?.message || 'Não foi possível carregar as chamadas rápidas.')
      setChamadas([])
    } finally {
      setCarregandoChamadas(false)
    }
  }, [])

  useEffect(() => {
    let ativa = true
    queueMicrotask(() => { if (ativa) void consultar() })
    return () => { ativa = false }
  }, [consultar])

  useEffect(() => {
    if (aba === 'automacoes') void consultarAutomacoes()
    if (aba === 'chamada') void consultarChamadas()
  }, [aba, consultarAutomacoes, consultarChamadas])

  const idSelecionado = itens.some((item) => item.id === selecionadaId)
    ? selecionadaId : itens[0]?.id ?? null
  const selecionada = useMemo(
    () => itens.find((item) => item.id === idSelecionado) || null,
    [itens, idSelecionado],
  )
  const lembrete = itens.find((item) => item.tipo === 'LEMBRETE_24H') || null
  const totalPaginas = Math.max(1, Math.ceil(itens.length / POR_PAGINA))
  const exibidas = itens.slice(pagina * POR_PAGINA, (pagina + 1) * POR_PAGINA)
  const chamadasNotificacao = itens.filter((item) => item.tipo === 'OFERTA_VAGA_DESISTENCIA')
  const chamada = chamadasNotificacao[0] || null
  const demandaCount = chamada
    ? chamadasNotificacao.filter((item) => item.consultaId === chamada.consultaId).length
    : 0
  const permiteResposta = selecionada && ['LEMBRETE_24H', 'OFERTA_VAGA_DESISTENCIA'].includes(selecionada.tipo)

  async function gerarLembretes() {
    setProcessando(true)
    setErro('')
    setAviso('')
    try {
      const resultado = await processarLembretes24h()
      setAviso(`${resultado?.criadas ?? 0} lembrete(s) preparado(s). Nenhuma mensagem foi enviada automaticamente.`)
      await consultar()
    } catch (falha) {
      setErro(falha?.message || 'Não foi possível gerar os lembretes.')
    } finally {
      setProcessando(false)
    }
  }

  async function simular(mensagem) {
    if (!selecionada?.telefonePaciente) return
    setErro('')
    setAviso('Simulação de teste enviada ao webhook; não é uma mensagem real do WhatsApp.')
    try {
      await simularRespostaWhatsapp(selecionada.telefonePaciente, mensagem)
      await consultar()
    } catch (falha) {
      setAviso('')
      setErro(falha?.message || 'Não foi possível simular a resposta.')
    }
  }

  async function salvarModelo(modelo) {
    const conteudo = edicoes[modelo.codigo]?.conteudo ?? modelo.conteudo
    try {
      const atualizadoModelo = await atualizarTemplateWhatsapp(modelo.codigo, conteudo)
      setModelos((anteriores) => anteriores.map((item) => item.codigo === modelo.codigo ? atualizadoModelo : item))
      setEdicoes((anteriores) => ({ ...anteriores, [modelo.codigo]: { ...anteriores[modelo.codigo], conteudo: atualizadoModelo.conteudo } }))
      setMensagemAutomacoes(`Modelo “${modelo.descricao}” salvo no banco.`)
      setErroAutomacoes('')
    } catch (falha) {
      setMensagemAutomacoes('')
      setErroAutomacoes(falha?.message || 'Não foi possível salvar o modelo.')
    }
  }

  async function alternarModelo(modelo) {
    const ativo = !modelo.ativo
    try {
      const resultado = await ativarTemplateWhatsapp(modelo.codigo, ativo)
      setModelos((anteriores) => anteriores.map((item) => item.codigo === modelo.codigo ? resultado : item))
      setMensagemAutomacoes(ativo ? 'Modelo ativado.' : 'Modelo desativado.')
      setErroAutomacoes('')
    } catch (falha) {
      setMensagemAutomacoes('')
      setErroAutomacoes(falha?.message || 'Não foi possível alterar o modelo.')
    }
  }

  async function salvarAutomacao(automacao) {
    const edicao = edicoes[`auto-${automacao.codigo}`] || {}
    try {
      const resultado = await atualizarAutomacaoWhatsapp(automacao.codigo, {
        ativo: edicao.ativo ?? automacao.ativo,
        templateCodigo: edicao.templateCodigo ?? automacao.templateCodigo,
      })
      setAutomacoes((anteriores) => anteriores.map((item) => item.codigo === automacao.codigo ? resultado : item))
      setMensagemAutomacoes('Configuração da automação salva no banco.')
      setErroAutomacoes('')
    } catch (falha) {
      setMensagemAutomacoes('')
      setErroAutomacoes(falha?.message || 'Não foi possível salvar a automação.')
    }
  }

  async function consultarHistorico(codigo) {
    try {
      const resultado = await listarHistoricoAutomacaoWhatsapp(codigo)
      setHistoricos((anteriores) => ({ ...anteriores, [codigo]: resultado }))
    } catch (falha) {
      setErroAutomacoes(falha?.message || 'Não foi possível consultar o histórico.')
    }
  }

  function abrirNovaChamada() {
    setAba('chamada')
    setAviso('As ofertas são preparadas para vagas liberadas e compatibilidades definidas pelas regras da fila.')
  }

  const ultimaComunicacao = (itensComTipo) => {
    const item = itensComTipo[0]
    if (!item) return <p className="cw-empty-card">Nenhuma comunicação registrada.</p>
    return <>
      <strong>{item.paciente}</strong>
      <small>{item.dataConsulta ? dataLonga(item.dataConsulta) : dataHora(item.criadaEm)}</small>
      <p>{item.conteudo}</p>
      <span className={`cw-status-pill ${item.status === 'ERRO' ? 'cw-bad' : item.status === 'PENDENTE' ? 'cw-wait' : 'cw-good'}`}>{statusTexto(item)}</span>
    </>
  }

  return (
    <main className="com-whatsapp">
      <header className="cw-header">
        <div>
          <span className="cw-eyebrow">CLÍNICA ACADÊMICA / SECRETARIA</span>
          <h1>Comunicação</h1>
          <p>Mensagens e fluxos de atendimento · representação de integração, sem envio real.</p>
        </div>
        <button className="cw-button cw-primary" type="button" onClick={abrirNovaChamada}>
          <MessageCircle size={16} /> Nova chamada rápida
        </button>
      </header>

      <nav className="cw-tabs" aria-label="Áreas de comunicação">
        <button type="button" role="tab" aria-selected={aba === 'mensagens'} onClick={() => setAba('mensagens')}>Mensagens</button>
        <button type="button" role="tab" aria-selected={aba === 'automacoes'} onClick={() => setAba('automacoes')}>Automações</button>
        <button type="button" role="tab" aria-selected={aba === 'chamada'} onClick={() => setAba('chamada')}>Chamada rápida</button>
      </nav>

      {aviso && <p className="cw-feedback cw-notice" role="status">{aviso}</p>}
      {erro && <p className="cw-feedback cw-error" role="alert">{erro}</p>}

      {aba === 'mensagens' && <>
        <section className="cw-filters" aria-label="Filtros de notificações">
          <label className="cw-period">Período
            <span><input aria-label="Data inicial" type="date" value={inicio} onChange={(event) => setInicio(event.target.value)} />
              <span aria-hidden="true">–</span>
              <input aria-label="Data final" type="date" value={fim} onChange={(event) => setFim(event.target.value)} /></span>
          </label>
          <label>Tipo
            <select value={tipo} onChange={(event) => setTipo(event.target.value)}>
              <option value="">Todos os tipos</option>
              {Object.entries(TIPOS).map(([valor, rotulo]) => <option key={valor} value={valor}>{rotulo}</option>)}
            </select>
          </label>
          <label>Status
            <select value={status} onChange={(event) => setStatus(event.target.value)}>
              <option value="">Todos os status</option>
              <option value="PENDENTE">Pendente</option>
              <option value="ENVIADO">Enviado</option>
              <option value="CONFIRMADO_RESPOSTA">Resposta recebida</option>
              <option value="ERRO">Falha</option>
            </select>
          </label>
        </section>

        <section className="cw-grid">
          <article className="cw-card cw-table-card">
            <header className="cw-card-heading">
              <div><h2>Caixa de mensagens</h2><p>Destinatários e números mascarados</p></div>
              <button type="button" className="cw-icon-button" aria-label="Atualizar mensagens" onClick={consultar} disabled={carregando}><RefreshCw size={15} /></button>
            </header>
            <div className="cw-table-wrap">
              <table>
                <thead><tr><th>Destinatário</th><th>Tipo / data</th><th>Status</th></tr></thead>
                <tbody>
                  {carregando && <tr><td colSpan="3" className="cw-empty">Carregando mensagens…</td></tr>}
                  {!carregando && exibidas.length === 0 && <tr><td colSpan="3" className="cw-empty">Nenhuma notificação corresponde aos filtros.</td></tr>}
                  {!carregando && exibidas.map((item) => (
                    <tr key={item.id} className={item.id === idSelecionado ? 'cw-selected' : ''} onClick={() => setSelecionadaId(item.id)}>
                      <td><strong>{item.paciente}</strong><small>{telefoneMascarado(item.telefonePaciente)}</small></td>
                      <td>{TIPOS[item.tipo] || item.tipo}<small>{dataHora(item.criadaEm)}</small></td>
                      <td><span className={`cw-status-pill ${item.status === 'ERRO' ? 'cw-bad' : item.status === 'PENDENTE' ? 'cw-wait' : 'cw-good'}`}>{statusTexto(item)}</span></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <footer className="cw-pagination">
              <span>{itens.length ? `${pagina * POR_PAGINA + 1}–${Math.min((pagina + 1) * POR_PAGINA, itens.length)} de ${itens.length} envios` : '0 envios'}{atualizado ? ` · atualização às ${atualizado.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })}` : ''}</span>
              <div><button type="button" aria-label="Página anterior" disabled={pagina === 0} onClick={() => setPagina((valor) => Math.max(0, valor - 1))}><ChevronLeft size={15} /></button><span>{pagina + 1}</span><button type="button" aria-label="Próxima página" disabled={pagina + 1 >= totalPaginas} onClick={() => setPagina((valor) => Math.min(totalPaginas - 1, valor + 1))}><ChevronRight size={15} /></button></div>
            </footer>
          </article>

          <article className="cw-card cw-reminder">
            <header className="cw-card-heading"><div><h2>Lembrete automático · 24h antes</h2><p>{lembrete ? `${lembrete.paciente} · consulta de ${dataLonga(lembrete.dataConsulta)}` : 'Prévia e situação da confirmação'}</p></div></header>
            {!lembrete ? <p className="cw-empty-card">Nenhum lembrete encontrado para os filtros atuais.</p> : <>
              <div className="cw-message-preview"><strong>Prévia da mensagem</strong><p>{lembrete.conteudo}</p><small>Os campos de data usam apenas dados disponíveis no cadastro.</small></div>
              <div className="cw-response-row"><span>Resposta 1 · confirmar</span><span>Resposta 2 · cancelar</span></div>
              <p className="cw-confirm-state">Situação da confirmação · {statusTexto(lembrete)}</p>
              <div className="cw-alert"><strong>Uma confirmação por consulta</strong><p>A confirmação é registrada na agenda após uma resposta processada; a prévia não confirma o envio.</p></div>
              <button className="cw-button cw-secondary" type="button" onClick={gerarLembretes} disabled={processando}>
                <RefreshCw size={14} className={processando ? 'cw-spin' : ''} />{processando ? 'Preparando…' : 'Gerar lembretes 24h'}
              </button>
            </>}
          </article>

          <article className="cw-card cw-call-summary">
            <header className="cw-card-heading"><div><h2>Chamada rápida · vaga liberada</h2><p>{chamada ? `${dataLonga(chamada.dataConsulta)} · ${chamada.turno === 'MANHA' ? 'manhã' : chamada.turno === 'TARDE' ? 'tarde' : 'turno indisponível'} · ${chamada.cadeira || 'cadeira indisponível'}` : 'Acompanhe ofertas geradas pelas regras da fila'}</p></div></header>
            {!chamada ? <p className="cw-empty-card">Nenhuma chamada rápida registrada para o período filtrado.</p> : <>
              <div><strong>{chamada.procedimento || 'Procedimento indisponível'} · dente {chamada.dente || '—'} · classe {chamada.classe || '—'}</strong><p>{demandaCount} demanda(s) compatível(is) notificada(s)</p></div>
              <div className="cw-alert"><strong>A primeira aceitação compatível ocupa a vaga</strong><p>Os demais recebem aviso de indisponibilidade. Sem compatíveis, a vaga continua disponível e a Secretaria é avisada.</p></div>
            </>}
          </article>
        </section>

        <section className="cw-lower-cards" aria-label="Outras comunicações">
          <article className="cw-card"><h2>Remarcação</h2>{ultimaComunicacao(itens.filter((item) => item.tipo === 'AVISO_REMARCACAO'))}</article>
          <article className="cw-card"><h2>Cancelamento</h2>{ultimaComunicacao(itens.filter((item) => item.tipo === 'AVISO_CANCELAMENTO'))}</article>
          <article className="cw-card"><h2>Fim do tratamento</h2>{ultimaComunicacao(itens.filter((item) => item.tipo === 'PESQUISA_SATISFACAO'))}</article>
        </section>

        <article className="cw-card cw-preview">
          <header className="cw-card-heading"><div><h2>Prévia da conversa</h2><p>{selecionada ? `${selecionada.paciente} · ${TIPOS[selecionada.tipo] || selecionada.tipo}` : 'Selecione uma notificação'}</p></div></header>
          {!selecionada ? <div className="cw-empty cw-preview-empty">A prévia aparecerá quando uma mensagem for selecionada.</div> : <>
            <span className="cw-wa-badge"><MessageCircle size={13} /> WhatsApp · acompanhamento de status</span>
            <div className="cw-chat">
              <small className="cw-chat-date">{dataHora(selecionada.criadaEm)}</small>
              <div className="cw-bubble cw-outgoing">{selecionada.conteudo}<small>{selecionada.status === 'ENVIADO' ? 'Status registrado como enviado' : 'Pronta para envio manual · revisar antes do envio'}</small></div>
              {selecionada.respostaRecebida && <div className="cw-bubble cw-incoming">{selecionada.respostaRecebida}<small>{selecionada.respondidaEm ? dataHora(selecionada.respondidaEm) : 'Resposta registrada'}</small></div>}
            </div>
            <div className="cw-actions">
              <a className="cw-button cw-whatsapp" href={selecionada.linkWhatsapp || undefined} target="_blank" rel="noreferrer" aria-disabled={!selecionada.linkWhatsapp}>
                <ExternalLink size={15} /> Abrir no WhatsApp
              </a>
              {selecionada.status === 'ERRO' && <a className="cw-button cw-secondary" href={selecionada.linkWhatsapp || undefined} target="_blank" rel="noreferrer" aria-disabled={!selecionada.linkWhatsapp}>Revisar contato e tentar novamente</a>}
              <div>
                <button className="cw-button cw-simulate" type="button" disabled={!permiteResposta || !selecionada.telefonePaciente} onClick={() => simular('1')}><Send size={14} /> Simular 1 · Confirmar</button>
                <button className="cw-button cw-simulate" type="button" disabled={!permiteResposta || !selecionada.telefonePaciente} onClick={() => simular('2')}><Send size={14} /> Simular 2 · Cancelar</button>
              </div>
              <small className="cw-simulation-note">Simulações de teste; não são respostas recebidas diretamente do WhatsApp.</small>
            </div>
            {selecionada.respostaRecebida === '1' && selecionada.tipo === 'LEMBRETE_24H' && <div className="cw-confirmed"><CheckCircle2 size={17} /><div><strong>Confirmação registrada na agenda</strong><small>{selecionada.respondidaEm ? dataHora(selecionada.respondidaEm) : 'Resposta recebida: 1'}</small></div></div>}
          </>}
        </article>
      </>}

      {aba === 'automacoes' && <section className="cw-management">
        <header className="cw-section-header"><div><h2>Modelos e automações</h2><p>As alterações são persistidas e usadas nas próximas notificações.</p></div><button className="cw-icon-button" type="button" aria-label="Atualizar automações" onClick={consultarAutomacoes}><RefreshCw size={15} /></button></header>
        {erroAutomacoes && <p className="cw-feedback cw-error" role="alert">{erroAutomacoes}</p>}
        {mensagemAutomacoes && <p className="cw-feedback cw-notice" role="status">{mensagemAutomacoes}</p>}
        {carregandoAutomacoes ? <p className="cw-empty-card">Carregando modelos e automações…</p> : <>
          <h3>Modelos de mensagem</h3>
          <div className="cw-template-grid">
            {modelos.map((modelo) => {
              const conteudo = edicoes[modelo.codigo]?.conteudo ?? modelo.conteudo
              return <article className="cw-card cw-template" key={modelo.codigo}>
                <header><div><h3>{modelo.descricao}</h3><small>{TIPOS[modelo.codigo] || modelo.codigo}</small></div><span className={`cw-status-pill ${modelo.ativo ? 'cw-good' : 'cw-wait'}`}>{modelo.ativo ? 'Ativo' : 'Desativado'}</span></header>
                <label>Conteúdo da mensagem<textarea maxLength={4000} value={conteudo} onChange={(event) => setEdicoes((anteriores) => ({ ...anteriores, [modelo.codigo]: { ...anteriores[modelo.codigo], conteudo: event.target.value } }))} /></label>
                <div className="cw-template-preview"><strong>Prévia com variáveis</strong><p>{previewModelo(conteudo)}</p></div>
                <div className="cw-variable-list"><strong>Variáveis disponíveis</strong><div>{(modelo.variaveisDisponiveis || []).map((variavel) => <code key={variavel}>{`{{${variavel}}}`}</code>)}</div></div>
                <small className="cw-updated">Última atualização: {dataHora(modelo.atualizadoEm)}{modelo.atualizadoPorId ? ` · usuário ${modelo.atualizadoPorId}` : ' · carga inicial'}</small>
                <footer><button className="cw-button cw-primary" type="button" onClick={() => salvarModelo(modelo)}><Save size={14} /> Salvar alterações</button><button className="cw-button cw-secondary" type="button" onClick={() => alternarModelo(modelo)}>{modelo.ativo ? 'Desativar' : 'Ativar'}</button></footer>
              </article>
            })}
          </div>
          <h3>Automações</h3>
          <div className="cw-automation-list">
            {automacoes.map((automacao) => {
              const edicao = edicoes[`auto-${automacao.codigo}`] || {}
              return <article className="cw-card cw-automation" key={automacao.codigo}>
                <div><h3>{automacao.descricao}</h3><p>Evento: {automacao.eventoDisparador} · antecedência: {automacao.antecedenciaMinutos} min</p><small>Última execução: {automacao.ultimaExecucaoEm ? `${dataHora(automacao.ultimaExecucaoEm)} · ${automacao.resultadoUltimaExecucao} · ${automacao.registrosPreparados} preparado(s)` : 'Sem execução registrada'}</small>{automacao.ultimaFalha && <small className="cw-error-text">Última falha: {automacao.ultimaFalha}</small>}</div>
                <label>Modelo<select value={edicao.templateCodigo ?? automacao.templateCodigo} onChange={(event) => setEdicoes((anteriores) => ({ ...anteriores, [`auto-${automacao.codigo}`]: { ...anteriores[`auto-${automacao.codigo}`], templateCodigo: event.target.value } }))}>{modelos.filter((modelo) => modelo.ativo).map((modelo) => <option key={modelo.codigo} value={modelo.codigo}>{modelo.descricao}</option>)}</select></label>
                <label className="cw-toggle"><input type="checkbox" checked={edicao.ativo ?? automacao.ativo} onChange={(event) => setEdicoes((anteriores) => ({ ...anteriores, [`auto-${automacao.codigo}`]: { ...anteriores[`auto-${automacao.codigo}`], ativo: event.target.checked } }))} /> Ativada</label>
                <button className="cw-button cw-primary" type="button" onClick={() => salvarAutomacao(automacao)}><Save size={14} /> Salvar automação</button>
                <button className="cw-button cw-secondary" type="button" onClick={() => consultarHistorico(automacao.codigo)}>Consultar histórico</button>
                {historicos[automacao.codigo] && <ol className="cw-history">{historicos[automacao.codigo].map((registro) => <li key={registro.id}>{dataHora(registro.iniciadaEm)} · {registro.resultado} · {registro.registrosPreparados} preparado(s){registro.erroResumido ? ` · ${registro.erroResumido}` : ''}</li>)}</ol>}
              </article>
            })}
          </div>
        </>}
        <p className="cw-provider-note">Integração de envio automático pendente. Abrir um link do WhatsApp não confirma o envio.</p>
      </section>}

      {aba === 'chamada' && <section className="cw-management">
        <header className="cw-section-header"><div><h2>Chamada rápida</h2><p>Vagas e candidatos compatíveis conforme prioridade atual da fila.</p></div><button className="cw-icon-button" type="button" aria-label="Atualizar chamadas rápidas" onClick={consultarChamadas}><RefreshCw size={15} /></button></header>
        {erroChamadas && <p className="cw-feedback cw-error" role="alert">{erroChamadas}</p>}
        {carregandoChamadas ? <p className="cw-empty-card">Carregando ofertas…</p> : chamadas.length === 0 ? <p className="cw-empty-card">Nenhuma vaga com chamada rápida registrada.</p> : <div className="cw-call-list">
          {chamadas.map((oferta) => <article className="cw-card cw-call-detail" key={oferta.consultaOrigemId}>
            <header><div><h3>Vaga {oferta.cadeira || 'indisponível'} · {oferta.procedimento || 'procedimento indisponível'}</h3><p>{dataLonga(oferta.data)} · {oferta.turno === 'MANHA' ? 'manhã' : oferta.turno === 'TARDE' ? 'tarde' : 'turno indisponível'} · dente {oferta.dente || '—'} · classe {oferta.classe || '—'}</p></div><span className={`cw-status-pill ${oferta.situacaoOferta === 'ACEITA' ? 'cw-good' : 'cw-wait'}`}>{oferta.situacaoOferta}</span></header>
            {oferta.primeiroAceite && <p className="cw-accepted">Primeira aceitação: {oferta.primeiroAceite}</p>}
            {oferta.candidatos?.length ? <ol className="cw-candidates">{oferta.candidatos.map((candidato, indice) => <li key={`${candidato.pacienteId}-${indice}`}><span>{candidato.paciente} · {candidato.prioridade} · {candidato.diasDeEspera} dias de espera{candidato.prioridadeRemarcacao ? ' · prioridade de remarcação' : ''}</span><span>{candidato.situacaoOferta} · {candidato.telefoneMascarado}</span></li>)}</ol> : <p className="cw-empty-card">Nenhum candidato compatível.</p>}
            <small>Uma aceitação ocupa a vaga em transação; as demais ofertas ficam indisponíveis.</small>
          </article>)}
        </div>}
      </section>}

      <footer className="cw-page-footer"><span>UniCatólica · Clínica odontológica · Dados da aplicação</span><span>Uso institucional e restrito a perfil autorizado</span></footer>
    </main>
  )
}

export default ComunicacaoWhatsapp
