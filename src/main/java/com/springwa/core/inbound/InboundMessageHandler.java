package com.springwa.core.inbound;

/**
 * What your app does with each customer message. This is the main extension point of SpringWA:
 * define one bean of this type and the webhook delivers every parsed message to it.
 *
 * If no bean is defined, SpringWA logs each message and ignores it.
 */
@FunctionalInterface
public interface InboundMessageHandler {

    void handle(IncomingMessage message);
}
