"""Versioned API schemas for the optional Manglish Voice FastAPI backend."""

from __future__ import annotations

from pydantic import BaseModel, Field, field_validator


class HealthResponse(BaseModel):
    status: str = "ok"
    service: str = "manglish-voice-api"
    version: str = "1.0.0"


class ConvertRequest(BaseModel):
    text: str = Field(..., min_length=1, max_length=1000, description="Malayalam or mixed input text")
    correct: bool = Field(default=False, description="Apply optional conservative Manglish correction")

    @field_validator("text")
    @classmethod
    def text_must_not_be_blank(cls, value: str) -> str:
        cleaned = value.strip()
        if not cleaned:
            raise ValueError("text must not be blank")
        return cleaned


class ConvertResponse(BaseModel):
    raw_manglish: str
    manglish: str
    corrected: bool
    api_version: str = "v1"
