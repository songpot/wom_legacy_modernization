package com.cat.wom.api.security;

import com.cat.wom.api.web.PageResponse;
import com.cat.wom.application.security.UserService;
import com.cat.wom.domain.security.AppUser;
import com.cat.wom.domain.security.UserStatus;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/ui/v1/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<UserResponse> search(@RequestParam(required = false) String userName,
                                             @RequestParam(required = false) Long profileId,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        PageResult<AppUser> result = service.search(userName, profileId, PageRequest.of(page, size, "userName", "asc"));
        return new PageResponse<>(result.items().stream().map(UserResponse::from).toList(), result.total(),
                result.page(), result.size());
    }

    @GetMapping("/{userId}")
    public UserResponse get(@PathVariable long userId) {
        return UserResponse.from(service.get(userId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody UserRequest request) {
        return UserResponse.from(service.create(request.operatorId(), request.userName(), request.loginName(),
                request.profileId(), request.phoneWork(), request.phoneMobile(), request.email(),
                parseStatus(request.status())));
    }

    @PutMapping("/{userId}")
    public UserResponse update(@PathVariable long userId, @Valid @RequestBody UserRequest request) {
        return UserResponse.from(service.update(userId, request.operatorId(), request.userName(),
                request.loginName(), request.profileId(), request.phoneWork(), request.phoneMobile(),
                request.email(), parseStatus(request.status())));
    }

    /** Change Password (25.png). Stores a BCrypt hash; never echoes or audits the value. */
    @PutMapping("/{userId}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@PathVariable long userId, @Valid @RequestBody PasswordRequest request) {
        service.changePassword(userId, request.password(), request.confirmPassword());
    }

    private static UserStatus parseStatus(String status) {
        return status == null || status.isBlank() ? null : UserStatus.valueOf(status.trim().toUpperCase());
    }

    public record UserRequest(
            Long operatorId,
            @NotBlank @Size(max = 120) String userName,
            @NotBlank @Size(max = 60) String loginName,
            Long profileId,
            @Size(max = 40) String phoneWork,
            @Size(max = 40) String phoneMobile,
            @Size(max = 120) String email,
            String status) {
    }

    public record PasswordRequest(@NotBlank String password, @NotBlank String confirmPassword) {
    }

    public record UserResponse(long userId, Long operatorId, String userName, String loginName, Long profileId,
                               String profileName, String phoneWork, String phoneMobile, String email,
                               String status, LocalDateTime lastModified) {
        static UserResponse from(AppUser user) {
            return new UserResponse(user.userId(), user.operatorId(), user.userName(), user.loginName(),
                    user.profileId(), user.profileName(), user.phoneWork(), user.phoneMobile(), user.email(),
                    user.status().name(), user.lastModified());
        }
    }
}
