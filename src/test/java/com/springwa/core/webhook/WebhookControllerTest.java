package com.springwa.core.webhook;

import com.springwa.core.CoreTestApplication;
import com.springwa.core.inbound.InboundMessageHandler;
import com.springwa.core.inbound.IncomingMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The webhook as a buyer gets it: auto-configured, delivering parsed messages to the app's handler. */
@SpringBootTest(classes = CoreTestApplication.class, properties = {
        "springwa.whatsapp.verify-token=test-verify-token",
        "springwa.whatsapp.app-secret=test-app-secret",
        "springwa.whatsapp.access-token=test-access-token",
        "springwa.whatsapp.phone-number-id=111",
        "springwa.whatsapp.graph-api-version=v25.0"
})
@AutoConfigureMockMvc
@Import(WebhookControllerTest.RecordingHandlerConfig.class)
class WebhookControllerTest {

    private final SignatureVerifier signer = new SignatureVerifier("test-app-secret");

    @Autowired
    MockMvc mvc;

    @Autowired
    RecordingHandler handler;

    @BeforeEach
    void clear() {
        handler.received.clear();
    }

    @Test
    void answersMetasVerificationChallenge() throws Exception {
        mvc.perform(get("/webhook")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "test-verify-token")
                        .param("hub.challenge", "abc"))
                .andExpect(status().isOk())
                .andExpect(content().string("abc"));
    }

    @Test
    void rejectsVerificationWithWrongToken() throws Exception {
        mvc.perform(get("/webhook")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "wrong")
                        .param("hub.challenge", "abc"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deliversASignedMessageToTheHandler() throws Exception {
        byte[] body = textMessage("wamid.1", "27820000001", "222", "Hello");

        mvc.perform(post("/webhook").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("X-Hub-Signature-256", signer.sign(body)))
                .andExpect(status().isOk());

        assertThat(handler.received).hasSize(1);
        IncomingMessage m = handler.received.getFirst();
        assertThat(m.messageId()).isEqualTo("wamid.1");
        assertThat(m.from()).isEqualTo("27820000001");
        assertThat(m.phoneNumberId()).isEqualTo("222");
        assertThat(m.text()).isEqualTo("Hello");
    }

    @Test
    void rejectsAnUnsignedMessage() throws Exception {
        byte[] body = textMessage("wamid.2", "27820000001", "222", "Hello");

        mvc.perform(post("/webhook").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        assertThat(handler.received).isEmpty();
    }

    @Test
    void stillAnswers200WhenTheHandlerFails() throws Exception {
        // A 500 would make Meta redeliver the batch; the failure is logged instead.
        byte[] body = textMessage("wamid.3", "27820000001", "222", "boom");

        mvc.perform(post("/webhook").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("X-Hub-Signature-256", signer.sign(body)))
                .andExpect(status().isOk());
    }

    static byte[] textMessage(String messageId, String from, String phoneNumberId, String text) {
        String json = """
                {
                  "object": "whatsapp_business_account",
                  "entry": [{ "id": "WABA_ID", "changes": [{ "field": "messages", "value": {
                    "messaging_product": "whatsapp",
                    "metadata": { "display_phone_number": "15550001111", "phone_number_id": "%s" },
                    "contacts": [{ "wa_id": "%s", "profile": { "name": "Test" } }],
                    "messages": [{ "from": "%s", "id": "%s", "timestamp": "1763240000",
                                   "type": "text", "text": { "body": "%s" } }]
                  }}]}]
                }
                """.formatted(phoneNumberId, from, from, messageId, text);
        return json.getBytes(StandardCharsets.UTF_8);
    }

    /** Collects messages; throws for the text "boom" to simulate a failing handler. */
    static class RecordingHandler implements InboundMessageHandler {
        final List<IncomingMessage> received = new CopyOnWriteArrayList<>();

        @Override
        public void handle(IncomingMessage message) {
            if ("boom".equals(message.text())) {
                throw new IllegalStateException("simulated handler failure");
            }
            received.add(message);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class RecordingHandlerConfig {
        @Bean
        RecordingHandler recordingHandler() {
            return new RecordingHandler();
        }
    }
}
