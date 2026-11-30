"""Privacy-preserving local language filter for FolioVault chat.

This is a conservative token/phrase filter, not an AI classifier. It never sends
message text to a third party. The list is intentionally maintainable and should
be expanded only with reviewed test cases to avoid accidental false positives.
"""
import re
import unicodedata

# Common English vulgar/explicit terms and common Bangla/Banglish spellings.
# Tokens are matched after normalization; substrings inside unrelated words do
# not trigger. This cannot cover every spelling or context.
_BLOCKED_TOKENS = frozenset({
    "fuck", "fck", "fuk", "shit", "sh1t", "bitch", "b1tch", "asshole",
    "arsehole", "bastard", "dick", "d1ck", "pussy", "cock", "cunt",
    "motherfucker", "whore", "slut", "porn", "porno", "nude", "nudes",
    "boobs", "tits", "penis", "vagina", "orgasm", "masturbate",
    "masturbation", "blowjob", "handjob", "sexting", "xxx",
    "chuda", "chudi", "chod", "chodna", "chodao", "chodai", "chodachudi",
    "boka", "bokachoda", "madarchod", "bal", "baler", "khanki", "magibaji",
    "haramjada", "haramzada", "gandu", "gaand", "gand", "randi", "putki",
    "mal", "nude", "nudes", "sex", "sexy",
})
_BLOCKED_PHRASES = (
    "send nudes",
    "show me your nude",
    "show your body",
    "adult video",
    "sex video",
)
_TOKEN_RE = re.compile(r"[a-z]+|[\u0980-\u09FF]+", re.IGNORECASE)


def normalize_chat_text(value: str) -> str:
    value = unicodedata.normalize("NFKC", value).casefold()
    value = re.sub(r"(?<=[a-z])[._*\\-]+(?=[a-z])", "", value)\n    value = value.translate(str.maketrans({"0": "o", "1": "i", "3": "e", "4": "a", "5": "s", "7": "t", "@": "a", "$": "s"}))
    return " ".join(_TOKEN_RE.findall(value))


def has_prohibited_language(value: str) -> bool:
    normalized = normalize_chat_text(value)
    tokens = set(normalized.split())
    if tokens & _BLOCKED_TOKENS:
        return True
    return any(phrase in normalized for phrase in _BLOCKED_PHRASES)
