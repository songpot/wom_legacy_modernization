package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.ReferenceCodeEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReferenceCodeJpaRepository extends JpaRepository<ReferenceCodeEntity, ReferenceCodeEntity.Key> {

    @Query("""
            select c from ReferenceCodeEntity c
            where (:typeId = -1 or c.referenceTypeId = :typeId)
              and (:label = '' or lower(c.codeLabel) like lower(concat('%', :label, '%'))
                   or lower(c.abbreviation) like lower(concat('%', :label, '%')))
            order by c.referenceTypeId, c.referenceCode
            """)
    Page<ReferenceCodeEntity> search(@Param("typeId") Long typeId, @Param("label") String label, Pageable pageable);

    List<ReferenceCodeEntity> findByReferenceTypeIdOrderByReferenceCodeAsc(long referenceTypeId);

    @Query("select coalesce(max(c.referenceCode), 0) + 1 from ReferenceCodeEntity c where c.referenceTypeId = :typeId")
    long nextCode(@Param("typeId") long referenceTypeId);

    long countByReferenceTypeId(long referenceTypeId);
}
