"""Generate RS256 JWT keypair if missing.

Run on container startup. Keys are persisted in a Docker volume.
"""
from __future__ import annotations

import os
from pathlib import Path

from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import rsa

from app.core.config import settings


def main() -> None:
    priv_path = Path(settings.JWT_PRIVATE_KEY_PATH)
    pub_path = Path(settings.JWT_PUBLIC_KEY_PATH)
    priv_path.parent.mkdir(parents=True, exist_ok=True)

    if priv_path.exists() and pub_path.exists():
        return

    key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    priv_pem = key.private_bytes(
        encoding=serialization.Encoding.PEM,
        format=serialization.PrivateFormat.PKCS8,
        encryption_algorithm=serialization.NoEncryption(),
    )
    pub_pem = key.public_key().public_bytes(
        encoding=serialization.Encoding.PEM,
        format=serialization.PublicFormat.SubjectPublicKeyInfo,
    )

    priv_path.write_bytes(priv_pem)
    pub_path.write_bytes(pub_pem)
    os.chmod(priv_path, 0o600)
    print(f"[gen_keys] wrote {priv_path} and {pub_path}")


if __name__ == "__main__":
    main()
