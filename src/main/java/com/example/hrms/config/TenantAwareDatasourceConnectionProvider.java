package com.example.hrms.config;

import com.example.hrms.common.TenantContext;
import org.hibernate.engine.jdbc.connections.internal.DatasourceConnectionProviderImpl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class TenantAwareDatasourceConnectionProvider extends DatasourceConnectionProviderImpl {

    private static final String SET_TENANT = "select set_config('app.tenant_id', ?, false)";

    @Override
    public Connection getConnection() throws SQLException {
        Connection connection = super.getConnection();
        applyTenant(connection, TenantContext.hasTenant() ? TenantContext.currentTenant() : "");
        return connection;
    }

    @Override
    public void closeConnection(Connection connection) throws SQLException {
        try {
            if (!connection.isClosed()) {
                applyTenant(connection, "");
            }
        } catch (SQLException ignored) {
            // The pooled connection is being discarded; closing it below is what matters.
        } finally {
            super.closeConnection(connection);
        }
    }

    private void applyTenant(Connection connection, String tenantId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SET_TENANT)) {
            statement.setString(1, tenantId);
            statement.execute();
        }
    }
}
