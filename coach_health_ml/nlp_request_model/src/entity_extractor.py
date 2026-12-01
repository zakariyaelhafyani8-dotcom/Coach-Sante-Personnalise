"""Entity extraction: rule-based dictionaries, spaCy NER, and a hybrid.

Rules are precise on the stable vocabulary; spaCy NER is trained to recover
phrasings missing from the lexicons. Both produce the same ``Entity`` objects.
"""

from __future__ import annotations

import random
import re
from collections import Counter, defaultdict
from dataclasses import asdict, dataclass
from pathlib import Path

from .normalizer import (
    ENTITY_LABELS,
    NEGATION_CUES,
    duration_to_minutes,
    lexicons,
    normalize_entity,
)


SEED = 42
ARTIFACTS = Path(__file__).resolve().parents[1] / "artifacts" / "entity_extractor"
NER_DIR = ARTIFACTS / "ner"

STOP_WORDS = {"for", "with", "and", "than", "to", "of", "in", "on", "from"}
CUE_PHRASES = (
    "without ", "no ", "not ", "never ", "avoid ", "skip ", "exclude ",
    "cannot ", "don't ", "doesn't ", "instead of ", "rather than ",
)
EXTRA_CUES = {"swap", "replace", "drop", "remove", "take"}


@dataclass(frozen=True)
class Entity:
    label: str
    text: str
    start: int
    end: int
    value: str
    polarity: str = "positive"
    confidence: float = 1.0

    def as_dict(self) -> dict:
        return asdict(self)


def _collapse(text: str) -> str:
    return re.sub(r"\s+", " ", str(text)).strip()


def is_negative(text: str, start: int) -> bool:
    """Detect exclusion cues immediately preceding a mention."""

    prefix = _collapse(text)[:start].lower()

    for phrase in CUE_PHRASES:
        index = prefix.rfind(phrase)
        if index >= 0:
            tail = prefix[index + len(phrase):]
            limit = 4 if phrase.startswith(("instead", "rather")) else 2
            if len(re.findall(r"[a-z0-9']+", tail)) <= limit:
                return True

    tokens = re.findall(r"[a-z0-9']+", prefix)
    window: list[str] = []
    for token in reversed(tokens):
        if token in STOP_WORDS:
            break
        window.append(token)
        if len(window) >= 2:
            break
    return any(token in NEGATION_CUES or token in EXTRA_CUES for token in window)


def _duration_entities(text: str) -> list[Entity]:
    results = []
    lexical = (
        (r"\bhalf an? hour\b", 30),
        (r"\b(?:an|one) hour\b", 60),
    )
    for pattern, minutes in lexical:
        for match in re.finditer(pattern, text, re.IGNORECASE):
            results.append(Entity(
                label="DURATION", text=match.group(), start=match.start(),
                end=match.end(), value=str(minutes),
            ))

    numeric = re.compile(
        r"\b(\d+)\s*(minutes?|mins?|hours?|hrs?)\b", re.IGNORECASE
    )
    for match in numeric.finditer(text):
        minutes = duration_to_minutes(match.group())
        if minutes is not None:
            results.append(Entity(
                label="DURATION", text=match.group(), start=match.start(),
                end=match.end(), value=str(minutes),
            ))
    return results


class RulesExtractor:
    """Dictionary and regex extraction with explicit negation handling."""

    def __init__(self) -> None:
        self.patterns: dict[str, re.Pattern] = {}
        for label, phrases in lexicons().items():
            ordered = sorted(phrases, key=len, reverse=True)
            self.patterns[label] = re.compile(
                r"\b(" + "|".join(re.escape(phrase) for phrase in ordered) + r")\b",
                re.IGNORECASE,
            )

    def extract(self, text: str) -> list[Entity]:
        value = _collapse(text)
        found: list[Entity] = []

        for label, pattern in self.patterns.items():
            for match in pattern.finditer(value):
                surface = match.group()
                canonical = normalize_entity(label, surface)
                if canonical is None:
                    continue
                found.append(Entity(
                    label=label,
                    text=surface,
                    start=match.start(),
                    end=match.end(),
                    value=canonical,
                    polarity="negative" if is_negative(value, match.start()) else "positive",
                ))

        found.extend(_duration_entities(value))

        accepted: list[Entity] = []
        for entity in sorted(found, key=lambda item: (-(item.end - item.start), item.start)):
            if any(entity.start < other.end and other.start < entity.end for other in accepted):
                continue
            accepted.append(entity)
        return sorted(accepted, key=lambda item: (item.start, item.end))


class SpacyExtractor:
    """Custom spaCy NER model trained on the annotated dataset."""

    def __init__(self, model_path: Path | None = None) -> None:
        import spacy

        target = model_path or NER_DIR
        if not target.exists():
            raise FileNotFoundError(f"spaCy NER model not found: {target}")
        self.nlp = spacy.load(target)

    def extract(self, text: str) -> list[Entity]:
        value = _collapse(text)
        doc = self.nlp(value)
        results = []

        for span in doc.ents:
            label = span.label_
            if label == "DURATION":
                minutes = duration_to_minutes(span.text)
                if minutes is None:
                    continue
                canonical = str(minutes)
            else:
                canonical = normalize_entity(label, span.text)
                if canonical is None:
                    continue
            results.append(Entity(
                label=label,
                text=span.text,
                start=span.start_char,
                end=span.end_char,
                value=canonical,
                polarity="negative" if is_negative(value, span.start_char) else "positive",
                confidence=0.85,
            ))
        return results


class HybridExtractor:
    """Primary extractor plus non-overlapping fallback for uncovered mentions.

    ``primary`` is chosen on validation data; the default reflects the observed
    winner (spaCy NER) while rules remain a deterministic fallback.
    """

    def __init__(self, rules: RulesExtractor | None = None,
                 ner: SpacyExtractor | None = None,
                 primary: str = "spacy") -> None:
        if primary not in {"rules", "spacy"}:
            raise ValueError("primary must be 'rules' or 'spacy'")
        self.rules = rules or RulesExtractor()
        self.ner = ner or SpacyExtractor()
        self.primary = primary

    def extract(self, text: str) -> list[Entity]:
        main = self.ner if self.primary == "spacy" else self.rules
        fallback = self.rules if self.primary == "spacy" else self.ner
        results = list(main.extract(text))
        for entity in fallback.extract(text):
            if any(entity.start < other.end and other.start < entity.end for other in results):
                continue
            results.append(entity)
        return sorted(results, key=lambda item: (item.start, item.end))


def train_ner(records: list[dict], output_dir: Path | None = None,
              epochs: int = 12) -> Path:
    """Train a blank English spaCy NER model on the annotated requests."""

    import spacy
    from spacy.training import Example
    from spacy.util import compounding, minibatch

    spacy.util.fix_random_seed(SEED)
    random.seed(SEED)

    nlp = spacy.blank("en")
    ner = nlp.add_pipe("ner")
    for label in ENTITY_LABELS:
        ner.add_label(label)
    nlp.initialize()

    examples = []
    for record in records:
        annotations = {
            "entities": [
                (item["start"], item["end"], item["label"])
                for item in record["entities"]
            ]
        }
        examples.append(
            Example.from_dict(nlp.make_doc(record["text"]), annotations)
        )

    target = output_dir or NER_DIR
    target.mkdir(parents=True, exist_ok=True)
    optimizer = nlp.create_optimizer()

    for _ in range(epochs):
        random.shuffle(examples)
        for batch in minibatch(examples, size=compounding(4, 32, 1.5)):
            nlp.update(batch, sgd=optimizer, drop=0.2)

    nlp.to_disk(target)
    return target


def _keys(entities: list[Entity]) -> Counter:
    return Counter((item.label, item.value, item.polarity) for item in entities)


def evaluate_entities(extractor, records: list[dict]) -> dict:
    """Compute value-level and span-level precision/recall/F1."""

    totals = {"tp": 0, "fp": 0, "fn": 0}
    span_totals = {"tp": 0, "fp": 0, "fn": 0}
    per_label: dict[str, dict[str, int]] = defaultdict(
        lambda: {"tp": 0, "fp": 0, "fn": 0}
    )

    for record in records:
        gold = [Entity(**item) for item in record["entities"]]
        predicted = extractor.extract(record["text"])

        gold_keys, predicted_keys = _keys(gold), _keys(predicted)
        for key, count in (gold_keys & predicted_keys).items():
            totals["tp"] += count
            per_label[key[0]]["tp"] += count
        totals["fp"] += sum((predicted_keys - gold_keys).values())
        totals["fn"] += sum((gold_keys - predicted_keys).values())
        for label in set(key[0] for key in predicted_keys | gold_keys):
            per_label[label]["fp"] += sum(
                count for key, count in (predicted_keys - gold_keys).items()
                if key[0] == label
            )
            per_label[label]["fn"] += sum(
                count for key, count in (gold_keys - predicted_keys).items()
                if key[0] == label
            )

        gold_spans = Counter(
            (item.label, item.start, item.end) for item in gold
        )
        predicted_spans = Counter(
            (item.label, item.start, item.end) for item in predicted
        )
        span_totals["tp"] += sum((gold_spans & predicted_spans).values())
        span_totals["fp"] += sum((predicted_spans - gold_spans).values())
        span_totals["fn"] += sum((gold_spans - predicted_spans).values())

    def prf(counts: dict[str, int]) -> dict[str, float]:
        precision = counts["tp"] / (counts["tp"] + counts["fp"]) if counts["tp"] + counts["fp"] else 0.0
        recall = counts["tp"] / (counts["tp"] + counts["fn"]) if counts["tp"] + counts["fn"] else 0.0
        f1 = 2 * precision * recall / (precision + recall) if precision + recall else 0.0
        return {"precision": round(precision, 4), "recall": round(recall, 4), "f1": round(f1, 4)}

    return {
        "value_micro": prf(totals),
        "span_micro": prf(span_totals),
        "per_label": {
            label: prf(counts) for label, counts in sorted(per_label.items())
        },
        "counts": totals,
    }


if __name__ == "__main__":
    import json

    from .intent_classifier import DATA

    with DATA.open(encoding="utf-8") as handle:
        records = [json.loads(line) for line in handle]
    train = [record for record in records if record["split"] == "train"]
    test = [record for record in records if record["split"] == "test"]

    print("training spaCy NER...")
    path = train_ner(train)
    rules = RulesExtractor()
    ner = SpacyExtractor(path)
    hybrid = HybridExtractor(rules, ner)

    for name, extractor in (("rules", rules), ("spacy", ner), ("hybrid", hybrid)):
        scores = evaluate_entities(extractor, test)
        print(name, "value:", scores["value_micro"], "span:", scores["span_micro"])
