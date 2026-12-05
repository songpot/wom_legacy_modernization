package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.port.ProfileRepository;
import com.cat.wom.domain.security.MenuPermission;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.security.Profile;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import com.cat.wom.infrastructure.persistence.entity.ProfileEntity;
import com.cat.wom.infrastructure.persistence.entity.ProfileMenuPermissionEntity;
import com.cat.wom.infrastructure.persistence.repo.ProfileJpaRepository;
import com.cat.wom.infrastructure.persistence.repo.ProfileMenuPermissionJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class ProfileAdapter implements ProfileRepository {

    private final ProfileJpaRepository profiles;
    private final ProfileMenuPermissionJpaRepository permissions;

    public ProfileAdapter(ProfileJpaRepository profiles, ProfileMenuPermissionJpaRepository permissions) {
        this.profiles = profiles;
        this.permissions = permissions;
    }

    @Override
    public PageResult<Profile> search(String profileName, PageRequest page) {
        Pageable pageable = Pageable.ofSize(page.size()).withPage(page.page());
        Page<ProfileEntity> result = profiles.search(profileName == null ? "" : profileName, pageable);
        return new PageResult<>(result.getContent().stream().map(this::toDomain).toList(),
                result.getTotalElements(), page.page(), page.size());
    }

    @Override
    public Optional<Profile> findById(long profileId) {
        return profiles.findById(profileId).map(this::toDomain);
    }

    @Override
    public List<Profile> findAll() {
        return profiles.findAll().stream().map(this::toDomain).toList();
    }

    @Override
    public boolean existsByName(String profileName) {
        return profiles.existsByProfileNameIgnoreCase(profileName);
    }

    @Override
    @Transactional
    public Profile save(Profile profile) {
        ProfileEntity entity = profile.profileId() == 0
                ? ProfileEntity.of(profile.profileName(), profile.description(), profile.lastModified())
                : profiles.findById(profile.profileId())
                        .orElseThrow(() -> new IllegalStateException("profile disappeared: " + profile.profileId()));
        entity.apply(profile.profileName(), profile.description(), profile.lastModified());
        ProfileEntity saved = profiles.save(entity);
        return toDomain(saved);
    }

    @Override
    @Transactional
    public void replacePermissions(long profileId, List<MenuPermission> rows) {
        for (MenuPermission row : rows) {
            ProfileMenuPermissionEntity.Key key = new ProfileMenuPermissionEntity.Key(profileId, row.menuId());
            if (row.granted().isEmpty()) {
                permissions.deleteById(key);
                continue;
            }
            ProfileMenuPermissionEntity entity = permissions.findById(key)
                    .orElseGet(() -> ProfileMenuPermissionEntity.of(profileId, row.menuId(), false, false, false, false));
            entity.apply(row.granted().contains(Permission.VIEW), row.granted().contains(Permission.INSERT),
                    row.granted().contains(Permission.UPDATE), row.granted().contains(Permission.DELETE));
            permissions.save(entity);
        }
    }

    private Profile toDomain(ProfileEntity entity) {
        return new Profile(entity.getProfileId(), entity.getProfileName(), entity.getDescription(),
                entity.getLastModified(), entity.getVersion(), permissionsOf(entity.getProfileId()));
    }

    private List<MenuPermission> permissionsOf(long profileId) {
        return profiles.findPermissions(profileId).stream()
                .map(row -> {
                    Set<Permission> granted = EnumSet.noneOf(Permission.class);
                    if (Boolean.TRUE.equals(row[3])) {
                        granted.add(Permission.VIEW);
                    }
                    if (Boolean.TRUE.equals(row[4])) {
                        granted.add(Permission.INSERT);
                    }
                    if (Boolean.TRUE.equals(row[5])) {
                        granted.add(Permission.UPDATE);
                    }
                    if (Boolean.TRUE.equals(row[6])) {
                        granted.add(Permission.DELETE);
                    }
                    return new MenuPermission(((Number) row[0]).longValue(), (String) row[1],
                            ((Number) row[2]).intValue(), granted);
                })
                .toList();
    }
}
