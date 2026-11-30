package com.springwa.core;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

/**
 * Smallest possible app for core's tests. Deliberately no component scanning: every SpringWA bean must come
 * from SpringwaCoreAutoConfiguration, exactly as it will in a buyer's app.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
public class CoreTestApplication {
}
