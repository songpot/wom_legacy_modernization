"use client";

import { EditOutlined } from "@ant-design/icons";
import { App, Button, Input } from "antd";
import { useCallback, useEffect, useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { LegacyField, LegacyFormOverlay } from "@/components/common/LegacyFormOverlay";
import { LegacyPanel } from "@/components/common/LegacyPanel";
import { LegacyTable } from "@/components/common/LegacyTable";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { formatBuddhistDateTime } from "@/lib/datetime";
import { errorMessage, womGet, womPost, womPut } from "@/lib/wom-api";
import type { Page, ReferenceTypeDto } from "@/lib/wom-api";

interface ReferenceTypeRow {
  key: string;
  typeId: number;
  typeLabel: string;
  abbreviation: string;
  description: string;
  lastModified: string;
}

interface TypeDraft {
  typeLabel: string;
  abbreviation: string;
  description: string;
}

const EMPTY_DRAFT: TypeDraft = { typeLabel: "", abbreviation: "", description: "" };

type FormState =
  | { mode: "add"; draft: TypeDraft }
  | { mode: "edit"; row: ReferenceTypeRow; draft: TypeDraft }
  | null;

export default function ReferenceTypePage() {
  const { message } = App.useApp();
  const [draft, setDraft] = useState("");
  const [applied, setApplied] = useState("");
  const [formState, setFormState] = useState<FormState>(null);
  const [rows, setRows] = useState<ReferenceTypeRow[]>([]);
  const [loading, setLoading] = useState(false);
  const [total, setTotal] = useState(0);
  const [saving, setSaving] = useState(false);

  const load = useCallback(async (label: string) => {
    setLoading(true);
    try {
      const page = await womGet<Page<ReferenceTypeDto>>("reference-types", {
        typeLabel: label,
        page: 0,
        size: 50,
      });
      setRows(
        page.items.map((item) => ({
          key: String(item.typeId),
          typeId: item.typeId,
          typeLabel: item.typeLabel,
          abbreviation: item.abbreviation,
          description: item.description,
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

  const updateDraft = (patch: Partial<TypeDraft>) => {
    setFormState((current) => (current ? { ...current, draft: { ...current.draft, ...patch } } : current));
  };

  const handleSave = async () => {
    if (!formState) return;
    if (!formState.draft.typeLabel.trim() || !formState.draft.abbreviation.trim()) {
      message.warning("Type Label and Abbreviation are required.");
      return;
    }
    setSaving(true);
    try {
      if (formState.mode === "add") {
        await womPost<ReferenceTypeDto>("reference-types", formState.draft);
        message.success("บันทึก Reference Type เรียบร้อย");
      } else {
        await womPut<ReferenceTypeDto>(`reference-types/${formState.row.typeId}`, formState.draft);
        message.success("แก้ไข Reference Type เรียบร้อย");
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
    <EventInfoLayout breadcrumb="Base Info / Reference Type" title="Reference Type Info">
      <section className="wom-panel" data-testid="reference-type-search">
        <div className="wom-section-header">
          <span>Reference Type Info</span>
        </div>
        <div className="wom-panel__body">
          <div className="wom-form-row wom-form-row--two">
            <div className="wom-simple-field">
              <div className="wom-simple-field__label">Reference Type</div>
              <Input
                allowClear
                data-testid="reference-type-input"
                onChange={(event) => setDraft(event.target.value)}
                onPressEnter={() => setApplied(draft)}
                size="small"
                value={draft}
              />
            </div>
          </div>
          <div className="wom-form-actions">
            <LegacyButton onClick={() => setApplied(draft)} testId="reference-type-search-button" variant="search">
              Search
            </LegacyButton>
            <LegacyButton
              onClick={() => setFormState({ mode: "add", draft: { ...EMPTY_DRAFT } })}
              testId="reference-type-add-button"
              variant="reset"
            >
              Add
            </LegacyButton>
          </div>
        </div>
      </section>

      <LegacyPanel
        meta={`${total.toLocaleString("en-US")} reference types${loading ? " · กำลังโหลด…" : ""}`}
        title="Reference Type"
      >
        <LegacyTable<ReferenceTypeRow>
          columns={[
            { title: "No", key: "no", width: 60, render: (_value, _row, index) => index + 1 },
            { title: "Type Id", dataIndex: "typeId", key: "typeId", sorter: (a, b) => a.typeId - b.typeId },
            { title: "Type Label", dataIndex: "typeLabel", key: "typeLabel", sorter: (a, b) => a.typeLabel.localeCompare(b.typeLabel) },
            { title: "Abbreviation", dataIndex: "abbreviation", key: "abbreviation" },
            { title: "Description", dataIndex: "description", key: "description" },
            { title: "Last Modified", dataIndex: "lastModified", key: "lastModified", width: 170 },
            {
              title: "Edit",
              key: "edit",
              width: 60,
              render: (_value, row) => (
                <Button
                  aria-label={`Edit reference type ${row.typeLabel}`}
                  className="wom-edit-button"
                  icon={<EditOutlined />}
                  onClick={() =>
                    setFormState({
                      mode: "edit",
                      row,
                      draft: {
                        typeLabel: row.typeLabel,
                        abbreviation: row.abbreviation,
                        description: row.description,
                      },
                    })
                  }
                  size="small"
                />
              ),
            },
          ]}
          dataSource={rows}
          rowKey="key"
          testId="reference-type-table"
        />
      </LegacyPanel>

      {formState ? (
        <LegacyFormOverlay
          actions={
            <>
              <LegacyButton
                disabled={saving}
                onClick={handleSave}
                testId="reference-type-form-save"
                variant="save"
              >
                Save
              </LegacyButton>
              <LegacyButton
                onClick={() => setFormState(null)}
                testId="reference-type-form-cancel"
                variant="close"
              >
                Cancel
              </LegacyButton>
            </>
          }
          onClose={() => setFormState(null)}
          testId="reference-type-form"
          title="Reference Type"
        >
          <LegacyField label="Type Label" required>
            <Input
              data-testid="reference-type-form-type-label"
              onChange={(event) => updateDraft({ typeLabel: event.target.value })}
              size="small"
              value={formState.draft.typeLabel}
            />
          </LegacyField>
          <LegacyField label="Abbreviation" required>
            <Input
              data-testid="reference-type-form-abbreviation"
              onChange={(event) => updateDraft({ abbreviation: event.target.value })}
              size="small"
              value={formState.draft.abbreviation}
            />
          </LegacyField>
          <LegacyField label="Description" required>
            <Input
              data-testid="reference-type-form-description"
              onChange={(event) => updateDraft({ description: event.target.value })}
              size="small"
              value={formState.draft.description}
            />
          </LegacyField>
        </LegacyFormOverlay>
      ) : null}
    </EventInfoLayout>
  );
}
