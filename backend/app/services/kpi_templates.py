"""Predefined KPI templates extracted from the MU DOR Scorecard workbook.

HPT entries mirror one of the six "HPT *" sheets. MU entries mirror the top KPI
block from the second sheet, "MU DOR KPI"; the action tracking tables below that
block are intentionally not represented here. Categories use the internal enum
values (`cost_waste`, not the Excel label `Cost/Waste`).

When a new scope/year is viewed, missing template rows are auto-seeded so the
user immediately sees the expected layout.
"""

from __future__ import annotations

from dataclasses import dataclass


@dataclass(frozen=True)
class KpiTemplateRow:
    category: str
    name: str
    kpi_type: str = "daily"
    owner: str | None = None
    unit: str | None = None


# Shared placeholder appended at the end of every category to mirror the
# "Other (As needed)" row from Excel.
def _other(category: str) -> KpiTemplateRow:
    return KpiTemplateRow(category=category, name="Other (As needed)")


def _people(category: str = "people") -> list[KpiTemplateRow]:
    return [
        KpiTemplateRow(category, "Attendance Rate", unit="%"),
        _other(category),
    ]


MU_DOR_TEMPLATE: list[KpiTemplateRow] = [
    KpiTemplateRow("safety", "SIP- Near Miss", "daily", owner="MUM", unit="#"),
    KpiTemplateRow("safety", "First Aids", "weekly", unit="#"),
    KpiTemplateRow("safety", "Other (As needed)", "monthly"),
    KpiTemplateRow("quality", "First Pass Yield Mixing", "daily", owner="TTL", unit="%"),
    KpiTemplateRow("quality", "First Pass Yield Extruding", "daily", unit="%"),
    KpiTemplateRow("quality", "Ppk Mixing", unit="#"),
    KpiTemplateRow("quality", "Ppk Extruding", unit="#"),
    KpiTemplateRow("delivery", "Mixing OEE2", unit="%"),
    KpiTemplateRow("delivery", "Extruder OEE2", unit="%"),
    KpiTemplateRow("delivery", "Extruders Component Losses", unit="min"),
    KpiTemplateRow("delivery", "Other (As needed)"),
    KpiTemplateRow("cost_waste", "FI Hard Savings", unit="$"),
    KpiTemplateRow("cost_waste", "Slowmoving", unit="lbs"),
    KpiTemplateRow("cost_waste", "Overtime", unit="$"),
    KpiTemplateRow("cost_waste", "Cost (Operating Supplies & Eng. Parts)", unit="$"),
    KpiTemplateRow("cost_waste", "Other Cost (As needed)", unit="$"),
    KpiTemplateRow("people", "Attendance Rate", unit="%"),
    KpiTemplateRow("people", "Other People (As needed)"),
]


_SAFETY = [
    KpiTemplateRow("safety", "First Aids", owner="PL", unit="#"),
    KpiTemplateRow("safety", "Nearmiss reported (Open/Close % Rate)", unit="%"),
    _other("safety"),
]


HPT_TEMPLATES: dict[str, list[KpiTemplateRow]] = {
    "mixing": [
        *_SAFETY,
        KpiTemplateRow("quality", "First Pass Yield Mixing", unit="%"),
        KpiTemplateRow("quality", "Ppk Mixing", unit="#"),
        _other("quality"),
        KpiTemplateRow("delivery", "Mixing OEE2", unit="%"),
        KpiTemplateRow("delivery", "Breakdown", unit="%"),
        KpiTemplateRow("delivery", "Mixing Output"),
        KpiTemplateRow("delivery", "PM Compliance", unit="%"),
        _other("delivery"),
        KpiTemplateRow("cost_waste", "FI Hard Savings", unit="$"),
        KpiTemplateRow("cost_waste", "Slowmoving", unit="Lbs"),
        KpiTemplateRow("cost_waste", "Milling Waste", unit="Lbs"),
        KpiTemplateRow("cost_waste", "Rework (Re-mill)", unit="Lbs"),
        KpiTemplateRow("cost_waste", "Cost (Operating Supplies & Eng. Parts)", unit="$"),
        KpiTemplateRow("cost_waste", "Overtime", unit="$"),
        _other("cost_waste"),
        *_people(),
    ],
    "extruders": [
        *_SAFETY,
        KpiTemplateRow("quality", "First Pass Yield Extruders", unit="%"),
        KpiTemplateRow("quality", "Ppk Extruding", unit="#"),
        _other("quality"),
        KpiTemplateRow("delivery", "Extruders OEE2", unit="%"),
        KpiTemplateRow("delivery", "Breakdown", unit="%"),
        KpiTemplateRow("delivery", "Extruder Output"),
        KpiTemplateRow("delivery", "PM Compliance", unit="%"),
        KpiTemplateRow("delivery", "Customer Losses", unit="min"),
        _other("delivery"),
        KpiTemplateRow("cost_waste", "FI Hard Savings", unit="$"),
        KpiTemplateRow("cost_waste", "Slowmoving", unit="Lbs"),
        KpiTemplateRow("cost_waste", "Overtime", unit="$"),
        KpiTemplateRow("cost_waste", "Cost (Operating Supplies & Eng. Parts)", unit="$"),
        _other("cost_waste"),
        *_people(),
    ],
    "comp_prep": [
        *_SAFETY,
        KpiTemplateRow("quality", "Ppk Extruding", unit="#"),
        _other("quality"),
        KpiTemplateRow("delivery", "OEE2", unit="%"),
        KpiTemplateRow("delivery", "Output"),
        KpiTemplateRow("delivery", "Breakdown", unit="%"),
        KpiTemplateRow("delivery", "Customer Losses", unit="min"),
        KpiTemplateRow("delivery", "PM Compliance", unit="%"),
        _other("delivery"),
        KpiTemplateRow("cost_waste", "FI Hard Savings", unit="$"),
        KpiTemplateRow("cost_waste", "Friction Waste", unit="Lbs"),
        KpiTemplateRow("cost_waste", "Overtime", unit="$"),
        KpiTemplateRow("cost_waste", "Cost (Operating Supplies & Eng. Parts)", unit="$"),
        _other("cost_waste"),
        *_people(),
    ],
    "tire_assembly": [
        *_SAFETY,
        KpiTemplateRow("quality", "Ppk Tire Assembly", unit="#"),
        KpiTemplateRow("quality", "OE Yield", unit="%"),
        _other("quality"),
        KpiTemplateRow("delivery", "Tire Assembly OEE2", unit="%"),
        KpiTemplateRow("delivery", "Output"),
        KpiTemplateRow("delivery", "Breakdown", unit="%"),
        KpiTemplateRow("delivery", "No Tires", unit="min"),
        KpiTemplateRow("delivery", "PM Compliance", unit="%"),
        _other("delivery"),
        KpiTemplateRow("cost_waste", "FI Hard Savings", unit="$"),
        KpiTemplateRow("cost_waste", "GT Waste", unit="#"),
        KpiTemplateRow("cost_waste", "Overtime", unit="$"),
        KpiTemplateRow("cost_waste", "Cost (Operating Supplies & Eng. Parts)", unit="$"),
        _other("cost_waste"),
        *_people(),
    ],
    "curing": [
        *_SAFETY,
        KpiTemplateRow("quality", "Ppk Tire Assembly", unit="#"),
        KpiTemplateRow("quality", "OE Yield", unit="%"),
        _other("quality"),
        KpiTemplateRow("delivery", "Curing OEE2", unit="%"),
        KpiTemplateRow("delivery", "Curing Output"),
        KpiTemplateRow("delivery", "Breakdown", unit="%"),
        KpiTemplateRow("delivery", "No Tires", unit="min"),
        KpiTemplateRow("delivery", "PM Compliance", unit="%"),
        _other("delivery"),
        KpiTemplateRow("cost_waste", "FI Hard Savings", unit="$"),
        KpiTemplateRow("cost_waste", "CT Waste", unit="#"),
        KpiTemplateRow("cost_waste", "GT Waste", unit="#"),
        KpiTemplateRow("cost_waste", "Overtime", unit="$"),
        KpiTemplateRow("cost_waste", "Cost (Operating Supplies & Eng. Parts)", unit="$"),
        _other("cost_waste"),
        *_people(),
    ],
    "final_finish": [
        *_SAFETY,
        KpiTemplateRow("quality", "OE Yield AE", unit="%"),
        _other("quality"),
        KpiTemplateRow("delivery", "OEE2", unit="%"),
        KpiTemplateRow("delivery", "Stocking"),
        KpiTemplateRow("delivery", "Breakdown", unit="%"),
        KpiTemplateRow("delivery", "PM Compliance", unit="%"),
        _other("delivery"),
        KpiTemplateRow("cost_waste", "FI Hard Savings", unit="$"),
        KpiTemplateRow("cost_waste", "Overtime", unit="$"),
        KpiTemplateRow("cost_waste", "Cost (Operating Supplies & Eng. Parts)", unit="$"),
        _other("cost_waste"),
        *_people(),
    ],
}


# Keyword → template-key match table. Earlier entries take priority.
# Compared against the lowercase HPT name with non-alphanumerics stripped.
_HPT_KEYWORD_MAP: tuple[tuple[tuple[str, ...], str], ...] = (
    (("mix",), "mixing"),
    (("extr",), "extruders"),
    (("compprep", "comp", "preparation", "prep"), "comp_prep"),
    (("tireassembly", "assembly"), "tire_assembly"),
    (("cur",), "curing"),
    (("finalfinish", "finish", "final"), "final_finish"),
)


def template_key_for_hpt(name: str) -> str:
    """Return the best template key for the given HPT display name.

    Falls back to `mixing` when nothing matches so the user always sees a full
    layout to start from.
    """
    norm = "".join(ch for ch in name.lower() if ch.isalnum())
    if not norm:
        return "mixing"
    for keywords, key in _HPT_KEYWORD_MAP:
        for kw in keywords:
            if kw in norm:
                return key
    return "mixing"


def template_rows_for_hpt(name: str) -> list[KpiTemplateRow]:
    return HPT_TEMPLATES[template_key_for_hpt(name)]


__all__ = [
    "KpiTemplateRow",
    "HPT_TEMPLATES",
    "MU_DOR_TEMPLATE",
    "template_key_for_hpt",
    "template_rows_for_hpt",
]
