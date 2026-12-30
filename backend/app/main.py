"""Optional FastAPI backend for Manglish Voice (Phase 9).

Privacy guarantee:
- Never logs user input text, recognized speech, or API keys.
- Provider credentials live exclusively in server environment variables.
"""

from __future__ import annotations

import os

from fastapi import FastAPI, Header, HTTPException, Request, status

from .schemas import ConvertRequest, ConvertResponse, HealthResponse
from .security import SlidingWindowRateLimiter, verify_api_key
from .transliteration import correct_manglish_conservatively, transliterate_malayalam

app = FastAPI(
    title="Manglish Voice API",
    version="1.0.0",
    docs_url="/docs",
    redoc_url=None,
)

rate_limiter = SlidingWindowRateLimiter(
    max_requests=int(os.getenv("RATE_LIMIT_PER_MINUTE", "60")),
    window_seconds=60.0,
)


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    return HealthResponse()


@app.post("/v1/manglish/convert", response_model=ConvertResponse)
def convert(
    payload: ConvertRequest,
    request: Request,
    x_api_key: str | None = Header(default=None, alias="X-API-Key"),
) -> ConvertResponse:
    expected_key = os.getenv("MANGLISH_API_KEY", "").strip()
    if not verify_api_key(expected_key, x_api_key):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or missing API key",
        )

    client_id = request.client.host if request.client else "unknown"
    if not rate_limiter.allow(client_id):
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail="Rate limit exceeded",
        )

    raw_manglish = transliterate_malayalam(payload.text)
    if payload.correct:
        final_manglish, corrected = correct_manglish_conservatively(raw_manglish)
    else:
        final_manglish, corrected = raw_manglish, False

    return ConvertResponse(
        raw_manglish=raw_manglish,
        manglish=final_manglish,
        corrected=corrected,
    )
