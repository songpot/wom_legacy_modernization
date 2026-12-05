package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.ReferenceTypeEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReferenceTypeJpaRepository extends JpaRepository<ReferenceTypeEntity, Long> {

    @Query("""
            select t from ReferenceTypeEntity t
            where (:label = '' or lower(t.typeLabel) like lower(concat('%', :label, '%')))
               or (:label = '' or lower(t.abbreviation) like lower(concat('%', :label, '%')))
            order by t.typeId
            """)
    Page<ReferenceTypeEntity> search(@Param("label") String label, Pageable pageable);

    boolean existsByTypeLabelIgnoreCase(String typeLabel);

    @Query("select coalesce(max(t.typeId), 0) + 1 from ReferenceTypeEntity t")
    long nextTypeId();
}
