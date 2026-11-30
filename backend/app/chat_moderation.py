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
    "fuck", "fucking", "fucked", "fucker", "fck", "fuk", "wtf", "shit", "shitty", "sh1t", "bitch", "bitches", "b1tch", "ass", "asshole",
    "arsehole", "bastard", "dick", "d1ck", "pussy", "cock", "cunt",
    "motherfucker", "whore", "slut", "porn", "pornography", "porno", "nude", "nudes", "horny", "erotic", "adult", "nsfw", "hentai", "naked", "sexual", "sexually", "intimate", "aroused", "dildo", "vibrator", "fetish", "kink", "damn", "hell", "crap",
    "boobs", "tits", "penis", "vagina", "orgasm", "masturbate",
    "masturbation", "blowjob", "handjob", "sexting", "xxx",
    "chuda", "chudi", "chudsi", "chudlam", "chudbo", "chudte", "chod", "choda", "chodna", "chodao", "chodai", "chodachudi",
    "boka", "bokachoda", "madarchod", "bal", "baler", "khanki", "magibaji",
    "haramjada", "haramzada", "gandu", "gaand", "gand", "randi", "putki",
    "mal", "nude", "nudes", "sex", "sexy", "চোদ", "চুদ", "চোদা", "চুদি", "বোকাচোদা", "মাদারচোদ", "খানকি", "মাগী", "রান্ডি", "গান্ডু", "গাঁড়", "বাল", "হারামজাদা", "পুটকি", "নুনু", "ল্যাওড়া", "ধোন", "নগ্ন", "পর্ন", "সেক্স", "সেক্সি",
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
    value = re.sub(r"(?<=[a-z])[._*\\-]+(?=[a-z])", "", value)
    value = value.translate(str.maketrans({"0": "o", "1": "i", "3": "e", "4": "a", "5": "s", "7": "t", "@": "a", "$": "s"}))
    return " ".join(_TOKEN_RE.findall(value))


def has_prohibited_language(value: str) -> bool:
    normalized = normalize_chat_text(value)
    # Catch spaced-out spelling without matching ordinary substrings.
    normalized = re.sub(r"\bf\s+u\s+c\s+k\b", "fuck", normalized)
    normalized = re.sub(r"\bs\s+h\s+i\s+t\b", "shit", normalized)
    tokens = set(normalized.split())
    if tokens & _BLOCKED_TOKENS:
        return True
    return any(phrase in normalized for phrase in _BLOCKED_PHRASES)
