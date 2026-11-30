package com.springwa.core.webhook;

import com.springwa.core.config.WhatsAppProperties;
import com.springwa.core.inbound.InboundDispatcher;
import com.springwa.core.inbound.IncomingMessage;
import com.springwa.core.inbound.WebhookPayloadParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

/**
 * The endpoint Meta calls. The path is {@code springwa.webhook.path}, default {@code /webhook}; it must match
 * the callback URL in Meta's WhatsApp > Configuration settings.
 *
 * Registered as a bean by SpringwaCoreAutoConfiguration.
 */
@RestController
@RequestMapping("${springwa.webhook.path:/webhook}")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final WhatsAppProperties props;
    private final SignatureVerifier signatureVerifier;
    private final WebhookPayloadParser parser;
    private final InboundDispatcher dispatcher;

    public WebhookController(WhatsAppProperties props,
                             SignatureVerifier signatureVerifier,
                             WebhookPayloadParser parser,
                             InboundDispatcher dispatcher) {
        this.props = props;
        this.signatureVerifier = signatureVerifier;
        this.parser = parser;
        this.dispatcher = dispatcher;
    }

    /**
     * Meta calls this once when you click "Verify and save" in the webhook settings.
     * Reply with hub.challenge as plain text if the token matches, otherwise 403.
     */
    @GetMapping(produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> verify(@RequestParam(name = "hub.mode", required = false) String mode,
                                         @RequestParam(name = "hub.verify_token", required = false) String token,
                                         @RequestParam(name = "hub.challenge", required = false) String challenge) {
        if ("subscribe".equals(mode) && props.verifyToken().equals(token) && challenge != null) {
            log.info("Webhook verified by Meta");
            return ResponseEntity.ok(challenge);
        }
        log.warn("Webhook verification failed (mode={}, token matched={})", mode, props.verifyToken().equals(token));
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    /**
     * Meta POSTs every incoming message (and delivery receipts) here.
     * The body is taken as raw bytes because the signature is computed over the exact bytes Meta sent.
     * Always answer 200 quickly; otherwise Meta retries.
     */
    @PostMapping
    public ResponseEntity<Void> receive(@RequestBody byte[] rawBody,
                                        @RequestHeader(name = "X-Hub-Signature-256", required = false) String signature) {
        if (!signatureVerifier.isValid(rawBody, signature)) {
            log.warn("Rejected webhook call with missing or invalid signature");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            List<IncomingMessage> messages = parser.parse(rawBody);
            for (IncomingMessage message : messages) {
                dispatcher.dispatch(message);
            }
        } catch (IOException e) {
            log.error("Could not parse webhook body", e);
        }
        return ResponseEntity.ok().build();
    }
}
