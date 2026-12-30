"""Security utilities: constant-time API key verification and rate limiting."""

from __future__ import annotations

import hmac
import time
from collections import defaultdict, deque


def verify_api_key(expected_key: str, provided_key: str | None) -> bool:
    """Return True when auth is disabled (empty expected_key) or keys match safely."""
    if not expected_key:
        return True
    if not provided_key:
        return False
    return hmac.compare_digest(expected_key, provided_key)


class SlidingWindowRateLimiter:
    """Simple in-memory per-client sliding-window rate limiter."""

    def __init__(self, max_requests: int = 60, window_seconds: float = 60.0) -> None:
        self.max_requests = max_requests
        self.window_seconds = window_seconds
        self._hits: dict[str, deque[float]] = defaultdict(deque)

    def allow(self, client_id: str, now: float | None = None) -> bool:
        ts = time.monotonic() if now is None else now
        cutoff = ts - self.window_seconds
        bucket = self._hits[client_id]
        while bucket and bucket[0] < cutoff:
            bucket.popleft()
        if len(bucket) >= self.max_requests:
            return False
        bucket.append(ts)
        return True
