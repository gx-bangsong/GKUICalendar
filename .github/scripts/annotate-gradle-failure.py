#!/usr/bin/env python3
"""Emit concise, actionable GitHub Actions annotations from a Gradle log."""

from __future__ import annotations

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ANSI_ESCAPE = re.compile(r"\x1b\[[0-?]*[ -/]*[@-~]")

# Compiler/resource diagnostics first, followed by Gradle's failure summary and
# common test/runtime failures. Keep the matching intentionally broad enough to
# include the useful lines surrounding a failed task, but not routine task output.
DIAGNOSTIC = re.compile(
    r"(?:"
    r"\be:\s|\berror:\s|\bAAPT(?:2)?:\s*error|"
    r"Execution failed for task|What went wrong:|"
    r"^\s*FAILURE:|^\s*\* What went wrong:|"
    r"^\s*> Task .*\bFAILED\b|"
    r"\b(?:Caused by:|AssertionError|Exception|Duplicate|already defined|"
    r"Manifest merger failed|Resource compilation failed|Android resource linking failed|"
    r"No matching variant|Could not (?:resolve|find|determine)|cannot (?:find|resolve)|"
    r"not found|failed to|There were failing tests|Tests? .* failed)\b"
    r")",
    re.IGNORECASE,
)


def escape_message(value: str) -> str:
    """Escape data for a GitHub workflow-command message field."""
    return value.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")


def escape_property(value: str) -> str:
    """Escape data for a GitHub workflow-command property field."""
    return escape_message(value).replace(":", "%3A").replace(",", "%2C")


def main() -> int:
    if len(sys.argv) != 3:
        print("usage: annotate-gradle-failure.py LOG_FILE TASK_LABEL", file=sys.stderr)
        return 2

    log_path = Path(sys.argv[1])
    task_label = sys.argv[2]
    try:
        raw_lines = log_path.read_text(encoding="utf-8", errors="replace").splitlines()
    except OSError as error:
        print(f"Could not read Gradle log {log_path}: {error}", file=sys.stderr)
        print(
            f"::error title={escape_property('Gradle failure [' + task_label + ']')}::"
            f"Gradle exited unsuccessfully; the log could not be read: {escape_message(str(error))}"
        )
        return 0

    lines = [ANSI_ESCAPE.sub("", line).strip() for line in raw_lines]
    selected = [line for line in lines if line and DIAGNOSTIC.search(line)]

    # Some plugins report failure only in an indented block or use wording that
    # does not match the patterns above. In that case, show the tail rather than
    # leave the user with only "Process completed with exit code 1".
    if not selected:
        selected = [line for line in lines[-40:] if line]

    # JUnit XML carries the assertion and test name even when Gradle's console
    # output only says that a suite failed. Search both JVM and connected-test
    # report locations so the same helper gives actionable diagnostics for the
    # build and emulator workflows.
    report_roots = (
        Path("app/build/test-results"),
        Path("app/build/outputs/androidTest-results/connected"),
        Path("app/build/reports/androidTests/connected"),
    )
    failures: list[tuple[str, str]] = []
    for root in report_roots:
        if not root.exists():
            continue
        for report in root.rglob("*.xml"):
            try:
                suite = ET.parse(report).getroot()
            except (ET.ParseError, OSError):
                continue
            for testcase in suite.iter("testcase"):
                for result in list(testcase):
                    if result.tag not in {"failure", "error"}:
                        continue
                    test_name = ".".join(
                        part for part in (testcase.get("classname"), testcase.get("name")) if part
                    ) or report.name
                    detail = (result.get("message") or result.text or result.tag).strip()
                    detail = re.sub(r"\s+", " ", detail)[:900]
                    failures.append((test_name, detail))

    # Preserve order while avoiding duplicate annotations for repeated Gradle
    # stack-trace lines. Report test assertions first because they are usually
    # the root cause; cap output to avoid annotation spam on large test suites.
    seen: set[str] = set()
    emitted = 0
    for test_name, detail in failures:
        key = f"{test_name}: {detail}"
        if key in seen:
            continue
        seen.add(key)
        title = escape_property(f"Failed test [{task_label}]")
        print(f"::error title={title}::{escape_message(key[:1200])}")
        emitted += 1
        if emitted >= 30:
            break

    title = escape_property(f"Gradle failure [{task_label}]")
    for line in selected:
        line = line[:1200]
        if line in seen:
            continue
        seen.add(line)
        print(f"::error title={title}::{escape_message(line)}")
        emitted += 1
        if emitted >= 30:
            break

    if emitted == 0:
        print(f"::error title={title}::Gradle exited unsuccessfully; no diagnostic output was captured.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
