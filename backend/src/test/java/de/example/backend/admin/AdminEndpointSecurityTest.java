package de.example.backend.admin;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * /api/admin/** is only open to tokens with the role ADMIN. This URL rule is the only barrier for these endpoints.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminEndpointSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private S3Client s3Client;

    @Test
    void withoutToken_isUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void normalUser_isForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(userToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_getsTheUsers() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                        .with(userToken().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }

    private static JwtRequestPostProcessor userToken() {
        // Subject must be a UUID: the provisioning filter creates the user from it
        return jwt().jwt(token -> token.subject(UUID.randomUUID().toString()));
    }
}
