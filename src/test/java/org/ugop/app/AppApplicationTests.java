
package org.ugop.app;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        // Configuration d'une base H2 temporaire pour les tests
        "spring.datasource.url=jdbc:h2:mem:ugop_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",

        // Création automatique des tables par Hibernate
        "spring.jpa.hibernate.ddl-auto=create-drop",

        // Pas de migration Flyway dans cette base de test
        "spring.flyway.enabled=false",

        // Configuration nécessaire au démarrage de l'application
        "spring.ai.openai.api-key=test-api-key",
        "jwt.secret-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "jwt.expiration-ms=86400000"
})
class AppApplicationTests {

    @Test
    void contextLoads() {
    }

}
