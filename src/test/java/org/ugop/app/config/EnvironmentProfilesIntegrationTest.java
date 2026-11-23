package org.ugop.app.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.ugop.app.infrastructure.config.AdminDataInitializer;
import org.ugop.app.infrastructure.persistence.Role;
import org.ugop.app.infrastructure.persistence.UserEntity;
import org.ugop.app.infrastructure.persistence.UserRepository;
import org.ugop.app.infrastructure.security.JwtService;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "SPRING_DATASOURCE_URL=jdbc:h2:mem:profiles;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "SPRING_DATASOURCE_USERNAME=sa",
                "SPRING_DATASOURCE_PASSWORD=",
                "spring.datasource.url=jdbc:h2:mem:profiles;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.flyway.enabled=false",
                "JWT_SECRET_KEY=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
                "JWT_EXPIRATION_MS=259200000",
                "CORS_ALLOWED_ORIGINS=https://ugop.example",
                "spring.ai.openai.api-key=test-api-key"
        })
@ActiveProfiles("staging")
abstract class StagingProfileTest {

    @MockBean
    private AdminDataInitializer adminDataInitializer;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void stagingExposesHealthAndOpenApi() throws Exception {
        ResponseEntity<String> health = restTemplate.getForEntity("/actuator/health", String.class);
        ResponseEntity<String> apiDocs = restTemplate.getForEntity("/v3/api-docs", String.class);

        assertThat(health.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(health.getBody()).contains("\"status\":\"UP\"");
        assertThat(apiDocs.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(apiDocs.getBody()).contains("\"openapi\"");
        assertThat(apiDocs.getBody())
                .contains("\"title\":\"UGOP API\"")
                .contains("\"version\":\"v1\"")
                .contains("\"description\":\"API de gestion UGOP\"")
                .contains("\"bearerAuth\"")
                .contains("\"scheme\":\"bearer\"")
                .contains("\"bearerFormat\":\"JWT\"");

        JsonNode openApi = objectMapper.readTree(apiDocs.getBody());
        JsonNode postMember = openApi.path("paths").path("/api/v1/members").path("post");
        JsonNode multipartSchema = postMember.path("requestBody").path("content")
                .path("multipart/form-data").path("schema");
        JsonNode memberProperties = openApi.path("components").path("schemas")
                .path("CreateMemberRequest").path("properties");

        JsonNode registrationFormSchema = multipartSchema.path("properties").path("registrationForm");
        assertThat(registrationFormSchema.path("type").asText()).isEqualTo("string");
        assertThat(registrationFormSchema.path("format").asText()).isEqualTo("binary");
        assertThat(multipartSchema.path("properties").has("member")).isTrue();
        assertThat(memberProperties.has("sejour")).isTrue();
        assertThat(memberProperties.has("familyId")).isFalse();
        assertThat(memberProperties.has("membershipStatus")).isFalse();
    }

    @Test
    void memberListRequiresJwtAndAllowsOnlyAuthorizedRoles() {
        ResponseEntity<String> anonymousResponse = restTemplate.getForEntity("/api/v1/members", String.class);
        assertThat(anonymousResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        UserEntity admin = createEnabledUser(Role.ADMIN);
        ResponseEntity<String> adminResponse = requestMembers(admin);
        assertThat(adminResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        UserEntity collaborator = createEnabledUser(Role.COLLABORATOR);
        ResponseEntity<String> collaboratorResponse = requestMembers(collaborator);
        assertThat(collaboratorResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        UserEntity externalUser = createEnabledUser(Role.EXTERNAL_USER);
        ResponseEntity<String> externalUserResponse = requestMembers(externalUser);
        assertThat(externalUserResponse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private UserEntity createEnabledUser(Role role) {
        String email = UUID.randomUUID() + "@example.com";
        return userRepository.saveAndFlush(UserEntity.builder()
                .email(email)
                .password("not-used-by-this-test")
                .firstName("Test")
                .lastName("User")
                .phone("0600000000")
                .role(role)
                .enabled(true)
                .lastPasswordResetDate(Instant.now())
                .build());
    }

    private ResponseEntity<String> requestMembers(UserEntity user) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtService.generateToken(user.getEmail(), user.getRole().name()));
        return restTemplate.exchange(
                "/api/v1/members",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class
        );
    }
}

class EnvironmentProfilesIntegrationTest extends StagingProfileTest {}
