package com.springwa.core.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Settings from Meta's developer dashboard (WhatsApp > API Setup), under the prefix {@code springwa.whatsapp}.
 * Keep the real values in environment variables, not in application.yml; see .env.example.
 *
 * @param verifyToken   any secret string you invent; you type the same value into Meta's webhook settings
 * @param appSecret     App settings > Basic > App secret; used to check that webhook calls really come from Meta
 * @param accessToken   temporary (24h) or permanent system-user token
 * @param phoneNumberId the ID of the WhatsApp number that sends replies (not the phone number itself)
 * @param graphApiVersion Graph API version, e.g. v25.0; match what your dashboard shows
 */
@Validated
@ConfigurationProperties(prefix = "springwa.whatsapp")
public record WhatsAppProperties(
        @NotBlank String verifyToken,
        @NotBlank String appSecret,
        @NotBlank String accessToken,
        @NotBlank String phoneNumberId,
        @NotBlank String graphApiVersion
) {
}
