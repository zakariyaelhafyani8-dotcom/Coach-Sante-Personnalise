"""End-to-end field-level evaluation of the parsed request JSON."""

from __future__ import annotations

from collections import Counter

from .json_builder import RequestBuilder


LIST_FIELDS = (
    "goals",
    "equipment",
    "excluded_equipment",
    "excluded_muscles",
    "muscles",
    "exercises",
    "injuries",
    "preferences",
)
SCALAR_FIELDS = (
    "intent",
    "level",
    "category",
    "force_type",
    "mechanic",
    "body_part",
    "duration_minutes",
    "location",
    "frequency",
)


def _as_list(value) -> list:
    if value is None:
        return []
    return list(value)


def _prf(counts: Counter) -> dict[str, float]:
    tp, fp, fn = counts["tp"], counts["fp"], counts["fn"]
    precision = tp / (tp + fp) if tp + fp else 0.0
    recall = tp / (tp + fn) if tp + fn else 0.0
    f1 = 2 * precision * recall / (precision + recall) if precision + recall else 0.0
    return {
        "precision": round(precision, 4),
        "recall": round(recall, 4),
        "f1": round(f1, 4),
        "support": tp + fn,
    }


def evaluate_pipeline(records: list[dict], builder: RequestBuilder | None = None) -> dict:
    """Compare parsed fields with annotated meta on a set of records."""

    builder = builder or RequestBuilder()
    scalar_hits = Counter()
    scalar_total = Counter()
    list_counts = {field: Counter() for field in LIST_FIELDS}
    canonical_non_empty = 0
    valid_json = True

    for record in records:
        parsed = builder.parse(record["text"])
        prediction = parsed.model_dump()

        gold = dict(record["meta"])
        gold["intent"] = record["intent"]
        gold["muscles"] = _as_list(gold.get("primary_muscles")) + _as_list(
            gold.get("secondary_muscles")
        )

        prediction["muscles"] = _as_list(prediction["primary_muscles"]) + _as_list(
            prediction["secondary_muscles"]
        )

        for field in SCALAR_FIELDS:
            scalar_total[field] += 1
            if prediction.get(field) == gold.get(field):
                scalar_hits[field] += 1

        for field in LIST_FIELDS:
            expected = Counter(_as_list(gold.get(field)))
            actual = Counter(_as_list(prediction.get(field)))
            list_counts[field]["tp"] += sum((expected & actual).values())
            list_counts[field]["fp"] += sum((actual - expected).values())
            list_counts[field]["fn"] += sum((expected - actual).values())

        if prediction["recommender_request"].strip():
            canonical_non_empty += 1

        try:
            parsed.model_dump_json()
        except (TypeError, ValueError):
            valid_json = False

    total = len(records)
    return {
        "records": total,
        "scalar_accuracy": {
            field: round(scalar_hits[field] / scalar_total[field], 4)
            for field in SCALAR_FIELDS
        },
        "list_metrics": {
            field: _prf(list_counts[field]) for field in LIST_FIELDS
        },
        "canonical_non_empty_rate": round(canonical_non_empty / total, 4) if total else 0.0,
        "json_serializable": valid_json,
    }


if __name__ == "__main__":
    import json

    from .intent_classifier import DATA

    with DATA.open(encoding="utf-8") as handle:
        rows = [json.loads(line) for line in handle]
    test = [row for row in rows if row["split"] == "test"]
    scores = evaluate_pipeline(test)
    print("scalar:", scores["scalar_accuracy"])
    for field, metrics in scores["list_metrics"].items():
        print(field, metrics)
    print("canonical non-empty:", scores["canonical_non_empty_rate"])
    print("json serializable:", scores["json_serializable"])
