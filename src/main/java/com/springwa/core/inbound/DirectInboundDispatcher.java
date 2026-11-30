package com.springwa.core.inbound;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default dispatcher: calls the handler immediately, on the webhook's request thread.
 *
 * Meta expects a quick 200 response, so a handler that does slow work (calling an AI, sending replies)
 * should run it in the background, for example with {@code @Async}, or the app should provide a different
 * {@link InboundDispatcher}.
 *
 * A failing handler is logged and does not fail the webhook call: answering with an error would make Meta
 * redeliver the whole batch, including messages that were already handled.
 */
public class DirectInboundDispatcher implements InboundDispatcher {

    private static final Logger log = LoggerFactory.getLogger(DirectInboundDispatcher.class);

    private final InboundMessageHandler handler;

    public DirectInboundDispatcher(InboundMessageHandler handler) {
        this.handler = handler;
    }

    @Override
    public void dispatch(IncomingMessage message) {
        try {
            handler.handle(message);
        } catch (RuntimeException e) {
            log.error("Handler failed for message {}", message.messageId(), e);
        }
    }
}
