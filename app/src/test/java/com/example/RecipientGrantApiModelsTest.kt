package com.example

import com.example.data.OwnerDocumentItemDto
import com.example.data.GenerateActivationCodeResponseDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

class RecipientGrantApiModelsTest {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun ownerDocumentParsesIndependentRecipientGrants() {
        val json = """
            {
              "document_id": "doc-1",
              "title": "Sample",
              "recipient_label": "Initial recipient",
              "owner_note": "",
              "file_size_bytes": 1024,
              "page_count": 2,
              "is_enabled": true,
              "created_at": "2026-11-29T00:00:00Z",
              "latest_activation": null,
              "bound_devices": [],
              "grants": [
                {
                  "grant_id": "grant-1",
                  "recipient_label": "Recipient A",
                  "is_revoked": false,
                  "revoked_at": null,
                  "latest_activation": null,
                  "bound_devices": []
                },
                {
                  "grant_id": "grant-2",
                  "recipient_label": "Recipient B",
                  "is_revoked": true,
                  "revoked_at": "2026-11-29T00:00:00Z",
                  "latest_activation": null,
                  "bound_devices": []
                }
              ]
            }
        """.trimIndent()

        val parsed = moshi.adapter(OwnerDocumentItemDto::class.java).fromJson(json)

        assertNotNull(parsed)
        assertEquals(2, parsed!!.grants.size)
        assertEquals("grant-1", parsed.grants[0].grantId)
        assertEquals("Recipient A", parsed.grants[0].recipientLabel)
        assertFalse(parsed.grants[0].isRevoked)
        assertEquals("grant-2", parsed.grants[1].grantId)
        assertEquals("Recipient B", parsed.grants[1].recipientLabel)
        assertEquals(true, parsed.grants[1].isRevoked)
    }

    @Test
    fun activationCodeResponseParsesGrantId() {
        val json = """
            {
              "document_id": "doc-1",
              "grant_id": "grant-2",
              "activation_ref": "FV-ABC123",
              "activation_code": "SAMPLE-CODE",
              "expires_at": "2026-11-30T00:00:00Z"
            }
        """.trimIndent()

        val parsed = moshi.adapter(GenerateActivationCodeResponseDto::class.java).fromJson(json)

        assertNotNull(parsed)
        assertEquals("grant-2", parsed!!.grantId)
    }
}
