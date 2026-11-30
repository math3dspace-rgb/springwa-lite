package com.springwa.core.inbound;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import com.springwa.core.inbound.IncomingMessage;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebhookPayloadParserTest {

    private final WebhookPayloadParser parser = new WebhookPayloadParser(new ObjectMapper());

    @Test
    void parsesTextMessage() throws Exception {
        String json = """
                {
                  "object": "whatsapp_business_account",
                  "entry": [{
                    "id": "WABA_ID",
                    "changes": [{
                      "field": "messages",
                      "value": {
                        "messaging_product": "whatsapp",
                        "metadata": { "display_phone_number": "15550001111", "phone_number_id": "123456789" },
                        "contacts": [{ "wa_id": "27821234567", "profile": { "name": "Lerato" } }],
                        "messages": [{
                          "from": "27821234567",
                          "id": "wamid.ABC",
                          "timestamp": "1763240000",
                          "type": "text",
                          "text": { "body": "What are your opening hours?" }
                        }]
                      }
                    }]
                  }]
                }
                """;

        List<IncomingMessage> messages = parser.parse(json.getBytes(StandardCharsets.UTF_8));

        assertEquals(1, messages.size());
        IncomingMessage m = messages.getFirst();
        assertEquals("wamid.ABC", m.messageId());
        assertEquals("27821234567", m.from());
        assertEquals("Lerato", m.customerName());
        assertEquals("123456789", m.phoneNumberId());
        assertEquals("What are your opening hours?", m.text());
        assertTrue(m.isText());
    }

    @Test
    void ignoresDeliveryReceipts() throws Exception {
        String json = """
                {
                  "object": "whatsapp_business_account",
                  "entry": [{ "changes": [{ "field": "messages", "value": {
                    "metadata": { "phone_number_id": "123456789" },
                    "statuses": [{ "id": "wamid.ABC", "status": "delivered" }]
                  }}]}]
                }
                """;

        assertTrue(parser.parse(json.getBytes(StandardCharsets.UTF_8)).isEmpty());
    }
}
