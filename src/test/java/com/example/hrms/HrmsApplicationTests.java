package com.example.hrms;

import com.example.hrms.support.PostgresTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = HrmsApplication.class)
@ActiveProfiles({"web", "test"})
class HrmsApplicationTests extends PostgresTestSupport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoadsAgainstMigratedPostgres() {
        assertThat(jdbcTemplate.queryForObject("select current_user", String.class)).isEqualTo(APP_USER);
        assertThat(jdbcTemplate.queryForObject(
                "select rolsuper from pg_roles where rolname = current_user", Boolean.class)).isFalse();
        assertThat(jdbcTemplate.queryForObject(
                "select version from flyway_schema_history order by installed_rank desc limit 1", String.class))
                .isEqualTo("3");
    }
}
