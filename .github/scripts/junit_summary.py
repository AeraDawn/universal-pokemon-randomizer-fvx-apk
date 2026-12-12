"""Prints a Markdown summary of JUnit XML results (for the GitHub Actions job summary).

Usage: junit_summary.py TITLE RESULT_DIR [RESULT_DIR ...]

Each failure is also reported as a GitHub Actions error annotation (on stderr), with the start of
its stack trace, so it shows on the run's page.
"""
import glob
import os
import sys
import xml.etree.ElementTree as ET


def main():
    title, dirs = sys.argv[1], sys.argv[2:]
    total = failed = skipped = 0
    failures = []
    for d in dirs:
        for path in sorted(glob.glob(os.path.join(d, "*.xml"))):
            try:
                suite = ET.parse(path).getroot()
            except ET.ParseError:
                continue
            for case in suite.iter("testcase"):
                total += 1
                if case.find("skipped") is not None:
                    skipped += 1
                problem = case.find("failure")
                if problem is None:
                    problem = case.find("error")
                if problem is not None:
                    failed += 1
                    message = (problem.get("message") or "").splitlines()[0:1]
                    name = f"{case.get('classname')}.{case.get('name')}"
                    failures.append(f"{name}: {message[0] if message else ''}")
                    trace = "\n".join((problem.text or problem.get("message") or "").splitlines()[:40])
                    trace = trace.replace("%", "%25").replace("\r", "").replace("\n", "%0A")
                    print(f"::error title={title}: {name}::{trace}", file=sys.stderr)
    print(f"### {title}\n")
    print(f"{total} tests, {failed} failed, {skipped} skipped\n")
    for f in failures[:50]:
        print(f"- {f}")
    print()


if __name__ == "__main__":
    main()
