package com.cohort.api.controller;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cohort.api.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/** A host like Render ends HTTPS at a proxy, so the redirect address sent to the provider must come from its headers. */
@SpringBootTest(properties = {
        "app.oauth.google.client-id=test-google-id",
        "app.oauth.google.client-secret=test-google-secret"})
@AutoConfigureMockMvc
@Import(AbstractIntegrationTest.ContainerConfig.class)
class OAuthBehindProxyIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void aConfiguredProviderIsListed() throws Exception {
        mockMvc.perform(get("/api/v1/auth/oauth/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providers[0]").value("google"));
    }

    @Test
    void theRedirectAddressUsesThePublicHttpsHostFromTheProxy() throws Exception {
        mockMvc.perform(get("/oauth2/authorization/google")
                        .header("X-Forwarded-Proto", "https")
                        .header("X-Forwarded-Host", "cohort-api.onrender.com")
                        .header("X-Forwarded-Port", "443"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", allOf(
                        startsWith("https://accounts.google.com/o/oauth2/v2/auth"),
                        containsString("client_id=test-google-id"),
                        containsString("redirect_uri=https://cohort-api.onrender.com/login/oauth2/code/google"))));
    }
}
