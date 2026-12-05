package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.ProfileMenuPermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileMenuPermissionJpaRepository
        extends JpaRepository<ProfileMenuPermissionEntity, ProfileMenuPermissionEntity.Key> {
}
