import re
import unicodedata


# Deliberately small, conservative vocabulary. Match complete normalized tokens,
# not substrings, so benign words such as "class" and "assessment" do not trigger.
_PROHIBITED_TOKENS = {
    "fuck",
    "fucking",
    "shit",
    "shitty",
    "bitch",
    "bastard",
    "porn",
    "nudes",
    "bokachoda",
    "চোদা",
}
_LEET_TRANSLATION = str.maketrans({
    "0": "o",
    "1": "i",
    "3": "e",
    "4": "a",
    "5": "s",
    "7": "t",
})


def normalize_chat_text(value: str) -> str:
    normalized = unicodedata.normalize("NFKC", value).casefold().translate(_LEET_TRANSLATION)
    tokens = re.findall(r"\w+", normalized, flags=re.UNICODE)
    return " ".join(tokens)


def has_prohibited_language(value: str) -> bool:
    # Bengali vowel signs and other combining marks are not Python's \\w category.
    # Check the normalized native-script phrase before splitting English-style tokens.
    native_script = unicodedata.normalize("NFKC", value).casefold()
    if "চোদা" in native_script:
        return True

    tokens = normalize_chat_text(value).split()
    if any(token in _PROHIBITED_TOKENS for token in tokens):
        return True

    # Catch intentionally separated spellings ("f u c k") without substring matching.
    compact_sequences = (("f", "u", "c", "k"), ("s", "h", "i", "t"))
    return any(
        tuple(tokens[index:index + len(sequence)]) == sequence
        for sequence in compact_sequences
        for index in range(max(0, len(tokens) - len(sequence) + 1))
    )
