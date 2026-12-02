"""Nutrition Recommendation Service (FastAPI)."""

from __future__ import annotations

import os
from contextlib import asynccontextmanager
from typing import Any, Optional

from fastapi import FastAPI, HTTPException, Query
from pydantic import BaseModel, Field

from services.common import (
    dataframe_to_records,
    load_profiles_frame,
    register_error_handlers,
    resolve_profile,
)
from src.nutrition_recommender import (
    DIET_KEYWORDS,
    GOAL_TARGETS,
    NutritionRecommender,
    infer_goal,
)
from services.nutrition_plan_generator import (
    PLAN_GENERATOR_VERSION,
    NutritionPlanGenerateRequest,
    generate_nutrition_plan,
)


class NutritionRequest(BaseModel):
    """Input payload for personalized food recommendations."""

    profile_id: Optional[int] = Field(default=None, ge=1)
    profile: Optional[dict[str, Any]] = Field(
        default=None,
        description="Optional dynamic user profile metrics from Spring Boot.",
    )
    goal: Optional[str] = Field(
        default=None, pattern="^(weight_loss|maintenance|muscle_gain)$"
    )
    diet: Optional[str] = Field(
        default=None, pattern="^(none|vegetarian|vegan|halal|gluten_free)$"
    )
    top_n: int = Field(default=5, ge=1, le=20)
    excluded_categories: list[str] = Field(default_factory=list)


class NutritionResponse(BaseModel):
    """Response payload for food recommendations."""

    profile_id: Optional[int] = None
    goal: str
    inferred: bool
    count: int
    items: list[dict[str, Any]]


def _load_resources(target_app: FastAPI) -> None:
    if not hasattr(target_app.state, "nutrition") or target_app.state.nutrition is None:
        foods = None
        if os.getenv("DATABASE_URL"):
            from src.database import load_food_frame

            frame = load_food_frame()
            if not frame.empty:
                foods = frame
        target_app.state.nutrition = NutritionRecommender(foods=foods)
    if not hasattr(target_app.state, "profiles") or target_app.state.profiles is None:
        target_app.state.profiles = load_profiles_frame()


@asynccontextmanager
async def lifespan(target_app: FastAPI):
    _load_resources(target_app)
    yield


app = FastAPI(
    title="Coach Santé - Nutrition Recommendation Service",
    description="Profile-driven food recommendation service using weighted nutritional targets.",
    version="1.0.0",
    lifespan=lifespan,
)
register_error_handlers(app)


def get_nutrition_recommender() -> NutritionRecommender:
    _load_resources(app)
    return app.state.nutrition


@app.get("/health", tags=["Health"])
def health():
    """Verify food catalog and scaler are loaded."""
    recommender = get_nutrition_recommender()
    return {
        "status": "ok",
        "service": "nutrition-recommendation",
        "foods": len(recommender.foods),
        "goals": sorted(GOAL_TARGETS.keys()),
        "diets": ["none", *sorted(DIET_KEYWORDS.keys())],
        "plan_generator_version": PLAN_GENERATOR_VERSION,
    }


@app.get("/foods", tags=["Foods"])
def list_foods(
    limit: int = Query(default=20, ge=1, le=200),
    offset: int = Query(default=0, ge=0),
    category: Optional[str] = Query(default=None),
    search: Optional[str] = Query(default=None),
):
    """List foods from the nutrition catalog with optional category/search filtering."""
    recommender = get_nutrition_recommender()
    frame = recommender.foods
    if category:
        frame = frame[frame["category"].astype(str).str.lower() == category.strip().lower()]
    if search:
        frame = frame[frame["name"].astype(str).str.lower().str.contains(search.strip().lower(), regex=False)]
    total = len(frame)
    sliced = frame.iloc[offset : offset + limit]
    return {
        "total": total,
        "limit": limit,
        "offset": offset,
        "items": dataframe_to_records(sliced),
    }


@app.post("/nutrition/recommend", response_model=NutritionResponse, tags=["Nutrition"])
def recommend_nutrition(payload: NutritionRequest):
    """Recommend foods tailored to user profile, goal, and dietary restrictions."""
    recommender = get_nutrition_recommender()
    try:
        profile = resolve_profile(
            app.state.profiles,
            payload.profile_id,
            payload.profile,
        )
    except KeyError as exc:
        raise HTTPException(status_code=404, detail=str(exc).strip("'\"")) from exc

    try:
        results = recommender.recommend(
            profile=profile,
            goal=payload.goal,
            diet=payload.diet,
            top_n=payload.top_n,
            excluded_categories=payload.excluded_categories,
        )
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc

    resolved_goal = payload.goal or infer_goal(profile)
    return {
        "profile_id": payload.profile_id,
        "goal": resolved_goal,
        "inferred": payload.goal is None,
        "count": len(results),
        "items": dataframe_to_records(results),
    }


@app.post("/nutrition/plans/generate", tags=["Nutrition"])
def generate_nutrition_plan_endpoint(payload: NutritionPlanGenerateRequest):
    """Generate a personalized 1-day or 1-week meal plan using NutritionRecommender."""
    recommender = get_nutrition_recommender()
    try:
        profile = resolve_profile(
            app.state.profiles,
            payload.profile_id,
            payload.profile,
        )
    except KeyError as exc:
        raise HTTPException(status_code=404, detail=str(exc).strip("'\"")) from exc

    try:
        return generate_nutrition_plan(recommender, payload, profile=profile)
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc)) from exc
