package com.springwa.core.inbound;

/**
 * How the webhook hands messages to the {@link InboundMessageHandler}.
 *
 * The default ({@link DirectInboundDispatcher}) calls the handler straight away, on the webhook's thread.
 * Replace it with your own bean to queue messages, process them in the background, or store them first
 * so nothing is lost if the app restarts mid-way.
 */
@FunctionalInterface
public interface InboundDispatcher {

    void dispatch(IncomingMessage message);
}
