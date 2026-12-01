"""English text preprocessing for workout requests.

The cleaner is deliberately conservative: stop words, negators, units and
quantities are kept because they change the meaning of a request.
"""

from __future__ import annotations

import re
import unicodedata


CONTRACTIONS = {
    "don't": "do not",
    "doesn't": "does not",
    "didn't": "did not",
    "isn't": "is not",
    "aren't": "are not",
    "can't": "cannot",
    "won't": "will not",
    "i'm": "i am",
    "i've": "i have",
    "i'd": "i would",
    "you're": "you are",
    "let's": "let us",
    "wouldn't": "would not",
    "couldn't": "could not",
}

SPELLING = {
    "dumb bell": "dumbbell",
    "dumb bells": "dumbbells",
    "push up": "push up",
    "push ups": "push ups",
    "work out": "workout",
    "work outs": "workouts",
    "tri ceps": "triceps",
    "bi ceps": "biceps",
    "programme": "program",
    "w/o": "without",
}

UNITS = {
    "mins": "minutes",
    "min": "minutes",
    "hrs": "hours",
    "hr": "hour",
    "hour": "hour",
    "hours": "hours",
}

NEGATORS = {
    "no", "not", "without", "never", "avoid", "skip", "exclude",
    "cannot", "dont", "neither", "nor",
}

TOKEN_PATTERN = re.compile(r"[a-z0-9]+")


class TextPreprocessor:
    """Normalize text while preserving negation, quantities and units."""

    def __init__(self) -> None:
        self.contractions = dict(CONTRACTIONS)
        self.spelling = dict(SPELLING)
        self.units = dict(UNITS)

    def clean(self, text: str) -> str:
        """Fold accents, expand contractions, normalize spelling and units."""

        value = unicodedata.normalize("NFKD", str(text).lower())
        value = "".join(
            char for char in value if not unicodedata.combining(char)
        )
        value = (
            value.replace("\u2019", "'")
            .replace("\u2018", "'")
            .replace("\u2013", " ")
            .replace("\u2014", " ")
            .replace("-", " ")
        )

        value = re.sub(r"\s+", " ", value).strip()
        for source, target in self.contractions.items():
            value = re.sub(rf"\b{re.escape(source)}\b", target, value)
        for source, target in self.spelling.items():
            value = re.sub(rf"\b{re.escape(source)}\b", target, value)

        value = re.sub(
            r"\b(\d+)\s*mins?\b",
            lambda match: f"{match.group(1)} minutes",
            value,
        )
        value = re.sub(
            r"\b(\d+)\s*(?:hrs?|hours?)\b",
            lambda match: f"{int(match.group(1)) * 60} minutes",
            value,
        )
        value = re.sub(r"\bhalf an hour\b", "30 minutes", value)
        value = re.sub(r"\b(an|a)\s+hour\b", "60 minutes", value)
        return re.sub(r"\s+", " ", value).strip()

    def tokenize(self, text: str) -> list[str]:
        """Return lowercase alphanumeric tokens from cleaned text."""

        return TOKEN_PATTERN.findall(self.clean(text))

    def normalize(self, text: str) -> str:
        """Return the canonical token string used by the classifier."""

        return " ".join(self.tokenize(text))

    def negation_mask(self, text: str, window: int = 4) -> list[bool]:
        """Flag tokens inside the scope of a negator.

        Scope is a fixed forward window because the cleaned text has no sentence
        punctuation; this keeps exclusions such as 'without a barbell' explicit.
        """

        tokens = self.tokenize(text)
        flags = [False] * len(tokens)
        for index, token in enumerate(tokens):
            if token in NEGATORS:
                for position in range(index + 1, min(index + 1 + window, len(tokens))):
                    flags[position] = True
        return flags

    def has_negation(self, text: str) -> bool:
        return any(token in NEGATORS for token in self.tokenize(text))


preprocessor = TextPreprocessor()
