"""Fail-closed adapter for the pinned Google-maintained Android Key Attestation verifier."""
from __future__ import annotations
import base64
import hmac
import json
import os
import shutil
import subprocess
from typing import Any
from app.config import Settings

class AndroidAttestationRejected(Exception):
    """The supplied device attestation did not satisfy the server trust policy."""

class AndroidAttestationUnavailable(Exception):
    """The trusted verifier or its revocation source could not be used safely."""

def _verifier_child_environment(java_bin: str) -> dict[str, str]:
    """Expose only runtime variables required by Java; never inherit API secrets."""
    env = {
        "PATH": os.path.dirname(java_bin) or os.defpath,
        "HOME": "/tmp",
        "TMPDIR": "/tmp",
        "LANG": "C.UTF-8",
        "LC_ALL": "C.UTF-8",
    }
    java_home = os.environ.get("JAVA_HOME")
    if java_home:
        env["JAVA_HOME"] = java_home
    return env


def verify_android_key_attestation(*, certificate_chain_b64: list[str], challenge_b64: str,
                                   public_key_spki_b64: str, settings: Settings) -> str:
    if not settings.android_key_attestation_ready:
        raise AndroidAttestationUnavailable("The release app identity is not provisioned.")
    if not certificate_chain_b64 or len(certificate_chain_b64) > 8:
        raise AndroidAttestationRejected("The attestation certificate chain is invalid.")
    if any(not value or len(value) > 20_000 for value in certificate_chain_b64):
        raise AndroidAttestationRejected("A certificate exceeds the input size limit.")
    java_bin = shutil.which("java")
    if java_bin is None:
        raise AndroidAttestationUnavailable("The Java runtime for the trusted verifier is unavailable.")
    payload = {
        "certificate_chain_b64": certificate_chain_b64,
        "challenge_b64": challenge_b64,
        "expected_package_name": settings.android_key_attestation_package_name,
        "expected_signer_sha256": settings.ANDROID_KEY_ATTESTATION_SIGNER_SHA256.strip().lower(),
        "minimum_app_version": settings.ANDROID_KEY_ATTESTATION_MIN_VERSION,
    }
    try:
        completed = subprocess.run(
            [java_bin, "-cp", settings.ATTESTATION_VERIFIER_CLASSPATH, "com.foliovault.attestation.MainKt"],
            input=json.dumps(payload, separators=(",", ":")), capture_output=True, text=True,
            timeout=20, check=False, env=_verifier_child_environment(java_bin),
        )
    except subprocess.TimeoutExpired as exc:
        raise AndroidAttestationUnavailable("The Google revocation check or verifier timed out.") from exc
    except OSError as exc:
        raise AndroidAttestationUnavailable("The trusted verifier could not start.") from exc
    except UnicodeError as exc:
        # subprocess text mode decodes both captured streams. A malformed byte
        # sequence must remain an unavailable-verifier result, not escape as 500.
        raise AndroidAttestationUnavailable("The trusted verifier returned non-text output.") from exc
    if completed.returncode != 0:
        raise AndroidAttestationUnavailable("The trusted verifier exited unexpectedly.")
    try:
        result: Any = json.loads(completed.stdout)
    except (TypeError, json.JSONDecodeError) as exc:
        raise AndroidAttestationUnavailable("The verifier returned malformed output.") from exc
    # The verifier is a subprocess boundary. Valid JSON is not sufficient: its
    # response must match the exact object/boolean protocol before fields are read.
    if (
        not isinstance(result, dict)
        or type(result.get("accepted")) is not bool
        or type(result.get("unavailable")) is not bool
    ):
        raise AndroidAttestationUnavailable("The verifier returned a malformed response contract.")
    if result.get("unavailable") is True:
        raise AndroidAttestationUnavailable("Current Google certificate revocation status is unavailable.")
    if result.get("accepted") is not True:
        raise AndroidAttestationRejected("Certificate, challenge, app identity or boot state was rejected.")
    level = result.get("key_attestation_status")
    if not isinstance(level, str) or level not in {"VERIFIED_TEE", "VERIFIED_STRONGBOX"}:
        raise AndroidAttestationRejected("A supported hardware security level was not established.")
    try:
        attested_key = base64.b64decode(result["public_key_spki_b64"], validate=True)
        submitted_key = base64.b64decode(public_key_spki_b64, validate=True)
    except (KeyError, TypeError, ValueError) as exc:
        raise AndroidAttestationRejected("The verified public key is malformed.") from exc
    if not hmac.compare_digest(attested_key, submitted_key):
        raise AndroidAttestationRejected("The attested key does not match the request-signing key.")
    return level
