from functools import lru_cache
from typing import Optional

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, ConfigDict, Field

from src.recommendation import load_recommender


app = FastAPI(
    title="Coach Santé - Recommandation d'exercices",
    version="1.0.0",
)


class RecommendationRequest(BaseModel):

    model_config = ConfigDict(populate_by_name=True)

    request: str = Field(min_length=1, max_length=500)
    profile_id: Optional[int] = None
    top_n: int = Field(default=5, ge=1, le=20)
    lambda_: float = Field(
        default=0.7,
        ge=0.0,
        le=1.0,
        alias="lambda",
    )


class Recommendation(BaseModel):

    exercise_id: str
    name: str
    score: float
    matched: str


class RecommendationResponse(BaseModel):

    request: str
    profile_id: Optional[int]
    top_n: int
    count: int
    recommendations: list[Recommendation]


@lru_cache(maxsize=1)
def get_recommender():
    return load_recommender()


@app.get("/health")
def health():

    recommender = get_recommender()

    return {
        "status": "ok",
        "exercises": len(recommender.df_model),
        "profiles": len(recommender.profiles),
        "default_lambda": recommender.default_lambda,
    }


@app.post("/recommendations", response_model=RecommendationResponse)
def create_recommendations(payload: RecommendationRequest):

    recommender = get_recommender()

    try:
        results = recommender.recommend_for_user(
            payload.request,
            profile_id=payload.profile_id,
            top_n=payload.top_n,
            lambda_=payload.lambda_,
        )
    except ValueError as error:
        raise HTTPException(status_code=404, detail=str(error)) from error

    return {
        "request": payload.request,
        "profile_id": payload.profile_id,
        "top_n": payload.top_n,
        "count": len(results),
        "recommendations": results.to_dict(orient="records"),
    }
