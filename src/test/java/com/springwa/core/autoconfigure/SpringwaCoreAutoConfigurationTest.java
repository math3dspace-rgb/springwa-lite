package com.springwa.core.autoconfigure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.springwa.core.config.WhatsAppProperties;
import com.springwa.core.inbound.DirectInboundDispatcher;
import com.springwa.core.inbound.InboundDispatcher;
import com.springwa.core.inbound.InboundMessageHandler;
import com.springwa.core.inbound.WebhookPayloadParser;
import com.springwa.core.outbound.WhatsAppClient;
import com.springwa.core.webhook.SignatureVerifier;
import com.springwa.core.webhook.WebhookController;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class SpringwaCoreAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(SpringwaCoreAutoConfiguration.class));

    private final ApplicationContextRunner configured = runner.withPropertyValues(
            "springwa.whatsapp.verify-token=verify",
            "springwa.whatsapp.app-secret=secret",
            "springwa.whatsapp.access-token=token",
            "springwa.whatsapp.phone-number-id=123",
            "springwa.whatsapp.graph-api-version=v25.0");

    @Test
    void registersTheWhatsAppBeansWhenConfigured() {
        configured.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(WhatsAppProperties.class);
            assertThat(context).hasSingleBean(SignatureVerifier.class);
            assertThat(context).hasSingleBean(WebhookPayloadParser.class);
            assertThat(context).hasSingleBean(WhatsAppClient.class);
            assertThat(context.getBean(WhatsAppProperties.class).phoneNumberId()).isEqualTo("123");
        });
    }

    @Test
    void usesTheLogAndIgnoreHandlerAndDirectDispatcherByDefault() {
        configured.run(context -> {
            assertThat(context).hasSingleBean(InboundMessageHandler.class);
            assertThat(context).hasSingleBean(InboundDispatcher.class);
            assertThat(context.getBean(InboundDispatcher.class)).isInstanceOf(DirectInboundDispatcher.class);
        });
    }

    @Test
    void usesTheAppsOwnHandler() {
        configured.withBean("appHandler", InboundMessageHandler.class, () -> message -> { })
                .run(context -> {
                    assertThat(context).hasSingleBean(InboundMessageHandler.class);
                    assertThat(context).hasBean("appHandler");
                });
    }

    @Test
    void addsTheWebhookOnlyInAWebApp() {
        configured.run(context -> assertThat(context).doesNotHaveBean(WebhookController.class));

        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(SpringwaCoreAutoConfiguration.class))
                .withPropertyValues(
                        "springwa.whatsapp.verify-token=verify",
                        "springwa.whatsapp.app-secret=secret",
                        "springwa.whatsapp.access-token=token",
                        "springwa.whatsapp.phone-number-id=123",
                        "springwa.whatsapp.graph-api-version=v25.0")
                .run(context -> assertThat(context).hasSingleBean(WebhookController.class));
    }

    @Test
    void failsFastWhenASettingIsMissing() {
        runner.withPropertyValues("springwa.whatsapp.verify-token=verify")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void backsOffWhenTheAppDefinesItsOwnBean() {
        configured.withUserConfiguration(CustomParser.class).run(context -> {
            assertThat(context).hasSingleBean(WebhookPayloadParser.class);
            assertThat(context.getBean(WebhookPayloadParser.class)).isSameAs(CustomParser.INSTANCE);
        });
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomParser {
        static final WebhookPayloadParser INSTANCE = new WebhookPayloadParser(new ObjectMapper());

        @Bean
        WebhookPayloadParser customParser() {
            return INSTANCE;
        }
    }
}
