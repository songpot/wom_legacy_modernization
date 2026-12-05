package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.ProfileEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProfileJpaRepository extends JpaRepository<ProfileEntity, Long> {

    @Query("""
            select p from ProfileEntity p
            where (:name = '' or lower(p.profileName) like lower(concat('%', :name, '%')))
            order by p.profileName
            """)
    Page<ProfileEntity> search(@Param("name") String name, Pageable pageable);

    boolean existsByProfileNameIgnoreCase(String profileName);

    @Query("""
            select p.menuId, m.menuName, m.levelNo, p.canView, p.canInsert, p.canUpdate, p.canDelete
            from ProfileMenuPermissionEntity p, MenuEntity m
            where p.menuId = m.menuId and p.profileId = :profileId
            order by m.levelNo, m.orderNo
            """)
    List<Object[]> findPermissions(@Param("profileId") long profileId);
}
