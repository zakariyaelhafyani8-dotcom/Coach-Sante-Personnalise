"""Annotated English fitness-request dataset generator.

Each template family is rendered with randomly sampled slot values and surface
forms. Train / validation / test are split by template family, so no phrasing
pattern leaks from one split into another.
"""

from __future__ import annotations

import re
import random
from collections import Counter
from dataclasses import dataclass, field
from pathlib import Path
from typing import Callable

from .schemas import Intent
from .vocabulary import load_vocabulary


SEED = 42
TARGET_SIZE = 3000
PLACEHOLDER = re.compile(r"\{([A-Z0-9_]+)\}")

DATA_DIR = Path(__file__).resolve().parents[1] / "data"


@dataclass(frozen=True)
class SlotSpec:
    label: str
    surfaces: dict[str, list[str]]
    polarity: str = "positive"
    pick: Callable | None = None


@dataclass
class Template:
    name: str
    intent: str
    text: str
    static_meta: dict = field(default_factory=dict)


def _muscle_values() -> list[str]:
    vocabulary = load_vocabulary()
    preferred = (
        "chest", "triceps_brachii", "biceps_brachii", "shoulders",
        "latissimus_dorsi", "quadriceps", "hamstrings", "glutes",
        "abdominals", "calves", "lower_back", "trapezius", "forearms",
    )
    allowed = set(vocabulary.values("primary_muscles"))
    return [value for value in preferred if value in allowed]


MUSCLE_SURFACES = {
    "chest": ["chest", "pecs", "pectorals", "chest muscles"],
    "triceps_brachii": ["triceps", "triceps muscles", "back of my arms"],
    "biceps_brachii": ["biceps", "biceps muscles", "arms"],
    "shoulders": ["shoulders", "delts", "deltoids"],
    "latissimus_dorsi": ["lats", "latissimus dorsi", "back"],
    "quadriceps": ["quads", "quadriceps", "thighs"],
    "hamstrings": ["hamstrings", "back of my thighs"],
    "glutes": ["glutes", "glute muscles", "hips"],
    "abdominals": ["abs", "abdominals", "stomach muscles"],
    "calves": ["calves", "calf muscles"],
    "lower_back": ["lower back"],
    "trapezius": ["traps", "trapezius", "upper back"],
    "forearms": ["forearms", "forearm muscles"],
}

EQUIPMENT_SURFACES = {
    "dumbbell": ["dumbbell", "dumbbells", "hand weights"],
    "barbell": ["barbell", "barbells", "the bar"],
    "cable": ["cable", "cables", "the cable machine"],
    "body_only": ["bodyweight", "just body weight"],
    "kettlebell": ["kettlebell", "kettlebells"],
    "resistance_band": ["resistance bands", "bands"],
    "treadmill": ["treadmill", "treadmills"],
    "pull_up_bar": ["pull up bar", "pull up bars"],
    "bench_press_station": ["bench", "benches"],
    "medicine_ball": ["medicine ball", "medicine balls"],
    "jump_rope": ["jump rope", "jump ropes"],
}

GOAL_SURFACES = {
    "strength": ["strength", "strength training"],
    "hypertrophy": ["hypertrophy", "muscle growth", "muscle building"],
    "endurance": ["endurance", "stamina"],
    "mobility": ["mobility", "flexibility"],
    "power": ["power", "explosive power"],
    "rehabilitation": ["rehabilitation", "rehab"],
    "core": ["core strength", "core training"],
}

GOAL_VERB_SURFACES = {
    "strength": ["get stronger", "build strength", "increase my strength"],
    "hypertrophy": ["build muscle", "gain size", "pack on muscle"],
    "endurance": ["improve my endurance", "build stamina", "lose weight", "burn fat"],
    "mobility": ["move better", "improve my flexibility"],
    "power": ["get more explosive", "develop power"],
    "rehabilitation": ["rehab my injury", "recover from injury"],
    "core": ["strengthen my core"],
}

LEVEL_SURFACES = {
    "beginner": ["beginner", "novice", "newbie", "just starting out"],
    "intermediate": ["intermediate", "somewhat experienced", "intermediate lifter"],
    "advanced": ["advanced", "experienced", "advanced lifter"],
    "expert": ["expert", "elite lifter"],
}

LOCATION_SURFACES = {
    "home": ["at home", "from home", "in my living room"],
    "gym": ["at the gym", "in the gym"],
    "outdoors": ["outside", "outdoors", "in the park"],
}

FREQUENCY_SURFACES = {
    "three times a week": ["three times a week", "3 times a week"],
    "twice a week": ["twice a week", "2 times a week"],
    "every other day": ["every other day"],
    "daily": ["daily", "every day"],
}

EXERCISE_SURFACES = {
    "bench press": ["bench press", "barbell bench press"],
    "squat": ["squat", "back squat"],
    "deadlift": ["deadlift", "conventional deadlift"],
    "pull up": ["pull up", "chin up"],
    "plank": ["plank", "forearm plank"],
    "bicep curl": ["bicep curl", "dumbbell curl"],
    "dumbbell row": ["dumbbell row", "one arm row"],
    "lat pulldown": ["lat pulldown", "cable pulldown"],
    "shoulder press": ["shoulder press", "overhead press"],
    "lunge": ["lunges", "walking lunges"],
}

INJURY_SURFACES = {
    "bad knee": ["bad knee", "knee injury"],
    "shoulder injury": ["shoulder injury", "hurt shoulder"],
    "lower back pain": ["lower back pain", "sore lower back"],
    "wrist pain": ["wrist pain", "hurt wrist"],
}

PREFERENCE_SURFACES = {
    "low impact": ["low impact", "no jumping"],
    "quick session": ["a quick session", "something short"],
    "with warm up": ["with a warm up", "include a warm up"],
    "high intensity": ["high intensity", "intense work"],
    "minimal equipment": ["minimal equipment", "very little gear"],
}


def _slot_registry() -> dict[str, SlotSpec]:
    muscles = _muscle_values()
    equipment = list(EQUIPMENT_SURFACES)
    goals = list(GOAL_SURFACES)

    def flip(spec: SlotSpec) -> SlotSpec:
        return SlotSpec(spec.label, spec.surfaces, "negative", spec.pick)

    muscle_spec = SlotSpec("MUSCLE", MUSCLE_SURFACES)
    equipment_spec = SlotSpec("EQUIPMENT", EQUIPMENT_SURFACES)

    registry = {
        "MUSCLE": muscle_spec,
        "MUSCLE2": SlotSpec("MUSCLE", MUSCLE_SURFACES),
        "MUSCLE_EXCL": flip(muscle_spec),
        "EQUIPMENT": equipment_spec,
        "EQUIPMENT_EXCL": flip(equipment_spec),
        "GOAL": SlotSpec("GOAL", GOAL_SURFACES),
        "GOAL_VERB": SlotSpec("GOAL", GOAL_VERB_SURFACES),
        "GOAL_VERB_STRENGTH": SlotSpec("GOAL", {
            "strength": ["get stronger", "build strength", "increase my strength"]
        }),
        "GOAL_CARDIO": SlotSpec("GOAL", {"endurance": ["cardio", "cardiovascular work"]}),
        "GOAL_STRENGTH": SlotSpec("GOAL", {"strength": ["strength", "strength training"]}),
        "GOAL_HYPERTROPHY": SlotSpec("GOAL", {
            "hypertrophy": ["hypertrophy", "muscle growth", "muscle building", "muscle gain"]
        }),
        "GOAL_HYPERTROPHY_VERB": SlotSpec("GOAL", {
            "hypertrophy": ["build muscle", "gain size", "pack on muscle"]
        }),
        "GOAL_WEIGHT": SlotSpec("GOAL", {
            "endurance": [
                "lose weight", "burn fat", "shed pounds", "drop some weight",
                "weight loss", "fat loss", "fat burning",
            ]
        }),
        "LEVEL": SlotSpec("LEVEL", LEVEL_SURFACES),
        "DURATION": SlotSpec("DURATION", {"minutes": [
            "15 minutes", "20 minutes", "30 minutes", "45 minutes", "60 minutes",
            "one hour", "half an hour", "40 min", "50 min", "35 minutes",
        ]}),
        "LOCATION": SlotSpec("LOCATION", LOCATION_SURFACES),
        "FREQUENCY": SlotSpec("FREQUENCY", FREQUENCY_SURFACES),
        "EXERCISE": SlotSpec("EXERCISE", EXERCISE_SURFACES),
        "INJURY": SlotSpec("INJURY", INJURY_SURFACES),
        "PREFERENCE": SlotSpec("PREFERENCE", PREFERENCE_SURFACES),
    }

    assert set(muscles) <= set(MUSCLE_SURFACES)
    assert set(equipment) <= set(load_vocabulary().values("equipment"))
    assert set(goals) <= set(load_vocabulary().values("goals"))
    return registry


TEMPLATE_SPECS: list[tuple[str, str, list[str], dict]] = [
    ("workout_generation", {}, [
        "I want a workout for {MUSCLE} with {EQUIPMENT}, {DURATION}, level {LEVEL}.",
        "Can you build me a {DURATION} routine for {MUSCLE} using {EQUIPMENT}?",
        "Give me a workout targeting {MUSCLE} {LOCATION}, level {LEVEL}.",
        "I need a {DURATION} session for {MUSCLE} with {EQUIPMENT}.",
        "Put together a workout plan for {MUSCLE}, {FREQUENCY}, {DURATION} each time.",
        "I would like a simple routine for {MUSCLE} and {MUSCLE2} with {EQUIPMENT}.",
        "Create a {DURATION} workout I can do {LOCATION} for {MUSCLE}, {PREFERENCE}.",
        "My goal is {GOAL}, so give me a workout for {MUSCLE} with {EQUIPMENT}.",
    ]),
    ("exercise_search", {}, [
        "Show me some {MUSCLE} exercises using {EQUIPMENT}, like {EXERCISE}.",
        "What exercises work {MUSCLE} with {EQUIPMENT}?",
        "Find a good {EXERCISE} variation, level {LEVEL}.",
        "Which {MUSCLE} exercises can I do {LOCATION}?",
        "List some {EQUIPMENT} exercises for {MUSCLE}, for example {EXERCISE}.",
        "Can you suggest an exercise for my {MUSCLE} without {EQUIPMENT_EXCL}?",
        "I am looking for {MUSCLE} exercises for {GOAL}, {PREFERENCE}.",
        "Do you know any {EXERCISE} alternatives that avoid {EQUIPMENT_EXCL}?",
    ]),
    ("muscle_training", {}, [
        "I want to train my {MUSCLE}.",
        "Let's work my {MUSCLE} today.",
        "I need to hit {MUSCLE} and {MUSCLE2}.",
        "How can I train {MUSCLE} {LOCATION}?",
        "I want to focus on {MUSCLE} this week, {FREQUENCY}.",
        "Time to train {MUSCLE} with {EQUIPMENT}.",
        "My {MUSCLE} need more work.",
        "I would like to isolate {MUSCLE} for {DURATION}.",
    ]),
    ("strength_training", {}, [
        "I want to {GOAL_VERB_STRENGTH}, level {LEVEL}, in {DURATION}.",
        "Give me a {GOAL_STRENGTH} program for {MUSCLE}.",
        "{GOAL_STRENGTH} workout for {MUSCLE} with {EQUIPMENT}, {LEVEL}.",
        "How do I build {GOAL_STRENGTH} in my {MUSCLE}?",
        "I want a {DURATION} {GOAL_STRENGTH} session using {EQUIPMENT}.",
        "My level is {LEVEL} and I want to improve {GOAL_STRENGTH} with {EQUIPMENT}.",
        "Build {GOAL_STRENGTH} with {EQUIPMENT} {LOCATION}, {PREFERENCE}.",
        "I need {GOAL_STRENGTH} work for {MUSCLE}, no {EQUIPMENT_EXCL}.",
    ]),
    ("cardio_training", {"category": "cardio"}, [
        "I want to do {GOAL_CARDIO} for {DURATION} {FREQUENCY}.",
        "Give me a {DURATION} {GOAL_CARDIO} workout I can do {LOCATION}.",
        "I need {DURATION} of {GOAL_CARDIO} with {EQUIPMENT}.",
        "Can I do {GOAL_CARDIO} without {EQUIPMENT_EXCL}?",
        "I want a {DURATION} {GOAL_CARDIO} session {FREQUENCY}.",
        "Show me some {GOAL_CARDIO} exercises, level {LEVEL}, using {EQUIPMENT}.",
        "Let's do {DURATION} of {GOAL_CARDIO} {LOCATION}.",
        "I'm looking for {GOAL_CARDIO} with {EQUIPMENT}, {DURATION}, {PREFERENCE}.",
    ]),
    ("weight_loss", {}, [
        "I want to {GOAL_WEIGHT} {FREQUENCY} at {LOCATION}.",
        "Help me {GOAL_WEIGHT} with a {DURATION} workout.",
        "I need a {GOAL_WEIGHT} routine, level {LEVEL}, {FREQUENCY}, {DURATION} each time.",
        "Can you give me a {DURATION} {GOAL_WEIGHT} session {LOCATION} with {EQUIPMENT}?",
        "I want to {GOAL_WEIGHT} using {EQUIPMENT}.",
        "What is a good {DURATION} workout for {GOAL_WEIGHT}, level {LEVEL}, {LOCATION}?",
        "Give me {DURATION} of {GOAL_WEIGHT} exercise with {EQUIPMENT}.",
        "I want to {GOAL_WEIGHT} but avoid {EQUIPMENT_EXCL}.",
    ]),
    ("muscle_hypertrophy", {"category": "strength"}, [
        "I want to {GOAL_HYPERTROPHY_VERB} with {EQUIPMENT}, level {LEVEL}.",
        "Give me a {GOAL_HYPERTROPHY} plan for {MUSCLE}.",
        "I want to {GOAL_HYPERTROPHY_VERB} on my {MUSCLE} with {EQUIPMENT}.",
        "How can I grow my {MUSCLE}, level {LEVEL}?",
        "I want to {GOAL_HYPERTROPHY_VERB} with {EQUIPMENT}, {DURATION} per session.",
        "I need a {GOAL_HYPERTROPHY} workout for {MUSCLE} and {MUSCLE2}.",
        "{GOAL_HYPERTROPHY} training for {MUSCLE} {LOCATION}.",
        "I want to {GOAL_HYPERTROPHY_VERB} but no {EQUIPMENT_EXCL}.",
    ]),
    ("workout_modification", {}, [
        "Change my workout to use {EQUIPMENT} instead of {EQUIPMENT_EXCL}.",
        "I want to swap {EQUIPMENT_EXCL} for {EQUIPMENT}.",
        "Modify my {MUSCLE} routine, no {EQUIPMENT_EXCL}, because of my {INJURY}.",
        "Can we replace {EQUIPMENT_EXCL} with {EQUIPMENT}?",
        "I want to avoid {EQUIPMENT_EXCL} in my {MUSCLE} workout.",
        "Please don't use {EQUIPMENT_EXCL} when training {MUSCLE}.",
        "Adjust my {MUSCLE} workout {LOCATION}, without {EQUIPMENT_EXCL}.",
        "I hurt my {INJURY}, so change my workout to avoid {MUSCLE_EXCL}.",
    ]),
    ("workout_generation", {}, [
        "Can I get a {DURATION} {MUSCLE} routine with {EQUIPMENT}? My level is {LEVEL}.",
        "I need help designing a {MUSCLE} workout {LOCATION}, {PREFERENCE}.",
        "Build me a plan: {MUSCLE}, {EQUIPMENT}, {DURATION}, level {LEVEL}.",
        "What should a {DURATION} {MUSCLE} session look like {LOCATION}?",
        "I'm looking for a {GOAL} focused workout for {MUSCLE} {FREQUENCY}.",
        "Please put together {DURATION} of {MUSCLE} work using {EQUIPMENT}.",
        "I have {EQUIPMENT} and {DURATION}; design a workout for {MUSCLE}.",
        "Could you make a {MUSCLE} and {MUSCLE2} routine, level {LEVEL}?",
    ]),
    ("exercise_search", {}, [
        "Which exercises hit {MUSCLE} without {EQUIPMENT_EXCL}?",
        "I need ideas for {MUSCLE} work with {EQUIPMENT}.",
        "Are there any {EXERCISE} variations for {LEVEL}, {PREFERENCE}?",
        "Search for {MUSCLE} exercises I can do {LOCATION}.",
        "Can you name a few {GOAL} exercises using {EQUIPMENT}?",
        "What is a good {EXERCISE} for {MUSCLE}?",
        "I want exercise ideas for {MUSCLE} and {MUSCLE2}.",
        "Show alternatives to {EXERCISE} that avoid {EQUIPMENT_EXCL}.",
    ]),
    ("muscle_training", {}, [
        "My training focus today is {MUSCLE}.",
        "I would rather train {MUSCLE} than {MUSCLE2}.",
        "Help me isolate {MUSCLE} with {EQUIPMENT}.",
        "Can we do some {MUSCLE} work {LOCATION}?",
        "I want {MUSCLE} and {MUSCLE2} in today's session.",
        "I'm training {MUSCLE} {FREQUENCY}.",
        "Focus on {MUSCLE}, {PREFERENCE}.",
        "Give me {DURATION} of pure {MUSCLE} work.",
    ]),
    ("strength_training", {}, [
        "I want to improve {GOAL_STRENGTH}, level {LEVEL}, {DURATION}.",
        "Would you program {GOAL_STRENGTH} for {MUSCLE} and {MUSCLE2}?",
        "Help me improve {GOAL_STRENGTH} with {EQUIPMENT}, {PREFERENCE}.",
        "I need {GOAL_STRENGTH} work {LOCATION} {FREQUENCY}.",
        "My goal is {GOAL_STRENGTH}, using {EQUIPMENT}.",
        "Design a {GOAL_STRENGTH} block for {MUSCLE}, level {LEVEL}.",
        "What is the best way to build {GOAL_STRENGTH} with {EQUIPMENT}?",
        "I want {GOAL_STRENGTH} but no {EQUIPMENT_EXCL}.",
    ]),
    ("cardio_training", {"category": "cardio"}, [
        "Let's keep it simple: {GOAL_CARDIO}, {DURATION}, {LOCATION}.",
        "Do you have a {GOAL_CARDIO} plan for {LEVEL}?",
        "I need {GOAL_CARDIO} {FREQUENCY} without {EQUIPMENT_EXCL}.",
        "Can you suggest {GOAL_CARDIO} intervals with {EQUIPMENT}?",
        "I prefer {GOAL_CARDIO} {LOCATION}, {PREFERENCE}.",
        "How much {GOAL_CARDIO} should I do in {DURATION}?",
        "I want to add {GOAL_CARDIO} to my week {FREQUENCY}.",
        "A quick {DURATION} {GOAL_CARDIO} session, level {LEVEL}, please.",
    ]),
    ("weight_loss", {}, [
        "My priority is {GOAL_WEIGHT}; give me a workout {LOCATION}.",
        "Can you help me {GOAL_WEIGHT} with {EQUIPMENT} {FREQUENCY}?",
        "I want a {GOAL_WEIGHT} plan, level {LEVEL}, {DURATION}.",
        "What is the best {GOAL_WEIGHT} workout in {DURATION}?",
        "I need to {GOAL_WEIGHT} but keep it {PREFERENCE}.",
        "Please design {GOAL_WEIGHT} training with {EQUIPMENT}, no {EQUIPMENT_EXCL}.",
        "Help me {GOAL_WEIGHT} {LOCATION} {FREQUENCY}.",
        "I'm trying to {GOAL_WEIGHT}, level {LEVEL}, {DURATION} per day.",
    ]),
    ("muscle_hypertrophy", {"category": "strength"}, [
        "I'm in a {GOAL_HYPERTROPHY} phase, level {LEVEL}.",
        "Can you design a {GOAL_HYPERTROPHY} split for {MUSCLE} and {MUSCLE2}?",
        "I want more size on {MUSCLE} using {EQUIPMENT}.",
        "What is the best volume for {GOAL_HYPERTROPHY} on {MUSCLE}?",
        "Help me {GOAL_HYPERTROPHY_VERB} {LOCATION}, {FREQUENCY}.",
        "I need a {GOAL_HYPERTROPHY} program with {EQUIPMENT}, {DURATION}.",
        "Focus on {GOAL_HYPERTROPHY} and avoid {EQUIPMENT_EXCL}.",
        "I want to grow {MUSCLE}, {PREFERENCE}.",
    ]),
    ("workout_modification", {}, [
        "Please change my routine: use {EQUIPMENT}, skip {EQUIPMENT_EXCL}.",
        "Can we modify today's session because of my {INJURY}?",
        "I need to swap {MUSCLE_EXCL} work for {MUSCLE}.",
        "Take out {EQUIPMENT_EXCL} and add {EQUIPMENT} instead.",
        "I cannot train {MUSCLE_EXCL}; adjust my plan.",
        "Keep the workout but drop {EQUIPMENT_EXCL}, {PREFERENCE}.",
        "Replace the {EXERCISE} with something using {EQUIPMENT}.",
        "I hurt my {INJURY}, so focus on {MUSCLE} only.",
    ]),
]


def build_templates() -> list[Template]:
    templates = []
    for intent, static_meta, texts in TEMPLATE_SPECS:
        for text in texts:
            index = sum(1 for item in templates if item.intent == intent)
            templates.append(
                Template(f"{intent}_{index:02d}", intent, text, dict(static_meta))
            )
    return templates


def _normalize_text(text: str) -> str:
    return re.sub(r"[^a-z0-9]+", " ", text.lower()).strip()


def _duration_to_minutes(surface: str) -> int:
    if surface == "one hour":
        return 60
    if surface == "half an hour":
        return 30
    match = re.search(r"\d+", surface)
    value = int(match.group()) if match else 0
    return value * 60 if "hour" in surface else value


def _choose(registry: dict[str, SlotSpec], key: str, rng: random.Random,
            context: dict[str, set[str]]) -> tuple[str, str, str, str]:
    spec = registry[key]
    canonical = rng.choice(list(spec.surfaces))
    for _ in range(12):
        canonical = rng.choice(list(spec.surfaces))
        if canonical not in context.get(spec.label, set()):
            break
    surface = rng.choice(spec.surfaces[canonical])
    return spec.label, surface, canonical, spec.polarity


def _render(template: Template, registry: dict[str, SlotSpec],
            rng: random.Random) -> tuple[str, list[dict], dict]:
    context: dict[str, set[str]] = {}
    chunks: list[str] = []
    entities: list[dict] = []
    cursor = 0
    position = 0

    for match in PLACEHOLDER.finditer(template.text):
        chunks.append(template.text[position:match.start()])
        cursor += match.start() - position
        label, surface, canonical, polarity = _choose(
            registry, match.group(1), rng, context
        )
        if label == "DURATION":
            canonical = str(_duration_to_minutes(surface))
        chunks.append(surface)
        entities.append({
            "label": label,
            "text": surface,
            "start": cursor,
            "end": cursor + len(surface),
            "value": canonical,
            "polarity": polarity,
        })
        cursor += len(surface)
        context.setdefault(label, set()).add(canonical)
        position = match.end()

    chunks.append(template.text[position:])
    text = "".join(chunks)
    if text and text[0].islower():
        text = text[0].upper() + text[1:]
        for entity in entities:
            if entity["start"] == 0:
                entity["text"] = entity["text"][0].upper() + entity["text"][1:]

    meta = {
        "goals": list(dict.fromkeys(
            e["value"] for e in entities if e["label"] == "GOAL"
        )),
        "equipment": list(dict.fromkeys(
            e["value"] for e in entities
            if e["label"] == "EQUIPMENT" and e["polarity"] == "positive"
        )),
        "excluded_equipment": list(dict.fromkeys(
            e["value"] for e in entities
            if e["label"] == "EQUIPMENT" and e["polarity"] == "negative"
        )),
        "primary_muscles": list(dict.fromkeys(
            e["value"] for e in entities
            if e["label"] == "MUSCLE" and e["polarity"] == "positive"
        )),
        "excluded_muscles": list(dict.fromkeys(
            e["value"] for e in entities
            if e["label"] == "MUSCLE" and e["polarity"] == "negative"
        )),
        "level": next((e["value"] for e in entities if e["label"] == "LEVEL"), None),
        "duration_minutes": next(
            (_duration_to_minutes(e["text"]) for e in entities if e["label"] == "DURATION"),
            None,
        ),
        "location": next((e["value"] for e in entities if e["label"] == "LOCATION"), None),
        "frequency": next((e["value"] for e in entities if e["label"] == "FREQUENCY"), None),
        "exercises": [e["value"] for e in entities if e["label"] == "EXERCISE"],
        "injuries": [e["value"] for e in entities if e["label"] == "INJURY"],
        "preferences": [e["value"] for e in entities if e["label"] == "PREFERENCE"],
        "category": template.static_meta.get("category"),
    }
    return text, entities, meta


def _split_families(rng: random.Random) -> dict[str, str]:
    """Split by family while spreading rare slot signatures across splits."""

    assignments: dict[str, str] = {}
    all_templates = build_templates()

    for intent in Intent:
        families = [t for t in all_templates if t.intent == intent.value]
        slot_counts = Counter(
            slot
            for template in families
            for slot in set(PLACEHOLDER.findall(template.text))
        )
        rng.shuffle(families)

        def rarity(template: Template) -> float:
            slots = set(PLACEHOLDER.findall(template.text))
            return sum(1 / slot_counts[slot] for slot in slots) if slots else 0.0

        families.sort(key=rarity, reverse=True)

        test_count = max(1, round(len(families) * 0.15))
        val_count = max(1, round(len(families) * 0.15))
        plan: list[str] = []
        for _ in range(max(test_count, val_count)):
            if len([split for split in plan if split == "test"]) < test_count:
                plan.append("test")
            if len([split for split in plan if split == "validation"]) < val_count:
                plan.append("validation")
            plan.append("train")

        for template, split in zip(families, plan):
            assignments[template.name] = split
        for template in families[len(plan):]:
            assignments[template.name] = "train"

    return assignments


def generate_dataset(target_size: int = TARGET_SIZE,
                     seed: int = SEED) -> list[dict]:
    """Generate unique annotated requests with family-level split assignment."""

    rng = random.Random(seed)
    registry = _slot_registry()
    templates = build_templates()
    families = _split_families(random.Random(seed))
    quota = target_size // len(templates) + 12

    records: list[dict] = []
    seen: set[str] = set()

    for template in templates:
        produced = 0
        for _ in range(quota * 60):
            if produced >= quota:
                break
            text, entities, meta = _render(template, registry, rng)
            key = _normalize_text(text)
            if key in seen:
                continue
            seen.add(key)
            records.append({
                "id": f"req_{len(records) + 1:05d}",
                "text": text,
                "intent": template.intent,
                "entities": entities,
                "meta": meta,
                "template_id": template.name,
                "split": families[template.name],
            })
            produced += 1

    by_family: dict[str, list[dict]] = {}
    for record in records:
        by_family.setdefault(record["template_id"], []).append(record)

    family_names = list(by_family)
    rng.shuffle(family_names)

    selected: list[dict] = []
    while len(selected) < target_size:
        added = False
        for name in family_names:
            pool = by_family[name]
            if pool and len(selected) < target_size:
                selected.append(pool.pop(rng.randrange(len(pool))))
                added = True
        if not added:
            break

    rng.shuffle(selected)
    for index, record in enumerate(selected, start=1):
        record["id"] = f"req_{index:05d}"
    return selected


def save_dataset(records: list[dict], output_dir: Path | None = None) -> Path:
    """Write the annotated JSONL and a flat CSV used by the notebooks."""

    import json

    import pandas as pd

    directory = output_dir or DATA_DIR / "annotated"
    directory.mkdir(parents=True, exist_ok=True)

    jsonl_path = directory / "requests_annotated.jsonl"
    with jsonl_path.open("w", encoding="utf-8") as handle:
        for record in records:
            handle.write(json.dumps(record, ensure_ascii=False) + "\n")

    flat = [
        {
            "id": record["id"],
            "text": record["text"],
            "intent": record["intent"],
            "split": record["split"],
            "template_id": record["template_id"],
            "entities": "|".join(
                f"{e['label']}:{e['value']}:{e['polarity']}" for e in record["entities"]
            ),
            "meta": json.dumps(record["meta"], ensure_ascii=False),
        }
        for record in records
    ]
    pd.DataFrame(flat).to_csv(directory / "requests_annotated.csv", index=False)
    return jsonl_path


if __name__ == "__main__":
    data = generate_dataset()
    path = save_dataset(data)
    counts: dict[str, int] = {}
    for record in data:
        counts[record["split"]] = counts.get(record["split"], 0) + 1
    print(f"wrote {len(data)} records to {path}")
    print("splits:", counts)
