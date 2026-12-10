package com.stridex;

import com.stridex.repository.AthleteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "app.jwt.secret=StrideXFlywayMySqlTestSecretKeyMustBeAtLeast32BytesLong2026"
})
@Testcontainers
class FlywayMySqlSchemaTest {

    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @Autowired
    private AthleteRepository athleteRepository;

    @Test
    void contextStartsWithFlywayMigrationAndHibernateValidateOnCleanMySql() {
        assertThat(athleteRepository.count()).isZero();
    }
}
