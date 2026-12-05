package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.port.MenuRepository;
import com.cat.wom.domain.security.Menu;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import com.cat.wom.infrastructure.persistence.entity.MenuEntity;
import com.cat.wom.infrastructure.persistence.repo.MenuJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class MenuAdapter implements MenuRepository {

    private final MenuJpaRepository menus;

    public MenuAdapter(MenuJpaRepository menus) {
        this.menus = menus;
    }

    @Override
    public PageResult<Menu> search(String system, Integer level, String menuName, PageRequest page) {
        Pageable pageable = Pageable.ofSize(page.size()).withPage(page.page());
        Page<MenuEntity> result = menus.search(system == null ? "" : system, level == null ? -1 : level,
                menuName == null ? "" : menuName, pageable);
        return new PageResult<>(result.getContent().stream().map(MenuAdapter::toDomain).toList(),
                result.getTotalElements(), page.page(), page.size());
    }

    @Override
    public List<Menu> findAll() {
        return menus.findAllByOrderByLevelNoAscOrderNoAscMenuIdAsc().stream().map(MenuAdapter::toDomain).toList();
    }

    @Override
    public Optional<Menu> findById(long menuId) {
        return menus.findById(menuId).map(MenuAdapter::toDomain);
    }

    @Override
    public boolean existsById(long menuId) {
        return menus.existsById(menuId);
    }

    @Override
    @Transactional
    public Menu save(Menu menu) {
        MenuEntity entity;
        if (menu.menuId() == 0) {
            entity = MenuEntity.of(menu.menuName(), menu.description(), menu.url(), menu.level(), menu.orderNo(),
                    menu.system(), menu.parentMenuId(), menu.visible(), menu.lastModified());
        } else {
            entity = menus.findById(menu.menuId())
                    .orElseThrow(() -> new IllegalStateException("menu disappeared: " + menu.menuId()));
            entity.apply(menu.menuName(), menu.description(), menu.url(), menu.level(), menu.orderNo(),
                    menu.system(), menu.parentMenuId(), menu.visible(), menu.lastModified());
        }
        return toDomain(menus.save(entity));
    }

    @Override
    public void delete(long menuId) {
        menus.deleteById(menuId);
    }

    private static Menu toDomain(MenuEntity entity) {
        return new Menu(entity.getMenuId(), entity.getMenuName(), entity.getDescription(), entity.getUrl(),
                entity.getLevelNo(), entity.getOrderNo(), entity.getSystemName(), entity.getParentMenuId(),
                entity.isShowFlag(), entity.getLastModified(), entity.getVersion());
    }
}
