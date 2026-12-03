"""Gera planilhas a partir de resultados JUnit; não inventa resultados ausentes."""
from collections import Counter
from pathlib import Path
import argparse
import json
import re
from datetime import datetime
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
E2E_REQUIREMENTS = {
    **{f"{number:02d}": ("RF016", "Autenticacao e controle de acesso") for number in (1, 2, 9, 10, 11, 12)},
    "03": ("RF005", "Cadastro de pacientes"), "04": ("RF005/RF006", "Triagem e fila de espera"),
    "05": ("RF006/RF007", "Solicitacoes e agendamento"), "06": ("RF010", "Faltas e reagendamento"),
    "07": ("RF004/RNF003/LGPD", "Prontuario e evolucao"), "08": ("RF004/RF008/RF009/LGPD", "Privacidade e comunicacao"),
    "13": ("RF005", "Cadastro de pacientes and persistence"), "14": ("RF005", "Cadastro de pacientes validation"),
    "15": ("RF007", "Agenda Oficial: filtros da grade semanal"), "16": ("RF006", "Fila de espera: filtros e prioridade"),
    "17": ("RF010", "Solicitacao clinica: criacao pelo aluno"), "18": ("RF010", "Solicitacao clinica: aprovacao e consulta de status"),
    "19": ("RF010", "Solicitacao clinica: recusa justificada"), "20": ("RF007", "Agenda Oficial: bloqueio de vaga"),
    "21": ("RF007", "Agenda Oficial: geracao de turnos semanais"), "22": ("RF007", "Agenda Oficial: persistencia do agendamento"),
    "23": ("RF007/RF010", "Agenda Oficial: cancelamento e retorno a fila"), "24": ("RF010", "Agenda Oficial: validacao de falta"),
    "25": ("RF010", "Agenda Oficial: reagendamento"), "26": ("RF004/RNF003/LGPD", "Prontuario: historico e marca d agua"),
    "27": ("RF004/RNF003", "Prontuario: adendos e assinatura"), "28": ("RF008/RF010", "Encerramento, retorno e painel do Coordenador"),
}


def read_e2e_inventory():
    pattern = re.compile(r'@DisplayName\("TC-E2E-(\d{2}) - ([^"]+)"\)[\s\S]{0,220}?void\s+(\w+)')
    inventory = {}
    for source in sorted((ROOT / "backend" / "src" / "test" / "java").rglob("Selenium*E2ETest.java")):
        for case_id, title, method in pattern.findall(source.read_text(encoding="utf-8")):
            if case_id in inventory:
                raise ValueError(f"Duplicate E2E ID in test sources: TC-E2E-{case_id}")
            inventory[case_id] = (title, source.stem, method)
    expected = {f"{number:02d}" for number in range(1, 29)}
    if set(inventory) != expected:
        raise ValueError(f"Expected TC-E2E-01..28; missing={sorted(expected - set(inventory))}, extra={sorted(set(inventory) - expected)}")
    return inventory


def read_latest_e2e_results():
    reports = sorted(REPORTS.glob("TEST-br.com.unicatolica.odontologia_api.e2e.Selenium*E2ETest.xml"))
    if not reports:
        return {}, None
    latest = max(path.stat().st_mtime for path in reports)
    # Surefire retains XML files for classes omitted by selective runs.
    current = [path for path in reports if latest - path.stat().st_mtime <= 15 * 60]
    results = {}
    for path in current:
        suite = ET.parse(path).getroot()
        for case in suite.findall(".//testcase"):
            key = (case.get("classname", "").rsplit(".", 1)[-1], case.get("name", ""))
            status = "N??o executado" if case.find("skipped") is not None else (
                "Falhou" if case.find("failure") is not None or case.find("error") is not None else "Aprovado")
            results[key] = status
    return results, max(path.stat().st_mtime for path in current)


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
    for i, case in enumerate(cases, 1):
        if kind == "sistemicos_selenium":
            case_id, req, module, scenario, status, source = case
        else:
            req, module, scenario, status, source = case
            case_id = f"{kind[:3].upper()}-{i:04d}"
        obtained = {"Aprovado": "Aprovado conforme relatorio JUnit", "Falhou": "Falha conforme relatorio JUnit",
                    "Parcial": "Busca por CPF aprovada; busca por prefixo do prontuario nao exercitada"}.get(status, "Sem resultado de execucao")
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
    inventory = read_e2e_inventory()
    e2e_results, e2e_run_time = read_latest_e2e_results()
    selenium = []
    for number in range(1, 29):
        case_id = f"{number:02d}"
        title, class_name, method = inventory[case_id]
        requirement, module = E2E_REQUIREMENTS[case_id]
        status = e2e_results.get((class_name, method), "N??o executado")
        selenium.append((f"TC-E2E-{case_id}", requirement, module, title, status, f"{class_name}#{method}"))
    if e2e_run_time is not None:
        print(f"Relatorios Selenium considerados: {datetime.fromtimestamp(e2e_run_time).strftime('%Y-%m-%d %H:%M')}")
    for kind, cases in [("unitarios", rows["unitarios"]), ("integracao", rows["integracao"]),
                        ("sistemicos_selenium", selenium)]:
        print(workbook(kind, cases, args.benchmark))


if __name__ == "__main__":
    main()
