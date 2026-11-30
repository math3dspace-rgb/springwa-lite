package com.springwa.core.inbound;

/**
 * One customer message, flattened out of Meta's nested webhook payload.
 *
 * @param messageId     Meta's ID (wamid...); used to ignore duplicates, since Meta retries deliveries
 * @param from          the customer's WhatsApp number, e.g. 27821234567
 * @param customerName  the name on their WhatsApp profile, may be null
 * @param phoneNumberId which of YOUR numbers received it; tells a multi-number app which business it's for
 * @param type          text, image, audio, button, ...
 * @param text          message body for text messages, otherwise null
 */
public record IncomingMessage(
        String messageId,
        String from,
        String customerName,
        String phoneNumberId,
        String type,
        String text
) {
    public boolean isText() {
        return "text".equals(type) && text != null && !text.isBlank();
    }
}
