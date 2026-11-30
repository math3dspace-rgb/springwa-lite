package com.springwa.core.webhook;

import com.springwa.core.CoreTestApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** springwa.webhook.path moves the endpoint, for apps that can't use /webhook. */
@SpringBootTest(classes = CoreTestApplication.class, properties = {
        "springwa.webhook.path=/hooks/whatsapp",
        "springwa.whatsapp.verify-token=test-verify-token",
        "springwa.whatsapp.app-secret=test-app-secret",
        "springwa.whatsapp.access-token=test-access-token",
        "springwa.whatsapp.phone-number-id=111",
        "springwa.whatsapp.graph-api-version=v25.0"
})
@AutoConfigureMockMvc
class WebhookPathTest {

    @Autowired
    MockMvc mvc;

    @Test
    void servesTheConfiguredPath() throws Exception {
        mvc.perform(get("/hooks/whatsapp")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "test-verify-token")
                        .param("hub.challenge", "abc"))
                .andExpect(status().isOk())
                .andExpect(content().string("abc"));
    }

    @Test
    void noLongerServesTheDefaultPath() throws Exception {
        mvc.perform(get("/webhook")
                        .param("hub.mode", "subscribe")
                        .param("hub.verify_token", "test-verify-token")
                        .param("hub.challenge", "abc"))
                .andExpect(status().isNotFound());
    }
}
