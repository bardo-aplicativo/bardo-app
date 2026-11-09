"""Conta os testes nos relatórios JUnit (XML) e escreve um resumo em Markdown."""
import pathlib
import sys
import xml.etree.ElementTree as ET

title, folder = sys.argv[1], pathlib.Path(sys.argv[2])
total = failed = skipped = 0
failures = []
for xml_file in sorted(folder.rglob("*.xml")):
    try:
        root = ET.parse(xml_file).getroot()
    except ET.ParseError:
        continue
    for case in root.iter("testcase"):
        total += 1
        name = f"{case.get('classname', '')}.{case.get('name', '')}"
        if case.find("failure") is not None or case.find("error") is not None:
            failed += 1
            failures.append(name)
        elif case.find("skipped") is not None:
            skipped += 1

print(f"## {title}\n")
if total == 0:
    print("Nenhum resultado encontrado: os testes não chegaram a rodar (veja o log do passo anterior).\n")
else:
    print("| Rodaram | Passaram | Falharam | Ignorados |")
    print("|---|---|---|---|")
    print(f"| {total} | {total - failed - skipped} | {failed} | {skipped} |\n")
    for name in failures:
        print(f"- Falhou: `{name}`")
