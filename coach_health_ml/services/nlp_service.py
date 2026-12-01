"""NLP Service (FastAPI) — parses English fitness requests into structured JSON."""

from __future__ import annotations

from contextlib import asynccontextmanager

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field, ValidationError, field_validator

from nlp_request_model.src.json_builder import RequestBuilder
from nlp_request_model.src.schemas import INTENTS, LOCATIONS, ParsedRequest
from nlp_request_model.src.vocabulary import load_vocabulary
from services.common import register_error_handlers, suppress_sklearn_pickle_warnings


class ParseRequest(BaseModel):
    """Input payload for natural-language fitness request parsing (English)."""

    text: str = Field(
        min_length=1,
        max_length=500,
        description="Free-text fitness request in English.",
        examples=["I want a 45 minute beginner dumbbell workout for chest and triceps"],
    )

    @field_validator("text")
    @classmethod
    def validate_non_blank(cls, value: str) -> str:
        stripped = value.strip()
        if not stripped:
            raise ValueError("Request text must not be blank")
        return stripped


def _load_resources(target_app: FastAPI) -> None:
    suppress_sklearn_pickle_warnings()
    if not hasattr(target_app.state, "builder") or target_app.state.builder is None:
        target_app.state.builder = RequestBuilder()
    if not hasattr(target_app.state, "vocabulary") or target_app.state.vocabulary is None:
        target_app.state.vocabulary = load_vocabulary()


@asynccontextmanager
async def lifespan(target_app: FastAPI):
    _load_resources(target_app)
    yield


app = FastAPI(
    title="Coach Santé - NLP Service",
    description="English NLP service: intent classification, spaCy/rule entity extraction, normalization, and ParsedRequest JSON output.",
    version="1.0.0",
    lifespan=lifespan,
)
register_error_handlers(app)


def get_builder() -> RequestBuilder:
    _load_resources(app)
    return app.state.builder


@app.get("/health", tags=["Health"])
def health():
    """Verify NLP models (intent classifier & spaCy NER) and vocabulary are loaded."""
    builder = get_builder()
    vocab = app.state.vocabulary
    return {
        "status": "ok",
        "service": "nlp",
        "intent_model": "loaded" if builder.classifier is not None else "missing",
        "ner_model": "loaded" if builder.extractor is not None else "missing",
        "intents": list(INTENTS),
        "vocabulary_columns": list(vocab.columns),
    }


@app.get("/nlp/vocabulary", tags=["NLP"])
def get_vocabulary():
    """Return controlled vocabularies derived from the exercise recommender bundle."""
    _load_resources(app)
    vocab = app.state.vocabulary
    return {
        "intents": list(INTENTS),
        "locations": list(LOCATIONS),
        "multilabel": {k: list(v) for k, v in vocab.multilabel.items()},
        "categorical": {k: list(v) for k, v in vocab.categorical.items()},
    }


@app.post("/nlp/parse", response_model=ParsedRequest, tags=["NLP"])
def parse_request(payload: ParseRequest):
    """Parse an English fitness request into a validated ParsedRequest JSON contract."""
    builder = get_builder()
    try:
        return builder.parse(payload.text)
    except ValidationError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
