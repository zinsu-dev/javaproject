package com.campuscourier.support;

import com.campuscourier.auth.security.JwtAuthenticationFilter;
import com.campuscourier.auth.security.SecurityConfig;
import com.campuscourier.auth.service.AuthService;
import com.campuscourier.auth.service.CustomUserDetailsService;
import com.campuscourier.auth.service.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Shared setup for @WebMvcTest slices. Spring Security's filter chain is
 * ACTIVE in slices (filters are not disabled), so every slice test needs
 * these pieces — inherited here once instead of repeated per class:
 *
 * - SecurityConfig + JwtAuthenticationFilter: the real chain under test.
 * - MockMvcSecurityTestConfig: keeps @WithMockUser authentication alive
 *   through the filter chain.
 * - @MockitoBean JwtService / CustomUserDetailsService: security
 *   collaborators with no test-slice beans of their own.
 * - @MockitoBean AuthService: injected by parcel/rider controllers to
 *   resolve the caller (unused slices simply ignore it).
 *
 * Each test then plays a role with @WithMockUser — or sends none, to
 * prove 401s.
 */
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, MockMvcSecurityTestConfig.class})
public abstract class ControllerSliceBase {

    @Autowired
    protected MockMvc mockMvc;

    /** Security chain dependency: token parsing (mocked — no crypto here). */
    @MockitoBean
    protected JwtService jwtService;

    /** Security chain dependency: user lookup for tokens (mocked). */
    @MockitoBean
    protected CustomUserDetailsService userDetailsService;

    /** Injected by parcel/rider controllers to resolve the caller. */
    @MockitoBean
    protected AuthService authService;
}
