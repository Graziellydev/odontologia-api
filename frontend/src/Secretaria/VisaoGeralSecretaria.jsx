import { useCallback, useEffect, useMemo, useState } from 'react'
import { Activity, AlertTriangle, CalendarDays, CheckCircle2, Clock3, ListOrdered, RefreshCw, Users } from 'lucide-react'
import { listarConsultas } from '../services/agendaService.js'
import { listarFilaEspera } from '../service/FilaEsperaService.js'
import { listarSolicitacoesAdministrativas } from '../services/solicitacaoService.js'
import { listarGradeSemanal } from '../services/VagasService.js'
import './VisaoGeralSecretaria.css'

const isoHoje = () => {
  const agora = new Date()
  return `${agora.getFullYear()}-${String(agora.getMonth() + 1).padStart(2, '0')}-${String(agora.getDate()).padStart(2, '0')}`
}

const dataLegivel = (iso) => {
  if (!iso || !/^\d{4}-\d{2}-\d{2}$/.test(iso)) return 'Data indisponível'
  return new Date(`${iso}T12:00:00`).toLocaleDateString('pt-BR', {
    weekday: 'long', day: '2-digit', month: 'long', year: 'numeric',
  })
}

const statusAbertos = new Set(['AGENDADO', 'CONFIRMADA_24H'])
const urgenciasOrdenadas = ['ALTA', 'MEDIA', 'BAIXA']
const nomesUrgencia = { ALTA: 'Alta', MEDIA: 'Média', BAIXA: 'Baixa' }
const turnos = [
  { id: 'MANHA', titulo: 'Manhã' },
  { id: 'TARDE', titulo: 'Tarde' },
]

function validarLista(valor, descricao) {
  if (!Array.isArray(valor)) throw new Error(`A resposta de ${descricao} está inválida.`)
  return valor
}

function mensagemDeErro(erro) {
  const status = erro?.status || erro?.response?.status
  if (status === 401) return 'Sua sessão expirou. Entre novamente para continuar.'
  if (status === 403) return 'Seu perfil não tem permissão para consultar esta informação.'
  return erro?.message || 'Não foi possível carregar esta informação.'
}

function CartaoIndicador({ icone: Icone, titulo, valor, detalhe, tom = '' }) {
  return (
    <article className={`vg-indicador ${tom ? `vg-indicador-${tom}` : ''}`}>
      <div className="vg-indicador-rotulo"><span className="vg-icone"><Icone size={16} aria-hidden="true" /></span><span>{titulo}</span></div>
      <strong>{valor}</strong>
      <small>{detalhe}</small>
    </article>
  )
}

function VisaoGeralSecretaria({ usuario, aoNavegar }) {
  const [dados, setDados] = useState({ consultas: null, fila: null, solicitacoes: null, grade: null })
  const [erros, setErros] = useState({})
  const [carregando, setCarregando] = useState(true)
  const [atualizando, setAtualizando] = useState(false)
  const [dataHoje, setDataHoje] = useState(isoHoje)

  const atualizar = useCallback(async () => {
    const dataAtual = isoHoje()
    setDataHoje(dataAtual)
    setAtualizando(true)
    const resultados = await Promise.allSettled([
      listarConsultas({ data: dataAtual }).then((itens) => validarLista(itens, 'agenda')),
      listarFilaEspera().then((itens) => validarLista(itens, 'fila de espera')),
      listarSolicitacoesAdministrativas().then((itens) => validarLista(itens, 'solicitações')),
      listarGradeSemanal(dataAtual, dataAtual).then((itens) => validarLista(itens, 'disponibilidade')),
    ])

    const chaves = ['consultas', 'fila', 'solicitacoes', 'grade']
    setDados((anteriores) => {
      const proximos = { ...anteriores }
      resultados.forEach((resultado, indice) => {
        if (resultado.status === 'fulfilled') proximos[chaves[indice]] = resultado.value
      })
      return proximos
    })
    setErros((anteriores) => {
      const proximos = { ...anteriores }
      resultados.forEach((resultado, indice) => {
        const chave = chaves[indice]
        if (resultado.status === 'fulfilled') delete proximos[chave]
        else proximos[chave] = mensagemDeErro(resultado.reason)
      })
      return proximos
    })
    setCarregando(false)
    setAtualizando(false)
  }, [])

  useEffect(() => { void atualizar() }, [atualizar])

  const consultasAtivas = useMemo(() => (dados.consultas || [])
    .filter((item) => statusAbertos.has(item?.status))
    .slice()
    .sort((a, b) => (a.turno === b.turno ? (a.paciente || '').localeCompare(b.paciente || '') : a.turno === 'MANHA' ? -1 : 1)), [dados.consultas])
  const filaPorUrgencia = useMemo(() => {
    const fila = dados.fila || []
    return urgenciasOrdenadas.map((urgencia) => ({
      id: urgencia,
      nome: nomesUrgencia[urgencia],
      quantidade: fila.filter((item) => String(item.urgencia || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').toUpperCase() === urgencia).length,
    }))
  }, [dados.fila])
  const totalPrioritario = filaPorUrgencia
    .filter((item) => item.id === 'ALTA' || item.id === 'PNE')
    .reduce((total, item) => total + item.quantidade, 0)
  const solicitacoesPendentes = (dados.solicitacoes || []).filter((item) => item.statusSolicitacao === 'PENDENTE_APROVACAO').length
  const consultasParaConfirmar = (dados.consultas || []).filter((item) => statusAbertos.has(item?.status))
  const consultasConfirmadas = consultasParaConfirmar.filter((item) => item.status === 'CONFIRMADA_24H').length
  const taxaConfirmacao = consultasParaConfirmar.length
    ? Math.round((consultasConfirmadas / consultasParaConfirmar.length) * 100)
    : null
  const totalPorTurno = turnos.map((turno) => {
    const linhas = (dados.grade || []).filter((item) => item.turno === turno.id && item.vagaId != null)
    return {
      ...turno,
      total: linhas.length,
      ocupadas: linhas.filter((item) => item.situacao === 'OCUPADA').length,
      livres: linhas.filter((item) => item.situacao === 'LIVRE').length,
      valido: linhas.every((item) => ['LIVRE', 'OCUPADA', 'BLOQUEADA'].includes(item.situacao)),
    }
  })
  const nome = usuario?.nome?.trim()?.split(/\s+/)[0]
  const hora = new Date().getHours()
  const cumprimento = hora < 12 ? 'Bom dia' : hora < 18 ? 'Boa tarde' : 'Boa noite'
  const saudacao = nome ? `${cumprimento}, ${nome}` : 'Bem-vinda à clínica'

  function irPara(tela) {
    aoNavegar?.(tela)
  }

  return (
    <main className="visao-geral-secretaria" aria-label="Visão geral da Secretaria">
      <header className="vg-cabecalho">
        <div>
          <span className="vg-eyebrow">ÁREA DA SECRETARIA</span>
          <h1>{saudacao}</h1>
          <p>Acompanhe o movimento da clínica em {dataLegivel(dataHoje)}.</p>
        </div>
        <button className="vg-atualizar" type="button" onClick={() => void atualizar()} disabled={atualizando} aria-label="Atualizar dados da visão geral">
          <RefreshCw size={15} aria-hidden="true" className={atualizando ? 'vg-girando' : ''} />
          {atualizando ? 'Atualizando…' : 'Atualizar'}
        </button>
      </header>

      {carregando && <p className="vg-feedback" role="status">Carregando dados da clínica…</p>}

      <section className="vg-indicadores" aria-label="Indicadores do dia">
        {dados.consultas && <CartaoIndicador
          icone={CalendarDays}
          titulo="Atendimentos hoje"
          valor={consultasAtivas.length}
          detalhe={`${consultasAtivas.filter((item) => item.turno === 'MANHA').length} pela manhã · ${consultasAtivas.filter((item) => item.turno === 'TARDE').length} à tarde`}
        />}
        {dados.fila && <CartaoIndicador
          icone={Users}
          titulo="Pacientes na fila"
          valor={dados.fila.length}
          detalhe={`${totalPrioritario} com prioridade alta ou PNE`}
          tom="laranja"
        />}
        {taxaConfirmacao !== null && <CartaoIndicador
          icone={CheckCircle2}
          titulo="Taxa de confirmação"
          valor={`${taxaConfirmacao}%`}
          detalhe={`${consultasConfirmadas} de ${consultasParaConfirmar.length} consultas abertas confirmadas`}
          tom="verde"
        />}
        {dados.consultas && <CartaoIndicador
          icone={Clock3}
          titulo="Aguardando confirmação"
          valor={consultasParaConfirmar.length - consultasConfirmadas}
          detalhe="Consultas do dia ainda sem confirmação"
        />}
      </section>

      <div className="vg-grade-principal">
        <div className="vg-coluna-agenda">
          <div className="grid-titulo">
            <div><h2 id="vg-agenda-titulo">Agenda de hoje</h2><p>Atendimentos agrupados por turno</p></div>
            <div style={{alignContent: "center", textAlign:"right"}} className="vg-agenda-acao"><button type="button" className="vg-link" onClick={() => irPara('agenda')}>Ver agenda <span aria-hidden="true">→</span></button></div>
          </div>

          <section className="vg-card vg-agenda" aria-labelledby="vg-agenda-titulo">
            {erros.consultas && <p className="vg-erro" role="alert">Agenda: {erros.consultas}</p>}
            {!erros.consultas && dados.consultas?.length === 0 && <p className="vg-vazio">Não há atendimentos agendados para hoje.</p>}
            {!erros.consultas && consultasAtivas.length > 0 && <div className="vg-lista-agenda">
              {consultasAtivas.slice(0, 5).map((consulta) => (
                <button className="vg-consulta" type="button" key={consulta.id} onClick={() => irPara('agendamentos')}>
                  <span className="vg-avatar-paciente" aria-hidden="true">{(consulta.paciente || 'P').split(/\s+/).map((parte) => parte[0]).join('').slice(0, 2).toUpperCase()}</span>
                  <span className="vg-consulta-dados"><strong>{consulta.paciente || 'Paciente'}</strong><small>{consulta.procedimento || consulta.especialidade || 'Procedimento'}{consulta.aluno ? ` · ${consulta.aluno}` : ''}</small></span>
                  <span className="vg-consulta-meta"><span>{consulta.turno === 'MANHA' ? 'Manhã' : consulta.turno === 'TARDE' ? 'Tarde' : 'Turno indisponível'}</span><small className={`vg-status ${consulta.status === 'CONFIRMADA_24H' ? 'confirmado' : 'pendente'}`}>{consulta.status === 'CONFIRMADA_24H' ? 'Confirmado' : 'Pendente'}</small></span>
                </button>
              ))}
            </div>}
            {!erros.consultas && consultasAtivas.length > 5 && <footer className="vg-card-rodape">Exibindo 5 de {consultasAtivas.length} atendimentos <button type="button" className="vg-link" onClick={() => irPara('agenda')}>Ver todos →</button></footer>}
            {!erros.consultas && consultasAtivas.length > 0 && consultasAtivas.length <= 5 && <footer className="vg-card-rodape">{consultasAtivas.length} atendimento{consultasAtivas.length === 1 ? '' : 's'} exibido{consultasAtivas.length === 1 ? '' : 's'}</footer>}
          </section>

          <section className="vg-card vg-disponibilidade" aria-labelledby="vg-disponibilidade-titulo">
            <header className="vg-card-cabecalho">
              <div className="vg-titulo-com-icone"><span className="vg-icone-cartao"><CalendarDays size={17} aria-hidden="true" /></span><div><h2 id="vg-disponibilidade-titulo">Disponibilidade por turno</h2><p>Vagas cadastradas para hoje</p></div></div>
            </header>
            {!erros.grade && dados.grade && totalPorTurno.every((item) => item.total > 0 && item.valido) && <div className="vg-turnos">
              {totalPorTurno.map((item) => <div className="vg-turno" key={item.id}>
                <div className="vg-turno-label"><strong>{item.nome}</strong><span>{item.ocupadas} ocupadas · {item.livres} livres · {item.total} vagas</span></div>
                <div className="vg-barra" role="img" aria-label={`${item.nome}: ${item.ocupadas} ocupadas de ${item.total} vagas, ${item.livres} livres`}><span style={{ width: `${Math.min(100, (item.ocupadas / item.total) * 100)}%` }} /></div>
              </div>)}
            </div>}
            {!erros.grade && dados.grade && totalPorTurno.some((item) => item.total === 0 || !item.valido) && <p className="vg-vazio">Não há dados suficientes para calcular a disponibilidade dos dois turnos.</p>}
          </section>
        </div>

        <aside className="vg-coluna-lateral" aria-label="Pendências e prioridade">
          <section className="vg-card vg-atencao" aria-labelledby="vg-atencao-titulo">
            <header className="vg-card-cabecalho">
              <div className="vg-titulo-com-icone">
                <span className="vg-icone-cartao vg-icone-atencao"><AlertTriangle size={17} aria-hidden="true" /></span>
                <div className="card-atencao-titulo">
                  <h2 id="vg-atencao-titulo">Atenção necessária</h2>
                  <p>Pendências de resolução</p>
                </div>
              </div>
            </header>
            {erros.solicitacoes && <p className="vg-erro" role="alert">Solicitações: {erros.solicitacoes}</p>}
            {!erros.solicitacoes && dados.solicitacoes && solicitacoesPendentes > 0 && <button type="button" className="vg-pendencia" onClick={() => irPara('solicitacoes')}><strong>{solicitacoesPendentes}</strong><span><b>Solicitações pendentes</b><small>Aguardam análise da Secretaria</small></span><span aria-hidden="true">→</span></button>}
            {!erros.consultas && consultasParaConfirmar.length > consultasConfirmadas && <button type="button" className="vg-pendencia" onClick={() => irPara('agendamentos')}><strong>{consultasParaConfirmar.length - consultasConfirmadas}</strong><span><b>Confirmações pendentes</b><small>Consultas de hoje sem confirmação</small></span><span aria-hidden="true">→</span></button>}
            {!erros.solicitacoes && !erros.consultas && dados.solicitacoes && dados.consultas && !solicitacoesPendentes && consultasParaConfirmar.length === consultasConfirmadas && <p className="vg-vazio">Nenhuma pendência identificada.</p>}
          </section>

          <section className="vg-card vg-prioridades" aria-labelledby="vg-prioridades-titulo">
            <header className="vg-card-cabecalho"><div className="vg-titulo-com-icone"><span className="vg-icone-cartao"><ListOrdered size={17} aria-hidden="true" /></span><div><h2 id="vg-prioridades-titulo">Fila por prioridade</h2><p>Ordem oficial de atendimento</p></div></div></header>
            {erros.fila && <p className="vg-erro" role="alert">Fila: {erros.fila}</p>}
            {!erros.fila && dados.fila && urgenciasOrdenadas.map((id) => {
              const item = filaPorUrgencia.find((linha) => linha.id === id)
              return <div className="vg-prioridade" key={id}><span className={`vg-ponto prioridade-${id.toLowerCase()}`} /><span>{item.nome}</span><strong>{item.quantidade}</strong></div>
            })}
            {!erros.fila && dados.fila?.length === 0 && <p className="vg-vazio">A fila de espera está vazia.</p>}

            <button type="button" className="vg-botao-fila" onClick={() => irPara('fila')}><ListOrdered size={15} aria-hidden="true" /> Abrir fila completa</button>
          </section>
        </aside>
      </div>

      <footer className="vg-rodape"><span>UniCatólica · Clínica odontológica</span><span>{carregando ? 'Carregando dados' : 'Dados atualizados a partir do sistema'}</span></footer>
    </main>
  )
}

export default VisaoGeralSecretaria
