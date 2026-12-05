package com.cat.wom.application.port;

import com.cat.wom.domain.security.Menu;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;

import java.util.List;
import java.util.Optional;

public interface MenuRepository {

    PageResult<Menu> search(String system, Integer level, String menuName, PageRequest page);

    List<Menu> findAll();

    Optional<Menu> findById(long menuId);

    boolean existsById(long menuId);

    Menu save(Menu menu);

    void delete(long menuId);
}
