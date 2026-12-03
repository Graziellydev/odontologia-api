import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import "./FilaEspera.css";
import "./components/ProfileNavigation.css";
import { ProfileSidebar } from "./components/ProfileNavigation.jsx";
import Topbar from "./components/Topbar.jsx";
import { secretariaMenu } from "./config/navigation/secretariaMenu.js";
import CadastroPaciente from "./Pacientes/CadastroPaciente.jsx";
import ValidacaoSolicitacoes from "./ValidacaoSolicitacoes.jsx";
import AnalisarSolicitacao from "./AnalisarSolicitacao.jsx";
import AgendaSecretaria from "./Secretaria/AgendaSecretaria.jsx";
import ComunicacaoWhatsapp from "./Secretaria/ComunicacaoWhatsapp.jsx";
import VisaoGeralSecretaria from "./Secretaria/VisaoGeralSecretaria.jsx";
import Toast from "./Toast.jsx";

import {
  Search,
  UserPlus,
  ListOrdered,
  X, RefreshCw
} from "lucide-react";

import { listarFilaEspera, adicionarEntradaFila, alocarPaciente, buscarPacienteTriagem, listarProcedimentosTriagem } from "./service/FilaEsperaService";

function criarFormularioVazio() {
  return {
    pacienteId: "",
    procedimentoId: "",
    dente: "",
    classe: "",
    nivelUrgencia: "MEDIA",
    prioridadeReagendamento: false,
    observacao: ""
  };
}

function FilaEspera({ usuario, onLogout }) {
  const [pacientes, setPacientes] = useState([]);
  const [erroFila, setErroFila] = useState("");
  const [carregando, setCarregando] = useState(false);
  const [busca, setBusca] = useState("");
  const [demanda, setDemanda] = useState("");
  const [procedimento, setProcedimento] = useState("");
  const [urgencia, setUrgencia] = useState("");
  const [modalAberto, setModalAberto] = useState(false);
  const [salvando, setSalvando] = useState(false);
  const [alocandoId, setAlocandoId] = useState(null);
  const [pacienteParaAlocar, setPacienteParaAlocar] = useState(null);
  const [erroCadastro, setErroCadastro] = useState("");
  const [menuAberto, setMenuAberto] = useState(false);
  const [telaAtiva, setTelaAtiva] = useState("visao-geral");
  const [solicitacaoSelecionada, setSolicitacaoSelecionada] = useState(null);
  const [revisaoSolicitacoes, setRevisaoSolicitacoes] = useState(0);
  const registrarDecisao = useCallback((resultado) => {
    setSolicitacaoSelecionada((atual) => atual?.id === resultado.id ? { ...atual, ...resultado } : atual);
    setRevisaoSolicitacoes((valor) => valor + 1);
  }, []);
  const sincronizarSelecionada = useCallback((dados) => {
    setSolicitacaoSelecionada((atual) => atual ? dados.find((item) => item.id === atual.id) || atual : atual);
  }, []);
  const [aviso, setAviso] = useState("");

  const [novoPaciente, setNovoPaciente] = useState(criarFormularioVazio());
  const [pacienteSelecionado, setPacienteSelecionado] = useState(null);
  const [identificador, setIdentificador] = useState("");
  const [erroBusca, setErroBusca] = useState("");
  const [buscando, setBuscando] = useState(false);
  const [resultados, setResultados] = useState([]);
  const [buscaConcluida, setBuscaConcluida] = useState(false);
  const [indiceAtivo, setIndiceAtivo] = useState(-1);
  const temporizadorBusca = useRef(null);
  const [catalogo, setCatalogo] = useState([]);
  const [estadoCatalogo, setEstadoCatalogo] = useState("carregando");
  const buscaAtual = useRef(0);

  useEffect(() => () => { clearTimeout(temporizadorBusca.current); buscaAtual.current++; }, []);

  useEffect(() => {
    if (!modalAberto) return;
    let ativa = true;
    listarProcedimentosTriagem().then((dados) => {
      if (ativa) { setCatalogo(dados); setEstadoCatalogo(dados.length ? "pronto" : "vazio"); }
    }).catch(() => { if (ativa) setEstadoCatalogo("erro"); });
    return () => { ativa = false; };
  }, [modalAberto]);

  function abrirTriagem() {
    buscaAtual.current++;
    clearTimeout(temporizadorBusca.current);
    setNovoPaciente(criarFormularioVazio());
    setPacienteSelecionado(null);
    setIdentificador("");
    setResultados([]);
    setBuscaConcluida(false);
    setErroBusca("");
    setErroCadastro("");
    setBuscando(false);
    setEstadoCatalogo("carregando");
    setCatalogo([]);
    setTelaAtiva("fila");
    setModalAberto(true);
  }

  function fecharTriagem() {
    buscaAtual.current++;
    clearTimeout(temporizadorBusca.current);
    setModalAberto(false);
  }

  function alterarBusca(valor) {
    const sequencia = ++buscaAtual.current;
    clearTimeout(temporizadorBusca.current);
    setIdentificador(valor);
    setPacienteSelecionado(null);
    setResultados([]);
    setIndiceAtivo(-1);
    setErroBusca("");
    setBuscaConcluida(false);
    setBuscando(Boolean(valor.trim()));
    if (!valor.trim()) return;
    temporizadorBusca.current = setTimeout(async () => {
      try {
        const dados = await buscarPacienteTriagem(valor.trim());
        if (sequencia === buscaAtual.current) { setResultados(dados); setBuscaConcluida(true); }
      } catch {
        if (sequencia === buscaAtual.current) setErroBusca("Não foi possível buscar o paciente. Tente novamente.");
      } finally {
        if (sequencia === buscaAtual.current) setBuscando(false);
      }
    }, 200);
  }

  function selecionarPaciente(paciente) {
    buscaAtual.current++;
    clearTimeout(temporizadorBusca.current);
    setPacienteSelecionado(paciente);
    setIdentificador(`${paciente.nomeCompleto} — ${paciente.cpf}`);
    setResultados([]);
    setBuscaConcluida(false);
    setBuscando(false);
  }

  const procedimentos = [
    ...new Set(pacientes.map((p) => p.procedimento).filter(Boolean))
  ];

  const indicadores = useMemo(() => {
    const especialidades = [
      ...new Set([
        "Endodontia",
        "Periodontia",
        "Dentística",
        ...pacientes.map((p) => p.demanda).filter(Boolean)
      ])
    ];

    return especialidades.map((nome) => ({
      nome,
      quantidade: pacientes.filter((p) =>
        (p.demanda || "").toLocaleLowerCase("pt-BR") ===
        nome.toLocaleLowerCase("pt-BR")
      ).length
    }));
  }, [pacientes]);

  const pacientesFiltrados = useMemo(() => {
    return pacientes
      .filter((paciente) => {
        const termo = busca.toLowerCase().trim();

        const correspondeBusca =
          paciente.nome.toLowerCase().includes(termo);

        return (
          correspondeBusca &&
          (!demanda || paciente.demanda === demanda) &&
          (!procedimento ||
            paciente.procedimento === procedimento) &&
          (!urgencia || paciente.urgencia === urgencia)
        );
      });
  }, [pacientes, busca, demanda, procedimento, urgencia]);

  function mostrarAviso(mensagem) {
    setAviso(mensagem);
  }

  function mensagemErro(erro) {
    if (erro?.response?.status === 401) {
      return "A fila exige autenticação. O acesso ficará disponível após a integração com o login oficial.";
    }
    if (erro?.response?.status === 403) {
      return "Seu acesso não tem permissão para visualizar a fila de espera da secretaria.";
    }
    if (!erro?.response) {
      return "Não foi possível acessar a API. Confira se o Spring Boot está rodando na porta 8080.";
    }
    return `Não foi possível consultar a fila (HTTP ${erro.response.status}).`;
  }

  async function atualizarFila() {
    setCarregando(true);
    setErroFila("");
    try {
      const dados = await listarFilaEspera();
      setPacientes(dados);
    } catch (erro) {
      setPacientes([]);
      setErroFila(mensagemErro(erro));
    } finally {
      setCarregando(false);
    }
  }

  useEffect(() => {
    if (telaAtiva !== "fila") return;
    let ativo = true;
    async function carregarFila() {
      setCarregando(true);
      try {
        const dados = await listarFilaEspera();
        if (ativo) {
          setPacientes(dados);
          setErroFila("");
        }
      } catch (erro) {
        if (ativo) {
          setPacientes([]);
          setErroFila(mensagemErro(erro));
        }
      } finally {
        if (ativo) setCarregando(false);
      }
    }
    carregarFila();
    return () => { ativo = false; };
  }, [telaAtiva]);

  function mensagemFalhaGravacao(erro) {
    const status = erro?.response?.status;
    if (status === 401) return "Você precisa estar autenticado pelo login oficial para salvar uma triagem.";
    if (status === 403) return "O usuário autenticado não possui permissão de SECRETARIA.";
    if (status === 400 || status === 422) return "Dados rejeitados pela API. Confira o paciente, o procedimento, a urgência, o dente e a classe.";
    if (status === 404) return "Paciente ou procedimento não encontrado. Confira os dados do cadastro.";
    if (status === 409) return "O cadastro entrou em conflito com um registro existente.";
    if (status >= 500) return "O servidor não conseguiu salvar. Confira os logs do Spring Boot.";
    if (!erro?.response) return "Não foi possível conectar à API. Verifique se o Spring Boot está rodando.";
    return `Não foi possível salvar a triagem (HTTP ${status}).`;
  }

  function numeroId(valor) {
    const numero = Number(valor);
    return Number.isSafeInteger(numero) && numero > 0 ? numero : null;
  }

  async function adicionarPaciente(evento) {
    evento.preventDefault();
    if (salvando) return;
    setAviso("");
    setErroCadastro("");
    const pacienteId = numeroId(pacienteSelecionado?.id);
    const procedimentoId = numeroId(novoPaciente.procedimentoId);
    if (!pacienteId || !procedimentoId) {
      setErroCadastro("Selecione um paciente e um procedimento válido.");
      return;
    }

    const dados = {
      pacienteId,
      procedimentoId,
      dente: novoPaciente.dente.trim() || null,
      classe: novoPaciente.classe || null,
      nivelUrgencia: novoPaciente.nivelUrgencia,
      prioridadeReagendamento: novoPaciente.prioridadeReagendamento,
      observacao: novoPaciente.observacao.trim() || null
    };

    setSalvando(true);
    try {
      const criado = await adicionarEntradaFila(dados);
      setModalAberto(false);
      setNovoPaciente(criarFormularioVazio());
      mostrarAviso(`Triagem salva no banco com sucesso${criado?.id ? ` (registro ${criado.id})` : ""}.`);
      await atualizarFila();
    } catch (erro) {
      console.error("Falha no cadastro da fila:", erro);
      setErroCadastro(mensagemFalhaGravacao(erro));
    } finally {
      setSalvando(false);
    }
  }

  async function agendarPaciente(paciente) {
    if (alocandoId !== null) return;
    setAviso("");
    setPacienteParaAlocar(paciente);
  }

  async function confirmarAlocacao() {
    const paciente = pacienteParaAlocar;
    if (!paciente || alocandoId !== null) return;
    setAlocandoId(paciente.id);
    setPacienteParaAlocar(null);
    try {
      await alocarPaciente(paciente.id);
      mostrarAviso(`Paciente ${paciente.nome} alocado com sucesso.`);
      await atualizarFila();
    } catch (erro) {
      mostrarAviso(mensagemFalhaGravacao(erro));
    } finally {
      setAlocandoId(null);
    }
  }

  return (
    <div className="aplicacao profile-layout">
      <ProfileSidebar
        label="da secretaria"
        sections={secretariaMenu}
        activeKey={telaAtiva}
        isOpen={menuAberto}
        onClose={() => setMenuAberto(false)}
        onSelect={(key) => {
          if (key === "solicitacoes") setSolicitacaoSelecionada(null);
          setTelaAtiva(key);
        }}
        info={{ title: "Cl\u00ednica-escola", description: "Do acolhimento ao pr\u00f3ximo atendimento." }}
        footer="Semestre letivo 2026.2 \u00b7 Ajuda e orienta\u00e7\u00f5es"
      />

      <div className="area-principal">
        <Topbar
          profile="secretaria"
          navigation={secretariaMenu}
          activeKey={telaAtiva}
          detail={telaAtiva === "solicitacoes" && solicitacaoSelecionada ? `Analisar REQ-${solicitacaoSelecionada.id}` : undefined}
          userName={usuario?.nome}
          onLogout={onLogout || (() => mostrarAviso("N\u00e3o foi poss\u00edvel sair. Fa\u00e7a o login novamente."))}
          onMenuToggle={() => setMenuAberto(true)}
        />

        {telaAtiva === "visao-geral" ? (
          <VisaoGeralSecretaria
            usuario={usuario}
            aoNavegar={(tela) => {
              if (tela === "solicitacoes") setSolicitacaoSelecionada(null);
              setTelaAtiva(tela);
            }}
          />
        ) : telaAtiva === "pacientes" ? (
          <CadastroPaciente
            nomeUsuario={usuario?.nome || "Secretaria"}
            onLogout={onLogout}
            integrado
          />

        ) : telaAtiva === "solicitacoes" ? (
          <>
            <div hidden={Boolean(solicitacaoSelecionada)}>
              <ValidacaoSolicitacoes
                revisao={revisaoSolicitacoes}
                onDadosAtualizados={sincronizarSelecionada}
                onAnalisar={(solicitacao) => {
                  setSolicitacaoSelecionada(solicitacao);
                  setAviso("");
                }}
                onVisualizar={(solicitacao) => {
                  setSolicitacaoSelecionada(solicitacao);
                  setAviso("");
                }}
              />
            </div>
            {solicitacaoSelecionada && (
              <AnalisarSolicitacao
                key={solicitacaoSelecionada.id}
                podeDecidir={usuario?.perfil === "SECRETARIA"}
                onDecisaoRegistrada={registrarDecisao}
                onSolicitarAtualizacao={() => setRevisaoSolicitacoes((valor) => valor + 1)}
                solicitacao={solicitacaoSelecionada}
                onVoltar={() => setSolicitacaoSelecionada(null)}
              />
            )}
          </>

        ) : telaAtiva === "agenda" ? (
          <AgendaSecretaria />

        ) : telaAtiva === "comunicacao" ? (
          <ComunicacaoWhatsapp />

        ) : (
        <main className="conteudo">
          <div className="cabecalho-pagina">
            <div>
              <span className="subtitulo">FILA DE PACIENTES</span>
              <h1>Fila de espera</h1>

              <p>
                {erroFila
                  ? "Não foi possível consultar os pacientes no momento."
                  : carregando
                    ? "Carregando pacientes da fila de espera..."
                    : `${pacientes.length} registros retornados pela fila de espera.`}
              </p>
            </div>



          </div>



          <div style={{ display: "flex", justifyContent: "flex-end", marginBottom: 16, gap: "10px"}}>
            <button
                className="botao-primario"
                onClick={() => abrirTriagem()}
            >
              <UserPlus size={16} />
              Nova triagem
            </button>

            <button
                className="botao-secundario"
                type="button"
                onClick={atualizarFila}
                disabled={carregando}
            >
              <RefreshCw size={14} aria-hidden="true" />
              {carregando ? "Atualizando..." : "Atualizar fila"}
            </button>
          </div>

          {erroFila && (
            <div className="sem-resultados" role="alert" style={{ marginBottom: 16 }}>
              {erroFila}
            </div>
          )}

          {!erroFila && !carregando && (
          <section className="indicadores">
            {indicadores.map((indicador) => (
              <div
                key={indicador.nome}
                className={`cartao-indicador ${
                  indicador.nome === "Dentística"
                    ? "destaque"
                    : ""
                }`}
              >
                <span>{indicador.nome}</span>

                <strong>{indicador.quantidade}</strong>

                <p>Registros retornados pela API</p>
              </div>
            ))}
          </section>
          )}

          <section className="filtros">
            <div className="campo-busca">
              <Search size={17} />

              <input
                type="text"
                placeholder="Buscar paciente"
                value={busca}
                onChange={(evento) =>
                  setBusca(evento.target.value)
                }
              />
            </div>

            <select
              value={demanda}
              onChange={(evento) =>
                setDemanda(evento.target.value)
              }
            >
              <option value="">Todas as demandas</option>
              <option value="Endodontia">Endodontia</option>
              <option value="Periodontia">Periodontia</option>
              <option value="Dentística">Dentística</option>
            </select>

            <select
              value={procedimento}
              onChange={(evento) =>
                setProcedimento(evento.target.value)
              }
            >
              <option value="">Todos os procedimentos</option>

              {procedimentos.map((item) => (
                <option key={item} value={item}>
                  {item}
                </option>
              ))}
            </select>

            <select
              value={urgencia}
              onChange={(evento) =>
                setUrgencia(evento.target.value)
              }
            >
              <option value="">Todas as urgências</option>
              <option value="Alta">Alta</option>
              <option value="Média">Média</option>
              <option value="Baixa">Baixa</option>
            </select>
          </section>

          <div className="aviso-prioridade">
            <div className="aviso-titulo">
              <ListOrdered size={17} />

              <strong>
                Prioridade automática: maior urgência → maior
                tempo de espera
              </strong>
            </div>

            <p>
              Dentro da mesma urgência, a triagem mais antiga
              aparece primeiro. A fila não possui aluno fixo;
              o vínculo é definido no agendamento oficial.
            </p>
          </div>

          <section className="tabela-container">
            <div className="tabela-scroll">
              <table style={{ width: "100%", tableLayout: "fixed" }}>
                <colgroup>
                  <col style={{ width: "19%" }} />
                  <col style={{ width: "14%" }} />
                  <col style={{ width: "15%" }} />
                  <col style={{ width: "8%" }} />
                  <col style={{ width: "14%" }} />
                  <col style={{ width: "12%" }} />
                  <col style={{ width: "18%" }} />
                </colgroup>

                <thead>
                  <tr>
                    <th>Paciente / triagem</th>
                    <th>Demanda</th>
                    <th>Procedimento</th>
                    <th className="coluna-classe">Classe</th>
                    <th>Urgência</th>
                    <th>Espera</th>
                    <th>Ação</th>
                  </tr>
                </thead>

                <tbody>
                  {pacientesFiltrados.map((paciente) => (
                    <tr key={paciente.id}>
                      <td>
                        <strong>{paciente.nome}</strong>
                        <span>{paciente.dataTriagem}</span>
                        {paciente.origem === "RETORNO" && (
                          <>
                            <span className="etiqueta-retorno" title={paciente.observacao || ""}>
                              Retorno
                            </span>
                            {paciente.observacao && (
                              <span className="obs-retorno">{paciente.observacao}</span>
                            )}
                          </>
                        )}
                      </td>

                      <td>{paciente.demanda}</td>

                      <td>{paciente.procedimento}</td>

                      <td className="coluna-classe">{paciente.classe || "-"}</td>

                      <td>{paciente.urgencia}</td>

                      <td>{paciente.espera} dias</td>

                      <td>
                        <button
                          className="botao-tabela"
                          onClick={() =>
                            agendarPaciente(paciente)
                          }
                          disabled={alocandoId !== null || paciente.statusFila !== "AGUARDANDO"}
                          title="Atualiza o status na fila; não cria um agendamento"
                        >
                          {alocandoId === paciente.id ? "Alocando..." : paciente.statusFila !== "AGUARDANDO" ? "Alocado" : "Alocar →"}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>

              {!erroFila && !carregando && pacientesFiltrados.length === 0 && (
                <div className="sem-resultados">
                  Nenhum paciente encontrado na fila de espera.
                </div>
              )}
            </div>

            <div className="rodape-tabela">
              <span>
                {pacientesFiltrados.length} registros exibidos
                • consulta à API
              </span>

              <span>Página 1 de 1</span>
            </div>
          </section>

          <section className="cartao-vaga">
            <div className="texto-vaga">
              <h2>Agenda e vagas disponíveis</h2>
              <p>
                A consulta à fila está conectada à API. Vagas e agenda ainda
                dependem da integração com o módulo de agenda da equipe.
              </p>
            </div>
          </section>

          <footer className="rodape-pagina">
            <span>
              UniCatólica • Clínica odontológica • Consulta de fila via API
            </span>

            <span>
              Uso institucional e restrito ao perfil autorizado
            </span>
          </footer>
        </main>
        )}
      </div>

      {aviso && <Toast key={aviso} mensagem={aviso} aoFechar={() => setAviso("")} />}

      {pacienteParaAlocar && (
        <div className="modal-fundo fila-confirmacao-fundo" onMouseDown={(evento) => {
          if (evento.target === evento.currentTarget) setPacienteParaAlocar(null);
        }}>
          <section className="modal fila-confirmacao" role="alertdialog" aria-modal="true" aria-labelledby="titulo-confirmacao-alocacao" aria-describedby="descricao-confirmacao-alocacao">
            <div className="modal-cabecalho">
              <h2 id="titulo-confirmacao-alocacao">Confirmar alocação</h2>
              <button type="button" aria-label="Fechar" onClick={() => setPacienteParaAlocar(null)}><X size={18} /></button>
            </div>
            <p id="descricao-confirmacao-alocacao">{`Alocar ${pacienteParaAlocar.nome} e atualizar o status da fila? `}</p>
            <p>Essa ação NÃO faz um agendamento automaticamente.</p>
            <div className="modal-acoes">
              <button type="button" className="botao-secundario" onClick={() => setPacienteParaAlocar(null)}>Cancelar</button>
              <button type="button" className="botao-primario" onClick={confirmarAlocacao}>Confirmar alocação</button>
            </div>
          </section>
        </div>
      )}

      {modalAberto && (
        <div className="modal-fundo">
          <div className="modal" role="dialog" aria-modal="true" aria-labelledby="titulo-triagem">
            <div className="modal-cabecalho">
              <h2 id="titulo-triagem">Nova triagem</h2>
              <button type="button" aria-label="Fechar" disabled={salvando} onClick={fecharTriagem}>
                <X size={21} />
              </button>
            </div>

            <p className="modal-descricao">
              Busque o paciente pelo CPF ou número do prontuário e selecione o procedimento clínico.
            </p>

            <form onSubmit={adicionarPaciente}>
              <label>Identificação do paciente *
                <input role="combobox" aria-autocomplete="list" aria-expanded={resultados.length > 0} aria-controls="resultados-pacientes" aria-activedescendant={indiceAtivo >= 0 ? `paciente-opcao-${indiceAtivo}` : undefined} placeholder="CPF ou número do prontuário" value={identificador} onChange={(e) => alterarBusca(e.target.value)} onKeyDown={(e) => {
                  if (e.key === "ArrowDown" && resultados.length) { e.preventDefault(); setIndiceAtivo((atual) => Math.min(atual + 1, resultados.length - 1)); }
                  if (e.key === "ArrowUp" && resultados.length) { e.preventDefault(); setIndiceAtivo((atual) => Math.max(atual - 1, 0)); }
                  if (e.key === "Enter" && indiceAtivo >= 0) { e.preventDefault(); selecionarPaciente(resultados[indiceAtivo]); }
                  if (e.key === "Escape") { setResultados([]); setIndiceAtivo(-1); }
                }} />
              </label>
              {resultados.length > 0 && <ul id="resultados-pacientes" className="triagem-resultados" role="listbox">{resultados.map((p, i) => <li id={`paciente-opcao-${i}`} role="option" aria-selected={i === indiceAtivo} key={p.id} onMouseDown={(e) => e.preventDefault()} onClick={() => selecionarPaciente(p)}>{p.nomeCompleto} — CPF: {p.cpf}{p.numeroProntuario ? ` — Prontuário: ${p.numeroProntuario}` : ""}</li>)}</ul>}
              {buscando && <p role="status">Buscando pacientes...</p>}
              {buscaConcluida && resultados.length === 0 && !pacienteSelecionado && <p role="status">Nenhum paciente encontrado.</p>}
              {erroBusca && <p role="alert">{erroBusca}</p>}
              <label>Procedimento *
                <select required value={novoPaciente.procedimentoId} onChange={(e) => setNovoPaciente({ ...novoPaciente, procedimentoId: e.target.value })}>
                  <option value="">Selecione um procedimento</option>
                  {catalogo.map((item) => <option key={item.id} value={item.id}>{item.nome}{item.especialidade ? ` — ${item.especialidade}` : ""}</option>)}
                </select>
              </label>
              {estadoCatalogo !== "pronto" && <p role="status">{estadoCatalogo === "carregando" ? "Carregando procedimentos..." : estadoCatalogo === "vazio" ? "Nenhum procedimento ativo cadastrado." : "Não foi possível carregar os procedimentos. Feche e abra o modal para tentar novamente."}</p>}

              <label>
                Dente (opcional)
                <input
                  maxLength={2}
                  placeholder="Ex.: 11"
                  value={novoPaciente.dente}
                  onChange={(e) => setNovoPaciente({ ...novoPaciente, dente: e.target.value })}
                />
              </label>

              <label>
                Classe do dente
                <select
                  value={novoPaciente.classe}
                  onChange={(e) => setNovoPaciente({ ...novoPaciente, classe: e.target.value })}
                >
                  <option value="">Não informada</option>
                  <option value="I">Classe I</option>
                  <option value="II">Classe II</option>
                  <option value="III">Classe III</option>
                  <option value="IV">Classe IV</option>
                  <option value="V">Classe V</option>
                  <option value="VI">Classe VI</option>
                </select>
              </label>

              <label>
                Urgência *
                <select
                  required
                  value={novoPaciente.nivelUrgencia}
                  onChange={(e) => setNovoPaciente({ ...novoPaciente, nivelUrgencia: e.target.value })}
                >
                  <option value="ALTA">Alta</option>
                  <option value="MEDIA">Média</option>
                  <option value="BAIXA">Baixa</option>
                </select>
              </label>

              <label style={{ display: "flex", flexDirection: "row", alignItems: "center", gap: 8 }}>
                <input
                  type="checkbox"
                  style={{ width: "auto" }}
                  checked={novoPaciente.prioridadeReagendamento}
                  onChange={(e) => setNovoPaciente({ ...novoPaciente, prioridadeReagendamento: e.target.checked })}
                />
                Prioridade de reagendamento
              </label>

              <label>
                Observação (opcional)
                <textarea
                  rows={3}
                  maxLength={5000}
                  value={novoPaciente.observacao}
                  onChange={(e) => setNovoPaciente({ ...novoPaciente, observacao: e.target.value })}
                />
              </label>

              {erroCadastro && (
                <p role="alert" style={{ color: "#b42318", fontWeight: 600 }}>
                  {erroCadastro}
                </p>
              )}

              <div className="modal-acoes">
                <button
                  type="button"
                  className="botao-secundario"
                  disabled={salvando}
                  onClick={fecharTriagem}
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  className="botao-primario"
                  disabled={salvando || !pacienteSelecionado || !novoPaciente.procedimentoId || estadoCatalogo !== "pronto"}
                >
                  {salvando ? "Salvando..." : "Salvar triagem"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

export default FilaEspera;
