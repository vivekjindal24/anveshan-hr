package com.example.hrms;

import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.employee.EmployeeRepository;
import com.example.hrms.support.PostgresTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.persistence.EntityManager;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = HrmsApplication.class)
@ActiveProfiles({"web", "test"})
class RlsTenantIsolationTest extends PostgresTestSupport {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void setUp() {
        resetData();
    }

    @Test
    void applicationRoleCannotBypassRowLevelSecurity() {
        assertThat(querySingleValue(null, "select current_user")).isEqualTo(APP_USER);
        assertThat(querySingleValue(null,
                "select rolsuper::text || ':' || rolbypassrls::text from pg_roles where rolname = current_user"))
                .isEqualTo("false:false");
    }

    @Test
    void jpaTransactionsApplyTenantContext() {
        insertEmployee("DEFAULT", "EMP-JPA", "Jpa");
        insertEmployee("OTHER", "EMP-OTHER", "Other");

        TenantContext.set("DEFAULT");
        try {
            String setting = transactionTemplate.execute(status ->
                    (String) entityManager.createNativeQuery("select current_setting('app.tenant_id', true)")
                            .getSingleResult());
            Long count = transactionTemplate.execute(status -> employeeRepository.count());
            assertThat(setting).isEqualTo("DEFAULT");
            assertThat(count).isEqualTo(1L);
        } finally {
            TenantContext.clear();
        }
    }

    @Test
    void tenantPoliciesIsolateReads() {
        insertEmployee("DEFAULT", "EMP-DEFAULT", "Default");
        insertEmployee("OTHER", "EMP-OTHER", "Other");

        assertThat(countRows("DEFAULT", "employees", "true")).isEqualTo(1);
        assertThat(countRows("DEFAULT", "employees", "employee_code = 'EMP-DEFAULT'")).isEqualTo(1);
        assertThat(countRows("DEFAULT", "employees", "employee_code = 'EMP-OTHER'")).isZero();
        assertThat(countRows("OTHER", "employees", "employee_code = 'EMP-OTHER'")).isEqualTo(1);
        assertThat(countRows(null, "employees", "true")).isZero();
    }

    @Test
    void tenantPoliciesBlockCrossTenantWrites() {
        insertEmployee("DEFAULT", "EMP-DEFAULT", "Default");

        SQLException failure = expectSqlFailure("DEFAULT",
                "insert into employees (tenant_id, employee_code, first_name, status, created_at, updated_at, version)"
                        + " values ('OTHER', 'EMP-LEAK', 'Leak', 'ACTIVE', now(), now(), 0)");

        assertThat(failure.getMessage()).containsIgnoringCase("row-level security");
        assertThat(countRows("OTHER", "employees", "employee_code = 'EMP-LEAK'")).isZero();
    }

    @Test
    void tenantPoliciesBlockCrossTenantUpdatesAndDeletes() {
        insertEmployee("DEFAULT", "EMP-DEFAULT", "Default");
        insertEmployee("OTHER", "EMP-OTHER", "Other");

        assertThat(executeAsTenant("DEFAULT",
                "update employees set first_name = 'Hacked' where tenant_id = 'OTHER'")).isZero();
        assertThat(executeAsTenant("DEFAULT",
                "delete from employees where tenant_id = 'OTHER'")).isZero();

        assertThat(querySingleValue("OTHER",
                "select first_name from employees where employee_code = 'EMP-OTHER'")).isEqualTo("Other");
    }
}
