"""Gera planilhas a partir de resultados JUnit; não inventa resultados ausentes."""
from collections import Counter
from pathlib import Path
import argparse
import json
import xml.etree.ElementTree as ET
from openpyxl import Workbook, load_workbook
from openpyxl.styles import Font, PatternFill, Alignment
from openpyxl.utils import get_column_letter

ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / "docs" / "testes"
REPORTS = ROOT / "backend" / "target" / "surefire-reports"
EXCLUDED = "Fora do escopo: Visão Geral e Avaliação/Satisfação (RF015)."
FIELDS = ["ID", "Requisito", "Módulo / Tela", "Cenário de Teste", "Pré-condições",
          "Dados de Entrada", "Passos de Execução", "Resultado Esperado", "Resultado Obtido",
          "Status", "Classe / Script Automatizado", "Observações / Ambiente"]
E2E = {
    "TS-01": ("RF016", "Login e perfis"), "TS-02": ("RF005", "Cadastro de paciente"),
    "TS-03": ("RF005/RF006", "Triagem"), "TS-04": ("RF006/RF007", "Fila, vaga e solicitação"),
    "TS-05": ("RF010", "Falta e reagendamento"), "TS-06": ("RF004/RNF003", "Prontuário e adendo"),
    "TS-07": ("RF004/RF008/LGPD", "Acesso clínico e metas"), "TS-08": ("RF009", "Comunicação WhatsApp"),
}


def requisito(name):
    name = name.lower()
    for tokens, req in [(("prontuario", "cidr"), "RF004/RNF003/LGPD"),
                        (("paciente", "triagem"), "RF005/RF006"),
                        (("rf004",), "RF004/RNF003/LGPD"), (("rf009",), "RF009"),
                        (("rf010",), "RF010"), (("rf016",), "RF016"), (("agenda",), "RF007/RF010"),
                        (("filaespera",), "RF006"), (("vaga", "agendamento", "cadeira"), "RF007"),
                        (("metaaluno",), "RF008"), (("whatsapp", "notificacao", "lembrete"), "RF009"),
                        (("falta", "solicitacao", "recusa"), "RF010"),
                        (("autenticacao", "login", "password", "sessioncookie"), "RF016"),
                        (("security", "flyway"), "RNF002/LGPD")]:
        if any(token in name for token in tokens):
            return req
    return "Não mapeado"


def read_reports():
    rows = {"unitarios": [], "integracao": []}
    for path in sorted(REPORTS.glob("TEST-*.xml")):
        root = ET.parse(path).getroot()
        for case in root.findall(".//testcase"):
            cls = case.get("classname", "")
            if any(term in cls.lower() for term in ("satisfacao", "metricascoordenador", ".benchmark.", ".e2e.")):
                continue
            name = case.get("name", "")
            status = "Não executado" if case.find("skipped") is not None else (
                "Falhou" if case.find("failure") is not None or case.find("error") is not None else "Aprovado")
            kind = "integracao" if any(word in cls.lower() for word in ("integration", "mvc", "audit", "cookie")) else "unitarios"
            rows[kind].append((requisito(cls), cls.rsplit(".", 1)[-1], name, status, cls))
    frontend = OUTPUT / "frontend-junit.xml"
    if frontend.exists():
        for case in ET.parse(frontend).getroot().findall(".//testcase"):
            source = Path(case.get("file", "")).name
            if not source or "rf015" in source.lower() or "visao-geral" in source.lower():
                continue
            status = "Não executado" if case.find("skipped") is not None else (
                "Falhou" if case.find("failure") is not None or case.find("error") is not None else "Aprovado")
            rows["integracao"].append((requisito(source), source, case.get("name", ""), status, "frontend/tests/" + source))
    return rows


def workbook(kind, cases, benchmark):
    book = Workbook()
    summary = book.active
    summary.title = "Resumo Executivo"
    tab = book.create_sheet("Casos de Teste")
    tab.append(FIELDS)
    totals = Counter(case[3] for case in cases)
    summary.append(["Indicador", "Valor"])
    for entry in [("Tipo", kind), ("Total de casos", len(cases)), ("Aprovados", totals["Aprovado"]),
                  ("Falhas", totals["Falhou"]), ("Não executados", totals["Não executado"]),
                  ("Requisitos cobertos", ", ".join(sorted({c[0] for c in cases if c[3] == "Aprovado"}))),
                  ("Segurança", "Consultar resultados dos casos individuais"),
                  ("Capacidade", benchmark or "Não medida nesta geração"), ("Delimitação", EXCLUDED),
                  ("Parciais", totals["Parcial"])]:
        summary.append(entry)
    if kind == "sistemicos_selenium":
        summary.append(["Ambiente TS-06", "H2 isolado em memória para preservar a imutabilidade dos prontuários no Supabase; triggers e função locais de teste."])
    if kind in ("unitarios", "integracao"):
        summary.append(["Origem dos resultados", "Relatórios JUnit de execuções distintas; a última execução de backend excluiu ProntuarioSupabaseIntegrationTest por decisão da revisão automática. Seus relatórios anteriores, quando presentes, não representam nova execução."])
    for i, (req, module, scenario, status, source) in enumerate(cases, 1):
        obtained = {"Aprovado": "Aprovado conforme relatório JUnit", "Falhou": "Falha no relatório JUnit",
                    "Parcial": "Busca por CPF aprovada; prefixo de prontuário não exercitado",
                    "Não executado": "Sem resultado de execução"}[status]
        case_id = source.split(":", 1)[0] if kind == "sistemicos_selenium" else f"{kind[:3].upper()}-{i:04d}"
        tab.append([case_id, req, module, scenario,
                    "Consultar código do teste", "Dados definidos no teste", "Executar teste automatizado",
                    "Asserções do teste atendidas", obtained, status, source,
                    "H2 isolado em memória; imutabilidade validada por trigger de teste" if source.startswith("TS-06:") else ""])
    for sheet in book:
        sheet.freeze_panes = "A2"
        sheet.auto_filter.ref = sheet.dimensions
        for cell in sheet[1]:
            cell.font = Font(bold=True, color="FFFFFF")
            cell.fill = PatternFill("solid", fgColor="225577")
        for column in sheet.columns:
            letter = get_column_letter(column[0].column)
            sheet.column_dimensions[letter].width = min(55, max(15, max(len(str(c.value or "")) for c in column) + 2))
            for cell in column:
                cell.alignment = Alignment(vertical="top", wrap_text=True)
    destination = OUTPUT / f"planilha_testes_{kind}.xlsx"
    book.save(destination)
    verify = load_workbook(destination, read_only=True)
    assert verify.sheetnames == ["Resumo Executivo", "Casos de Teste"]
    assert [cell.value for cell in next(verify["Casos de Teste"].iter_rows())] == FIELDS
    verify.close()
    return destination


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--benchmark", default="", help="Resumo medido, sem dados sensíveis")
    args = parser.parse_args()
    if not args.benchmark and (OUTPUT / "benchmark-local.json").exists():
        measured = json.loads((OUTPUT / "benchmark-local.json").read_text(encoding="utf-8"))
        samples = [r for r in measured["resultados"] if r["usuarios"] == 50]
        args.benchmark = ("Local com serviços simulados; 50 usuários: " + "; ".join(
            f'{r["endpoint"]} rep.{r["repeticao"]}: {r["rps"]:.0f} RPS, média {r["media_ms"]:.2f} ms, '
            f'p95 {r["p95_ms"]:.2f} ms, p99 {r["p99_ms"]:.2f} ms, erro {r["taxa_erro"]:.1%}'
            for r in samples) + ". Não representa capacidade do Supabase.")
    rows = read_reports()
    if not rows["unitarios"] and not rows["integracao"]:
        raise SystemExit("Nenhum relatório JUnit encontrado; execute os testes primeiro.")
    selenium = [(req, name, name, "Não executado", key + ": Não implementado") for key, (req, name) in E2E.items()]
    login_reports = [REPORTS / f"TEST-br.com.unicatolica.odontologia_api.e2e.{name}.xml"
                     for name in ("SeleniumLoginE2ETest", "SeleniumLoginPerfisE2ETest")]
    if all(path.exists() for path in login_reports):
        cases = [case for path in login_reports for case in ET.parse(path).getroot().findall(".//testcase")]
        status = ("Falhou" if any(case.find("failure") is not None or case.find("error") is not None for case in cases)
                  else "Não executado" if len(cases) < 2 or any(case.find("skipped") is not None for case in cases)
                  else "Aprovado")
        selenium[0] = ("RF016", "Login e perfis", "Login inválido, bloqueio 429 e acesso dos três perfis", status,
                       "TS-01: SeleniumLoginE2ETest + SeleniumLoginPerfisE2ETest")
    cadastro = REPORTS / "TEST-br.com.unicatolica.odontologia_api.e2e.SeleniumCadastroPacienteE2ETest.xml"
    if cadastro.exists():
        cases = ET.parse(cadastro).getroot().findall(".//testcase")
        status = ("Falhou" if any(case.find("failure") is not None or case.find("error") is not None for case in cases)
                  else "Não executado" if not cases or any(case.find("skipped") is not None for case in cases)
                  else "Aprovado")
        selenium[1] = ("RF005", "Cadastro de paciente", "Cadastro, toast e limpeza da fixture", status,
                       "TS-02: SeleniumCadastroPacienteE2ETest")
    triagem = REPORTS / "TEST-br.com.unicatolica.odontologia_api.e2e.SeleniumTriagemE2ETest.xml"
    if triagem.exists():
        cases = ET.parse(triagem).getroot().findall(".//testcase")
        status = ("Falhou" if any(case.find("failure") is not None or case.find("error") is not None for case in cases)
                  else "Não executado" if not cases or any(case.find("skipped") is not None for case in cases)
                  else "Aprovado")
        selenium[2] = ("RF005/RF006", "Triagem", "Busca por prefixo CPF/prontuário e seleção de procedimento", status,
                       "TS-03: SeleniumTriagemE2ETest")
    for index, key, cls, scenario in [
        (3, "TS-04", "SeleniumAgendamentoSolicitacaoE2ETest", "Fila, aprovação de solicitação e agendamento no Supabase"),
        (4, "TS-05", "SeleniumFaltaE2ETest", "Falta, prioridade na fila e reagendamento no Supabase"),
        (5, "TS-06", "SeleniumProntuarioH2E2ETest", "Prontuário, evolução imutável e adendo em H2 isolado"),
    ]:
        report = REPORTS / f"TEST-br.com.unicatolica.odontologia_api.e2e.{cls}.xml"
        if report.exists():
            cases = ET.parse(report).getroot().findall(".//testcase")
            status = ("Falhou" if any(case.find("failure") is not None or case.find("error") is not None for case in cases)
                      else "Não executado" if not cases or any(case.find("skipped") is not None for case in cases)
                      else "Aprovado")
            req, module = E2E[key]
            selenium[index] = (req, module, scenario, status, f"{key}: {cls}")
    privacidade = REPORTS / "TEST-br.com.unicatolica.odontologia_api.e2e.SeleniumPrivacidadeComunicacaoE2ETest.xml"
    if privacidade.exists():
        cases = ET.parse(privacidade).getroot().findall(".//testcase")
        status = ("Falhou" if any(case.find("failure") is not None or case.find("error") is not None for case in cases)
                  else "Não executado" if not cases or any(case.find("skipped") is not None for case in cases)
                  else "Aprovado")
        selenium[6] = ("RF004/RF008/LGPD", "Acesso clínico e metas", "Bloqueio de perfis e metas do aluno", status,
                       "TS-07: SeleniumPrivacidadeComunicacaoE2ETest")
        selenium[7] = ("RF009", "Comunicação WhatsApp", "Lembrete 24h fictício e link wa.me", status,
                       "TS-08: SeleniumPrivacidadeComunicacaoE2ETest")
    for kind, cases in [("unitarios", rows["unitarios"]), ("integracao", rows["integracao"]),
                        ("sistemicos_selenium", selenium)]:
        print(workbook(kind, cases, args.benchmark))


if __name__ == "__main__":
    main()
