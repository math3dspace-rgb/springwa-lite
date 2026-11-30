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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestClient;

/**
 * Entry point of SpringWA Lite. Spring Boot finds it through
 * META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports, so an app only has to
 * add the dependency and set the springwa.whatsapp.* properties.
 *
 * Every bean is @ConditionalOnMissingBean: an app (or a test) that defines its own bean of the same type wins.
 *
 * Library rule: register beans here, never with @ComponentScan, @EntityScan or @EnableJpaRepositories,
 * because those would replace the application's own scanning.
 */
@AutoConfiguration
@EnableConfigurationProperties(WhatsAppProperties.class)
public class SpringwaCoreAutoConfiguration {

    private static final Logger log = LoggerFactory.getLogger(SpringwaCoreAutoConfiguration.class);

    @Bean
    @ConditionalOnMissingBean
    SignatureVerifier signatureVerifier(WhatsAppProperties props) {
        return new SignatureVerifier(props.appSecret());
    }

    @Bean
    @ConditionalOnMissingBean
    WebhookPayloadParser webhookPayloadParser(ObjectProvider<ObjectMapper> objectMapper) {
        // Use the app's configured ObjectMapper when there is one.
        return new WebhookPayloadParser(objectMapper.getIfAvailable(ObjectMapper::new));
    }

    @Bean
    @ConditionalOnMissingBean
    WhatsAppClient whatsAppClient(WhatsAppProperties props, ObjectProvider<RestClient.Builder> restClientBuilder) {
        // Spring Boot's builder carries the app's HTTP settings (timeouts, proxies, observability) when available.
        return new WhatsAppClient(props, restClientBuilder.getIfAvailable(RestClient::builder));
    }

    /** Used only when the app defines no handler of its own: logs each message and ignores it. */
    @Bean
    @ConditionalOnMissingBean
    InboundMessageHandler inboundMessageHandler() {
        return message -> log.info("No InboundMessageHandler bean defined; ignoring message {} of type {}",
                message.messageId(), message.type());
    }

    @Bean
    @ConditionalOnMissingBean
    InboundDispatcher inboundDispatcher(InboundMessageHandler handler) {
        return new DirectInboundDispatcher(handler);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    WebhookController webhookController(WhatsAppProperties props,
                                        SignatureVerifier signatureVerifier,
                                        WebhookPayloadParser parser,
                                        InboundDispatcher dispatcher) {
        return new WebhookController(props, signatureVerifier, parser, dispatcher);
    }
}
