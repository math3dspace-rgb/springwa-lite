package com.springwa.core.webhook;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignatureVerifierTest {

    private final SignatureVerifier verifier = new SignatureVerifier("test-secret");
    private final byte[] body = "{\"object\":\"whatsapp_business_account\"}".getBytes(StandardCharsets.UTF_8);

    @Test
    void acceptsCorrectSignature() {
        assertTrue(verifier.isValid(body, verifier.sign(body)));
    }

    @Test
    void rejectsTamperedBody() {
        String signature = verifier.sign(body);
        byte[] tampered = "{\"object\":\"something_else\"}".getBytes(StandardCharsets.UTF_8);
        assertFalse(verifier.isValid(tampered, signature));
    }

    @Test
    void rejectsMissingOrMalformedHeader() {
        assertFalse(verifier.isValid(body, null));
        assertFalse(verifier.isValid(body, "md5=abc"));
        assertFalse(verifier.isValid(body, "sha256=not-hex"));
    }

    @Test
    void rejectsSignatureFromDifferentSecret() {
        String other = new SignatureVerifier("other-secret").sign(body);
        assertFalse(verifier.isValid(body, other));
    }
}
