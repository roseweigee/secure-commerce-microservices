package com.demo.order.controller;

import com.demo.order.config.SecurityConfig;
import com.demo.order.model.OrderEntity;
import com.demo.order.service.OrderService;
import com.demo.order.service.StockRedisService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Role-based access control for the order API.
 * PATCH /api/orders/{id}/status is admin-only; other order APIs only need a valid token.
 */
@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerSecurityTest {

    private static final String STATUS_URL = "/api/orders/o-1/status";

    @Autowired MockMvc mvc;
    @Autowired JwtAuthenticationConverter jwtConverter;

    @MockBean OrderService orderService;
    @MockBean StockRedisService stockRedisService;
    @MockBean JwtDecoder jwtDecoder;   // tokens are injected by jwt(), so no real Keycloak is needed

    @Test
    void updateStatus_withoutToken_returns401() throws Exception {
        mvc.perform(patch(STATUS_URL).param("status", "CANCELLED"))
           .andExpect(status().isUnauthorized());
    }

    @Test
    void updateStatus_asUser_returns403() throws Exception {
        mvc.perform(patch(STATUS_URL).param("status", "CANCELLED")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_user"))))
           .andExpect(status().isForbidden());
    }

    @Test
    void updateStatus_asAdmin_returns200() throws Exception {
        when(orderService.updateStatus(eq("o-1"), any())).thenReturn(new OrderEntity());
        mvc.perform(patch(STATUS_URL).param("status", "CANCELLED")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_admin"))))
           .andExpect(status().isOk());
    }

    @Test
    void getOrder_asUser_isStillAllowed() throws Exception {
        when(orderService.getOrder("o-1")).thenReturn(new OrderEntity());
        mvc.perform(get("/api/orders/o-1")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_user"))))
           .andExpect(status().isOk());
    }

    @Test
    void keycloakRealmRoles_areMappedToSpringAuthorities() {
        Jwt token = Jwt.withTokenValue("t").header("alg", "none").subject("admin-user")
                .claim("realm_access", Map.of("roles", List.of("user", "admin")))
                .build();
        List<String> authorities = jwtConverter.convert(token).getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).toList();
        assertThat(authorities).containsExactlyInAnyOrder("ROLE_user", "ROLE_admin");
    }
}
