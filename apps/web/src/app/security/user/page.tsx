"use client";

import { DownloadOutlined, EditOutlined, LockOutlined } from "@ant-design/icons";
import { App, Button, Input, Select } from "antd";
import { useCallback, useEffect, useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { LegacyField, LegacyFormOverlay } from "@/components/common/LegacyFormOverlay";
import { LegacyPanel } from "@/components/common/LegacyPanel";
import { LegacyTable } from "@/components/common/LegacyTable";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { downloadMockExport } from "@/lib/download";
import { errorMessage, womGet, womPost, womPut } from "@/lib/wom-api";
import type { Page, UserDto } from "@/lib/wom-api";
import { exportRows } from "@/services/event-info-service";

interface ProfileOption {
  profileId: number;
  profileName: string;
}

interface UserRow {
  key: string;
  userId: number;
  operatorId: string;
  userName: string;
  loginName: string;
  profileId: number | null;
  profile: string;
  phoneWork: string;
  phoneMobile: string;
  email: string;
  status: string;
}

interface UserFilters {
  userName: string;
  profileId: number | null;
}

interface UserFormState {
  mode: "add" | "edit";
  row?: UserRow;
  operatorId: string;
  userName: string;
  loginName: string;
  profileId: number | null;
  phoneWork: string;
  phoneMobile: string;
  email: string;
  status: string;
}

interface PasswordState {
  row: UserRow;
  password: string;
  confirmPassword: string;
}

const STATUS_OPTIONS = [
  { value: "ACTIVE", label: "ใช้งาน" },
  { value: "INACTIVE", label: "ไม่ใช้งาน" },
];

export default function UserPage() {
  const { message } = App.useApp();
  const [userName, setUserName] = useState("");
  const [profileId, setProfileId] = useState<number | null>(null);
  const [filters, setFilters] = useState<UserFilters>({ userName: "", profileId: null });
  const [formState, setFormState] = useState<UserFormState | null>(null);
  const [passwordState, setPasswordState] = useState<PasswordState | null>(null);
  const [rows, setRows] = useState<UserRow[]>([]);
  const [profiles, setProfiles] = useState<ProfileOption[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    womGet<ProfileOption[]>("profiles/options")
      .then(setProfiles)
      .catch((error: unknown) => message.error(errorMessage(error)));
  }, [message]);

  const load = useCallback(async (next: UserFilters) => {
    setLoading(true);
    try {
      const page = await womGet<Page<UserDto>>("users", {
        userName: next.userName,
        profileId: next.profileId,
        page: 0,
        size: 100,
      });
      setRows(
        page.items.map((item) => ({
          key: String(item.userId),
          userId: item.userId,
          operatorId: item.operatorId === null ? "" : String(item.operatorId),
          userName: item.userName,
          loginName: item.loginName,
          profileId: item.profileId,
          profile: item.profileName ?? "",
          phoneWork: item.phoneWork ?? "",
          phoneMobile: item.phoneMobile ?? "",
          email: item.email ?? "",
          status: item.status,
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
    void load(filters);
  }, [filters, load]);

  const patchForm = (patch: Partial<UserFormState>) => {
    setFormState((current) => (current ? { ...current, ...patch } : current));
  };

  const openAdd = () => {
    setFormState({
      mode: "add",
      operatorId: "",
      userName: "",
      loginName: "",
      profileId: null,
      phoneWork: "",
      phoneMobile: "",
      email: "",
      status: "ACTIVE",
    });
  };

  const openEdit = (row: UserRow) => {
    setFormState({
      mode: "edit",
      row,
      operatorId: row.operatorId,
      userName: row.userName,
      loginName: row.loginName,
      profileId: row.profileId,
      phoneWork: row.phoneWork,
      phoneMobile: row.phoneMobile,
      email: row.email,
      status: row.status,
    });
  };

  const saveUser = async () => {
    if (!formState) return;
    if (!formState.userName.trim() || !formState.loginName.trim()) {
      message.warning("User Name and Login Name are required.");
      return;
    }
    const body = {
      operatorId: formState.operatorId.trim() ? Number(formState.operatorId) : null,
      userName: formState.userName.trim(),
      loginName: formState.loginName.trim(),
      profileId: formState.profileId,
      phoneWork: formState.phoneWork.trim() || null,
      phoneMobile: formState.phoneMobile.trim() || null,
      email: formState.email.trim() || null,
      status: formState.status || null,
    };
    setSaving(true);
    try {
      if (formState.mode === "add") {
        await womPost<UserDto>("users", body);
        message.success("บันทึกผู้ใช้เรียบร้อย");
      } else if (formState.row) {
        await womPut<UserDto>(`users/${formState.row.userId}`, body);
        message.success("แก้ไขผู้ใช้เรียบร้อย");
      }
      setFormState(null);
      await load(filters);
    } catch (error) {
      message.error(errorMessage(error));
    } finally {
      setSaving(false);
    }
  };

  const savePassword = async () => {
    if (!passwordState) return;
    if (!passwordState.password || !passwordState.confirmPassword) {
      message.warning("password and confirm password are required.");
      return;
    }
    if (passwordState.password !== passwordState.confirmPassword) {
      message.warning("password and confirm password do not match.");
      return;
    }
    setSaving(true);
    try {
      await womPut(`users/${passwordState.row.userId}/password`, {
        password: passwordState.password,
        confirmPassword: passwordState.confirmPassword,
      });
      message.success("เปลี่ยนรหัสผ่านเรียบร้อย");
      setPasswordState(null);
    } catch (error) {
      message.error(errorMessage(error));
    } finally {
      setSaving(false);
    }
  };

  const handleExport = () => {
    downloadMockExport(
      exportRows(
        "user-info",
        ["User Name", "Login Name", "Profile", "Status"],
        rows.map((row) => [row.userName, row.loginName, row.profile, row.status]),
      ),
    );
  };

  return (
    <EventInfoLayout breadcrumb="Security / User" title="User Info">
      <section className="wom-panel" data-testid="user-search">
        <div className="wom-section-header">
          <span>User Info</span>
        </div>
        <div className="wom-panel__body">
          <div className="wom-form-row wom-form-row--two">
            <div className="wom-simple-field">
              <div className="wom-simple-field__label">User Name</div>
              <Input
                allowClear
                data-testid="user-name-input"
                onChange={(event) => setUserName(event.target.value)}
                onPressEnter={() => setFilters({ userName, profileId })}
                size="small"
                value={userName}
              />
            </div>
            <div className="wom-simple-field">
              <div className="wom-simple-field__label">Profile</div>
              <Select
                allowClear
                data-testid="user-profile-select"
                onChange={(value) => setProfileId(value ?? null)}
                options={profiles.map((row) => ({ value: row.profileId, label: row.profileName }))}
                placeholder="-- เลือก --"
                size="small"
                style={{ width: "100%" }}
                value={profileId}
              />
            </div>
          </div>
          <div className="wom-form-actions">
            <LegacyButton
              onClick={() => setFilters({ userName, profileId })}
              testId="user-search-button"
              variant="search"
            >
              Search
            </LegacyButton>
            <LegacyButton onClick={openAdd} testId="user-add-button" variant="reset">
              Add
            </LegacyButton>
            <LegacyButton
              icon={<DownloadOutlined />}
              onClick={handleExport}
              testId="user-export-button"
              variant="export"
            >
              export to Excel
            </LegacyButton>
          </div>
        </div>
      </section>

      <LegacyPanel meta={`${total.toLocaleString("en-US")} users${loading ? " · กำลังโหลด…" : ""}`} title="User Info">
        <LegacyTable<UserRow>
          columns={[
            { title: "User Name", dataIndex: "userName", key: "userName", sorter: (a, b) => a.userName.localeCompare(b.userName) },
            { title: "Login Name", dataIndex: "loginName", key: "loginName" },
            { title: "Profile", dataIndex: "profile", key: "profile" },
            { title: "Status", dataIndex: "status", key: "status", width: 90 },
            {
              title: "Edit",
              key: "edit",
              width: 60,
              render: (_value, row) => (
                <Button
                  aria-label={`Edit user ${row.userName}`}
                  className="wom-edit-button"
                  icon={<EditOutlined />}
                  onClick={() => openEdit(row)}
                  size="small"
                />
              ),
            },
            {
              title: "Change Password",
              key: "password",
              width: 130,
              render: (_value, row) => (
                <Button
                  aria-label={`Change password for ${row.userName}`}
                  className="wom-edit-button"
                  icon={<LockOutlined />}
                  onClick={() => setPasswordState({ row, password: "", confirmPassword: "" })}
                  size="small"
                />
              ),
            },
          ]}
          dataSource={rows}
          rowKey="key"
          testId="user-table"
        />
      </LegacyPanel>

      {formState ? (
        <LegacyFormOverlay
          actions={
            <>
              <LegacyButton disabled={saving} onClick={saveUser} testId="user-form-save" variant="save">
                Save
              </LegacyButton>
              <LegacyButton
                onClick={() => setFormState(null)}
                testId="user-form-cancel"
                variant="close"
              >
                Cancel
              </LegacyButton>
            </>
          }
          onClose={() => setFormState(null)}
          testId="user-form"
          title="User Info"
        >
          <LegacyField label="Operator Id">
            <Input
              data-testid="user-form-operator-id"
              onChange={(event) => patchForm({ operatorId: event.target.value })}
              size="small"
              value={formState.operatorId}
            />
          </LegacyField>
          <LegacyField label="User Name" required>
            <Input
              data-testid="user-form-name"
              onChange={(event) => patchForm({ userName: event.target.value })}
              size="small"
              value={formState.userName}
            />
          </LegacyField>
          <LegacyField label="Login Name" required>
            <Input
              data-testid="user-form-login"
              onChange={(event) => patchForm({ loginName: event.target.value })}
              size="small"
              value={formState.loginName}
            />
          </LegacyField>
          <LegacyField label="Profile">
            <Select
              allowClear
              data-testid="user-form-profile"
              onChange={(value) => patchForm({ profileId: value ?? null })}
              options={profiles.map((row) => ({ value: row.profileId, label: row.profileName }))}
              placeholder="-- เลือก --"
              size="small"
              style={{ width: "100%" }}
              value={formState.profileId ?? undefined}
            />
          </LegacyField>
          <LegacyField label="โทรศัพท์ (ที่ทำงาน)">
            <Input
              data-testid="user-form-phone-work"
              onChange={(event) => patchForm({ phoneWork: event.target.value })}
              size="small"
              value={formState.phoneWork}
            />
          </LegacyField>
          <LegacyField label="โทรศัพท์ (มือถือ)">
            <Input
              data-testid="user-form-phone-mobile"
              onChange={(event) => patchForm({ phoneMobile: event.target.value })}
              size="small"
              value={formState.phoneMobile}
            />
          </LegacyField>
          <LegacyField label="e-mail">
            <Input
              data-testid="user-form-email"
              onChange={(event) => patchForm({ email: event.target.value })}
              size="small"
              value={formState.email}
            />
          </LegacyField>
          <LegacyField label="Status">
            <Select
              allowClear
              data-testid="user-form-status"
              onChange={(value) => patchForm({ status: value ?? "" })}
              options={STATUS_OPTIONS}
              placeholder="-- เลือก --"
              size="small"
              style={{ width: "100%" }}
              value={formState.status || undefined}
            />
          </LegacyField>
        </LegacyFormOverlay>
      ) : null}

      {passwordState ? (
        <LegacyFormOverlay
          actions={
            <>
              <LegacyButton
                disabled={saving}
                onClick={savePassword}
                testId="password-form-save"
                variant="save"
              >
                Save
              </LegacyButton>
              <LegacyButton
                onClick={() => setPasswordState(null)}
                testId="password-form-cancel"
                variant="close"
              >
                Cancel
              </LegacyButton>
            </>
          }
          onClose={() => setPasswordState(null)}
          testId="password-form"
          title="Change Password"
        >
          <LegacyField label="Operator Id">
            <Input disabled size="small" value={passwordState.row.operatorId} />
          </LegacyField>
          <LegacyField label="User Name">
            <Input readOnly size="small" value={passwordState.row.userName} />
          </LegacyField>
          <LegacyField label="Login Name">
            <Input readOnly size="small" value={passwordState.row.loginName} />
          </LegacyField>
          <LegacyField label="password" required>
            <Input.Password
              data-testid="password-form-password"
              onChange={(event) =>
                setPasswordState((current) =>
                  current ? { ...current, password: event.target.value } : current,
                )
              }
              size="small"
              value={passwordState.password}
            />
          </LegacyField>
          <LegacyField label="comfirm password" required>
            <Input.Password
              data-testid="password-form-confirm"
              onChange={(event) =>
                setPasswordState((current) =>
                  current ? { ...current, confirmPassword: event.target.value } : current,
                )
              }
              size="small"
              value={passwordState.confirmPassword}
            />
          </LegacyField>
        </LegacyFormOverlay>
      ) : null}
    </EventInfoLayout>
  );
}
