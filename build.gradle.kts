plugins {
	java
	id("org.springframework.boot") version "3.3.5"
	id("io.spring.dependency-management") version "1.1.6"
	jacoco
	checkstyle
	id("com.github.spotbugs") version "6.0.26"
}

group = "org.ugop"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(21)
	}
}

repositories {
	mavenCentral()
	maven { url = uri("https://repo.spring.io/milestone") }
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-web")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.flywaydb:flyway-core")
	implementation("org.flywaydb:flyway-database-postgresql")
	developmentOnly("org.springframework.boot:spring-boot-docker-compose")
	runtimeOnly("org.postgresql:postgresql")
	testImplementation("org.springframework.boot:spring-boot-starter-test")
	testImplementation("org.springframework.security:spring-security-test")
	testRuntimeOnly("com.h2database:h2")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Swagger UI / OpenAPI Documentation
	implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.6.0")

	implementation("org.springframework.boot:spring-boot-starter-security")
	implementation("io.jsonwebtoken:jjwt-api:0.12.5")
	runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.5")
	runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.5")

	// Lombok (Gestion des annotations @Getter, @Setter, @RequiredArgsConstructor, etc.)
	compileOnly("org.projectlombok:lombok")
	annotationProcessor("org.projectlombok:lombok")

	// Dépendance Spring AI OpenAI
	implementation("org.springframework.ai:spring-ai-openai-spring-boot-starter")
}

tasks.withType<Test> {
	useJUnitPlatform()
	finalizedBy(tasks.jacocoTestReport)
}

checkstyle {
	toolVersion = "10.17.0"
}

tasks.withType<Checkstyle> {
	isIgnoreFailures = true
}

spotbugs {
	ignoreFailures.set(true)
}

val coverageExclusions = listOf(
	"**/api/dto/**",
	"**/infrastructure/persistence/*Entity.class",
	"**/infrastructure/persistence/Activity.class",
	"**/infrastructure/persistence/ActivitySession.class",
	"**/infrastructure/persistence/SessionAttendance.class",
	"**/config/**",
	"**/*Configuration.class",
	"**/*Config.class",
	"**/UgopApplication.class"
)

tasks.jacocoTestReport {
	dependsOn(tasks.test)
	reports {
		html.required = true
		xml.required = true
		csv.required = false
	}
	classDirectories.setFrom(files(classDirectories.files.map { directory ->
		fileTree(directory) {
			exclude(coverageExclusions)
		}
	}))
}

tasks.jacocoTestCoverageVerification {
	classDirectories.setFrom(files(sourceSets.main.get().output.asFileTree.matching {
		include("org/ugop/app/application/service/ActivityService.class")
		exclude(coverageExclusions)
	}))
	violationRules {
		rule {
			element = "CLASS"
			includes = listOf("org.ugop.app.application.service.ActivityService")
			limit {
				counter = "INSTRUCTION"
				value = "COVEREDRATIO"
				minimum = "0.80".toBigDecimal()
			}
		}
	}
}

tasks.check {
	dependsOn(tasks.jacocoTestCoverageVerification)
}

dependencyManagement {
	imports {
		mavenBom("org.springframework.ai:spring-ai-bom:1.0.0-M3")
	}
}
