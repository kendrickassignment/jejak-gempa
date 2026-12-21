"""Reject all Android Lint performance findings, including warning severity."""
from pathlib import Path
from xml.etree import ElementTree

report = Path("app/build/reports/lint-results-debug.xml")
findings = ElementTree.parse(report).findall("issue")
performance = [i for i in findings if "performance" in i.get("category", "").lower()]
for issue in performance:
    print(issue.get("id"), issue.get("message"))
print(f"Android Lint: {len(performance)} performance findings, {len(findings)} total")
if performance:
    raise SystemExit(1)
