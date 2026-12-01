"""FastAPI endpoints for the NLP request parser."""

from __future__ import annotations

import json
from functools import lru_cache
from pathlib import Path

from fastapi import FastAPI, HTTPException, Query
from fastapi.responses import FileResponse
from pydantic import BaseModel, ConfigDict, Field

from src.json_builder import RequestBuilder
from src.recommender_adapter import (
    analyze_lifestyle,
    get_lifestyle_analyzer,
    get_nutrition_recommender,
    get_recommender,
    infer_nutrition_goal,
    recommend,
    recommend_foods,
)
from src.schemas import ParsedRequest


app = FastAPI(
    title="Coach Santé - NLP Request Understanding",
    version="1.0.0",
)

UI_PATH = Path(__file__).parent / "static" / "index.html"
NUTRITION_UI_PATH = Path(__file__).parent / "static" / "nutrition.html"
LIFESTYLE_UI_PATH = Path(__file__).parent / "static" / "lifestyle.html"


class ParseRequest(BaseModel):
    text: str = Field(min_length=1, max_length=500)


class RecommendRequest(ParseRequest):
    model_config = ConfigDict(populate_by_name=True)

    top_n: int = Field(default=5, ge=1, le=20)
    lambda_: float | None = Field(default=None, ge=0.0, le=1.0, alias="lambda")
    profile_id: int | None = Field(default=None, ge=1)


class RecommendResponse(BaseModel):
    parsed: ParsedRequest
    profile_id: int | None = None
    count: int
    recommendations: list[dict]


class NutritionRequest(BaseModel):
    profile_id: int | None = Field(default=None, ge=1)
    goal: str | None = Field(
        default=None, pattern="^(weight_loss|maintenance|muscle_gain)$"
    )
    diet: str | None = Field(
        default=None, pattern="^(none|vegetarian|vegan|halal|gluten_free)$"
    )
    top_n: int = Field(default=5, ge=1, le=20)
    excluded_categories: list[str] = Field(default_factory=list)


class NutritionResponse(BaseModel):
    profile_id: int | None
    goal: str
    inferred: bool
    count: int
    items: list[dict]


class LifestyleRequest(BaseModel):
    profile_id: int | None = Field(default=None, ge=1)
    age: int | None = Field(default=None, ge=10, le=100)
    sleep_duration: float | None = Field(default=None, ge=0, le=24)
    quality_of_sleep: int | None = Field(default=None, ge=0, le=10)
    physical_activity_level: int | None = Field(default=None, ge=0, le=100)
    stress_level: int | None = Field(default=None, ge=0, le=10)
    heart_rate: int | None = Field(default=None, ge=30, le=220)
    daily_steps: int | None = Field(default=None, ge=0, le=100000)


class LifestyleResponse(BaseModel):
    profile_id: int | None
    cluster: int
    label: str
    fit: float
    distance: float
    traits: list[str]
    values: dict
    cluster_summary: dict
    strengths: list[str]
    risks: list[str]
    advice: list[str]
    neighbors: list[dict]


@lru_cache(maxsize=1)
def get_builder() -> RequestBuilder:
    return RequestBuilder()


@lru_cache(maxsize=1)
def get_profile_ids() -> set[int]:
    recommender = get_recommender()
    column = recommender.profile_id_column
    return {int(value) for value in recommender.profiles[column]}


@app.get("/", include_in_schema=False)
def ui():
    return FileResponse(UI_PATH)


@app.get("/nutrition", include_in_schema=False)
def nutrition_ui():
    return FileResponse(NUTRITION_UI_PATH)


@app.get("/lifestyle", include_in_schema=False)
def lifestyle_ui():
    return FileResponse(LIFESTYLE_UI_PATH)


@app.get("/profiles")
def profiles():
    recommender = get_recommender()
    column = recommender.profile_id_column
    result = []
    for _, row in recommender.profiles.iterrows():
        hints, excluded = recommender.profile_hints(row.to_dict())
        result.append({
            "id": int(row[column]),
            "hints": hints,
            "excluded": sorted(excluded),
        })
    return result


@app.get("/exercises")
def exercises(
    limit: int = Query(default=20, ge=1, le=200),
    offset: int = Query(default=0, ge=0),
):
    recommender = get_recommender()
    rows = recommender.df_model.iloc[offset:offset + limit]
    return {
        "total": len(recommender.df_model),
        "items": json.loads(rows.to_json(orient="records")),
    }


@app.get("/health")
def health():
    recommender = get_recommender()
    return {
        "status": "ok",
        "exercises": len(recommender.df_model),
        "foods": len(get_nutrition_recommender().foods),
        "lifestyle_clusters": len(get_lifestyle_analyzer().sizes),
        "intent_model": "loaded",
        "ner_model": "loaded",
    }


@app.post("/nlp/parse", response_model=ParsedRequest)
def parse_request(payload: ParseRequest):
    return get_builder().parse(payload.text)


@app.post("/nlp/recommend", response_model=RecommendResponse)
def parse_and_recommend(payload: RecommendRequest):
    if payload.profile_id is not None and payload.profile_id not in get_profile_ids():
        raise HTTPException(
            status_code=404, detail=f"Unknown profile_id: {payload.profile_id}"
        )
    parsed = get_builder().parse(payload.text)
    results = recommend(
        parsed,
        top_n=payload.top_n,
        lambda_=payload.lambda_,
        apply_post_filter=True,
        profile_id=payload.profile_id,
    )
    return {
        "parsed": parsed,
        "profile_id": payload.profile_id,
        "count": len(results),
        "recommendations": json.loads(results.to_json(orient="records")),
    }


@app.post("/nutrition/recommend", response_model=NutritionResponse)
def nutrition_recommend(payload: NutritionRequest):
    if payload.profile_id is not None and payload.profile_id not in get_profile_ids():
        raise HTTPException(
            status_code=404, detail=f"Unknown profile_id: {payload.profile_id}"
        )
    try:
        results, profile = recommend_foods(
            profile_id=payload.profile_id,
            goal=payload.goal,
            diet=payload.diet,
            top_n=payload.top_n,
            excluded_categories=payload.excluded_categories,
        )
    except ValueError as error:
        raise HTTPException(status_code=400, detail=str(error)) from error
    resolved_goal = payload.goal or infer_nutrition_goal(profile)
    return {
        "profile_id": payload.profile_id,
        "goal": resolved_goal,
        "inferred": payload.goal is None,
        "count": len(results),
        "items": json.loads(results.to_json(orient="records")),
    }


@app.post("/lifestyle/analyze", response_model=LifestyleResponse)
def lifestyle_analyze(payload: LifestyleRequest):
    overrides = {
        key: value
        for key, value in payload.model_dump(exclude={"profile_id"}).items()
        if value is not None
    }
    if payload.profile_id is None and not overrides:
        raise HTTPException(
            status_code=422,
            detail="Provide profile_id or at least one lifestyle field",
        )
    if payload.profile_id is not None and payload.profile_id not in get_profile_ids():
        raise HTTPException(
            status_code=404, detail=f"Unknown profile_id: {payload.profile_id}"
        )
    return analyze_lifestyle(profile_id=payload.profile_id, overrides=overrides)
