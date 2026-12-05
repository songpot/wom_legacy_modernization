package com.cat.wom.api.security;

import com.cat.wom.api.web.PageResponse;
import com.cat.wom.application.security.MenuService;
import com.cat.wom.domain.security.Menu;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/ui/v1/menus")
public class MenuController {

    private final MenuService service;

    public MenuController(MenuService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<MenuResponse> search(@RequestParam(required = false) String system,
                                             @RequestParam(required = false) Integer level,
                                             @RequestParam(required = false) String menuName,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "0") int size) {
        PageRequest request = PageRequest.of(page, size == 0 ? PageRequest.MAX_SIZE : size, "menuId", "asc");
        PageResult<Menu> result = service.search(system, level, menuName, request);
        return new PageResponse<>(result.items().stream().map(MenuResponse::from).toList(), result.total(),
                result.page(), result.size());
    }

    @GetMapping("/all")
    public List<MenuResponse> all() {
        return service.all().stream().map(MenuResponse::from).toList();
    }

    @GetMapping("/{menuId}")
    public MenuResponse get(@PathVariable long menuId) {
        return MenuResponse.from(service.get(menuId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MenuResponse create(@Valid @RequestBody MenuRequest request) {
        return MenuResponse.from(service.create(request.menuName(), request.description(), request.url(),
                request.level(), request.order(), request.system(), request.parentMenuId(),
                Boolean.TRUE.equals(request.visible())));
    }

    @PutMapping("/{menuId}")
    public MenuResponse update(@PathVariable long menuId, @Valid @RequestBody MenuRequest request) {
        return MenuResponse.from(service.update(menuId, request.menuName(), request.description(), request.url(),
                request.level(), request.order(), request.system(), request.parentMenuId(),
                Boolean.TRUE.equals(request.visible())));
    }

    @DeleteMapping("/{menuId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long menuId) {
        service.delete(menuId);
    }

    public record MenuRequest(
            @NotBlank @Size(max = 120) String menuName,
            @Size(max = 510) String description,
            @NotBlank @Size(max = 255) String url,
            @Min(1) int level,
            Integer order,
            @Size(max = 20) String system,
            Long parentMenuId,
            Boolean visible) {
    }

    public record MenuResponse(long menuId, String menuName, String description, String url, int level,
                               Integer order, String system, Long parentMenuId, boolean visible,
                               LocalDateTime lastModified) {
        static MenuResponse from(Menu menu) {
            return new MenuResponse(menu.menuId(), menu.menuName(), menu.description(), menu.url(), menu.level(),
                    menu.orderNo(), menu.system(), menu.parentMenuId(), menu.visible(), menu.lastModified());
        }
    }
}
