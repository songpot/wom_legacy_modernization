"use client";

import { MinusCircleFilled, PlusCircleFilled, DeleteOutlined, EditOutlined } from "@ant-design/icons";
import { App, Button, Input, Select, Table } from "antd";
import type { TableProps } from "antd";
import { useCallback, useEffect, useMemo, useState, type MouseEvent } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { LegacyField, LegacyFormOverlay } from "@/components/common/LegacyFormOverlay";
import { LegacyPanel } from "@/components/common/LegacyPanel";
import { LegacyTable } from "@/components/common/LegacyTable";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { formatBuddhistDateTime } from "@/lib/datetime";
import { errorMessage, womDelete, womGet, womPost, womPut } from "@/lib/wom-api";
import type { MenuDto } from "@/lib/wom-api";

interface MenuRow {
  key: string;
  menuId: string;
  menuName: string;
  description: string;
  url: string;
  level: number;
  order: number;
  system: string;
  parentMenu: string;
  lastModified: string;
  visible: boolean;
}

interface MenuFilters {
  system: string | null;
  level: string;
  menu: string;
}

interface MenuFormState {
  mode: "add" | "edit";
  menuId: string;
  menuName: string;
  description: string;
  url: string;
  level: string;
  order: string;
  system: string;
  showFlag: string;
  parentMenu: string;
}

const SYSTEM_OPTIONS = ["RTC WOM", "RTC Credit"];

export default function MenuPage() {
  const { message } = App.useApp();
  const [system, setSystem] = useState<string | null>(null);
  const [level, setLevel] = useState("");
  const [menu, setMenu] = useState("");
  const [filters, setFilters] = useState<MenuFilters>({ system: null, level: "", menu: "" });
  const [formState, setFormState] = useState<MenuFormState | null>(null);
  const [menus, setMenus] = useState<MenuRow[]>([]);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);

  const loadMenus = useCallback(async () => {
    setLoading(true);
    try {
      const data = await womGet<MenuDto[]>("menus/all");
      setMenus(
        data.map((item) => ({
          key: String(item.menuId),
          menuId: String(item.menuId),
          menuName: item.menuName,
          description: item.description ?? "",
          url: item.url,
          level: item.level,
          order: item.order ?? 0,
          system: item.system ?? "",
          parentMenu: item.parentMenuId === null ? "" : String(item.parentMenuId),
          lastModified: formatBuddhistDateTime(item.lastModified),
          visible: item.visible,
        })),
      );
    } catch (error) {
      message.error(errorMessage(error));
      setMenus([]);
    } finally {
      setLoading(false);
    }
  }, [message]);

  useEffect(() => {
    void loadMenus();
  }, [loadMenus]);

  const rows = useMemo(() => {
    return menus.filter((row) => {
      if (filters.system && row.system !== filters.system) return false;
      if (filters.level && String(row.level) !== filters.level.trim()) return false;
      if (filters.menu && !row.menuName.toLowerCase().includes(filters.menu.toLowerCase())) {
        return false;
      }
      return true;
    });
  }, [filters, menus]);

  // Only top-level rows are rendered; their children appear in the expanded row.
  const parentRows = useMemo(() => {
    const parents = rows.filter((row) => !row.parentMenu);
    return parents.length > 0 ? parents : rows;
  }, [rows]);

  const childrenOf = (row: MenuRow): MenuRow[] =>
    menus.filter((child) => child.parentMenu === row.menuId).filter((child) => rows.includes(child));

  const patchForm = (patch: Partial<MenuFormState>) => {
    setFormState((current) => (current ? { ...current, ...patch } : current));
  };

  const openAdd = () => {
    setFormState({
      mode: "add",
      menuId: "",
      menuName: "",
      description: "",
      url: "",
      level: "",
      order: "",
      system: "",
      showFlag: "",
      parentMenu: "",
    });
  };

  const openEdit = (row: MenuRow) => {
    setFormState({
      mode: "edit",
      menuId: row.menuId,
      menuName: row.menuName,
      description: row.description,
      url: row.url,
      level: String(row.level),
      order: String(row.order),
      system: row.system,
      showFlag: row.visible ? "Show" : "Hide",
      parentMenu: row.parentMenu,
    });
  };

  const saveMenu = async () => {
    if (!formState) return;
    if (!formState.menuName.trim() || !formState.url.trim() || !formState.level.trim()) {
      message.warning("Menu Name, URL and Level are required.");
      return;
    }
    const body = {
      menuName: formState.menuName.trim(),
      description: formState.description,
      url: formState.url.trim(),
      level: Number(formState.level),
      order: formState.order.trim() ? Number(formState.order) : null,
      system: formState.system || null,
      parentMenuId: formState.parentMenu ? Number(formState.parentMenu) : null,
      visible: formState.showFlag !== "Hide",
    };
    setSaving(true);
    try {
      if (formState.mode === "add") {
        await womPost<MenuDto>("menus", body);
        message.success("บันทึกเมนูเรียบร้อย");
      } else {
        await womPut<MenuDto>(`menus/${formState.menuId}`, body);
        message.success("แก้ไขเมนูเรียบร้อย");
      }
      setFormState(null);
      await loadMenus();
    } catch (error) {
      message.error(errorMessage(error));
    } finally {
      setSaving(false);
    }
  };

  const deleteMenu = async (row: MenuRow) => {
    try {
      await womDelete(`menus/${row.menuId}`);
      message.success("ลบเมนูเรียบร้อย");
      await loadMenus();
    } catch (error) {
      message.error(errorMessage(error));
    }
  };

  // Ant Design 6 deprecates expandable.expandIcon in favour of components.ExpandIcon.
  // The row icon receives `onExpand(record, event)`; the header (expand-all) icon
  // receives `onClick`. Treating the row icon like the header one made the first
  // click expand but left no handler for collapsing it.
  const expandIcon: NonNullable<TableProps<MenuRow>["components"]>["ExpandIcon"] = (props) => {
    const { expanded, expandable, record, type, onClick } = props;
    const onExpand = (props as typeof props & {
      onExpand?: (row: MenuRow, event: MouseEvent) => void;
    }).onExpand;
    if (type !== "row" || !expandable) return <span className="wom-tree-toggle__spacer" />;
    return (
      <button
        aria-expanded={expanded}
        aria-label={expanded ? `ย่อเมนู ${record.menuName}` : `ขยายเมนู ${record.menuName}`}
        className="wom-tree-toggle"
        data-testid={`menu-expand-${record.menuId}`}
        onClick={(event) => {
          event.stopPropagation();
          if (onExpand) onExpand(record, event);
          else onClick?.(event);
        }}
        type="button"
      >
        {expanded ? (
          <MinusCircleFilled style={{ color: "#d9534f" }} />
        ) : (
          <PlusCircleFilled style={{ color: "#5cb85c" }} />
        )}
      </button>
    );
  };

  const childColumns: NonNullable<TableProps<MenuRow>["columns"]> = [
    { title: "Menu ID", dataIndex: "menuId", key: "menuId", width: 90 },
    { title: "Menu Name", dataIndex: "menuName", key: "menuName" },
    { title: "Description", dataIndex: "description", key: "description" },
    { title: "URL", dataIndex: "url", key: "url" },
    { title: "Level", dataIndex: "level", key: "level", width: 70, align: "right" },
    { title: "Order", dataIndex: "order", key: "order", width: 70, align: "right" },
    { title: "System", dataIndex: "system", key: "system", width: 100 },
    { title: "Parent Menu", dataIndex: "parentMenu", key: "parentMenu", width: 100 },
    { title: "Last Modified", dataIndex: "lastModified", key: "lastModified", width: 160 },
    {
      title: "แก้ไข",
      key: "edit",
      width: 70,
      render: (_value, row) => (
        <Button
          aria-label={`Edit child menu ${row.menuName}`}
          className="wom-edit-button"
          icon={<EditOutlined />}
          onClick={() => openEdit(row)}
          size="small"
        />
      ),
    },
    {
      title: "ลบ",
      key: "delete",
      width: 60,
      render: (_value, row) => (
        <Button
          aria-label={`Delete child menu ${row.menuName}`}
          className="wom-delete-button"
          icon={<DeleteOutlined />}
          onClick={() => void deleteMenu(row)}
          size="small"
        />
      ),
    },
  ];

  return (
    <EventInfoLayout breadcrumb="Security / Menu" title="Menu">
      <section className="wom-panel" data-testid="menu-search">
        <div className="wom-section-header">
          <span>Menu</span>
        </div>
        <div className="wom-panel__body">
          <div className="wom-form-row">
            <div className="wom-simple-field">
              <div className="wom-simple-field__label">System</div>
              <Select
                allowClear
                data-testid="menu-system"
                onChange={(value) => setSystem(value ?? null)}
                options={SYSTEM_OPTIONS.map((value) => ({ value, label: value }))}
                placeholder="-- เลือก --"
                size="small"
                style={{ width: "100%" }}
                value={system}
              />
            </div>
            <div className="wom-simple-field">
              <div className="wom-simple-field__label">Level</div>
              <Input
                allowClear
                data-testid="menu-level"
                onChange={(event) => setLevel(event.target.value)}
                size="small"
                value={level}
              />
            </div>
            <div className="wom-simple-field">
              <div className="wom-simple-field__label">Menu</div>
              <Input
                allowClear
                data-testid="menu-name"
                onChange={(event) => setMenu(event.target.value)}
                onPressEnter={() => setFilters({ system, level, menu })}
                size="small"
                value={menu}
              />
            </div>
          </div>
          <div className="wom-form-actions">
            <LegacyButton
              onClick={() => setFilters({ system, level, menu })}
              testId="menu-search-button"
              variant="search"
            >
              Search
            </LegacyButton>
            <LegacyButton onClick={openAdd} testId="menu-add-button" variant="reset">
              Add
            </LegacyButton>
          </div>
        </div>
      </section>

      <LegacyPanel meta={`${rows.length} menus${loading ? " · กำลังโหลด…" : ""}`} title="Menu">
        <LegacyTable<MenuRow>
          columns={[
            { title: "Menu ID", dataIndex: "menuId", key: "menuId", width: 90, sorter: (a, b) => Number(a.menuId) - Number(b.menuId) },
            { title: "Menu Name", dataIndex: "menuName", key: "menuName", sorter: (a, b) => a.menuName.localeCompare(b.menuName) },
            { title: "Description", dataIndex: "description", key: "description" },
            { title: "URL", dataIndex: "url", key: "url" },
            { title: "Level", dataIndex: "level", key: "level", width: 70, align: "right", sorter: (a, b) => a.level - b.level },
            { title: "Order", dataIndex: "order", key: "order", width: 70, align: "right" },
            { title: "System", dataIndex: "system", key: "system", width: 110 },
            { title: "Parent Menu", dataIndex: "parentMenu", key: "parentMenu", width: 110 },
            { title: "Last Modified", dataIndex: "lastModified", key: "lastModified", width: 160 },
            {
              title: "แก้ไข",
              key: "edit",
              width: 60,
              render: (_value, row) => (
                <Button
                  aria-label={`Edit menu ${row.menuName}`}
                  className="wom-edit-button"
                  icon={<EditOutlined />}
                  onClick={() => openEdit(row)}
                  size="small"
                />
              ),
            },
            {
              title: "ลบ",
              key: "delete",
              width: 60,
              render: (_value, _row) => (
                <Button
                  aria-label={`Delete menu`}
                  className="wom-delete-button"
                  icon={<DeleteOutlined />}
                  onClick={() => void deleteMenu(_row)}
                  size="small"
                />
              ),
            },
          ]}
          components={{ ExpandIcon: expandIcon }}
          dataSource={[...parentRows]}
          defaultPageSize={10}
          expandable={{
            expandedRowRender: (record) => (
              <Table<MenuRow>
                className="wom-grid wom-grid--nested"
                columns={childColumns}
                dataSource={childrenOf(record)}
                pagination={false}
                rowKey="key"
                size="small"
              />
            ),
            rowExpandable: (record) => childrenOf(record).length > 0,
          }}
          rowKey="key"
          testId="menu-table"
          totalCountOverride={rows.length}
        />
      </LegacyPanel>

      {formState ? (
        <LegacyFormOverlay
          actions={
            <>
              <LegacyButton disabled={saving} onClick={saveMenu} testId="menu-form-save" variant="save">
                บันทึก
              </LegacyButton>
              <LegacyButton
                onClick={() => setFormState(null)}
                testId="menu-form-cancel"
                variant="close"
              >
                ยกเลิก
              </LegacyButton>
            </>
          }
          onClose={() => setFormState(null)}
          testId="menu-form"
          title="Menu"
        >
          <LegacyField label="Menu ID">
            <Input
              data-testid="menu-form-id"
              disabled={formState.mode === "edit"}
              onChange={(event) => patchForm({ menuId: event.target.value })}
              size="small"
              value={formState.menuId}
            />
          </LegacyField>
          <LegacyField label="Menu Name" required>
            <Input
              data-testid="menu-form-name"
              onChange={(event) => patchForm({ menuName: event.target.value })}
              size="small"
              value={formState.menuName}
            />
          </LegacyField>
          <LegacyField label="Description">
            <Input
              data-testid="menu-form-description"
              onChange={(event) => patchForm({ description: event.target.value })}
              size="small"
              value={formState.description}
            />
          </LegacyField>
          <LegacyField label="URL" required>
            <Input
              data-testid="menu-form-url"
              onChange={(event) => patchForm({ url: event.target.value })}
              size="small"
              value={formState.url}
            />
          </LegacyField>
          <LegacyField label="Level" required>
            <Input
              data-testid="menu-form-level"
              onChange={(event) => patchForm({ level: event.target.value })}
              size="small"
              value={formState.level}
            />
          </LegacyField>
          <LegacyField label="Order">
            <Input
              data-testid="menu-form-order"
              onChange={(event) => patchForm({ order: event.target.value })}
              size="small"
              value={formState.order}
            />
          </LegacyField>
          <LegacyField label="System">
            <Select
              allowClear
              data-testid="menu-form-system"
              onChange={(value) => patchForm({ system: value ?? "" })}
              options={SYSTEM_OPTIONS.map((value) => ({ value, label: value }))}
              placeholder="-- เลือก --"
              size="small"
              style={{ width: "100%" }}
              value={formState.system || undefined}
            />
          </LegacyField>
          <LegacyField label="Show Flag">
            <Select
              allowClear
              data-testid="menu-form-show-flag"
              onChange={(value) => patchForm({ showFlag: value ?? "" })}
              options={[
                { value: "Show", label: "Show" },
                { value: "Hide", label: "Hide" },
              ]}
              placeholder="-- เลือก --"
              size="small"
              style={{ width: "100%" }}
              value={formState.showFlag || undefined}
            />
          </LegacyField>
          <LegacyField label="Parent Menu">
            <Select
              allowClear
              data-testid="menu-form-parent"
              onChange={(value) => patchForm({ parentMenu: value ?? "" })}
              options={parentRows.map((row) => ({ value: row.menuId, label: row.menuName }))}
              placeholder="-- เลือก --"
              size="small"
              style={{ width: "100%" }}
              value={formState.parentMenu || undefined}
            />
          </LegacyField>
        </LegacyFormOverlay>
      ) : null}
    </EventInfoLayout>
  );
}
