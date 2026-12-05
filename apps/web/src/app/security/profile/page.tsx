"use client";

import { DeleteOutlined, EditOutlined } from "@ant-design/icons";
import { App, Button, Checkbox, Input, Select, Table } from "antd";
import { useCallback, useEffect, useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { LegacyField, LegacyFormOverlay } from "@/components/common/LegacyFormOverlay";
import { LegacyPanel } from "@/components/common/LegacyPanel";
import { LegacyTable } from "@/components/common/LegacyTable";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { formatBuddhistDateTime } from "@/lib/datetime";
import { errorMessage, womDelete, womGet, womPost, womPut } from "@/lib/wom-api";
import type { MenuDto, Page, ProfileDto } from "@/lib/wom-api";

interface ProfileRow {
  key: string;
  profileId: number;
  profile: string;
  description: string;
  lastModified: string;
}

interface ProfileRoleRow {
  key: string;
  menuId: number;
  menu: string;
  level: number;
  permission: string;
}

interface ProfileFormState {
  mode: "add" | "edit";
  row?: ProfileRow;
  name: string;
  description: string;
  roles: ProfileRoleRow[];
}

interface RoleFormState {
  index: number | null;
  menuId: number | null;
  menu: string;
  level: number;
  permissions: string[];
}

const PERMISSIONS = ["VIEW", "INSERT", "UPDATE", "DELETE"] as const;
const PERMISSION_LABELS: Record<string, string> = {
  VIEW: "View",
  INSERT: "Insert",
  UPDATE: "Update",
  DELETE: "Delete",
};

function toRoleRow(role: { menuId: number; menuName: string; level: number; permission: string }): ProfileRoleRow {
  return {
    key: String(role.menuId),
    menuId: role.menuId,
    menu: role.menuName,
    level: role.level,
    permission: role.permission,
  };
}

export default function ProfilePage() {
  const { message } = App.useApp();
  const [draft, setDraft] = useState("");
  const [applied, setApplied] = useState("");
  const [formState, setFormState] = useState<ProfileFormState | null>(null);
  const [roleState, setRoleState] = useState<RoleFormState | null>(null);
  const [rows, setRows] = useState<ProfileRow[]>([]);
  const [menus, setMenus] = useState<MenuDto[]>([]);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [total, setTotal] = useState(0);

  const load = useCallback(async (name: string) => {
    setLoading(true);
    try {
      const page = await womGet<Page<ProfileDto>>("profiles", { profileName: name, page: 0, size: 100 });
      setRows(
        page.items.map((item) => ({
          key: String(item.profileId),
          profileId: item.profileId,
          profile: item.profileName,
          description: item.description ?? "",
          lastModified: formatBuddhistDateTime(item.lastModified),
        })),
      );
      setTotal(page.total);
    } catch (error) {
      message.error(errorMessage(error));
      setRows([]);
      setTotal(0);
    } finally {
      setLoading(false);
    }
  }, [message]);

  useEffect(() => {
    void load(applied);
  }, [applied, load]);

  useEffect(() => {
    womGet<MenuDto[]>("menus/all")
      .then(setMenus)
      .catch((error: unknown) => message.error(errorMessage(error)));
  }, [message]);

  const patchForm = (patch: Partial<ProfileFormState>) => {
    setFormState((current) => (current ? { ...current, ...patch } : current));
  };

  const openEdit = async (row: ProfileRow) => {
    try {
      const profile = await womGet<ProfileDto>(`profiles/${row.profileId}`);
      setFormState({
        mode: "edit",
        row,
        name: profile.profileName,
        description: profile.description ?? "",
        roles: profile.roles.map(toRoleRow),
      });
    } catch (error) {
      message.error(errorMessage(error));
    }
  };

  const openRoleForm = (role?: ProfileRoleRow, index?: number) => {
    if (!formState) return;
    if (formState.mode === "add") {
      message.warning("บันทึก Profile ก่อน จึงจะกำหนดสิทธิ์เมนูได้");
      return;
    }
    setRoleState(
      role
        ? {
            index: index ?? null,
            menuId: role.menuId,
            menu: role.menu,
            level: role.level,
            permissions: role.permission
              .split(" ")
              .map((value) => value.toUpperCase())
              .filter((value) => value.length > 0),
          }
        : { index: null, menuId: null, menu: "", level: 1, permissions: [...PERMISSIONS] },
    );
  };

  const saveRole = async () => {
    if (!roleState || !formState || !formState.row) return;
    if (roleState.menuId === null) {
      message.warning("กรุณาเลือก Menu");
      return;
    }
    try {
      await womPut<ProfileDto>(`profiles/${formState.row.profileId}/permissions/${roleState.menuId}`, {
        permissions: roleState.permissions,
      });
      const profile = await womGet<ProfileDto>(`profiles/${formState.row.profileId}`);
      patchForm({ roles: profile.roles.map(toRoleRow) });
      setRoleState(null);
    } catch (error) {
      message.error(errorMessage(error));
    }
  };

  const deleteRole = async (role: ProfileRoleRow) => {
    if (!formState?.row) return;
    try {
      await womDelete(`profiles/${formState.row.profileId}/permissions/${role.menuId}`);
      const profile = await womGet<ProfileDto>(`profiles/${formState.row.profileId}`);
      patchForm({ roles: profile.roles.map(toRoleRow) });
    } catch (error) {
      message.error(errorMessage(error));
    }
  };

  const saveProfile = async () => {
    if (!formState) return;
    if (!formState.name.trim()) {
      message.warning("Profile Name is required.");
      return;
    }
    setSaving(true);
    try {
      const body = { profileName: formState.name.trim(), description: formState.description };
      if (formState.mode === "add") {
        await womPost<ProfileDto>("profiles", body);
        message.success("บันทึก Profile เรียบร้อย");
      } else if (formState.row) {
        await womPut<ProfileDto>(`profiles/${formState.row.profileId}`, body);
        message.success("แก้ไข Profile เรียบร้อย");
      }
      setFormState(null);
      await load(applied);
    } catch (error) {
      message.error(errorMessage(error));
    } finally {
      setSaving(false);
    }
  };

  return (
    <EventInfoLayout breadcrumb="Security / Profile" title="Profile Info">
      <section className="wom-panel" data-testid="profile-search">
        <div className="wom-section-header">
          <span>Profile Info</span>
        </div>
        <div className="wom-panel__body">
          <div className="wom-form-row wom-form-row--two">
            <div className="wom-simple-field">
              <div className="wom-simple-field__label">Profile</div>
              <Input
                allowClear
                data-testid="profile-input"
                onChange={(event) => setDraft(event.target.value)}
                onPressEnter={() => setApplied(draft)}
                size="small"
                value={draft}
              />
            </div>
          </div>
          <div className="wom-form-actions">
            <LegacyButton onClick={() => setApplied(draft)} testId="profile-search-button" variant="search">
              Search
            </LegacyButton>
            <LegacyButton
              onClick={() => setFormState({ mode: "add", name: "", description: "", roles: [] })}
              testId="profile-add-button"
              variant="reset"
            >
              Add
            </LegacyButton>
          </div>
        </div>
      </section>

      <LegacyPanel
        meta={`${total.toLocaleString("en-US")} profiles${loading ? " · กำลังโหลด…" : ""}`}
        title="Profile"
      >
        <LegacyTable<ProfileRow>
          columns={[
            { title: "Profile", dataIndex: "profile", key: "profile", sorter: (a, b) => a.profile.localeCompare(b.profile) },
            { title: "Description", dataIndex: "description", key: "description" },
            { title: "Last Modified", dataIndex: "lastModified", key: "lastModified", width: 180 },
            {
              title: "Edit",
              key: "edit",
              width: 60,
              render: (_value, row) => (
                <Button
                  aria-label={`Edit profile ${row.profile}`}
                  className="wom-edit-button"
                  icon={<EditOutlined />}
                  onClick={() => void openEdit(row)}
                  size="small"
                />
              ),
            },
          ]}
          dataSource={rows}
          rowKey="key"
          testId="profile-table"
        />
      </LegacyPanel>

      {formState ? (
        <LegacyFormOverlay
          actions={
            <>
              <LegacyButton disabled={saving} onClick={saveProfile} testId="profile-form-save" variant="save">
                Save
              </LegacyButton>
              <LegacyButton onClick={() => openRoleForm()} testId="profile-form-add-role" variant="reset">
                Add
              </LegacyButton>
              <LegacyButton
                onClick={() => setFormState(null)}
                testId="profile-form-cancel"
                variant="close"
              >
                Cancel
              </LegacyButton>
            </>
          }
          onClose={() => setFormState(null)}
          testId="profile-form"
          title="Profile"
          width={1400}
        >
          <LegacyField label="Profile Name" required>
            <Input
              data-testid="profile-form-name"
              onChange={(event) => patchForm({ name: event.target.value })}
              size="small"
              value={formState.name}
            />
          </LegacyField>
          <LegacyField label="Description">
            <Input
              data-testid="profile-form-description"
              onChange={(event) => patchForm({ description: event.target.value })}
              size="small"
              value={formState.description}
            />
          </LegacyField>

          <div className="wom-role-grid">
            <Table<ProfileRoleRow>
              className="wom-grid"
              columns={[
                { title: "Menu", dataIndex: "menu", key: "menu" },
                { title: "Level", dataIndex: "level", key: "level", width: 100, align: "right" },
                { title: "Permission", dataIndex: "permission", key: "permission" },
                {
                  title: "Edit",
                  key: "edit",
                  width: 80,
                  render: (_value, row, index) => (
                    <Button
                      aria-label={`Edit role ${row.menu}`}
                      className="wom-edit-button"
                      icon={<EditOutlined />}
                      onClick={() => openRoleForm(row, index)}
                      size="small"
                    />
                  ),
                },
                {
                  title: "Delete",
                  key: "delete",
                  width: 80,
                  render: (_value, row, index) => (
                    <Button
                      aria-label={`Delete role row ${index + 1}`}
                      className="wom-delete-button"
                      icon={<DeleteOutlined />}
                      onClick={() => void deleteRole(row)}
                      size="small"
                    />
                  ),
                },
              ]}
              data-testid="profile-role-table"
              dataSource={formState.roles}
              locale={{ emptyText: "ไม่พบข้อมูลที่ต้องการ" }}
              pagination={false}
              rowKey="key"
              size="small"
            />
          </div>
        </LegacyFormOverlay>
      ) : null}

      {roleState && formState ? (
        <LegacyFormOverlay
          actions={
            <>
              <LegacyButton onClick={saveRole} testId="role-form-save" variant="save">
                Save
              </LegacyButton>
              <LegacyButton
                onClick={() => setRoleState(null)}
                testId="role-form-cancel"
                variant="close"
              >
                Cancel
              </LegacyButton>
            </>
          }
          hideHeader
          onClose={() => setRoleState(null)}
          testId="role-form"
          title="Role"
          width={1100}
        >
          <LegacyField label="Menu">
            <Select
              data-testid="role-form-menu"
              onChange={(value) =>
                setRoleState((current) =>
                  current
                    ? {
                        ...current,
                        menuId: value,
                        menu: menus.find((item) => item.menuId === value)?.menuName ?? "",
                        level: menus.find((item) => item.menuId === value)?.level ?? 1,
                      }
                    : current,
                )
              }
              options={menus.map((menu) => ({ value: menu.menuId, label: menu.menuName }))}
              showSearch
              optionFilterProp="label"
              size="small"
              style={{ width: "100%" }}
              value={roleState.menuId ?? undefined}
            />
          </LegacyField>
          <div className="wom-role-permission">
            <span className="wom-form-field__label">Permission</span>
            <div className="wom-role-permission__options">
              <Checkbox.Group
                onChange={(values: Array<string | number | boolean>) =>
                  setRoleState((current) =>
                    current ? { ...current, permissions: values.map(String) } : current,
                  )
                }
                options={PERMISSIONS.map((value) => ({ value, label: PERMISSION_LABELS[value] }))}
                value={roleState.permissions}
              />
            </div>
          </div>
        </LegacyFormOverlay>
      ) : null}
    </EventInfoLayout>
  );
}
