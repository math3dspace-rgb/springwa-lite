package com.springwa.core.outbound;

import com.fasterxml.jackson.databind.JsonNode;
import com.springwa.core.config.WhatsAppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.Optional;

/**
 * Sends messages through Meta's WhatsApp Cloud API:
 * POST https://graph.facebook.com/{version}/{phone-number-id}/messages
 *
 * Remember: Meta bills per message you send, so prefer one complete reply over several short ones.
 *
 * Registered as a bean by SpringwaCoreAutoConfiguration; define your own bean of this type to replace it.
 */
public class WhatsAppClient {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppClient.class);

    private final RestClient restClient;
    private final String defaultPhoneNumberId;

    public WhatsAppClient(WhatsAppProperties props, RestClient.Builder builder) {
        this.defaultPhoneNumberId = props.phoneNumberId();
        this.restClient = builder
                .baseUrl("https://graph.facebook.com/" + props.graphApiVersion())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.accessToken())
                .build();
    }

    /**
     * Free-form text reply. Only allowed within 24 hours of the customer's last message.
     *
     * Sends from the configured default number (springwa.whatsapp.phone-number-id).
     *
     * @return Meta's ID for the sent message (wamid...), or empty if the send failed
     */
    public Optional<String> sendText(String to, String body) {
        return sendText(defaultPhoneNumberId, to, body);
    }

    /**
     * Free-form text reply from a specific number. When replying, pass the phone_number_id the customer's
     * message arrived on ({@code IncomingMessage.phoneNumberId()}), so the reply comes from the number they wrote to.
     *
     * @return Meta's ID for the sent message (wamid...), or empty if the send failed
     */
    public Optional<String> sendText(String fromPhoneNumberId, String to, String body) {
        Map<String, Object> payload = Map.of(
                "messaging_product", "whatsapp",
                "recipient_type", "individual",
                "to", to,
                "type", "text",
                "text", Map.of("preview_url", false, "body", body)
        );
        // Meta answers {"messages":[{"id":"wamid..."}], ...}
        return post(fromPhoneNumberId, payload, "send text to " + to)
                .map(response -> response.path("messages").path(0).path("id"))
                .filter(id -> !id.isMissingNode() && !id.isNull())
                .map(JsonNode::asText);
    }

    /** Shows blue ticks to the customer, so they know the message landed. Uses the default number. */
    public void markAsRead(String messageId) {
        markAsRead(defaultPhoneNumberId, messageId);
    }

    /** Shows blue ticks for a message that arrived on the given phone_number_id. */
    public void markAsRead(String phoneNumberId, String messageId) {
        Map<String, Object> payload = Map.of(
                "messaging_product", "whatsapp",
                "status", "read",
                "message_id", messageId
        );
        post(phoneNumberId, payload, "mark " + messageId + " as read");
    }

    private Optional<JsonNode> post(String phoneNumberId, Map<String, Object> payload, String action) {
        try {
            JsonNode response = restClient.post()
                    .uri("/{phoneNumberId}/messages", phoneNumberId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);
            log.debug("WhatsApp API: {} ok", action);
            return Optional.ofNullable(response);
        } catch (RestClientResponseException e) {
            // Meta's error body explains the problem (expired token, number not in allowed list, ...).
            log.error("WhatsApp API: {} failed with {}: {}", action, e.getStatusCode(), e.getResponseBodyAsString());
            return Optional.empty();
        }
    }
}
