from __future__ import annotations
import base64
import json
from types import SimpleNamespace
import pytest
from app.attestation_verifier import AndroidAttestationRejected, AndroidAttestationUnavailable, verify_android_key_attestation
from app.config import Settings

def configured():
    return Settings(_env_file=None, ANDROID_KEY_ATTESTATION_REQUIRED=True,
                    ANDROID_KEY_ATTESTATION_PACKAGE_NAME="com.example.folio",
                    ANDROID_KEY_ATTESTATION_SIGNER_SHA256="11" * 32)

def test_attestation_requires_release_identity():
    with pytest.raises(AndroidAttestationUnavailable):
        verify_android_key_attestation(certificate_chain_b64=["Y2VydA=="],
            challenge_b64=base64.b64encode(b"x" * 32).decode(),
            public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=Settings(_env_file=None, ENV="production"))

def test_attestation_unavailable_without_java(monkeypatch):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: None)
    with pytest.raises(AndroidAttestationUnavailable):
        verify_android_key_attestation(certificate_chain_b64=["Y2VydA=="],
            challenge_b64=base64.b64encode(b"x" * 32).decode(),
            public_key_spki_b64=base64.b64encode(b"key").decode(), settings=configured())

def test_attestation_requires_exact_public_key_match(monkeypatch):
    key=b"verified-key"
    def fake_run(*args, **kwargs):
        payload=json.loads(kwargs["input"])
        assert payload["expected_package_name"]=="com.example.folio"
        return SimpleNamespace(returncode=0, stdout=json.dumps({
            "accepted":True, "key_attestation_status":"VERIFIED_TEE",
            "public_key_spki_b64":base64.b64encode(key).decode()}))
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    monkeypatch.setattr("app.attestation_verifier.subprocess.run", fake_run)
    assert verify_android_key_attestation(certificate_chain_b64=["Y2VydA==","cm9vdA=="],
        challenge_b64=base64.b64encode(b"x"*32).decode(),
        public_key_spki_b64=base64.b64encode(key).decode(), settings=configured())=="VERIFIED_TEE"

def test_attestation_rejects_key_mismatch_and_failed_result(monkeypatch):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    monkeypatch.setattr("app.attestation_verifier.subprocess.run", lambda *a,**k: SimpleNamespace(
        returncode=0, stdout=json.dumps({"accepted":True,"key_attestation_status":"VERIFIED_STRONGBOX",
        "public_key_spki_b64":base64.b64encode(b"other").decode()})))
    with pytest.raises(AndroidAttestationRejected):
        verify_android_key_attestation(certificate_chain_b64=["Y2VydA==","cm9vdA=="],
            challenge_b64=base64.b64encode(b"x"*32).decode(), public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured())
    monkeypatch.setattr("app.attestation_verifier.subprocess.run", lambda *a,**k: SimpleNamespace(returncode=0,stdout='{"accepted":false}'))
    with pytest.raises(AndroidAttestationRejected):
        verify_android_key_attestation(certificate_chain_b64=["Y2VydA==","cm9vdA=="],
            challenge_b64=base64.b64encode(b"x"*32).decode(), public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured())

def test_attestation_unavailable_when_google_revocation_provider_is_unavailable(monkeypatch):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    monkeypatch.setattr(
        "app.attestation_verifier.subprocess.run",
        lambda *args, **kwargs: SimpleNamespace(returncode=0, stdout=json.dumps({"unavailable": True})),
    )
    with pytest.raises(AndroidAttestationUnavailable):
        verify_android_key_attestation(
            certificate_chain_b64=["Y2VydA==", "cm9vdA=="],
            challenge_b64=base64.b64encode(b"x" * 32).decode(),
            public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured(),
        )
