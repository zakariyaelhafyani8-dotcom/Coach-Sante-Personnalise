"""Exercise Recommendation Service (FastAPI)."""

from __future__ import annotations

from contextlib import asynccontextmanager
from typing import Any, Optional

from fastapi import FastAPI, HTTPException, Query
from pydantic import BaseModel, ConfigDict, Field, field_validator

from services.common import (
    apply_exercise_exclusions,
    dataframe_to_records,
    load_exercise_metadata,
    load_exercise_recommender,
    register_error_handlers,
    resolve_profile,
)
from services.program_generator import (
    GENERATOR_VERSION,
    ProgramGenerateRequest,
    ProgramTemplate,
    generate_program,
)


class RecommendationRequest(BaseModel):
    """Input contract compatible with src/api.py and Spring Boot dynamic profiles."""

    model_config = ConfigDict(populate_by_name=True)

    request: str = Field(min_length=1, max_length=500)
    profile_id: Optional[int] = Field(default=None, ge=1)
    profile: Optional[dict[str, Any]] = Field(
        default=None,
        description="Optional dynamic user profile metrics from Spring Boot.",
    )
    top_n: int = Field(default=5, ge=1, le=20)
    lambda_: float = Field(default=0.7, ge=0.0, le=1.0, alias="lambda")
    excluded_equipment: list[str] = Field(default_factory=list)
    excluded_muscles: list[str] = Field(default_factory=list)

    @field_validator("request")
    @classmethod
    def validate_non_blank(cls, value: str) -> str:
        stripped = value.strip()
        if not stripped:
            raise ValueError("Recommendation request must not be blank")
        return stripped


class Recommendation(BaseModel):
    """Single recommended exercise item."""

    exercise_id: str
    name: str
    score: float
    matched: str
    description: Optional[str] = None
    image_url: Optional[str] = None


class RecommendationResponse(BaseModel):
    """Response payload for exercise recommendations."""

    request: str
    profile_id: Optional[int] = None
    top_n: int
    count: int
    recommendations: list[Recommendation]


def _load_resources(target_app: FastAPI) -> None:
    if not hasattr(target_app.state, "recommender") or target_app.state.recommender is None:
        target_app.state.recommender = load_exercise_recommender()
    if not hasattr(target_app.state, "metadata") or target_app.state.metadata is None:
        target_app.state.metadata = load_exercise_metadata()


@asynccontextmanager
async def lifespan(target_app: FastAPI):
    _load_resources(target_app)
    yield


app = FastAPI(
    title="Coach Santé - Exercise Recommendation Service",
    description="Content-based + MMR exercise recommendation service using pre-trained bundle artifacts.",
    version="1.0.0",
    lifespan=lifespan,
)
register_error_handlers(app)


def get_recommender():
    _load_resources(app)
    return app.state.recommender


@app.get("/health", tags=["Health"])
def health():
    """Verify recommender bundle, exercises, and profiles are loaded."""
    recommender = get_recommender()
    return {
        "status": "ok",
        "service": "exercise-recommendation",
        "exercises": len(recommender.df_model),
        "profiles": len(recommender.profiles),
        "default_lambda": recommender.default_lambda,
        "program_generator_version": GENERATOR_VERSION,
    }


@app.get("/exercises", tags=["Exercises"])
def list_exercises(
    limit: int = Query(default=20, ge=1, le=200),
    offset: int = Query(default=0, ge=0),
    muscle: Optional[str] = Query(default=None),
    equipment: Optional[str] = Query(default=None),
    search: Optional[str] = Query(default=None),
):
    """List exercises from the ML catalog with pagination and optional filters."""
    recommender = get_recommender()
    metadata = app.state.metadata
    frame = recommender.df_model

    if muscle:
        token = recommender.normalize_text(muscle)
        primary = frame["primary_muscles"].fillna("").astype(str).apply(recommender.normalize_text)
        secondary = frame["secondary_muscles"].fillna("").astype(str).apply(recommender.normalize_text)
        frame = frame[primary.str.contains(token, regex=False) | secondary.str.contains(token, regex=False)]
    if equipment:
        token = recommender.normalize_text(equipment)
        equip = frame["equipment"].fillna("").astype(str).apply(recommender.normalize_text)
        frame = frame[equip.str.contains(token, regex=False)]
    if search:
        token = recommender.normalize_text(search)
        names = frame["name"].fillna("").astype(str).apply(recommender.normalize_text)
        frame = frame[names.str.contains(token, regex=False)]

    total = len(frame)
    sliced = frame.iloc[offset : offset + limit].copy()
    items = dataframe_to_records(sliced)
    for item in items:
        meta = metadata.get(item["exercise_id"], {})
        if not item.get("description"):
            item["description"] = meta.get("description")
        if not item.get("image_url"):
            item["image_url"] = meta.get("image_url")
    return {
        "total": total,
        "limit": limit,
        "offset": offset,
        "items": items,
    }


@app.post("/recommendations", response_model=RecommendationResponse, tags=["Recommendations"])
def create_recommendations(payload: RecommendationRequest):
    """Recommend exercises from a canonical request string and optional profile/exclusions."""
    recommender = get_recommender()
    metadata = app.state.metadata

    try:
        profile = resolve_profile(
            recommender.profiles,
            payload.profile_id,
            payload.profile,
            id_column=recommender.profile_id_column,
        )
    except KeyError as exc:
        raise HTTPException(status_code=404, detail=str(exc).strip("'\"")) from exc

    has_exclusions = bool(payload.excluded_equipment or payload.excluded_muscles)
    fetch_n = min(len(recommender.df_model), payload.top_n * 3) if has_exclusions else payload.top_n

    results = recommender.recommend(
        payload.request,
        profile=profile,
        top_n=fetch_n,
        lambda_=payload.lambda_,
    )
    if has_exclusions:
        results = apply_exercise_exclusions(
            recommender,
            results,
            excluded_equipment=payload.excluded_equipment,
            excluded_muscles=payload.excluded_muscles,
        ).head(payload.top_n).reset_index(drop=True)

    records = dataframe_to_records(results)
    df_lookup = recommender.df_model.set_index("exercise_id")
    for item in records:
        ex_id = item["exercise_id"]
        meta = metadata.get(ex_id, {})
        row_desc = df_lookup.loc[ex_id, "description"] if "description" in df_lookup.columns else None
        row_img = df_lookup.loc[ex_id, "image_url"] if "image_url" in df_lookup.columns else None
        item["description"] = (
            str(row_desc) if row_desc is not None and str(row_desc) != "nan" else meta.get("description")
        )
        item["image_url"] = (
            str(row_img) if row_img is not None and str(row_img) != "nan" else meta.get("image_url")
        )

    return {
        "request": payload.request,
        "profile_id": payload.profile_id,
        "top_n": payload.top_n,
        "count": len(records),
        "recommendations": records,
    }


@app.post("/programs/generate", response_model=ProgramTemplate, tags=["Programs"])
def generate_workout_program(payload: ProgramGenerateRequest):
    """Assemble a structured multi-day program from the existing recommender.

    The generator is deterministic (seeded) and never writes to any database.
    """
    recommender = get_recommender()
    metadata = app.state.metadata

    try:
        profile = resolve_profile(
            recommender.profiles,
            payload.profile_id,
            payload.profile,
            id_column=recommender.profile_id_column,
        )
    except KeyError as exc:
        raise HTTPException(status_code=404, detail=str(exc).strip("'\"")) from exc

    return generate_program(payload, recommender, metadata, profile)
