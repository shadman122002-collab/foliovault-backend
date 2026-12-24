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
            "accepted":True, "unavailable":False, "key_attestation_status":"VERIFIED_TEE",
            "public_key_spki_b64":base64.b64encode(key).decode()}))
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    monkeypatch.setattr("app.attestation_verifier.subprocess.run", fake_run)
    assert verify_android_key_attestation(certificate_chain_b64=["Y2VydA==","cm9vdA=="],
        challenge_b64=base64.b64encode(b"x"*32).decode(),
        public_key_spki_b64=base64.b64encode(key).decode(), settings=configured())=="VERIFIED_TEE"

def test_attestation_rejects_key_mismatch_and_failed_result(monkeypatch):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    monkeypatch.setattr("app.attestation_verifier.subprocess.run", lambda *a,**k: SimpleNamespace(
        returncode=0, stdout=json.dumps({"accepted":True,"unavailable":False,"key_attestation_status":"VERIFIED_STRONGBOX",
        "public_key_spki_b64":base64.b64encode(b"other").decode()})))
    with pytest.raises(AndroidAttestationRejected):
        verify_android_key_attestation(certificate_chain_b64=["Y2VydA==","cm9vdA=="],
            challenge_b64=base64.b64encode(b"x"*32).decode(), public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured())
    monkeypatch.setattr("app.attestation_verifier.subprocess.run", lambda *a,**k: SimpleNamespace(returncode=0,stdout='{"accepted":false,"unavailable":false}'))
    with pytest.raises(AndroidAttestationRejected):
        verify_android_key_attestation(certificate_chain_b64=["Y2VydA==","cm9vdA=="],
            challenge_b64=base64.b64encode(b"x"*32).decode(), public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured())

def test_attestation_unavailable_when_google_revocation_provider_is_unavailable(monkeypatch):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    monkeypatch.setattr(
        "app.attestation_verifier.subprocess.run",
        lambda *args, **kwargs: SimpleNamespace(returncode=0, stdout=json.dumps({"accepted": False, "unavailable": True})),
    )
    with pytest.raises(AndroidAttestationUnavailable):
        verify_android_key_attestation(
            certificate_chain_b64=["Y2VydA==", "cm9vdA=="],
            challenge_b64=base64.b64encode(b"x" * 32).decode(),
            public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured(),
        )


def test_attestation_rejects_oversized_or_excessive_certificate_chains_before_java(monkeypatch):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    def must_not_run(*args, **kwargs):
        raise AssertionError("Untrusted certificate input must be bounded before starting Java.")
    monkeypatch.setattr("app.attestation_verifier.subprocess.run", must_not_run)
    valid_challenge = base64.b64encode(b"x" * 32).decode()
    valid_key = base64.b64encode(b"key").decode()
    with pytest.raises(AndroidAttestationRejected):
        verify_android_key_attestation(
            certificate_chain_b64=[], challenge_b64=valid_challenge,
            public_key_spki_b64=valid_key, settings=configured())
    with pytest.raises(AndroidAttestationRejected):
        verify_android_key_attestation(
            certificate_chain_b64=["Y2VydA=="] * 9, challenge_b64=valid_challenge,
            public_key_spki_b64=valid_key, settings=configured())
    with pytest.raises(AndroidAttestationRejected):
        verify_android_key_attestation(
            certificate_chain_b64=["A" * 20_001], challenge_b64=valid_challenge,
            public_key_spki_b64=valid_key, settings=configured())


def test_attestation_timeout_fails_closed_as_unavailable(monkeypatch):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    def timeout(*args, **kwargs):
        raise __import__("subprocess").TimeoutExpired(cmd=args[0], timeout=kwargs["timeout"])
    monkeypatch.setattr("app.attestation_verifier.subprocess.run", timeout)
    with pytest.raises(AndroidAttestationUnavailable):
        verify_android_key_attestation(
            certificate_chain_b64=["Y2VydA==", "cm9vdA=="],
            challenge_b64=base64.b64encode(b"x" * 32).decode(),
            public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured())


@pytest.mark.parametrize("completed", [
    SimpleNamespace(returncode=2, stdout='{"accepted":true}'),
    SimpleNamespace(returncode=0, stdout="not-json"),
    SimpleNamespace(returncode=0, stdout='{"accepted":true,"unavailable":false,"key_attestation_status":"VERIFIED_TEE","public_key_spki_b64":"%%%"}'),
])
def test_attestation_process_and_output_failures_never_accept(monkeypatch, completed):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    monkeypatch.setattr("app.attestation_verifier.subprocess.run", lambda *args, **kwargs: completed)
    with pytest.raises((AndroidAttestationUnavailable, AndroidAttestationRejected)):
        verify_android_key_attestation(
            certificate_chain_b64=["Y2VydA==", "cm9vdA=="],
            challenge_b64=base64.b64encode(b"x" * 32).decode(),
            public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured())


@pytest.mark.parametrize("stdout", [
    "[]",
    "null",
    '"valid JSON but not an object"',
    '{"accepted": "true", "unavailable": false}',
    '{"accepted": true}',
])
def test_attestation_rejects_invalid_verifier_response_contract(monkeypatch, stdout):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    monkeypatch.setattr(
        "app.attestation_verifier.subprocess.run",
        lambda *args, **kwargs: SimpleNamespace(returncode=0, stdout=stdout),
    )
    with pytest.raises(AndroidAttestationUnavailable):
        verify_android_key_attestation(
            certificate_chain_b64=["Y2VydA==", "cm9vdA=="],
            challenge_b64=base64.b64encode(b"x" * 32).decode(),
            public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured(),
        )


def test_attestation_rejects_non_string_security_level(monkeypatch):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")
    monkeypatch.setattr(
        "app.attestation_verifier.subprocess.run",
        lambda *args, **kwargs: SimpleNamespace(
            returncode=0,
            stdout=json.dumps({
                "accepted": True,
                "unavailable": False,
                "key_attestation_status": [],
                "public_key_spki_b64": base64.b64encode(b"key").decode(),
            }),
        ),
    )
    with pytest.raises(AndroidAttestationRejected):
        verify_android_key_attestation(
            certificate_chain_b64=["Y2VydA==", "cm9vdA=="],
            challenge_b64=base64.b64encode(b"x" * 32).decode(),
            public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured(),
        )


def test_attestation_non_utf8_verifier_output_fails_closed(monkeypatch):
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")

    def invalid_text(*_args, **_kwargs):
        raise UnicodeDecodeError("utf-8", b"\\xff", 0, 1, "invalid start byte")

    monkeypatch.setattr("app.attestation_verifier.subprocess.run", invalid_text)
    with pytest.raises(AndroidAttestationUnavailable, match="non-text output"):
        verify_android_key_attestation(
            certificate_chain_b64=["Y2VydA==", "cm9vdA=="],
            challenge_b64=base64.b64encode(b"x" * 32).decode(),
            public_key_spki_b64=base64.b64encode(b"key").decode(),
            settings=configured(),
        )


def test_attestation_child_process_does_not_inherit_api_secrets(monkeypatch):
    from app.attestation_verifier import verify_android_key_attestation

    monkeypatch.setenv("JAVA_HOME", "/opt/java/openjdk")
    monkeypatch.setenv("MASTER_ENCRYPTION_KEY", "do-not-forward-master-key")
    monkeypatch.setenv("TOKEN_SIGNING_SECRET", "do-not-forward-token-secret")
    monkeypatch.setenv("ACTIVATION_HMAC_PEPPER", "do-not-forward-hmac-pepper")
    monkeypatch.setenv("OWNER_BOOTSTRAP_SECRET", "do-not-forward-owner-secret")
    monkeypatch.setenv("DATABASE_URL", "postgresql://user:password@example/db")
    monkeypatch.setenv("AWS_SECRET_ACCESS_KEY", "do-not-forward-storage-secret")
    monkeypatch.setattr("app.attestation_verifier.shutil.which", lambda _: "/usr/bin/java")

    def inspect_child_environment(*_args, **kwargs):
        child_env = kwargs["env"]
        assert child_env == {
            "PATH": "/usr/bin",
            "HOME": "/tmp",
            "TMPDIR": "/tmp",
            "LANG": "C.UTF-8",
            "LC_ALL": "C.UTF-8",
            "JAVA_HOME": "/opt/java/openjdk",
        }
        return SimpleNamespace(
            returncode=0,
            stdout=json.dumps({
                "accepted": True,
                "unavailable": False,
                "key_attestation_status": "VERIFIED_TEE",
                "public_key_spki_b64": base64.b64encode(b"attested-key").decode(),
            }),
        )

    monkeypatch.setattr(
        "app.attestation_verifier.subprocess.run",
        inspect_child_environment,
    )
    assert verify_android_key_attestation(
        certificate_chain_b64=["Y2VydA==", "cm9vdA=="],
        challenge_b64=base64.b64encode(b"x" * 32).decode(),
        public_key_spki_b64=base64.b64encode(b"attested-key").decode(),
        settings=configured(),
    ) == "VERIFIED_TEE"
