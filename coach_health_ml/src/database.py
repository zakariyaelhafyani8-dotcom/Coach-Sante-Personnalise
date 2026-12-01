"""PostgreSQL storage for recommendation data."""

from __future__ import annotations

import atexit
import json
import os
from collections import defaultdict
from datetime import datetime, timezone

import pandas as pd
from sqlalchemy import (
    DateTime,
    Float,
    ForeignKey,
    Integer,
    String,
    Text,
    UniqueConstraint,
    create_engine,
    select,
    text,
)
from sqlalchemy.orm import DeclarativeBase, Mapped, Session, mapped_column, sessionmaker


def validate_ml_schema(schema: str) -> str:
    cleaned = (schema or "").strip()
    if not cleaned or cleaned.lower() == "public":
        raise RuntimeError("ML_SCHEMA must be a dedicated schema, not 'public'")
    return cleaned


ML_SCHEMA = validate_ml_schema(os.getenv("ML_SCHEMA", "ml"))


class Base(DeclarativeBase):
    pass


class Exercise(Base):
    __tablename__ = "exercises"
    __table_args__ = {"schema": ML_SCHEMA}

    position: Mapped[int] = mapped_column(Integer, unique=True, nullable=False)
    exercise_id: Mapped[str] = mapped_column(String(255), primary_key=True)
    name: Mapped[str] = mapped_column(Text, nullable=False)
    description: Mapped[str | None] = mapped_column(Text)
    image_url: Mapped[str | None] = mapped_column(Text)
    source: Mapped[str | None] = mapped_column(String(50))


class Term(Base):
    __tablename__ = "terms"
    __table_args__ = (
        UniqueConstraint("kind", "name", name="uq_terms_kind_name"),
        {"schema": ML_SCHEMA},
    )

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    kind: Mapped[str] = mapped_column(String(50), nullable=False)
    name: Mapped[str] = mapped_column(Text, nullable=False)


class ExerciseTerm(Base):
    __tablename__ = "exercise_terms"
    __table_args__ = {"schema": ML_SCHEMA}

    exercise_id: Mapped[str] = mapped_column(
        ForeignKey(f"{ML_SCHEMA}.exercises.exercise_id", ondelete="CASCADE"),
        primary_key=True,
    )
    role: Mapped[str] = mapped_column(String(50), primary_key=True)
    position: Mapped[int] = mapped_column(Integer, primary_key=True)
    term_id: Mapped[int] = mapped_column(
        ForeignKey(f"{ML_SCHEMA}.terms.id", ondelete="CASCADE"), nullable=False
    )


class Food(Base):
    __tablename__ = "foods"
    __table_args__ = {"schema": ML_SCHEMA}

    slug: Mapped[str] = mapped_column(String(255), primary_key=True)
    name: Mapped[str] = mapped_column(Text, nullable=False)
    category: Mapped[str | None] = mapped_column(String(50))
    kcal: Mapped[float | None] = mapped_column(Float)
    protein_g: Mapped[float | None] = mapped_column(Float)
    fiber_g: Mapped[float | None] = mapped_column(Float)
    carbs_g: Mapped[float | None] = mapped_column(Float)
    fat_g: Mapped[float | None] = mapped_column(Float)
    sugar_g: Mapped[float | None] = mapped_column(Float)
    sat_fat_g: Mapped[float | None] = mapped_column(Float)
    cholesterol_mg: Mapped[float | None] = mapped_column(Float)
    sodium_mg: Mapped[float | None] = mapped_column(Float)
    potassium_mg: Mapped[float | None] = mapped_column(Float)
    calcium_mg: Mapped[float | None] = mapped_column(Float)
    iron_mg: Mapped[float | None] = mapped_column(Float)
    magnesium_mg: Mapped[float | None] = mapped_column(Float)
    linoleic_g: Mapped[float | None] = mapped_column(Float)
    vitamin_k_mcg: Mapped[float | None] = mapped_column(Float)
    usda_fdc_id: Mapped[float | None] = mapped_column(Float)
    serving_label: Mapped[str | None] = mapped_column(Text)
    serving_g: Mapped[float | None] = mapped_column(Float)


class Profile(Base):
    __tablename__ = "profiles"
    __table_args__ = {"schema": ML_SCHEMA}

    person_id: Mapped[int] = mapped_column(Integer, primary_key=True)
    gender: Mapped[str | None] = mapped_column(String(50))
    age: Mapped[int | None] = mapped_column(Integer)
    occupation: Mapped[str | None] = mapped_column(Text)
    sleep_duration: Mapped[float | None] = mapped_column(Float)
    quality_of_sleep: Mapped[int | None] = mapped_column(Integer)
    physical_activity_level: Mapped[int | None] = mapped_column(Integer)
    stress_level: Mapped[int | None] = mapped_column(Integer)
    bmi_category: Mapped[str | None] = mapped_column(String(50))
    blood_pressure: Mapped[str | None] = mapped_column(String(50))
    heart_rate: Mapped[int | None] = mapped_column(Integer)
    daily_steps: Mapped[int | None] = mapped_column(Integer)
    sleep_disorder: Mapped[str | None] = mapped_column(String(50))


class AppUser(Base):
    __tablename__ = "app_users"
    __table_args__ = {"schema": ML_SCHEMA}

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    display_name: Mapped[str | None] = mapped_column(String(255))
    profile_id: Mapped[int | None] = mapped_column(
        ForeignKey(f"{ML_SCHEMA}.profiles.person_id", ondelete="SET NULL")
    )
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=lambda: datetime.now(timezone.utc)
    )


class ModelArtifact(Base):
    __tablename__ = "model_artifacts"
    __table_args__ = {"schema": ML_SCHEMA}

    name: Mapped[str] = mapped_column(String(100), primary_key=True)
    version: Mapped[str] = mapped_column(String(50), nullable=False)
    value: Mapped[str] = mapped_column(Text, nullable=False)
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=lambda: datetime.now(timezone.utc)
    )


class RecommendationEvent(Base):
    __tablename__ = "recommendation_events"
    __table_args__ = {"schema": ML_SCHEMA}

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    user_id: Mapped[int | None] = mapped_column(
        ForeignKey(f"{ML_SCHEMA}.app_users.id", ondelete="SET NULL")
    )
    profile_id: Mapped[int | None] = mapped_column(
        ForeignKey(f"{ML_SCHEMA}.profiles.person_id", ondelete="SET NULL")
    )
    query: Mapped[str] = mapped_column(Text, nullable=False)
    intent: Mapped[str | None] = mapped_column(String(100))
    top_n: Mapped[int] = mapped_column(Integer, nullable=False)
    lambda_: Mapped[float | None] = mapped_column(Float)
    created_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=lambda: datetime.now(timezone.utc)
    )


class RecommendationResult(Base):
    __tablename__ = "recommendation_results"
    __table_args__ = {"schema": ML_SCHEMA}

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    event_id: Mapped[int] = mapped_column(
        ForeignKey(f"{ML_SCHEMA}.recommendation_events.id", ondelete="CASCADE"),
        nullable=False,
    )
    exercise_id: Mapped[str] = mapped_column(
        ForeignKey(f"{ML_SCHEMA}.exercises.exercise_id", ondelete="CASCADE"),
        nullable=False,
    )
    rank: Mapped[int] = mapped_column(Integer, nullable=False)
    score: Mapped[float] = mapped_column(nullable=False)
    matched: Mapped[str | None] = mapped_column(Text)


FOOD_COLUMNS = [
    "slug",
    "name",
    "category",
    "kcal",
    "protein_g",
    "fiber_g",
    "carbs_g",
    "fat_g",
    "sugar_g",
    "sat_fat_g",
    "cholesterol_mg",
    "sodium_mg",
    "potassium_mg",
    "calcium_mg",
    "iron_mg",
    "magnesium_mg",
    "linoleic_g",
    "vitamin_k_mcg",
    "usda_fdc_id",
    "serving_label",
    "serving_g",
]

PROFILE_FIELDS = {
    "Person ID": "person_id",
    "Gender": "gender",
    "Age": "age",
    "Occupation": "occupation",
    "Sleep Duration": "sleep_duration",
    "Quality of Sleep": "quality_of_sleep",
    "Physical Activity Level": "physical_activity_level",
    "Stress Level": "stress_level",
    "BMI Category": "bmi_category",
    "Blood Pressure": "blood_pressure",
    "Heart Rate": "heart_rate",
    "Daily Steps": "daily_steps",
    "Sleep Disorder": "sleep_disorder",
}

_engine = None
_session_factory = None


def get_engine():
    global _engine
    if _engine is None:
        url = os.getenv("DATABASE_URL")
        if not url:
            raise RuntimeError("DATABASE_URL is not set")
        _engine = create_engine(url, pool_pre_ping=True)
        atexit.register(_engine.dispose)
    return _engine


def get_session_factory():
    global _session_factory
    if _session_factory is None:
        _session_factory = sessionmaker(
            get_engine(), expire_on_commit=False, class_=Session
        )
    return _session_factory


def _scalar(value):
    if pd.isna(value):
        return None
    return value.item() if hasattr(value, "item") else value


def _split(value):
    text = "" if value is None or pd.isna(value) else str(value)
    return [part.strip() for part in text.split(" | ") if part.strip()]


def build_database(
    artifacts: dict,
    bundle_path,
    version: str = "1.0.0",
    image_urls: dict | None = None,
    foods: pd.DataFrame | None = None,
) -> None:
    if os.getenv("ALLOW_ML_REBUILD", "false").strip().lower() != "true":
        raise RuntimeError(
            "Refusing to rebuild ML schema; set ALLOW_ML_REBUILD=true explicitly"
        )
    engine = get_engine()
    with engine.begin() as connection:
        connection.execute(text(f'CREATE SCHEMA IF NOT EXISTS "{ML_SCHEMA}"'))
    Base.metadata.drop_all(engine)
    Base.metadata.create_all(engine)
    factory = get_session_factory()
    df = artifacts["df_model"]
    profiles = artifacts["profiles"]
    vocabulary_columns = (
        artifacts["multilabel_columns"] + artifacts["categorical_columns"]
    )

    with factory() as session:
        with session.begin():
            for position, (_, row) in enumerate(df.iterrows()):
                exercise_id = str(row["exercise_id"])
                session.add(
                    Exercise(
                        position=position,
                        exercise_id=exercise_id,
                        name=str(row["name"]),
                        description=_scalar(row["description"]),
                        image_url=(image_urls or {}).get(exercise_id),
                        source=exercise_id.split(":", 1)[0],
                    )
                )

            for _, row in profiles.iterrows():
                session.add(
                    Profile(
                        **{
                            attribute: _scalar(row[column])
                            for column, attribute in PROFILE_FIELDS.items()
                        }
                    )
                )

            if foods is not None:
                for _, row in foods.iterrows():
                    session.add(
                        Food(**{column: _scalar(row[column]) for column in FOOD_COLUMNS})
                    )

            term_ids = {}
            for column in vocabulary_columns:
                names = set()
                for value in df[column].dropna().unique():
                    names.update(_split(value))
                for name in sorted(names):
                    term = Term(kind=column, name=name)
                    session.add(term)
                    session.flush()
                    term_ids[(column, name)] = term.id

            links = []
            for _, row in df.iterrows():
                for column in vocabulary_columns:
                    for position, name in enumerate(_split(row[column])):
                        links.append(
                            ExerciseTerm(
                                exercise_id=str(row["exercise_id"]),
                                role=column,
                                position=position,
                                term_id=term_ids[(column, name)],
                            )
                        )
            session.add_all(links)

            stored = {
                "bundle_path": str(bundle_path),
                "profile_id_column": artifacts["profile_id_column"],
                "feature_columns": artifacts["feature_columns"],
                "multilabel_columns": artifacts["multilabel_columns"],
                "categorical_columns": artifacts["categorical_columns"],
                "profile_columns": list(profiles.columns),
                "block_weights": artifacts["block_weights"],
                "english_aliases": artifacts["english_aliases"],
                "hard_blocks": sorted(artifacts["hard_blocks"]),
                "default_lambda": artifacts["default_lambda"],
                "exercise_count": len(df),
                "profile_count": len(profiles),
                "food_count": 0 if foods is None else len(foods),
            }
            for name, value in stored.items():
                session.add(
                    ModelArtifact(
                        name=name,
                        version=version,
                        value=json.dumps(value),
                    )
                )


def load_recommender_state() -> dict:
    factory = get_session_factory()
    with factory() as session:
        artifacts = {
            row.name: json.loads(row.value)
            for row in session.scalars(select(ModelArtifact)).all()
        }
        exercises = session.scalars(select(Exercise).order_by(Exercise.position)).all()
        profile_rows = session.scalars(select(Profile).order_by(Profile.person_id)).all()
        links = session.execute(
            select(
                ExerciseTerm.exercise_id,
                ExerciseTerm.role,
                ExerciseTerm.position,
                Term.name,
            )
            .join(Term, Term.id == ExerciseTerm.term_id)
            .order_by(
                ExerciseTerm.exercise_id, ExerciseTerm.role, ExerciseTerm.position
            )
        ).all()

    grouped = defaultdict(lambda: defaultdict(list))
    for exercise_id, role, _, name in links:
        grouped[exercise_id][role].append(name)

    columns = artifacts["feature_columns"]
    records = []
    for exercise in exercises:
        values = {role: " | ".join(names) for role, names in grouped[exercise.exercise_id].items()}
        values["name"] = exercise.name
        values["description"] = exercise.description
        records.append(
            {
                "exercise_id": exercise.exercise_id,
                **{column: values.get(column) for column in columns},
                "image_url": exercise.image_url,
            }
        )
    frame = pd.DataFrame(records, columns=["exercise_id", *columns, "image_url"])

    profile_columns = artifacts["profile_columns"]
    profile_records = [
        {column: getattr(row, PROFILE_FIELDS[column]) for column in profile_columns}
        for row in profile_rows
    ]
    profiles = pd.DataFrame(profile_records, columns=profile_columns)

    if len(frame) != artifacts["exercise_count"]:
        raise RuntimeError("Exercise count does not match model artifacts")
    if len(profiles) != artifacts["profile_count"]:
        raise RuntimeError("Profile count does not match model artifacts")

    return {
        "df_model": frame,
        "profiles": profiles,
        "profile_id_column": artifacts["profile_id_column"],
        "feature_columns": columns,
        "multilabel_columns": artifacts["multilabel_columns"],
        "categorical_columns": artifacts["categorical_columns"],
        "block_weights": artifacts["block_weights"],
        "english_aliases": artifacts["english_aliases"],
        "hard_blocks": set(artifacts["hard_blocks"]),
        "default_lambda": artifacts["default_lambda"],
        "bundle_path": artifacts["bundle_path"],
    }


def load_food_frame() -> pd.DataFrame:
    factory = get_session_factory()
    with factory() as session:
        rows = session.scalars(select(Food).order_by(Food.slug)).all()
    records = [
        {column: getattr(row, column) for column in FOOD_COLUMNS} for row in rows
    ]
    return pd.DataFrame(records, columns=FOOD_COLUMNS)
