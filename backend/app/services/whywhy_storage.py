"""Local filesystem storage for Why-Why photo uploads.

Files are stored under ``settings.WHYWHY_UPLOAD_DIR`` in per-scope subfolders
(``report`` / ``node`` / ``task``). Only image uploads are accepted; the stored
filename is a random token to avoid collisions and path traversal.
"""

from __future__ import annotations

import base64
import binascii
import mimetypes
import secrets
from pathlib import Path

from fastapi import HTTPException

from app.core.config import settings

_SCOPES = {"report", "node", "task"}
_ALLOWED_CONTENT_TYPES = {"image/png", "image/jpeg", "image/gif", "image/webp"}
_EXT_BY_TYPE = {
    "image/png": ".png",
    "image/jpeg": ".jpg",
    "image/gif": ".gif",
    "image/webp": ".webp",
}
_MAX_BYTES = 8 * 1024 * 1024  # 8 MB


def _scope_dir(scope: str) -> Path:
    if scope not in _SCOPES:
        raise HTTPException(status_code=400, detail="Invalid photo scope")
    d = Path(settings.WHYWHY_UPLOAD_DIR) / scope
    d.mkdir(parents=True, exist_ok=True)
    return d


def save_base64_image(scope: str, data_base64: str, content_type: str | None) -> str:
    """Decode a base64 image, validate it, store it, and return the stored filename."""
    raw = (data_base64 or "").strip()
    if "," in raw and raw[:5].lower() == "data:":
        raw = raw.split(",", 1)[1]
    try:
        blob = base64.b64decode(raw, validate=True)
    except (binascii.Error, ValueError) as exc:
        raise HTTPException(status_code=400, detail="Invalid image data") from exc
    if not blob:
        raise HTTPException(status_code=400, detail="Empty image")
    if len(blob) > _MAX_BYTES:
        raise HTTPException(status_code=400, detail="Image exceeds 8MB limit")
    ct = (content_type or "").split(";")[0].strip().lower() or "image/png"
    if ct not in _ALLOWED_CONTENT_TYPES:
        raise HTTPException(status_code=400, detail="Only PNG/JPEG/GIF/WebP images are allowed")
    ext = _EXT_BY_TYPE.get(ct, ".bin")
    name = f"{secrets.token_hex(16)}{ext}"
    (_scope_dir(scope) / name).write_bytes(blob)
    return name


def read_bytes(scope: str, stored_filename: str) -> tuple[bytes, str]:
    safe = Path(stored_filename).name  # strip any path components
    path = _scope_dir(scope) / safe
    if not path.is_file():
        raise FileNotFoundError(stored_filename)
    ct = mimetypes.guess_type(safe)[0] or "application/octet-stream"
    return path.read_bytes(), ct


def delete_file(scope: str, stored_filename: str) -> None:
    try:
        safe = Path(stored_filename).name
        (_scope_dir(scope) / safe).unlink(missing_ok=True)
    except OSError:
        pass
