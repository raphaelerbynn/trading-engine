package org.example.services;

import java.time.Duration;
import java.util.List;

import org.example.dtos.ApiResponse;
import org.example.dtos.RegisterDTO;
import org.example.dtos.UserDTO;
import org.example.entities.User;
import org.example.enums.Status;
import org.example.exceptions.ServiceUnavailableException;
import org.example.exceptions.UserNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import jakarta.annotation.PostConstruct;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

@Component
public class UserServiceClient {

    private static final Logger log = LoggerFactory.getLogger(UserServiceClient.class);

    @Value("${users.endpoint.baseurl}")
    private String baseUrl;

    @Value("${users.endpoint.health-check-enabled:false}")
    private boolean healthCheckEnabled;

    @Value("${users.endpoint.connection-timeout:5000}")
    private int connectionTimeout;

    @Value("${users.endpoint.startup-retry-attempts:3}")
    private int startupRetryAttempts;

    private WebClient webClient;
    private volatile boolean serviceAvailable = false;

    @PostConstruct
    public void init() {
        validateConfiguration();
        initializeWebClient();
        if (healthCheckEnabled) {
            testConnection();
        } else {
            log.info("Health check disabled, skipping connection test");
            serviceAvailable = true;
        }
    }

    private void validateConfiguration() {
        if (!StringUtils.hasText(baseUrl)) {
            throw new IllegalStateException(
                    "users.endpoint.baseurl is not configured. Please set USERS_ENDPOINT_URL environment variable. " +
                            "Example: http://user-service:8080/users or http://localhost:8080/users");
        }

        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
            throw new IllegalStateException(
                    "users.endpoint.baseurl must start with http:// or https://. Current value: " + baseUrl);
        }

        log.info("User service base URL configured: {}", baseUrl);
    }

    private void initializeWebClient() {
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    private void testConnection() {
        log.info("Testing connection to user service at: {}", baseUrl);

        // Try a simple GET to /users endpoint
        webClient.get()
                .uri("/actuator/health")
                .retrieve()
                .toBodilessEntity()
                .timeout(Duration.ofMillis(connectionTimeout))
                .retryWhen(Retry.fixedDelay(startupRetryAttempts, Duration.ofSeconds(2))
                        .doBeforeRetry(signal -> log.warn("Retry attempt {} to connect to user service",
                                signal.totalRetries() + 1)))
                .doOnSuccess(response -> {
                    serviceAvailable = true;
                    log.info("✓ Successfully connected to user service at {}", baseUrl);
                })
                .doOnError(error -> {
                    serviceAvailable = false;
                    log.error("✗ Failed to connect to user service at {}: {}", baseUrl, error.getMessage());
                    log.error("The gateway will start, but requests will fail until user service is available.");
                })
                .subscribe();
    }

    public Mono<Void> checkServiceHealth() {
        if (!healthCheckEnabled) {
            return Mono.empty();
        }

        return webClient.get()
                .uri("/actuator/health")
                .retrieve()
                .toBodilessEntity()
                .timeout(Duration.ofMillis(connectionTimeout))
                .then()
                .doOnSuccess(v -> {
                    if (!serviceAvailable) {
                        serviceAvailable = true;
                        log.info("User service is now available");
                    }
                })
                .doOnError(e -> {
                    if (serviceAvailable) {
                        serviceAvailable = false;
                        log.error("User service became unavailable: {}", e.getMessage());
                    }
                })
                .onErrorResume(e -> Mono.empty());
    }

    /**
     * Get user by email - calls /validate endpoint which returns
     * UserDTO
     */
    public Mono<User> getUserByEmail(String email) {
        ParameterizedTypeReference<ApiResponse<UserDTO>> responseType = new ParameterizedTypeReference<>() {
        };

        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/users/validate")
                        .queryParam("email", email)
                        .build())
                .retrieve()
                .onStatus(
                        status -> status == HttpStatus.NOT_FOUND,
                        response -> Mono.error(
                                new UserNotFoundException(String.format("User not found: %s", email))))
                .onStatus(
                        status -> status.value() == 502 || status.value() == 503,
                        response -> Mono.error(new ServiceUnavailableException("User service unavailable")))
                .bodyToMono(responseType)
                .timeout(Duration.ofSeconds(10))
                .map(apiResponse -> {
                    if (apiResponse.status() == Status.ERROR) {
                        throw new UserNotFoundException("User not found in response");
                    }
                    UserDTO userLogin = apiResponse.data();
                    if (userLogin == null) {
                        throw new UserNotFoundException("No user data found");
                    }

                    // Map to User entity with MD5 password hash
                    User user = new User();
                    user.setEmail(userLogin.email());
                    user.setPassword(userLogin.password()); // This is MD5 hash from DB
                    user.setFullName(""); // Not available from validate endpoint
                    user.setId(""); // Not available from validate endpoint

                    return user;
                })
                .doOnError(WebClientResponseException.class, e -> log.error("HTTP {} error validating user {}: {}",
                        e.getStatusCode(), email, e.getResponseBodyAsString()))
                .doOnError(e -> log.error("Error validating user {}: {}", email, e.getMessage()))
                .onErrorMap(this::mapWebClientException);
    }

    /**
     * Create new user - calls POST /users endpoint
     */
    public Mono<User> signupUser(RegisterDTO registerRequest) {

        ParameterizedTypeReference<ApiResponse<List<UserDTO>>> responseType = new ParameterizedTypeReference<>() {
        };

        return webClient.post()
                .uri("/users")
                .bodyValue(registerRequest)
                .retrieve()
                .onStatus(
                        status -> status == HttpStatus.BAD_REQUEST,
                        response -> response.bodyToMono(String.class)
                                .flatMap(errorMsg -> Mono.error(
                                        new IllegalArgumentException("Invalid user data: " + errorMsg))))
                .onStatus(
                        status -> status == HttpStatus.CONFLICT,
                        response -> response.bodyToMono(String.class)
                                .flatMap(errorMsg -> Mono.error(
                                        new IllegalStateException("User already exists"))))
                .onStatus(
                        status -> status.value() == 502 || status.value() == 503,
                        response -> Mono.error(new ServiceUnavailableException("User service unavailable")))
                .bodyToMono(responseType)
                .timeout(Duration.ofSeconds(10))
                .map(apiResponse -> {
                    if (apiResponse.status() == Status.ERROR) {
                        throw new IllegalStateException("Failed to create user: " + apiResponse.message());
                    }
                    List<UserDTO> list = apiResponse.data();
                    if (list.isEmpty()) {
                        throw new IllegalStateException("No user data returned from signup");
                    }
                    UserDTO createdUser = list.get(0);
                    User user = new User();
                    user.setId(createdUser.id());
                    user.setEmail(createdUser.email());
                    user.setFullName(createdUser.fullname());
                    user.setPassword(createdUser.password());

                    return user;
                })
                .doOnError(WebClientResponseException.class, e -> log.error("HTTP {} error signing up user: {}",
                        e.getStatusCode(), e.getResponseBodyAsString()))
                .doOnError(e -> log.error("Error signing up user: {}", e.getMessage()))
                .onErrorMap(this::mapWebClientException);
    }

    private Throwable mapWebClientException(Throwable e) {
        if (e instanceof WebClientResponseException.ServiceUnavailable ||
                e instanceof WebClientResponseException.BadGateway) {
            return new ServiceUnavailableException("User service is temporarily unavailable", e);
        }
        if (e.getMessage() != null && (e.getMessage().contains("Connection refused") ||
                e.getMessage().contains("Host is not specified"))) {
            serviceAvailable = false;
            return new ServiceUnavailableException(
                    "Cannot connect to user service at " + baseUrl + ". Service may be down.", e);
        }
        return e;
    }

    public boolean isServiceAvailable() {
        return serviceAvailable;
    }
}
