import { PlusOutlined, SearchOutlined } from '@ant-design/icons'
import { App, Button, Card, Form, Input, Modal, Select, Space, Switch, Table, Tag, type TableColumnsType } from 'antd'
import { useEffect, useState, type ReactNode } from 'react'
import { ApiError } from '../api/client'
import { masterApi, type MasterRecord, type Page } from '../api/masters'
import { useAuth } from '../auth/AuthContext'

type Filters = Record<string, string | boolean | undefined>

interface Props<T extends MasterRecord> {
  title: string
  /** API のパス（items / locations / partners） */
  resource: string
  /** 一覧の列（状態・更新日時・操作の列は自動で追加） */
  columns: TableColumnsType<T>
  /** キーワード欄のプレースホルダー */
  keywordPlaceholder: string
  /** キーワード・状態以外の絞り込み項目（Form.Item） */
  extraFilters?: ReactNode
  /** 登録・編集フォームの項目（Form.Item）。mode で登録時だけの項目を出し分ける */
  formFields: (mode: 'create' | 'edit') => ReactNode
  /** 登録フォームの初期値 */
  createDefaults?: Partial<T>
}

const PAGE_SIZE = 20
const EMPTY = { content: [], total: 0 }

/**
 * マスタ画面の共通部品：検索 → 一覧（ページング）→ 登録／編集モーダル。
 * 登録・編集ボタンは管理者だけに表示する。
 */
export default function MasterListPage<T extends MasterRecord>(props: Props<T>) {
  const { title, resource, columns, keywordPlaceholder, extraFilters, formFields, createDefaults } = props
  const { user } = useAuth()
  const isAdmin = user?.role === 'ADMIN'
  const { message } = App.useApp()
  const [searchForm] = Form.useForm<Filters>()
  const [editForm] = Form.useForm()

  const [filters, setFilters] = useState<Filters>({})
  const [page, setPage] = useState(1)
  /** 保存後の再読み込み用。値を増やすと一覧を取り直す */
  const [reloadCount, setReloadCount] = useState(0)
  /** null: モーダル非表示、'new': 新規登録、T: 編集中のレコード */
  const [editing, setEditing] = useState<T | 'new' | null>(null)
  const [saving, setSaving] = useState(false)

  // 一覧の取得。requestKey が変わるたびに取り直し、古いリクエストの結果は捨てる
  const requestKey = JSON.stringify({ resource, filters, page, reloadCount })
  const [result, setResult] = useState<{ key: string; data: Page<T> }>({ key: '', data: EMPTY })
  const loading = result.key !== requestKey
  const data = result.data

  useEffect(() => {
    let cancelled = false
    masterApi<T>(resource)
      .list({ ...filters, page: page - 1, size: PAGE_SIZE })
      .then((data) => {
        if (!cancelled) setResult({ key: requestKey, data })
      })
      .catch((e: unknown) => {
        if (cancelled) return
        message.error(e instanceof Error ? e.message : '読み込みに失敗しました')
        setResult((prev) => ({ key: requestKey, data: prev.data }))
      })
    return () => {
      cancelled = true
    }
    // requestKey に resource / filters / page / reloadCount がすべて含まれる
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [requestKey, message])

  const openCreate = () => {
    editForm.resetFields()
    editForm.setFieldsValue(createDefaults ?? {})
    setEditing('new')
  }

  const openEdit = (record: T) => {
    editForm.resetFields()
    editForm.setFieldsValue(record)
    setEditing(record)
  }

  const save = async () => {
    let values
    try {
      values = await editForm.validateFields()
    } catch {
      return // 入力エラーは各項目の下に表示済み
    }
    setSaving(true)
    try {
      const apiClient = masterApi<T>(resource)
      if (editing === 'new') {
        await apiClient.create(values)
        message.success('登録しました')
      } else if (editing) {
        await apiClient.update(editing.id, { ...values, version: editing.version })
        message.success('更新しました')
      }
      setEditing(null)
      setReloadCount((n) => n + 1)
    } catch (e) {
      if (e instanceof ApiError) {
        // サーバーの入力チェックエラーを各項目の下に表示する
        editForm.setFields(Object.entries(e.fieldErrors).map(([name, msg]) => ({ name, errors: [msg] })))
        message.error(e.message)
      } else {
        message.error('保存に失敗しました')
      }
    } finally {
      setSaving(false)
    }
  }

  const allColumns: TableColumnsType<T> = [
    ...columns,
    {
      title: '状態',
      dataIndex: 'active',
      width: 80,
      render: (active: boolean) => (active ? <Tag color="green">有効</Tag> : <Tag>無効</Tag>),
    },
    {
      title: '更新日時',
      dataIndex: 'updatedAt',
      width: 170,
      render: (v: string) => new Date(v).toLocaleString('ja-JP'),
    },
    ...(isAdmin
      ? [{ title: '操作', key: 'actions', width: 80, render: (_: unknown, r: T) => <a onClick={() => openEdit(r)}>編集</a> }]
      : []),
  ]

  return (
    <Card
      title={title}
      extra={
        isAdmin && (
          <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
            新規登録
          </Button>
        )
      }
    >
      <Form
        form={searchForm}
        layout="inline"
        style={{ marginBottom: 16, rowGap: 8 }}
        onFinish={(values) => {
          setPage(1)
          setFilters(values)
          setReloadCount((n) => n + 1) // 同じ条件で再検索しても最新を取り直す
        }}
      >
        <Form.Item name="keyword">
          <Input placeholder={keywordPlaceholder} allowClear style={{ width: 260 }} />
        </Form.Item>
        {extraFilters}
        <Form.Item name="active">
          <Select
            placeholder="状態"
            allowClear
            style={{ width: 110 }}
            options={[
              { value: true, label: '有効' },
              { value: false, label: '無効' },
            ]}
          />
        </Form.Item>
        <Button type="primary" htmlType="submit" icon={<SearchOutlined />}>
          検索
        </Button>
      </Form>

      <Table<T>
        rowKey="id"
        size="middle"
        columns={allColumns}
        dataSource={data.content}
        loading={loading}
        pagination={{
          current: page,
          pageSize: PAGE_SIZE,
          total: data.total,
          showSizeChanger: false,
          showTotal: (total) => `全 ${total} 件`,
          onChange: setPage,
        }}
      />

      <Modal
        title={`${title} ${editing === 'new' ? '新規登録' : '編集'}`}
        open={editing !== null}
        onOk={save}
        okText={editing === 'new' ? '登録' : '更新'}
        confirmLoading={saving}
        onCancel={() => setEditing(null)}
        destroyOnHidden
        forceRender
      >
        <Form form={editForm} layout="vertical" autoComplete="off">
          {editing !== null && formFields(editing === 'new' ? 'create' : 'edit')}
          {editing !== null && editing !== 'new' && (
            <Space>
              <Form.Item name="active" label="状態" valuePropName="checked">
                <Switch checkedChildren="有効" unCheckedChildren="無効" />
              </Form.Item>
            </Space>
          )}
        </Form>
      </Modal>
    </Card>
  )
}
