package com.springwa.core.inbound;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns Meta's webhook JSON into a flat list of customer messages.
 *
 * Shape: { object: "whatsapp_business_account",
 *          entry: [ { changes: [ { field: "messages",
 *                                  value: { metadata: { phone_number_id },
 *                                           contacts: [ { wa_id, profile: { name } } ],
 *                                           messages: [ { id, from, type, text: { body } } ],
 *                                           statuses: [ ... delivery receipts, ignored ... ] } } ] } ] }
 *
 * Registered as a bean by SpringwaCoreAutoConfiguration; define your own bean of this type to replace it.
 */
public class WebhookPayloadParser {

    private final ObjectMapper objectMapper;

    public WebhookPayloadParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<IncomingMessage> parse(byte[] rawBody) throws IOException {
        JsonNode root = objectMapper.readTree(rawBody);
        List<IncomingMessage> result = new ArrayList<>();

        if (!"whatsapp_business_account".equals(root.path("object").asText())) {
            return result;
        }

        for (JsonNode entry : root.path("entry")) {
            for (JsonNode change : entry.path("changes")) {
                if (!"messages".equals(change.path("field").asText())) {
                    continue;
                }
                JsonNode value = change.path("value");
                String phoneNumberId = textOrNull(value.path("metadata").path("phone_number_id"));

                for (JsonNode msg : value.path("messages")) {
                    String from = textOrNull(msg.path("from"));
                    result.add(new IncomingMessage(
                            textOrNull(msg.path("id")),
                            from,
                            findContactName(value.path("contacts"), from),
                            phoneNumberId,
                            textOrNull(msg.path("type")),
                            textOrNull(msg.path("text").path("body"))
                    ));
                }
            }
        }
        return result;
    }

    private static String findContactName(JsonNode contacts, String waId) {
        for (JsonNode contact : contacts) {
            if (waId != null && waId.equals(contact.path("wa_id").asText())) {
                return textOrNull(contact.path("profile").path("name"));
            }
        }
        return null;
    }

    private static String textOrNull(JsonNode node) {
        return node.isMissingNode() || node.isNull() ? null : node.asText();
    }
}
