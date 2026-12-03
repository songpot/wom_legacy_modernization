package com.cat.wom.iam.infrastructure;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JpaSessionJpaRepository extends JpaRepository<SessionEntity, String> {

    @Query("""
            select s from SessionEntity s
            where s.tokenHash = :tokenHash
              and s.revokedAt is null
              and s.expiresAt > :now
            """)
    Optional<SessionEntity> findActive(@Param("tokenHash") String tokenHash, @Param("now") LocalDateTime now);
}
