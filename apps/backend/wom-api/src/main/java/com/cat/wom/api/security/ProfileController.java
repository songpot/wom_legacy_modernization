package com.cat.wom.api.security;

import com.cat.wom.api.web.PageResponse;
import com.cat.wom.application.security.ProfileService;
import com.cat.wom.domain.security.MenuPermission;
import com.cat.wom.domain.security.Profile;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import java.util.List;

@RestController
@RequestMapping("/api/ui/v1/profiles")
public class ProfileController {

    private final ProfileService service;

    public ProfileController(ProfileService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<ProfileResponse> search(@RequestParam(required = false) String profileName,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        PageResult<Profile> result = service.search(profileName, PageRequest.of(page, size, "profileName", "asc"));
        return new PageResponse<>(result.items().stream().map(ProfileResponse::from).toList(), result.total(),
                result.page(), result.size());
    }

    @GetMapping("/options")
    public List<ProfileOption> options() {
        return service.list().stream().map(profile -> new ProfileOption(profile.profileId(), profile.profileName()))
                .toList();
    }

    @GetMapping("/{profileId}")
    public ProfileResponse get(@PathVariable long profileId) {
        return ProfileResponse.from(service.get(profileId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProfileResponse create(@Valid @RequestBody ProfileRequest request) {
        return ProfileResponse.from(service.create(request.profileName(), request.description()));
    }

    @PutMapping("/{profileId}")
    public ProfileResponse update(@PathVariable long profileId, @Valid @RequestBody ProfileRequest request) {
        return ProfileResponse.from(service.update(profileId, request.profileName(), request.description()));
    }

    /** Role grid save (Menu + View/Insert/Update/Delete). */
    @PutMapping("/{profileId}/permissions/{menuId}")
    public ProfileResponse assign(@PathVariable long profileId, @PathVariable long menuId,
                                  @Valid @RequestBody RoleRequest request) {
        return ProfileResponse.from(service.assignPermissions(profileId, menuId, request.permissions()));
    }

    @DeleteMapping("/{profileId}/permissions/{menuId}")
    public ProfileResponse revoke(@PathVariable long profileId, @PathVariable long menuId) {
        return ProfileResponse.from(service.removePermission(profileId, menuId));
    }

    public record ProfileRequest(@NotBlank @Size(max = 120) String profileName,
                                 @Size(max = 510) String description) {
    }

    public record RoleRequest(List<String> permissions) {
    }

    public record ProfileOption(long profileId, String profileName) {
    }

    public record ProfileResponse(long profileId, String profileName, String description, LocalDateTime lastModified,
                                  List<RoleRow> roles) {
        static ProfileResponse from(Profile profile) {
            return new ProfileResponse(profile.profileId(), profile.profileName(), profile.description(),
                    profile.lastModified(), profile.permissions().stream().map(RoleRow::from).toList());
        }
    }

    public record RoleRow(long menuId, String menuName, int level, String permission) {
        static RoleRow from(MenuPermission permission) {
            return new RoleRow(permission.menuId(), permission.menuName(), permission.level(),
                    permission.permissionText());
        }
    }
}
