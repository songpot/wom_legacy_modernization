package com.cat.wom.application.security;

import com.cat.wom.application.exception.AccessDeniedException;
import com.cat.wom.application.port.ActorProvider;
import com.cat.wom.application.port.AppUserRepository;
import com.cat.wom.application.port.ProfileRepository;
import com.cat.wom.domain.security.AppUser;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.security.Profile;
import com.cat.wom.domain.security.UserStatus;
import org.springframework.stereotype.Service;

/**
 * Deny-by-default authorization. A request is allowed only when the authenticated
 * actor maps to an ACTIVE POC user whose profile grants the required permission
 * on the requested menu.
 */
@Service
public class PermissionService {

    private final AppUserRepository users;
    private final ProfileRepository profiles;
    private final ActorProvider actors;

    public PermissionService(AppUserRepository users, ProfileRepository profiles, ActorProvider actors) {
        this.users = users;
        this.profiles = profiles;
        this.actors = actors;
    }

    public AppUser requireUser() {
        ActorProvider.Actor actor = actors.currentActor();
        if (actor == null || actor.login() == null) {
            throw new AccessDeniedException("authentication is required");
        }
        AppUser user = users.findByLogin(actor.login())
                .orElseThrow(() -> new AccessDeniedException("unknown application user"));
        if (user.status() != UserStatus.ACTIVE) {
            throw new AccessDeniedException("user is inactive");
        }
        return user;
    }

    public void require(long menuId, Permission permission) {
        AppUser user = requireUser();
        if (user.profileId() == null) {
            throw new AccessDeniedException("user has no profile");
        }
        Profile profile = profiles.findById(user.profileId())
                .orElseThrow(() -> new AccessDeniedException("profile was not found"));
        if (!profile.allows(menuId, permission)) {
            throw new AccessDeniedException("permission " + permission + " on menu " + menuId + " is required");
        }
    }

    public boolean has(long menuId, Permission permission) {
        try {
            require(menuId, permission);
            return true;
        } catch (AccessDeniedException denied) {
            return false;
        }
    }
}
