package com.example.hrms.auth;

import com.example.hrms.common.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping
    public Page<UserView> list(Pageable pageable) {
        return userRepository.findByTenantId(
                        com.example.hrms.common.TenantContext.currentTenant(), pageable)
                .map(UserView::from);
    }

    @GetMapping("/{id}")
    public UserView get(@PathVariable Long id) {
        return UserView.from(find(id));
    }

    @PatchMapping("/{id}/status")
    public UserView updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        User user = find(id);
        user.setStatus(request.status());
        return UserView.from(userRepository.save(user));
    }

    private User find(Long id) {
        return userRepository.findById(id)
                .filter(user -> user.getTenantId().equals(
                        com.example.hrms.common.TenantContext.currentTenant()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public record UserView(Long id, String username, String fullName, String email, String employeeCode,
                           String status, Set<String> roles) {
        static UserView from(User user) {
            return new UserView(user.getId(), user.getUsername(), user.getFullName(), user.getEmail(),
                    user.getEmployeeCode(), user.getStatus(), user.getRoles());
        }
    }

    public record StatusRequest(@NotBlank String status) {
    }
}
