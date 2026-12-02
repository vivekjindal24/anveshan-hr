package com.example.hrms.auth;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;

public interface UserRepository extends BaseRepository<User> {

    Optional<User> findBySubject(String subject);

    Optional<User> findByTenantIdAndUsername(String tenantId, String username);

    Optional<User> findByTenantIdAndEmployeeCode(String tenantId, String employeeCode);

    boolean existsByTenantIdAndUsername(String tenantId, String username);
}
