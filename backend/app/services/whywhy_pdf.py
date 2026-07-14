"""Build a PDF export of a Why-Why report using fpdf2 (pure-Python).

Includes report metadata, the 5-Why tree, countermeasure tasks and the approval
history. Photos are referenced by count only (binary embedding is intentionally
avoided to keep the export robust across image formats).
"""

from __future__ import annotations

from fpdf import FPDF

from app.schemas.whywhy import ReportDetail

_STATUS_LABEL = {
    "draft": "Draft",
    "pending_approval": "Pending approval",
    "approved": "Approved",
    "completed": "Completed",
    "revision_required": "Revision required",
}


def _clean(text: object) -> str:
    """fpdf2 core fonts are latin-1 only; drop unsupported characters."""
    s = "" if text is None else str(text)
    return s.encode("latin-1", "replace").decode("latin-1")


class _PDF(FPDF):
    def header(self) -> None:  # noqa: D401 - fpdf hook
        self.set_font("Helvetica", "B", 14)
        self.cell(0, 8, "Why-Why Analysis Report", new_x="LMARGIN", new_y="NEXT")
        self.set_draw_color(200, 200, 200)
        self.line(self.l_margin, self.get_y(), self.w - self.r_margin, self.get_y())
        self.ln(2)

    def footer(self) -> None:  # noqa: D401 - fpdf hook
        self.set_y(-12)
        self.set_font("Helvetica", "", 8)
        self.set_text_color(150, 150, 150)
        self.cell(0, 8, f"Page {self.page_no()}", align="C")


def _section(pdf: _PDF, title: str) -> None:
    pdf.ln(2)
    pdf.set_font("Helvetica", "B", 11)
    pdf.set_text_color(60, 60, 60)
    pdf.cell(0, 7, _clean(title), new_x="LMARGIN", new_y="NEXT")
    pdf.set_text_color(0, 0, 0)


def _kv(pdf: _PDF, label: str, value: object) -> None:
    pdf.set_font("Helvetica", "B", 9)
    pdf.cell(42, 6, _clean(label))
    pdf.set_font("Helvetica", "", 9)
    pdf.multi_cell(0, 6, _clean(value) or "-", new_x="LMARGIN", new_y="NEXT")


def build_report_pdf(report: ReportDetail) -> bytes:
    pdf = _PDF(orientation="P", unit="mm", format="A4")
    pdf.set_auto_page_break(auto=True, margin=15)
    pdf.add_page()

    pdf.set_font("Helvetica", "B", 12)
    pdf.multi_cell(0, 7, _clean(f"{report.title}  (v{report.version})"), new_x="LMARGIN", new_y="NEXT")
    pdf.set_font("Helvetica", "", 9)
    pdf.set_text_color(90, 90, 90)
    breadcrumb = " > ".join(
        [x for x in [report.machine_type_name, report.machine_name, report.component_name,
                     report.equipment_name, report.failure_mode_name] if x]
    )
    pdf.multi_cell(0, 5, _clean(breadcrumb), new_x="LMARGIN", new_y="NEXT")
    pdf.set_text_color(0, 0, 0)

    _section(pdf, "Overview")
    _kv(pdf, "Status", _STATUS_LABEL.get(report.status_display, report.status_display))
    _kv(pdf, "YY level", report.yy_level_name)
    _kv(pdf, "Machines", ", ".join(report.machine_labels) if report.machine_labels else None)
    _kv(pdf, "Reporter", report.reporter)
    _kv(pdf, "Shift", report.shift)
    _kv(pdf, "Occurred at", report.occurred_at)
    _kv(pdf, "Downtime (min)", report.downtime_minutes)
    _kv(pdf, "Occurrence trend", report.occurrence_trend)

    _section(pdf, "Incident")
    _kv(pdf, "Description", report.incident_description)
    _kv(pdf, "Problem statement", report.problem_statement)
    _kv(pdf, "Impact", report.impact)
    _kv(pdf, "Trigger", report.trigger_note)
    if report.photos:
        _kv(pdf, "Attachments", f"{len(report.photos)} photo(s)")

    _section(pdf, "5-Why Analysis")
    if not report.why_nodes:
        pdf.set_font("Helvetica", "I", 9)
        pdf.cell(0, 6, "No why nodes.", new_x="LMARGIN", new_y="NEXT")
    else:
        for n in sorted(report.why_nodes, key=lambda x: (x.level, x.sort_order, x.id)):
            indent = 4 * (n.level - 1)
            pdf.set_x(pdf.l_margin + indent)
            pdf.set_font("Helvetica", "B", 9)
            tag = " [ROOT CAUSE]" if n.is_root_cause else (" [irrelevant]" if n.is_irrelevant else "")
            pdf.multi_cell(0, 5, _clean(f"Why {n.level}: {n.title}{tag}"), new_x="LMARGIN", new_y="NEXT")
            if n.description:
                pdf.set_x(pdf.l_margin + indent)
                pdf.set_font("Helvetica", "", 8)
                pdf.set_text_color(90, 90, 90)
                pdf.multi_cell(0, 5, _clean(n.description), new_x="LMARGIN", new_y="NEXT")
                pdf.set_text_color(0, 0, 0)

    _section(pdf, "Countermeasures")
    if not report.tasks:
        pdf.set_font("Helvetica", "I", 9)
        pdf.cell(0, 6, "No countermeasures.", new_x="LMARGIN", new_y="NEXT")
    else:
        for i, t in enumerate(report.tasks, 1):
            pdf.set_font("Helvetica", "B", 9)
            pdf.multi_cell(0, 5, _clean(f"{i}. {t.corrective_action or '-'}"), new_x="LMARGIN", new_y="NEXT")
            pdf.set_font("Helvetica", "", 8)
            level = f"L{t.countermeasure_level_no}" if t.countermeasure_level_no is not None else "-"
            meta = (
                f"Type: {t.countermeasure_type or '-'}  |  Level: {level}  |  "
                f"Responsible: {t.responsible or '-'}  |  Verifier: {t.verifier or '-'}  |  "
                f"Due: {t.due_date or '-'}  |  Status: {t.verification_status}"
            )
            pdf.set_text_color(90, 90, 90)
            pdf.multi_cell(0, 5, _clean(meta), new_x="LMARGIN", new_y="NEXT")
            pdf.set_text_color(0, 0, 0)

    _section(pdf, "Summary")
    pdf.set_font("Helvetica", "", 9)
    pdf.multi_cell(0, 6, _clean(report.yy_summary) or "-", new_x="LMARGIN", new_y="NEXT")

    if report.approvals:
        _section(pdf, "Approval history")
        for a in report.approvals:
            pdf.set_font("Helvetica", "", 8)
            line = f"Step {a.step_order} ({a.scope_level} / {a.job_title_name}) - {a.approver_name} - {a.created_at}"
            pdf.multi_cell(0, 5, _clean(line), new_x="LMARGIN", new_y="NEXT")

    out = pdf.output()
    return bytes(out)
