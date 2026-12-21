package de.example.backend.user;

import de.example.backend.entity.user.UserEntity;
import de.example.backend.recipe.DataSchemaTestUtils;
import de.example.backend.repository.UserRepository;
import de.example.backend.service.UserService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The preferences wizard is shown until the user finished or skipped it once.
 */
@SpringBootTest
@Transactional
class UserOnboardingTest {

    @Autowired
    private UserService userService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private DataSchemaTestUtils dataSchemaTestUtils;
    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private S3Client s3Client;

    private UserEntity user;

    @BeforeEach
    void setUp() {
        user = new UserEntity(UUID.randomUUID());
        entityManager.persist(user);
        dataSchemaTestUtils.flushAndClear();
        loginAs(user.getId());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void newUser_hasNotCompletedOnboarding() {
        assertThat(userService.getCurrentAccount().isOnboardingCompleted()).isFalse();
    }

    @Test
    void completeOnboarding_marksItAsCompleted() {
        assertThat(userService.completeOnboarding(user.getId()).isOnboardingCompleted()).isTrue();
        dataSchemaTestUtils.flushAndClear();

        assertThat(userService.getCurrentAccount().isOnboardingCompleted()).isTrue();
    }

    @Test
    void completeOnboarding_twice_keepsTheFirstTimestamp() {
        userService.completeOnboarding(user.getId());
        dataSchemaTestUtils.flushAndClear();
        Instant first = userRepository.findById(user.getId()).orElseThrow().getOnboardingCompletedAt();

        userService.completeOnboarding(user.getId());
        dataSchemaTestUtils.flushAndClear();

        assertThat(userRepository.findById(user.getId()).orElseThrow().getOnboardingCompletedAt()).isEqualTo(first);
    }

    @Test
    void account_isAdminOnlyWithTheAdminRole() {
        assertThat(userService.getCurrentAccount().isAdmin()).isFalse();

        loginAs(user.getId(), "ROLE_ADMIN");

        assertThat(userService.getCurrentAccount().isAdmin()).isTrue();
    }

    private void loginAs(UUID userId, String... authorities) {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(userId.toString())
                .build();
        List<SimpleGrantedAuthority> granted = Arrays.stream(authorities)
                .map(SimpleGrantedAuthority::new)
                .toList();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, granted));
    }
}
