import base64
import hashlib

from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.hazmat.primitives.serialization import Encoding, PublicFormat

from app.crypto import parse_and_validate_ec_p256_public_key


def test_device_fingerprint_uses_full_sha256_spki_digest():
    key = ec.generate_private_key(ec.SECP256R1())
    spki_der = key.public_key().public_bytes(Encoding.DER, PublicFormat.SubjectPublicKeyInfo)
    _, fingerprint = parse_and_validate_ec_p256_public_key(base64.b64encode(spki_der).decode("ascii"))

    assert len(fingerprint) == 64
    assert fingerprint == hashlib.sha256(spki_der).hexdigest().upper()
