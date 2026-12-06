from io import BytesIO

import pytest
from cryptography.exceptions import InvalidTag

from scripts.backup_database import decrypt_stream, encrypt_stream


def test_encrypted_database_backup_round_trips_without_plaintext_header():
    original = (b"FolioVault encrypted PostgreSQL backup fixture\x00" * 4096) + b"end"
    encrypted = BytesIO()

    encrypt_stream(BytesIO(original), encrypted, "correct horse battery staple 2026")
    ciphertext = encrypted.getvalue()

    assert ciphertext.startswith(b"FVDB1")
    assert original[:32] not in ciphertext

    restored = BytesIO()
    decrypt_stream(BytesIO(ciphertext), restored, "correct horse battery staple 2026")
    assert restored.getvalue() == original


def test_encrypted_database_backup_rejects_wrong_passphrase():
    encrypted = BytesIO()
    encrypt_stream(BytesIO(b"private database fixture"), encrypted, "correct horse battery staple 2026")

    with pytest.raises(InvalidTag):
        decrypt_stream(BytesIO(encrypted.getvalue()), BytesIO(), "incorrect passphrase 2026")


def test_encrypted_database_backup_rejects_tampered_ciphertext():
    encrypted = BytesIO()
    encrypt_stream(BytesIO(b"private database fixture"), encrypted, "correct horse battery staple 2026")
    contents = bytearray(encrypted.getvalue())
    contents[-20] ^= 0x01

    with pytest.raises(InvalidTag):
        decrypt_stream(BytesIO(contents), BytesIO(), "correct horse battery staple 2026")


def test_encrypted_database_backup_rejects_truncated_file():
    with pytest.raises(ValueError):
        decrypt_stream(BytesIO(b"FVDB1short"), BytesIO(), "correct horse battery staple 2026")



def test_encrypted_database_backup_requires_a_long_passphrase():
    with pytest.raises(ValueError):
        encrypt_stream(BytesIO(b"data"), BytesIO(), "too short")
