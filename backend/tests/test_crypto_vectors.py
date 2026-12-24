from app.crypto import build_canonical_request_payload, build_challenge_signing_payload


def test_android_shared_request_proof_golden_vector():
    expected = """3:GET
11:/v1/docs/é
97:q=a%2Bb&q=space%20value&reserved=%21%2A%27%28%29~&slash=%2F&tilde=~&unicode=caf%C3%A9%20%E2%98%83
8:device-1
43:u3CWwKfaRQq0wRDCqwj7GowhfT9zK7FFu-JxoBcRBxs
10:1700000000
16:0123456789abcdef""".encode("utf-8")
    actual = build_canonical_request_payload(
        method="get",
        path="/v1/docs/é",
        query_items=[
            ("q", "space value"),
            ("q", "a+b"),
            ("slash", "/"),
            ("tilde", "~"),
            ("reserved", "!*'()~"),
            ("unicode", "café ☃"),
        ],
        device_id="device-1",
        raw_token="token-π",
        timestamp_str="1700000000",
        nonce="0123456789abcdef",
    )
    assert actual == expected


def test_android_shared_challenge_payload_golden_vector():
    expected = """8:bm9uY2U=
9:device-π
6:doc-é
20:2026-12-05T12:00:00Z""".encode("utf-8")
    actual = build_challenge_signing_payload(
        nonce_b64="bm9uY2U=",
        device_id="device-π",
        document_id="doc-é",
        timestamp_iso="2026-12-05T12:00:00Z",
    )
    assert actual == expected
