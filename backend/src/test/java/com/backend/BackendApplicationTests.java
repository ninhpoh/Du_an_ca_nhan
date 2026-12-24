package com.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class BackendApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    void shouldCreateAllSchemaTablesViaFlyway() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT LOWER(table_name) FROM information_schema.tables WHERE LOWER(table_schema) = 'public'",
                String.class
        );

        assertThat(tables).contains(
                "app_user",
                "user_preference",
                "destination",
                "place",
                "trip",
                "trip_member",
                "itinerary",
                "itinerary_day",
                "activity",
                "itinerary_version",
                "expense",
                "ai_conversation",
                "ai_message"
        );
    }

}
