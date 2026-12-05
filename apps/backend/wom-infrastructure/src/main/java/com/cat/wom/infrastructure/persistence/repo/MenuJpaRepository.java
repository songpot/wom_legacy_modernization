package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.MenuEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MenuJpaRepository extends JpaRepository<MenuEntity, Long> {

    @Query("""
            select m from MenuEntity m
            where (:system = '' or m.systemName = :system)
              and (:level = -1 or m.levelNo = :level)
              and (:name = '' or lower(m.menuName) like lower(concat('%', :name, '%')))
            order by m.levelNo, m.orderNo, m.menuId
            """)
    Page<MenuEntity> search(@Param("system") String system, @Param("level") Integer level,
                            @Param("name") String name, Pageable pageable);

    List<MenuEntity> findAllByOrderByLevelNoAscOrderNoAscMenuIdAsc();
}
