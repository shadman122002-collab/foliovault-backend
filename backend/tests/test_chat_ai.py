import asyncio
import pytest

from app.chat_ai import (
    ChatAiError,
    build_chat_ai_prompt,
    generate_chat_ai_suggestions,
    parse_chat_ai_suggestions,
)
from app.config import Settings


def test_correct_prompt_preserves_banglish_and_script():
    prompt = build_chat_ai_prompt(
        "correct",
        "ami kalke asbo na karon amar class ase",
        [],
    )
    assert "Banglish" in prompt
    assert "Preserve" in prompt
    assert "ami kalke asbo na karon amar class ase" in prompt


def test_improve_prompt_preserves_meaning_without_adding_facts():
    prompt = build_chat_ai_prompt("improve", "I can join after 5 PM.", [])
    assert "Do not add facts" in prompt
    assert "I can join after 5 PM." in prompt


def test_translate_prompt_requires_named_target_in_instruction():
    prompt = build_chat_ai_prompt("translate", "আমি কাল আসব", [], "English")
    assert "Translate the draft into English" in prompt


def test_reply_suggestion_prompt_contains_only_supplied_context():
    context = [(f"sender-{i}", f"approved-{i}") for i in range(10)]
    prompt = build_chat_ai_prompt("suggest_reply", "", context)
    assert "approved-2" in prompt
    assert "approved-9" in prompt
    assert "approved-1" not in prompt


def test_parse_reply_suggestions_returns_three_strings():
    raw = '{"suggestions":["Reply A","Reply B","Reply C","Reply D"]}'
    assert parse_chat_ai_suggestions(raw, "suggest_reply") == ["Reply A", "Reply B", "Reply C"]


def test_parse_single_operation_returns_only_one_suggestion():
    raw = '{"suggestions":["Corrected sentence","extra suggestion"]}'
    assert parse_chat_ai_suggestions(raw, "correct") == ["Corrected sentence"]


def test_invalid_provider_output_fails_closed():
    with pytest.raises(ChatAiError) as exc:
        parse_chat_ai_suggestions("Here is your correction.", "correct")
    assert exc.value.code == "AI_INVALID_RESPONSE"


def test_missing_api_key_does_not_attempt_external_request():
    settings = Settings(GEMINI_API_KEY=None)
    async def call_without_key():
        return await generate_chat_ai_suggestions(
            settings=settings,
            operation="correct",
            text="hello",
            context=[],
        )

    with pytest.raises(ChatAiError) as exc:
        asyncio.run(call_without_key())
    assert exc.value.status_code == 503
    assert exc.value.code == "AI_ASSIST_NOT_CONFIGURED"
