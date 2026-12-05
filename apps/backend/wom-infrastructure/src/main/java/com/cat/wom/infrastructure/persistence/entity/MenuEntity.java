package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(schema = "security", name = "menu")
public class MenuEntity {

    @Id
    @Column(name = "menu_id")
    private long menuId;

    @Column(name = "menu_name")
    private String menuName;

    private String description;
    private String url;

    @Column(name = "level_no")
    private int levelNo;

    @Column(name = "order_no")
    private Integer orderNo;

    @Column(name = "system_name")
    private String systemName;

    @Column(name = "parent_menu_id")
    private Long parentMenuId;

    @Column(name = "show_flag")
    private boolean showFlag;

    private LocalDateTime lastModified;

    @Version
    private int version;

    protected MenuEntity() {
    }

    public static MenuEntity of(String menuName, String description, String url, int levelNo, Integer orderNo,
                                String systemName, Long parentMenuId, boolean showFlag, LocalDateTime lastModified) {
        MenuEntity entity = new MenuEntity();
        entity.apply(menuName, description, url, levelNo, orderNo, systemName, parentMenuId, showFlag, lastModified);
        return entity;
    }

    public void apply(String menuName, String description, String url, int levelNo, Integer orderNo,
                      String systemName, Long parentMenuId, boolean showFlag, LocalDateTime lastModified) {
        this.menuName = menuName;
        this.description = description;
        this.url = url;
        this.levelNo = levelNo;
        this.orderNo = orderNo;
        this.systemName = systemName;
        this.parentMenuId = parentMenuId;
        this.showFlag = showFlag;
        this.lastModified = lastModified;
    }

    public long getMenuId() {
        return menuId;
    }

    public String getMenuName() {
        return menuName;
    }

    public String getDescription() {
        return description;
    }

    public String getUrl() {
        return url;
    }

    public int getLevelNo() {
        return levelNo;
    }

    public Integer getOrderNo() {
        return orderNo;
    }

    public String getSystemName() {
        return systemName;
    }

    public Long getParentMenuId() {
        return parentMenuId;
    }

    public boolean isShowFlag() {
        return showFlag;
    }

    public LocalDateTime getLastModified() {
        return lastModified;
    }

    public int getVersion() {
        return version;
    }
}
