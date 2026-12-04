"use client";

import { DeleteOutlined, EditOutlined } from "@ant-design/icons";
import { App, Button, Checkbox, Input, Select, Table } from "antd";
import { useMemo, useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { LegacyField, LegacyFormOverlay } from "@/components/common/LegacyFormOverlay";
import { LegacyPanel } from "@/components/common/LegacyPanel";
import { LegacyTable } from "@/components/common/LegacyTable";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import {
  getProfileRoles,
  PERMISSIONS,
  PROFILE_MENU_OPTIONS,
  type ProfileRoleRow,
} from "@/mocks/profile-roles";
import { PROFILES, type ProfileRow } from "@/mocks/reference-data";

interface ProfileFormState {
  mode: "add" | "edit";
  row?: ProfileRow;
  name: string;
  description: string;
  roles: ProfileRoleRow[];
}

interface RoleFormState {
  index: number | null;
  menu: string;
  level: number;
  permissions: string[];
}

export default function ProfilePage() {
  const { message } = App.useApp();
  const [draft, setDraft] = useState("");
  const [applied, setApplied] = useState("");
  const [formState, setFormState] = useState<ProfileFormState | null>(null);
  const [roleState, setRoleState] = useState<RoleFormState | null>(null);

  const rows = useMemo(() => {
    const needle = applied.trim().toLowerCase();
    if (!needle) return PROFILES;
    return PROFILES.filter((row) =>
      `${row.profile} ${row.description}`.toLowerCase().includes(needle),
    );
  }, [applied]);

  const patchForm = (patch: Partial<ProfileFormState>) => {
    setFormState((current) => (current ? { ...current, ...patch } : current));
  };

  const openRoleForm = (role?: ProfileRoleRow, index?: number) => {
    setRoleState(
      role
        ? {
            index: index ?? null,
            menu: role.menu,
            level: role.level,
            permissions: role.permission.split(" "),
          }
        : { index: null, menu: "Event Info", level: 1, permissions: [...PERMISSIONS] },
    );
  };

  const saveRole = () => {
    if (!roleState || !formState) return;
    const nextRole: ProfileRoleRow = {
      key: `${roleState.menu}-${roleState.index ?? "new"}`,
      menu: roleState.menu,
      level: roleState.level,
      permission: roleState.permissions.join(" "),
    };
    const roles = [...formState.roles];
    if (roleState.index === null) {
      roles.push(nextRole);
    } else {
      roles[roleState.index] = { ...nextRole, key: roles[roleState.index]!.key };
    }
    patchForm({ roles });
    setRoleState(null);
  };

  const saveProfile = () => {
    if (!formState) return;
    if (!formState.name.trim()) {
      message.warning("Profile Name is required.");
      return;
    }
    message.success(
      formState.mode === "add"
        ? "Mock save — the new profile is not persisted in this UI mockup."
        : "Mock save — profile changes are not persisted in this UI mockup.",
    );
    setFormState(null);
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
              onClick={() =>
                setFormState({ mode: "add", name: "", description: "", roles: [] })
              }
              testId="profile-add-button"
              variant="reset"
            >
              Add
            </LegacyButton>
          </div>
        </div>
      </section>

      <LegacyPanel meta={`${rows.length} profiles`} title="Profile">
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
                  onClick={() =>
                    setFormState({
                      mode: "edit",
                      row,
                      name: row.profile,
                      description: row.description,
                      roles: getProfileRoles(row.profile),
                    })
                  }
                  size="small"
                />
              ),
            },
          ]}
          dataSource={[...rows]}
          rowKey="key"
          testId="profile-table"
        />
      </LegacyPanel>

      {formState ? (
        <LegacyFormOverlay
          actions={
            <>
              <LegacyButton onClick={saveProfile} testId="profile-form-save" variant="save">
                Save
              </LegacyButton>
              <LegacyButton
                onClick={() => openRoleForm()}
                testId="profile-form-add-role"
                variant="reset"
              >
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
                  render: (_value, _row, index) => (
                    <Button
                      aria-label={`Delete role row ${index + 1}`}
                      className="wom-delete-button"
                      icon={<DeleteOutlined />}
                      onClick={() =>
                        patchForm({ roles: formState.roles.filter((_item, at) => at !== index) })
                      }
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
              onChange={(value) => setRoleState((current) => (current ? { ...current, menu: value } : current))}
              options={PROFILE_MENU_OPTIONS.map((menu) => ({ value: menu, label: menu }))}
              size="small"
              style={{ width: "100%" }}
              value={roleState.menu}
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
                options={[...PERMISSIONS]}
                value={roleState.permissions}
              />
            </div>
          </div>
        </LegacyFormOverlay>
      ) : null}
    </EventInfoLayout>
  );
}
