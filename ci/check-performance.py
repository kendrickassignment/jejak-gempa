"""Reject lint warnings, errors and performance findings across the project."""
from pathlib import Path
from xml.etree import ElementTree

report = Path("app/build/reports/lint-results-debug.xml")
findings = ElementTree.parse(report).findall("issue")
performance = [i for i in findings if "performance" in i.get("category", "").lower()]
blocking = [
    i for i in findings
    if i in performance or i.get("severity") in {"Warning", "Error", "Fatal"}
]
for issue in blocking:
    location = issue.find("location")
    path = location.get("file", "") if location is not None else ""
    print(issue.get("severity"), issue.get("id"), path, issue.get("message"))
print(f"Android Lint: {len(performance)} performance findings, {len(blocking)} blocking, {len(findings)} total")
if blocking:
    raise SystemExit(1)
