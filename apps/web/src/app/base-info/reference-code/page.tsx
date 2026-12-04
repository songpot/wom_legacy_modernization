"use client";

import { EditOutlined } from "@ant-design/icons";
import { App, Button, Input, Select } from "antd";
import { useMemo, useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { LegacyField, LegacyFormOverlay } from "@/components/common/LegacyFormOverlay";
import { LegacyPanel } from "@/components/common/LegacyPanel";
import { LegacyTable } from "@/components/common/LegacyTable";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import {
  REFERENCE_CODES,
  REFERENCE_TYPES,
  type ReferenceCodeRow,
} from "@/mocks/reference-data";

const { TextArea } = Input;

interface CodeDraft {
  fullName: string;
  shortName: string;
  detail: string;
  childAttributeCode: string;
  enable: "Enable" | "Disable";
}

const EMPTY_DRAFT: CodeDraft = {
  fullName: "",
  shortName: "",
  detail: "",
  childAttributeCode: "",
  enable: "Disable",
};

type FormState =
  | { mode: "add"; draft: CodeDraft }
  | { mode: "edit"; row: ReferenceCodeRow; draft: CodeDraft }
  | null;

export default function ReferenceCodePage() {
  const { message } = App.useApp();
  const [typeDraft, setTypeDraft] = useState<string | null>("EVENT_CLASS");
  const [codeDraft, setCodeDraft] = useState("");
  const [filters, setFilters] = useState<{ type: string | null; code: string }>({
    type: null,
    code: "",
  });
  const [formState, setFormState] = useState<FormState>(null);

  const typeOptions = REFERENCE_TYPES.map((row) => ({ value: row.typeLabel, label: row.typeLabel }));

  const rows = useMemo(() => {
    return REFERENCE_CODES.filter((row) => {
      if (filters.type && row.referenceType !== filters.type) return false;
      if (filters.code && !row.referenceCode.toLowerCase().includes(filters.code.toLowerCase())) {
        return false;
      }
      return true;
    });
  }, [filters]);

  const updateDraft = (patch: Partial<CodeDraft>) => {
    setFormState((current) => (current ? { ...current, draft: { ...current.draft, ...patch } } : current));
  };

  const handleAdd = () => {
    // The legacy screen requires a Reference Type before the add form opens.
    if (!typeDraft) {
      message.warning("กรุณาเลือก Reference Type ก่อนกดปุ่ม Add");
      return;
    }
    setFormState({ mode: "add", draft: { ...EMPTY_DRAFT } });
  };

  const handleSave = () => {
    if (!formState) return;
    if (!formState.draft.fullName.trim() || !formState.draft.shortName.trim()) {
      message.warning("Full Name and Short Name are required.");
      return;
    }
    message.success("Mock save — reference codes are not persisted in this UI mockup.");
    setFormState(null);
  };

  return (
    <EventInfoLayout breadcrumb="Base Info / Reference Code" title="รหัสอ้างอิง">
      <section className="wom-panel" data-testid="reference-code-search">
        <div className="wom-section-header">
          <span>รหัสอ้างอิง</span>
        </div>
        <div className="wom-panel__body">
          <div className="wom-form-row wom-form-row--two">
            <div className="wom-simple-field">
              <div className="wom-simple-field__label">Reference Type</div>
              <Select
                allowClear
                data-testid="reference-code-type"
                onChange={(value) => setTypeDraft(value ?? null)}
                options={typeOptions}
                placeholder="-- เลือก --"
                showSearch
                size="small"
                style={{ width: "100%" }}
                value={typeDraft}
              />
            </div>
            <div className="wom-simple-field">
              <div className="wom-simple-field__label">Reference Code</div>
              <Input
                allowClear
                data-testid="reference-code-input"
                onChange={(event) => setCodeDraft(event.target.value)}
                onPressEnter={() => setFilters({ type: typeDraft, code: codeDraft })}
                size="small"
                value={codeDraft}
              />
            </div>
          </div>
          <div className="wom-form-actions">
            <LegacyButton
              onClick={() => setFilters({ type: typeDraft, code: codeDraft })}
              testId="reference-code-search-button"
              variant="search"
            >
              Search
            </LegacyButton>
            <LegacyButton onClick={handleAdd} testId="reference-code-add-button" variant="reset">
              Add
            </LegacyButton>
          </div>
        </div>
      </section>

      <LegacyPanel meta={`${rows.length} reference codes`} title="Reference Code">
        <LegacyTable<ReferenceCodeRow>
          columns={[
            { title: "No", key: "no", width: 60, render: (_value, _row, index) => index + 1 },
            { title: "Full Name", dataIndex: "fullName", key: "fullName", sorter: (a, b) => a.fullName.localeCompare(b.fullName) },
            { title: "Short Name", dataIndex: "shortName", key: "shortName" },
            { title: "Detail", dataIndex: "detail", key: "detail" },
            { title: "Reference Type", dataIndex: "referenceType", key: "referenceType" },
            { title: "Reference Code", dataIndex: "referenceCode", key: "referenceCode", align: "right" },
            { title: "Last Modified", dataIndex: "lastModified", key: "lastModified", width: 170 },
            {
              title: "Enable?",
              dataIndex: "enabled",
              key: "enabled",
              width: 90,
              render: (value: boolean) => (
                <span className={value ? "wom-status-active" : "wom-cell-muted"}>
                  {value ? "ใช้งาน" : "ไม่ใช้งาน"}
                </span>
              ),
            },
            {
              title: "Edit",
              key: "edit",
              width: 60,
              render: (_value, row) => (
                <Button
                  aria-label={`Edit reference code ${row.fullName}`}
                  className="wom-edit-button"
                  icon={<EditOutlined />}
                  onClick={() =>
                    setFormState({
                      mode: "edit",
                      row,
                      draft: {
                        fullName: row.fullName,
                        shortName: row.shortName,
                        detail: row.detail,
                        childAttributeCode: row.referenceCode,
                        enable: row.enabled ? "Enable" : "Disable",
                      },
                    })
                  }
                  size="small"
                />
              ),
            },
          ]}
          dataSource={[...rows]}
          rowKey="key"
          testId="reference-code-table"
        />
      </LegacyPanel>

      {formState ? (
        <LegacyFormOverlay
          actions={
            <>
              <LegacyButton onClick={handleSave} testId="reference-code-form-save" variant="save">
                Save
              </LegacyButton>
              <LegacyButton
                onClick={() => setFormState(null)}
                testId="reference-code-form-close"
                variant="close"
              >
                Close
              </LegacyButton>
            </>
          }
          onClose={() => setFormState(null)}
          testId="reference-code-form"
          title="Reference Code"
        >
          <LegacyField label="Full Name" required>
            <Input
              data-testid="reference-code-form-full-name"
              onChange={(event) => updateDraft({ fullName: event.target.value })}
              size="small"
              value={formState.draft.fullName}
            />
          </LegacyField>
          <LegacyField label="Short Name" required>
            <Input
              data-testid="reference-code-form-short-name"
              onChange={(event) => updateDraft({ shortName: event.target.value })}
              size="small"
              value={formState.draft.shortName}
            />
          </LegacyField>
          <LegacyField label="Detail">
            <TextArea
              data-testid="reference-code-form-detail"
              onChange={(event) => updateDraft({ detail: event.target.value })}
              rows={3}
              value={formState.draft.detail}
            />
          </LegacyField>
          <LegacyField label="Child Attribute Code">
            <Input
              data-testid="reference-code-form-child-code"
              onChange={(event) => updateDraft({ childAttributeCode: event.target.value })}
              size="small"
              value={formState.draft.childAttributeCode}
            />
          </LegacyField>
          <LegacyField label="Enable?">
            <Select
              data-testid="reference-code-form-enable"
              onChange={(value: CodeDraft["enable"]) => updateDraft({ enable: value })}
              options={[
                { value: "Enable", label: "Enable" },
                { value: "Disable", label: "Disable" },
              ]}
              size="small"
              style={{ width: "100%" }}
              value={formState.draft.enable}
            />
          </LegacyField>
        </LegacyFormOverlay>
      ) : null}
    </EventInfoLayout>
  );
}
