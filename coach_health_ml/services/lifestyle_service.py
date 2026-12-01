"""Lifestyle Analysis Service (FastAPI) — K-Means clustering on sleep, stress, and activity."""

from __future__ import annotations

from contextlib import asynccontextmanager
from typing import Any, Optional

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from services.common import (
    load_profiles_frame,
    register_error_handlers,
    suppress_sklearn_pickle_warnings,
)
from src.lifestyle_analysis import LifestyleAnalyzer


class LifestyleRequest(BaseModel):
    """Input payload for K-Means lifestyle clustering analysis."""

    profile_id: Optional[int] = Field(default=None, ge=1)
    age: Optional[int] = Field(default=None, ge=10, le=100)
    sleep_duration: Optional[float] = Field(default=None, ge=0, le=24)
    quality_of_sleep: Optional[int] = Field(default=None, ge=0, le=10)
    physical_activity_level: Optional[int] = Field(default=None, ge=0, le=100)
    stress_level: Optional[int] = Field(default=None, ge=0, le=10)
    heart_rate: Optional[int] = Field(default=None, ge=30, le=220)
    daily_steps: Optional[int] = Field(default=None, ge=0, le=100000)


class LifestyleResponse(BaseModel):
    """Response payload for lifestyle clustering analysis."""

    profile_id: Optional[int] = None
    cluster: int
    label: str
    fit: float
    distance: float
    traits: list[str]
    values: dict[str, Any]
    cluster_summary: dict[str, Any]
    strengths: list[str]
    risks: list[str]
    advice: list[str]
    neighbors: list[dict[str, Any]]


def _load_resources(target_app: FastAPI) -> None:
    suppress_sklearn_pickle_warnings()
    if not hasattr(target_app.state, "analyzer") or target_app.state.analyzer is None:
        profiles = load_profiles_frame()
        target_app.state.analyzer = LifestyleAnalyzer(profiles=profiles)


@asynccontextmanager
async def lifespan(target_app: FastAPI):
    _load_resources(target_app)
    yield


app = FastAPI(
    title="Coach Santé - Lifestyle Analysis Service",
    description="K-Means clustering service analyzing sleep, physical activity, stress, heart rate, and steps.",
    version="1.0.0",
    lifespan=lifespan,
)
register_error_handlers(app)


def get_lifestyle_analyzer() -> LifestyleAnalyzer:
    _load_resources(app)
    return app.state.analyzer


@app.get("/health", tags=["Health"])
def health():
    """Verify K-Means model, scaler, imputer, and reference profiles are loaded."""
    analyzer = get_lifestyle_analyzer()
    return {
        "status": "ok",
        "service": "lifestyle-analysis",
        "lifestyle_clusters": len(analyzer.sizes),
        "profiles": len(analyzer.profiles),
        "features": list(analyzer.features),
    }


@app.post("/lifestyle/analyze", response_model=LifestyleResponse, tags=["Lifestyle"])
def analyze_lifestyle(payload: LifestyleRequest):
    """Analyze lifestyle metrics using the pre-trained K-Means model."""
    analyzer = get_lifestyle_analyzer()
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

    profile = None
    if payload.profile_id is not None:
        rows = analyzer.profiles[analyzer.profiles["Person ID"] == payload.profile_id]
        if rows.empty:
            raise HTTPException(
                status_code=404,
                detail=f"Unknown profile_id: {payload.profile_id}",
            )
        profile = rows.iloc[0].to_dict()

    return analyzer.analyze(
        profile=profile,
        overrides=overrides,
        profile_id=payload.profile_id,
    )
