"use client";

import { PlusOutlined, ReloadOutlined, SearchOutlined } from "@ant-design/icons";
import {
  Alert,
  App,
  Button,
  Card,
  Empty,
  Form,
  Input,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Tooltip,
} from "antd";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useSession } from "@/components/session";
import { apiFetch, ApiError } from "@/lib/api";
import { amount, dateOnly, display, originLabel } from "@/lib/format";
import type { CreditRecord, PageResponse } from "@/lib/types";

interface Filters {
  identity?: string;
  customerName?: string;
  creditLimitType?: string;
  status?: "ACTIVE" | "INACTIVE";
}

export default function CreditListPage() {
  const router = useRouter();
  const { message } = App.useApp();
  const user = useSession();
  const canWrite = user?.role === "OPERATOR";

  const [form] = Form.useForm<Filters>();
  const [filters, setFilters] = useState<Filters>({});
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(20);
  const [sort, setSort] = useState("createdAt");
  const [direction, setDirection] = useState<"asc" | "desc">("desc");
  const [data, setData] = useState<PageResponse<CreditRecord> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    const params = new URLSearchParams();
    if (filters.identity) params.set("identity", filters.identity);
    if (filters.customerName) params.set("customerName", filters.customerName);
    if (filters.creditLimitType) params.set("creditLimitType", filters.creditLimitType);
    if (filters.status) params.set("status", filters.status);
    params.set("page", String(page));
    params.set("size", String(size));
    params.set("sort", sort);
    params.set("direction", direction);

    apiFetch<PageResponse<CreditRecord>>(`/api/credits?${params.toString()}`)
      .then((next) => {
        if (active) {
          setData(next);
          setError(null);
        }
      })
      .catch((caught: unknown) => {
        if (active) {
          setError(caught instanceof ApiError ? caught.message : "Could not load credit records");
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, [filters, page, size, sort, direction, reloadKey]);

  function refresh() {
    setLoading(true);
    setReloadKey((value) => value + 1);
  }

  async function deactivate(record: CreditRecord) {
    try {
      await apiFetch<CreditRecord>(`/api/credits/${record.id}/deactivate`, { method: "POST" });
      message.success("Credit record deactivated");
      refresh();
    } catch (caught) {
      message.error(caught instanceof ApiError ? caught.message : "Deactivation failed");
    }
  }

  return (
    <Space direction="vertical" size="large" style={{ width: "100%" }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Credit records</h1>
          <div className="muted">
            Search and manage the isolated POC credit dataset. Unknown values are shown as stored.
          </div>
        </div>
        {canWrite ? (
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => router.push("/credits/new")}
            data-testid="credit-create-button"
          >
            Create credit
          </Button>
        ) : (
          <Tag data-testid="read-only-badge">View-only role</Tag>
        )}
      </div>

      <Card size="small">
        <Form<Filters>
          form={form}
          layout="inline"
          onFinish={(values) => {
            setLoading(true);
            setPage(0);
            setFilters(values);
          }}
        >
          <Form.Item name="identity" label="Identity">
            <Input allowClear placeholder="MSISDN / party id" data-testid="credits-search-identity" />
          </Form.Item>
          <Form.Item name="customerName" label="Customer name">
            <Input allowClear placeholder="Name contains" data-testid="credits-search-name" />
          </Form.Item>
          <Form.Item name="creditLimitType" label="Type (exact)">
            <Input allowClear placeholder="raw code" style={{ width: 130 }} />
          </Form.Item>
          <Form.Item name="status" label="Status">
            <Select
              allowClear
              placeholder="Any"
              style={{ width: 120 }}
              options={[
                { value: "ACTIVE", label: "ACTIVE" },
                { value: "INACTIVE", label: "INACTIVE" },
              ]}
            />
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit" icon={<SearchOutlined />} data-testid="credits-search-submit">
                Search
              </Button>
              <Button
                onClick={() => {
                  setLoading(true);
                  form.resetFields();
                  setPage(0);
                  setFilters({});
                }}
              >
                Reset
              </Button>
            </Space>
          </Form.Item>
        </Form>

        <Space style={{ marginTop: 12 }} wrap>
          <span className="muted">Sort by</span>
          <Select
            value={sort}
            style={{ width: 160 }}
            onChange={(value) => {
              setLoading(true);
              setPage(0);
              setSort(value);
            }}
            options={[
              { value: "createdAt", label: "Created at" },
              { value: "updatedAt", label: "Updated at" },
              { value: "primaryIdentity", label: "Identity" },
              { value: "customerName", label: "Customer name" },
              { value: "status", label: "Status" },
              { value: "id", label: "ID" },
            ]}
          />
          <Select
            value={direction}
            style={{ width: 120 }}
            onChange={(value) => {
              setLoading(true);
              setPage(0);
              setDirection(value);
            }}
            options={[
              { value: "desc", label: "Descending" },
              { value: "asc", label: "Ascending" },
            ]}
          />
          <Tooltip title="Reload">
            <Button icon={<ReloadOutlined />} onClick={refresh} aria-label="Reload" />
          </Tooltip>
        </Space>
      </Card>

      {error ? (
        <Alert
          type="error"
          showIcon
          message={error}
          action={
            <Button size="small" onClick={refresh}>
              Retry
            </Button>
          }
        />
      ) : null}

      <Table<CreditRecord>
        rowKey="id"
        data-testid="credits-table"
        loading={loading}
        dataSource={data?.items ?? []}
        locale={{
          emptyText: (
            <Empty
              description={
                error ? "No data because the request failed" : "No credit records match the current filters"
              }
            />
          ),
        }}
        pagination={{
          current: page + 1,
          pageSize: size,
          total: data?.totalElements ?? 0,
          showSizeChanger: true,
          pageSizeOptions: [10, 20, 50, 100],
          showTotal: (total) => `${total} records`,
          onChange: (nextPage, nextSize) => {
            setLoading(true);
            setPage(nextPage - 1);
            setSize(nextSize);
          },
        }}
        scroll={{ x: 1200 }}
        columns={[
          {
            title: "Identity",
            dataIndex: "primaryIdentity",
            render: (value: string, record) => (
              <Button type="link" style={{ padding: 0 }} onClick={() => router.push(`/credits/${record.id}`)}>
                {value}
              </Button>
            ),
          },
          { title: "Customer name", dataIndex: "customerName", render: (value: string | null) => display(value) },
          { title: "Type (raw)", dataIndex: "creditLimitType", render: (value: string | null) => display(value) },
          { title: "Auto", dataIndex: "autoLimit", align: "right", render: (value: number | null) => amount(value) },
          { title: "Fix", dataIndex: "fixLimit", align: "right", render: (value: number | null) => amount(value) },
          { title: "Temp", dataIndex: "tempLimit", align: "right", render: (value: number | null) => amount(value) },
          {
            title: "Effective",
            key: "effective",
            render: (_, record) => `${dateOnly(record.effectiveStart)} → ${dateOnly(record.effectiveEnd)}`,
          },
          {
            title: "Status",
            dataIndex: "status",
            render: (value: string) => <Tag color={value === "ACTIVE" ? "green" : "default"}>{value}</Tag>,
          },
          {
            title: "Origin",
            dataIndex: "dataOrigin",
            render: (value: string) => (
              <Tooltip title={originLabel(value)}>
                <Tag color={value === "OBSERVED_SAMPLE" ? "gold" : value === "SYNTHETIC" ? "purple" : "blue"}>
                  {value}
                </Tag>
              </Tooltip>
            ),
          },
          {
            title: "Actions",
            key: "actions",
            fixed: "right",
            render: (_, record) => (
              <Space>
                <Button size="small" onClick={() => router.push(`/credits/${record.id}`)}>
                  View
                </Button>
                {canWrite ? (
                  <Button size="small" onClick={() => router.push(`/credits/${record.id}/edit`)}>
                    Edit
                  </Button>
                ) : null}
                {canWrite && record.status === "ACTIVE" ? (
                  <Popconfirm
                    title="Deactivate this credit record?"
                    description="Soft deactivation only; the record and its audit history are retained."
                    onConfirm={() => void deactivate(record)}
                  >
                    <Button size="small" danger>
                      Deactivate
                    </Button>
                  </Popconfirm>
                ) : null}
              </Space>
            ),
          },
        ]}
      />
    </Space>
  );
}
