from __future__ import annotations

from datetime import datetime, timezone

from sqlalchemy import select
from sqlalchemy.orm import Session

from app.models.dashboard import MachineDashboardWidget
from app.models.simulator import KpiDataPoint
from app.schemas.dashboard import (
    DashboardWidgetSeriesPointOut,
    DashboardWidgetSummaryOut,
    MachineDashboardWidgetDataOut,
)


def parse_iso_datetime(value: str) -> datetime:
    parsed = datetime.fromisoformat(value)
    if parsed.tzinfo is None:
        return parsed.replace(tzinfo=timezone.utc)
    return parsed.astimezone(timezone.utc)


def build_widget_data(
    db: Session,
    widget: MachineDashboardWidget,
    range_start: datetime,
    range_end: datetime,
    max_points: int,
) -> MachineDashboardWidgetDataOut:
    if range_start.tzinfo is None:
        range_start = range_start.replace(tzinfo=timezone.utc)
    else:
        range_start = range_start.astimezone(timezone.utc)
    if range_end.tzinfo is None:
        range_end = range_end.replace(tzinfo=timezone.utc)
    else:
        range_end = range_end.astimezone(timezone.utc)

    if widget.display_mode == "last_value":
        latest = db.execute(
            select(KpiDataPoint)
            .where(KpiDataPoint.kpi_definition_id == widget.kpi_definition_id)
            .order_by(KpiDataPoint.timestamp.desc())
            .limit(1)
        ).scalar_one_or_none()

        if latest is None:
            return MachineDashboardWidgetDataOut(
                widget_id=widget.id,
                range_start=range_start,
                range_end=range_end,
                total_points=0,
                summary=None,
                series=[],
            )

        value = round(latest.value, 4)
        return MachineDashboardWidgetDataOut(
            widget_id=widget.id,
            range_start=range_start,
            range_end=range_end,
            total_points=1,
            summary=DashboardWidgetSummaryOut(
                latest=value,
                min=value,
                max=value,
                avg=value,
                count=1,
            ),
            series=[],
        )

    points = db.execute(
        select(KpiDataPoint)
        .where(KpiDataPoint.kpi_definition_id == widget.kpi_definition_id)
        .where(KpiDataPoint.timestamp >= range_start)
        .where(KpiDataPoint.timestamp <= range_end)
        .order_by(KpiDataPoint.timestamp.asc())
    ).scalars().all()

    values = [point.value for point in points]
    summary = (
        DashboardWidgetSummaryOut(
            latest=round(values[-1], 4),
            min=round(min(values), 4),
            max=round(max(values), 4),
            avg=round(sum(values) / len(values), 4),
            count=len(values),
        )
        if values
        else None
    )

    if widget.display_mode == "today_summary" or not points:
        return MachineDashboardWidgetDataOut(
            widget_id=widget.id,
            range_start=range_start,
            range_end=range_end,
            total_points=len(points),
            summary=summary,
            series=[],
        )

    series = bucketize_points(points, range_start, range_end, max_points=max_points)
    return MachineDashboardWidgetDataOut(
        widget_id=widget.id,
        range_start=range_start,
        range_end=range_end,
        total_points=len(points),
        summary=summary,
        series=series,
    )


def bucketize_points(
    points: list[KpiDataPoint], range_start: datetime, range_end: datetime, max_points: int
) -> list[DashboardWidgetSeriesPointOut]:
    if not points:
        return []

    bucket_count = max(1, max_points)
    if len(points) <= bucket_count:
        return [
            DashboardWidgetSeriesPointOut(
                timestamp=_to_utc(point.timestamp),
                value=round(point.value, 4),
            )
            for point in points
        ]

    total_seconds = max((range_end - range_start).total_seconds(), 1)
    buckets: list[list[KpiDataPoint]] = [[] for _ in range(bucket_count)]
    for point in points:
        point_ts = _to_utc(point.timestamp)
        offset = max((point_ts - range_start).total_seconds(), 0)
        bucket_index = min(int((offset / total_seconds) * bucket_count), bucket_count - 1)
        buckets[bucket_index].append(point)

    series: list[DashboardWidgetSeriesPointOut] = []
    for bucket in buckets:
        if not bucket:
            continue
        avg = sum(point.value for point in bucket) / len(bucket)
        series.append(
            DashboardWidgetSeriesPointOut(
                timestamp=_to_utc(bucket[-1].timestamp),
                value=round(avg, 4),
            )
        )
    return series


def _to_utc(value: datetime) -> datetime:
    if value.tzinfo is None:
        return value.replace(tzinfo=timezone.utc)
    return value.astimezone(timezone.utc)
