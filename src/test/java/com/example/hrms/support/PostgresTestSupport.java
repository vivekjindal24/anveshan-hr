package com.example.hrms.support;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public abstract class PostgresTestSupport {

    protected static final String APP_USER = "hrms_test_app";
    protected static final String APP_PASSWORD = "hrms_test_app_password";

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:17-alpine"))
                    .withDatabaseName("hrms")
                    .withUsername("postgres")
                    .withPassword("postgres");

    static {
        POSTGRES.start();
        try (Connection connection = superuserConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("create role " + APP_USER + " login password '" + APP_PASSWORD
                    + "' nosuperuser nocreatedb nocreaterole");
            statement.execute("grant connect on database hrms to " + APP_USER);
            statement.execute("grant usage, create on schema public to " + APP_USER);
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to provision the application database role", exception);
        }
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", () -> APP_USER);
        registry.add("spring.datasource.password", () -> APP_PASSWORD);
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> 6);
        registry.add("spring.flyway.enabled", () -> true);
        registry.add("app.seed.enabled", () -> false);
        registry.add("app.security.token-key", () -> "test-token-key-that-is-long-enough");
        registry.add("app.storage.encryption-key", () -> "test-storage-key-that-is-long-enough");
        registry.add("app.storage.path", () -> "./target/test-files");
        registry.add("app.esign.fixed-otp", () -> "123456");
    }

    protected static Connection superuserConnection() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), "postgres", "postgres");
    }

    protected static Connection applicationConnection() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), APP_USER, APP_PASSWORD);
    }

    protected static void resetData() {
        try (Connection connection = applicationConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("truncate table audit_events, outbox_events, esign_envelopes, document_instances,"
                    + " onboarding_tasks, onboarding_cases, offers, workflow_instances,"
                    + " employee_import_jobs, employee_compensation_history,"
                    + " employee_job_history, approval_tasks, documents, employees, app_users,"
                    + " cost_centers, positions, job_profiles, grades, job_families, locations, org_units"
                    + " cascade");
            statement.execute("insert into tenants (code, name) values ('OTHER', 'Other Tenant')"
                    + " on conflict (code) do nothing");
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to reset test data", exception);
        }
    }

    protected static long insertEmployee(String tenantId, String employeeCode, String firstName) {
        String sql = "insert into employees (tenant_id, employee_code, first_name, last_name, status,"
                + " created_at, updated_at, version) values (?, ?, ?, 'Test', 'ACTIVE', now(), now(), 0)"
                + " returning id";
        try (Connection connection = applicationConnection()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantId);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, tenantId);
                statement.setString(2, employeeCode);
                statement.setString(3, firstName);
                try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    long id = result.getLong(1);
                    connection.commit();
                    return id;
                }
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to insert employee " + employeeCode, exception);
        }
    }

    protected static long insertUser(String tenantId, String subject, String username, String... roles) {
        String sql = "insert into app_users (tenant_id, keycloak_subject, username, email, full_name,"
                + " status, created_at, updated_at, version)"
                + " values (?, ?, ?, ?, ?, 'ACTIVE', now(), now(), 0) returning id";
        try (Connection connection = applicationConnection()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantId);
            long id;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, tenantId);
                statement.setString(2, subject);
                statement.setString(3, username);
                statement.setString(4, username + "@example.com");
                statement.setString(5, username);
                try (ResultSet result = statement.executeQuery()) {
                    result.next();
                    id = result.getLong(1);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "insert into user_roles (user_id, role) values (?, ?)")) {
                for (String role : roles) {
                    statement.setLong(1, id);
                    statement.setString(2, role);
                    statement.addBatch();
                }
                statement.executeBatch();
            }
            connection.commit();
            return id;
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to insert app user " + username, exception);
        }
    }

    protected static int countRows(String tenantId, String table, String where) {
        try (Connection connection = applicationConnection()) {
            connection.setAutoCommit(false);
            if (tenantId != null) {
                setTenant(connection, tenantId);
            }
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("select count(*) from " + table + " where " + where)) {
                result.next();
                connection.commit();
                return result.getInt(1);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Unable to count rows in " + table, exception);
        }
    }

    protected static int executeAsTenant(String tenantId, String sql) {
        try (Connection connection = applicationConnection()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantId);
            try (Statement statement = connection.createStatement()) {
                int updated = statement.executeUpdate(sql);
                connection.commit();
                return updated;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("SQL failed for tenant " + tenantId, exception);
        }
    }

    protected static SQLException expectSqlFailure(String tenantId, String sql) {
        try (Connection connection = applicationConnection()) {
            connection.setAutoCommit(false);
            setTenant(connection, tenantId);
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(sql);
                connection.commit();
                throw new AssertionError("Expected SQL to fail but it succeeded: " + sql);
            }
        } catch (SQLException exception) {
            return exception;
        }
    }

    protected static String querySingleValue(String tenantId, String sql) {
        try (Connection connection = applicationConnection()) {
            connection.setAutoCommit(false);
            if (tenantId != null) {
                setTenant(connection, tenantId);
            }
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(sql)) {
                result.next();
                String value = result.getString(1);
                connection.commit();
                return value;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("SQL failed: " + sql, exception);
        }
    }

    protected static RequestPostProcessor oidcLogin(String subject, String username, String tenantId,
                                                    String... authorities) {
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", subject);
        claims.put("preferred_username", username);
        claims.put("email", username + "@example.com");
        claims.put("tenant_id", tenantId);
        OidcIdToken idToken = new OidcIdToken("test-id-token", Instant.now(),
                Instant.now().plusSeconds(300), claims);
        List<GrantedAuthority> granted = new ArrayList<>();
        for (String authority : authorities) {
            granted.add(new SimpleGrantedAuthority(authority));
        }
        OidcUser oidcUser = new DefaultOidcUser(granted, idToken);
        OAuth2AuthenticationToken authentication =
                new OAuth2AuthenticationToken(oidcUser, granted, "keycloak");
        return SecurityMockMvcRequestPostProcessors.authentication(authentication);
    }

    private static void setTenant(Connection connection, String tenantId) throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement("select set_config('app.tenant_id', ?, true)")) {
            statement.setString(1, tenantId);
            statement.execute();
        }
    }
}
