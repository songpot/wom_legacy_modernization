package com.cat.wom.application.security;

import com.cat.wom.application.audit.AuditService;
import com.cat.wom.application.exception.ConflictException;
import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.port.MenuRepository;
import com.cat.wom.domain.audit.AuditAction;
import com.cat.wom.domain.audit.AuditOutcome;
import com.cat.wom.domain.security.Menu;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class MenuService {

    private final MenuRepository menus;
    private final PermissionService permissions;
    private final AuditService audit;

    public MenuService(MenuRepository menus, PermissionService permissions, AuditService audit) {
        this.menus = menus;
        this.permissions = permissions;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResult<Menu> search(String system, Integer level, String menuName, PageRequest page) {
        permissions.require(MenuIds.MENU, Permission.VIEW);
        return menus.search(system, level, menuName, page);
    }

    @Transactional(readOnly = true)
    public List<Menu> all() {
        permissions.require(MenuIds.MENU, Permission.VIEW);
        return menus.findAll().stream()
                .sorted(Comparator.comparing(Menu::level).thenComparing(menu -> menu.orderNo() == null ? 0 : menu.orderNo()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Menu get(long menuId) {
        permissions.require(MenuIds.MENU, Permission.VIEW);
        return menus.findById(menuId).orElseThrow(() -> new NotFoundException("Menu", menuId));
    }

    @Transactional
    public Menu create(String menuName, String description, String url, int level, Integer orderNo, String system,
                       Long parentMenuId, boolean visible) {
        permissions.require(MenuIds.MENU, Permission.INSERT);
        Menu candidate = new Menu(0, menuName, description, url, level, orderNo, system, parentMenuId, visible,
                LocalDateTime.now(), 0);
        requireParent(parentMenuId);
        Menu saved = menus.save(candidate);
        audit.record(AuditAction.CREATE, "security", "Menu", saved.menuId(), AuditOutcome.SUCCESS, null, describe(saved));
        return saved;
    }

    @Transactional
    public Menu update(long menuId, String menuName, String description, String url, int level, Integer orderNo,
                       String system, Long parentMenuId, boolean visible) {
        permissions.require(MenuIds.MENU, Permission.UPDATE);
        Menu current = menus.findById(menuId).orElseThrow(() -> new NotFoundException("Menu", menuId));
        Menu candidate = new Menu(menuId, menuName, description, url, level, orderNo, system, parentMenuId, visible,
                LocalDateTime.now(), current.version());
        requireParent(parentMenuId);
        Menu saved = menus.save(candidate);
        audit.record(AuditAction.UPDATE, "security", "Menu", menuId, AuditOutcome.SUCCESS, describe(current),
                describe(saved));
        return saved;
    }

    @Transactional
    public void delete(long menuId) {
        permissions.require(MenuIds.MENU, Permission.DELETE);
        Menu current = menus.findById(menuId).orElseThrow(() -> new NotFoundException("Menu", menuId));
        long children = menus.findAll().stream().filter(menu -> Long.valueOf(menuId).equals(menu.parentMenuId())).count();
        if (children > 0) {
            throw new ConflictException("menu " + menuId + " still has " + children + " child menu(s)");
        }
        menus.delete(menuId);
        audit.record(AuditAction.SOFT_DELETE, "security", "Menu", menuId, AuditOutcome.SUCCESS, describe(current),
                "deleted");
    }

    private void requireParent(Long parentMenuId) {
        if (parentMenuId != null && !menus.existsById(parentMenuId)) {
            throw new NotFoundException("Menu", parentMenuId);
        }
    }

    private static String describe(Menu menu) {
        return "name=" + menu.menuName() + ", url=" + menu.url() + ", level=" + menu.level();
    }
}
