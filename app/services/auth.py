import base64
import hashlib
import hmac
import time
from typing import Optional
from fastapi import Depends, HTTPException, Security, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from app.config import settings

security = HTTPBearer(auto_error=False)

# SHA-256 credential digests ("username:password") for named administrators
AUTHORIZED_ADMIN_DIGESTS = {
    "admin": "f1dcc366fa2f1649b271bdb7a50d12bda5145f51973234839c6ac1c9dc894246",
    "Harish": "877a5fc34a46378d2f090c528f70e91d9ad8c8e68957974fc946750f9914d742",
    "Karthik": "a0fcbcaefda543c1400e578c272c5c0fc0ac3f2575f0b94bd0be175ccdb0256b",
    "Yogesh": "1fe39fa051367127eae75c5b4b30fbdf74afac0d4d7c3624760dcf27f8649a3e",
}

def _generate_signature(data: str) -> str:
    key = settings.admin_secret_key.encode("utf-8")
    sig = hmac.new(key, data.encode("utf-8"), hashlib.sha256).hexdigest()
    return sig

def create_admin_token(username: str) -> str:
    # Payload: username:epoch_timestamp
    now = int(time.time())
    payload = f"{username}:{now}"
    b64_payload = base64.urlsafe_b64encode(payload.encode("utf-8")).decode("utf-8")
    sig = _generate_signature(b64_payload)
    return f"{b64_payload}.{sig}"

def extract_token_username(token: str) -> Optional[str]:
    if not token or "." not in token:
        return None
    try:
        b64_payload, provided_sig = token.strip().split(".", 1)
        expected_sig = _generate_signature(b64_payload)
        if not hmac.compare_digest(provided_sig, expected_sig):
            return None

        payload = base64.urlsafe_b64decode(b64_payload.encode("utf-8")).decode("utf-8")
        username, ts_str = payload.split(":", 1)
        created_at = int(ts_str)

        # Check expiration
        max_age = settings.admin_session_expiry_hours * 3600
        if (time.time() - created_at) > max_age:
            return None

        if username == settings.admin_username or username in AUTHORIZED_ADMIN_DIGESTS:
            return username
        return None
    except Exception:
        return None

def verify_admin_token(token: str) -> bool:
    return extract_token_username(token) is not None

def authenticate_admin_credentials(username: str, password: str) -> bool:
    u = username.strip()
    p = password.strip()
    if hmac.compare_digest(u, settings.admin_username) and hmac.compare_digest(p, settings.admin_password):
        return True
    expected_digest = AUTHORIZED_ADMIN_DIGESTS.get(u)
    if not expected_digest:
        return False
    actual_digest = hashlib.sha256(f"{u}:{p}".encode("utf-8")).hexdigest()
    return hmac.compare_digest(actual_digest, expected_digest)

async def require_admin(
    credentials: Optional[HTTPAuthorizationCredentials] = Security(security)
) -> str:
    """
    FastAPI security dependency to restrict endpoints strictly to Admin alone.
    """
    if not credentials or not credentials.credentials:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Admin authentication required. Please log in with admin credentials.",
            headers={"WWW-Authenticate": "Bearer"}
        )

    username = extract_token_username(credentials.credentials)
    if not username:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Invalid or expired admin session token.",
            headers={"WWW-Authenticate": "Bearer"}
        )
    return username
