package com.example.hrms.auth;

import java.util.List;
import java.util.Set;

public record SessionResponse(String username, String fullName, String tenantId, String employeeCode,
                              Set<String> roles, List<String> permissions) {
}
