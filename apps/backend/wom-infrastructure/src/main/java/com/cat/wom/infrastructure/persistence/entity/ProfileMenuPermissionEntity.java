package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(schema = "security", name = "profile_menu_permission")
@IdClass(ProfileMenuPermissionEntity.Key.class)
public class ProfileMenuPermissionEntity {

    @Id
    @Column(name = "profile_id")
    private long profileId;

    @Id
    @Column(name = "menu_id")
    private long menuId;

    @Column(name = "can_view")
    private boolean canView;

    @Column(name = "can_insert")
    private boolean canInsert;

    @Column(name = "can_update")
    private boolean canUpdate;

    @Column(name = "can_delete")
    private boolean canDelete;

    protected ProfileMenuPermissionEntity() {
    }

    public static ProfileMenuPermissionEntity of(long profileId, long menuId, boolean view, boolean insert,
                                                 boolean update, boolean delete) {
        ProfileMenuPermissionEntity entity = new ProfileMenuPermissionEntity();
        entity.profileId = profileId;
        entity.menuId = menuId;
        entity.canView = view;
        entity.canInsert = insert;
        entity.canUpdate = update;
        entity.canDelete = delete;
        return entity;
    }

    public void apply(boolean view, boolean insert, boolean update, boolean delete) {
        this.canView = view;
        this.canInsert = insert;
        this.canUpdate = update;
        this.canDelete = delete;
    }

    public long getProfileId() {
        return profileId;
    }

    public long getMenuId() {
        return menuId;
    }

    public boolean isCanView() {
        return canView;
    }

    public boolean isCanInsert() {
        return canInsert;
    }

    public boolean isCanUpdate() {
        return canUpdate;
    }

    public boolean isCanDelete() {
        return canDelete;
    }

    public static class Key implements Serializable {

        private long profileId;
        private long menuId;

        public Key() {
        }

        public Key(long profileId, long menuId) {
            this.profileId = profileId;
            this.menuId = menuId;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Key key)) {
                return false;
            }
            return profileId == key.profileId && menuId == key.menuId;
        }

        @Override
        public int hashCode() {
            return Objects.hash(profileId, menuId);
        }
    }
}
