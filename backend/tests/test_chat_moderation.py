from app.chat_moderation import has_prohibited_language, normalize_chat_text


def test_filter_blocks_explicit_and_vulgar_language():
    assert has_prohibited_language("This contains f.u.c.k language") is True
    assert has_prohibited_language("Please send nudes") is True
    assert has_prohibited_language("Banglish vulgar term: bokachoda") is True


def test_filter_normalizes_common_obfuscation():
    assert has_prohibited_language("sh1t") is True
    assert has_prohibited_language("f.u.c.k") is True


def test_filter_does_not_match_substrings_in_normal_words():
    assert has_prohibited_language("class assistant assessment") is False
    assert normalize_chat_text("Hello, FolioVault!") == "hello foliovault"


def test_filter_is_case_insensitive_and_unicode_normalized():
    assert has_prohibited_language("PORN") is True
