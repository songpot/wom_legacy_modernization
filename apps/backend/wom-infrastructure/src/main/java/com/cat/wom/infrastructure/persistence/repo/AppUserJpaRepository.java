package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.AppUserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AppUserJpaRepository extends JpaRepository<AppUserEntity, Long> {

    @Query("""
            select u from AppUserEntity u
            where (:userName = '' or lower(u.userName) like lower(concat('%', :userName, '%')))
              and (:profileId = -1 or u.profileId = :profileId)
            order by u.userName
            """)
    Page<AppUserEntity> search(@Param("userName") String userName, @Param("profileId") Long profileId,
                               Pageable pageable);

    Optional<AppUserEntity> findByLoginName(String loginName);

    boolean existsByLoginNameIgnoreCase(String loginName);

    boolean existsByOperatorId(Long operatorId);
}
