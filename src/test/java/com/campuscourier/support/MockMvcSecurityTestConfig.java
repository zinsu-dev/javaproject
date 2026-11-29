package com.campuscourier.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

/**
 * Applies Spring Security's MockMvc configurer in @WebMvcTest slices.
 * Without it, @WithMockUser contexts are wiped by the security filter
 * chain (which resets the context per request) and every secured test
 * would 401. With it, the @WithMockUser authentication survives into
 * authorization — exactly like a real logged-in request.
 */
@TestConfiguration
public class MockMvcSecurityTestConfig {

    @Bean
    public MockMvcBuilderCustomizer springSecurityMockMvcCustomizer() {
        return builder -> builder.apply(SecurityMockMvcConfigurers.springSecurity());
    }
}
