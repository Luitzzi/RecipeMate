package de.example.backend.service.keycloak;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import de.example.backend.service.exception.user.AccountDeletionFailedException;
import lombok.extern.slf4j.Slf4j;

/**
 * Calls the Keycloak Admin REST API with the service account of the "recipemate-backend" client
 * (client credentials grant, role "manage-users" of "realm-management").
 */
@Slf4j
@Component
public class KeycloakAdminClient {

    // runs inside the delete transaction, so don't wait forever
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(10);

    private final RestClient restClient;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    public KeycloakAdminClient(
            @Value("${keycloak.base-url}") String baseUrl,
            @Value("${keycloak.realm}") String realm,
            @Value("${keycloak.backend-client-id}") String clientId,
            @Value("${keycloak.backend-client-secret}") String clientSecret) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(READ_TIMEOUT);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    /**
     * Deletes the Keycloak account. An account that no longer exists counts as deleted.
     *
     * @throws AccountDeletionFailedException if Keycloak is not reachable or refuses the request
     */
    public void deleteUser(UUID userId) {
        String accessToken = requestAccessToken(userId);
        try {
            restClient.delete()
                    .uri("/admin/realms/{realm}/users/{id}", realm, userId)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Deleted Keycloak account {}", userId);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                log.info("Keycloak account {} was already deleted", userId);
                return;
            }
            throw new AccountDeletionFailedException(userId, ex);
        } catch (RestClientException ex) {
            throw new AccountDeletionFailedException(userId, ex);
        }
    }

    private String requestAccessToken(UUID userId) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        try {
            Map<?, ?> response = restClient.post()
                    .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            if (response == null || !(response.get("access_token") instanceof String token)) {
                throw new RestClientException("Keycloak returned no access token");
            }
            return token;
        } catch (RestClientException ex) {
            throw new AccountDeletionFailedException(userId, ex);
        }
    }
}
