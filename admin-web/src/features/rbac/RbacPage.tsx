import { CheckOutlined, EditOutlined, IdcardOutlined, LockOutlined, PlusOutlined, ReloadOutlined, SafetyCertificateOutlined, SearchOutlined, TeamOutlined, UserAddOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Avatar, Button, Card, Checkbox, Col, Empty, Form, Input, message, Modal, Progress, Row, Select, Space, Table, Tabs, Tag, Tooltip, Typography } from 'antd';
import { useEffect, useMemo, useState } from 'react';
import { api, type PageResponse } from '../../shared/api/client';
import { useAuth } from '../../shared/auth/AuthContext';

type Permission = { permissionId: number; code: string; module: string; action: string; description?: string };
type Role = { roleId: number; roleName: string; description?: string; permissions: string[] };
type Staff = { userId: number; employeeCode?: string; fullName: string; email: string; phone?: string; status: 'ACTIVE' | 'INACTIVE'; jobTitle?: string; primaryDepotId?: number; primaryDepotName?: string; depotIds: number[]; roleIds: number[]; roleNames: string[] };
type RoleForm = { roleName: string; description: string; templateRoleId?: number };
type Depot = { depotId: number; code: string; name: string };
type StaffForm = { fullName: string; email: string; phone?: string; password: string; employeeCode: string; jobTitle?: string; primaryDepotId?: number; depotIds?: number[]; roleIds: number[] };

const roleLabels: Record<string, string> = {
  SUPER_ADMIN: 'Quản trị tối cao', ADMIN: 'Quản trị viên', OPERATIONS_MANAGER: 'Quản lý vận hành',
  DEPOT_MANAGER: 'Quản lý bãi', DISPATCHER: 'Điều hành chuyến', CASHIER: 'Thu ngân', ACCOUNTANT: 'Kế toán',
  CUSTOMER_SUPPORT: 'Chăm sóc khách hàng', FLEET_MAINTENANCE: 'Bảo trì đội xe', AUDITOR: 'Kiểm soát viên',
  STAFF: 'Nhân viên', CUSTOMER: 'Khách hàng',
};
const moduleLabels: Record<string, string> = {
  dashboard: 'Tổng quan', depot: 'Bãi xe', fleet: 'Đội xe', maintenance: 'Bảo trì', driver: 'Tài xế',
  route: 'Tuyến đường', trip: 'Chuyến xe', booking: 'Đặt vé', ticket: 'Vé', customer: 'Khách hàng',
  finance: 'Tài chính', promotion: 'Khuyến mãi', report: 'Báo cáo', support: 'Hỗ trợ', rbac: 'Phân quyền',
  audit: 'Nhật ký', settings: 'Cấu hình',
};
const systemRoles = new Set(Object.keys(roleLabels));
const displayRole = (role: Role) => roleLabels[role.roleName] ?? role.description ?? role.roleName.replaceAll('_', ' ');

export function RbacPage() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const [roleForm] = Form.useForm<RoleForm>();
  const [staffForm] = Form.useForm<StaffForm>();
  const [staffPage, setStaffPage] = useState(0);
  const [staffQuery, setStaffQuery] = useState('');
  const [staffStatus, setStaffStatus] = useState<string>();
  const [selectedRoleId, setSelectedRoleId] = useState<number>();
  const [permissionDraft, setPermissionDraft] = useState<string[]>([]);
  const [editingStaff, setEditingStaff] = useState<Staff>();
  const [staffRoleDraft, setStaffRoleDraft] = useState<number[]>([]);
  const [roleQuery, setRoleQuery] = useState('');
  const [permissionQuery, setPermissionQuery] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [createPermissionDraft, setCreatePermissionDraft] = useState<string[]>([]);
  const [createStaffOpen, setCreateStaffOpen] = useState(false);
  const canManage = user?.roles?.some((role) => ['ADMIN', 'SUPER_ADMIN'].includes(role)) || user?.permissions.includes('rbac.manage');

  const permissions = useQuery({ queryKey: ['rbac-permissions'], queryFn: async () => (await api.get<Permission[]>('/api/admin/v1/rbac/permissions')).data });
  const roles = useQuery({ queryKey: ['rbac-roles'], queryFn: async () => (await api.get<Role[]>('/api/admin/v1/rbac/roles')).data });
  const staff = useQuery({
    queryKey: ['rbac-staff', staffPage, staffQuery, staffStatus],
    queryFn: async () => (await api.get<PageResponse<Staff>>('/api/admin/v1/rbac/staff', { params: { page: staffPage, size: 20, q: staffQuery || undefined, status: staffStatus } })).data,
  });
  const depots = useQuery({ queryKey: ['depot-options'], queryFn: async () => (await api.get<PageResponse<Depot>>('/api/admin/v1/depots', { params: { page: 0, size: 200, status: 'ACTIVE' } })).data.content });

  const selectedRole = roles.data?.find((role) => role.roleId === selectedRoleId);
  useEffect(() => { if (!selectedRoleId && roles.data?.length) setSelectedRoleId(roles.data[0].roleId); }, [roles.data, selectedRoleId]);
  useEffect(() => setPermissionDraft(selectedRole?.permissions ?? []), [selectedRole]);
  const filteredRoles = useMemo(() => {
    const query = roleQuery.trim().toLowerCase();
    return roles.data?.filter((role) => !query || displayRole(role).toLowerCase().includes(query) || role.roleName.toLowerCase().includes(query) || role.description?.toLowerCase().includes(query));
  }, [roles.data, roleQuery]);
  const groupedPermissions = useMemo(() => {
    const query = permissionQuery.trim().toLowerCase();
    const groups = new Map<string, Permission[]>();
    permissions.data?.filter((item) => !query || item.code.toLowerCase().includes(query) || item.description?.toLowerCase().includes(query) || (moduleLabels[item.module] ?? item.module).toLowerCase().includes(query))
      .forEach((permission) => groups.set(permission.module, [...(groups.get(permission.module) ?? []), permission]));
    return [...groups.entries()];
  }, [permissions.data, permissionQuery]);
  const dirty = !!selectedRole && JSON.stringify([...permissionDraft].sort()) !== JSON.stringify([...(selectedRole.permissions ?? [])].sort());
  const selectedLocked = selectedRole?.roleName === 'SUPER_ADMIN';

  const updatePermissions = useMutation({
    mutationFn: () => api.put(`/api/admin/v1/rbac/roles/${selectedRoleId}/permissions`, { permissionCodes: permissionDraft }),
    onSuccess: async () => { message.success('Đã cập nhật quyền cho vai trò'); await queryClient.invalidateQueries({ queryKey: ['rbac-roles'] }); },
    onError: () => message.error('Không thể cập nhật quyền cho vai trò'),
  });
  const updateStaffRoles = useMutation({
    mutationFn: () => api.put(`/api/admin/v1/rbac/users/${editingStaff?.userId}/roles`, { roleIds: staffRoleDraft }),
    onSuccess: async () => { message.success('Đã cập nhật vai trò nhân viên'); setEditingStaff(undefined); await queryClient.invalidateQueries({ queryKey: ['rbac-staff'] }); },
    onError: () => message.error('Không thể cập nhật vai trò nhân viên'),
  });
  const createRole = useMutation({
    mutationFn: (values: RoleForm) => api.post<Role>('/api/admin/v1/rbac/roles', { roleName: values.roleName.trim().toUpperCase(), description: values.description.trim(), permissionCodes: createPermissionDraft }),
    onSuccess: async ({ data }) => { message.success('Đã tạo vai trò mới'); setCreateOpen(false); roleForm.resetFields(); setCreatePermissionDraft([]); await queryClient.invalidateQueries({ queryKey: ['rbac-roles'] }); setSelectedRoleId(data.roleId); },
    onError: () => message.error('Không thể tạo vai trò; hãy kiểm tra tên có bị trùng không'),
  });
  const createStaff = useMutation({
    mutationFn: (values: StaffForm) => api.post<Staff>('/api/admin/v1/rbac/staff', { ...values, phone: values.phone?.trim() || undefined, jobTitle: values.jobTitle?.trim() || undefined, depotIds: values.depotIds ?? [] }),
    onSuccess: async () => { message.success('Đã tạo tài khoản nhân viên'); setCreateStaffOpen(false); staffForm.resetFields(); setStaffPage(0); await queryClient.invalidateQueries({ queryKey: ['rbac-staff'] }); },
    onError: () => message.error('Không thể tạo nhân viên; hãy kiểm tra email và mã nhân viên'),
  });

  const toggleModule = (items: Permission[], checked: boolean) => {
    const codes = new Set(permissionDraft);
    items.forEach((item) => checked ? codes.add(item.code) : codes.delete(item.code));
    setPermissionDraft([...codes]);
  };
  const openCreate = () => { roleForm.resetFields(); setCreatePermissionDraft([]); setCreateOpen(true); };
  const copyTemplate = (roleId?: number) => setCreatePermissionDraft(roles.data?.find((role) => role.roleId === roleId)?.permissions ?? []);

  const staffTab = <>
    <div className="rbac-staff-toolbar">
      <Space className="toolbar" wrap>
        <Input.Search allowClear placeholder="Tên, mã, email hoặc số điện thoại" onSearch={(value) => { setStaffQuery(value); setStaffPage(0); }} style={{ width: 320 }} />
        <Select allowClear placeholder="Trạng thái" value={staffStatus} onChange={(value) => { setStaffStatus(value); setStaffPage(0); }} options={[{ value: 'ACTIVE', label: 'Đang hoạt động' }, { value: 'INACTIVE', label: 'Đã khóa' }]} style={{ width: 180 }} />
        <Button icon={<ReloadOutlined />} onClick={() => staff.refetch()}>Làm mới</Button>
      </Space>
      <Button type="primary" icon={<UserAddOutlined />} disabled={!canManage} onClick={() => { staffForm.resetFields(); setCreateStaffOpen(true); }}>Thêm nhân viên</Button>
    </div>
    {staff.isError && <Alert showIcon type="error" message="Không tải được danh sách nhân viên" />}
    <Table rowKey="userId" loading={staff.isLoading} dataSource={staff.data?.content} pagination={{ current: staffPage + 1, pageSize: 20, total: staff.data?.totalElements, showTotal: (total) => `${total} nhân viên`, onChange: (page) => setStaffPage(page - 1) }} columns={[
      { title: 'Nhân viên', render: (_, record) => <div className="staff-identity"><Avatar icon={<IdcardOutlined />} /><span><Typography.Text strong>{record.fullName}</Typography.Text><br /><Typography.Text type="secondary">{record.employeeCode || 'Chưa có mã'}{record.jobTitle ? ` · ${record.jobTitle}` : ''}</Typography.Text></span></div> },
      { title: 'Liên hệ', responsive: ['md'], render: (_, record) => <><Typography.Text>{record.email}</Typography.Text><br /><Typography.Text type="secondary">{record.phone || 'Chưa có số điện thoại'}</Typography.Text></> },
      { title: 'Bãi chính', dataIndex: 'primaryDepotName', responsive: ['lg'], render: (value?: string) => value || <Typography.Text type="secondary">Toàn hệ thống</Typography.Text> },
      { title: 'Vai trò', dataIndex: 'roleNames', render: (values: string[]) => <Space wrap>{values.map((role) => <Tag color="green" key={role}>{roleLabels[role] ?? role}</Tag>)}</Space> },
      { title: 'Trạng thái', dataIndex: 'status', width: 140, render: (value: string) => <Tag color={value === 'ACTIVE' ? 'success' : 'error'}>{value === 'ACTIVE' ? 'Hoạt động' : 'Đã khóa'}</Tag> },
      { title: 'Thao tác', width: 150, render: (_, record) => <Button icon={<EditOutlined />} disabled={!canManage} onClick={() => { setEditingStaff(record); setStaffRoleDraft(record.roleIds); }}>Phân quyền</Button> },
    ]} />
  </>;

  const roleTab = <Row gutter={[18, 18]} className="rbac-layout">
    <Col xs={24} xl={8}><Card className="role-catalog" title={<div><Typography.Text strong>Vai trò hệ thống</Typography.Text><Typography.Text type="secondary" className="role-count">{roles.data?.length ?? 0} vai trò</Typography.Text></div>} extra={<Button type="primary" icon={<PlusOutlined />} disabled={!canManage} onClick={openCreate}>Thêm vai trò</Button>}>
      <Input allowClear prefix={<SearchOutlined />} placeholder="Tìm vai trò..." value={roleQuery} onChange={(event) => setRoleQuery(event.target.value)} />
      <div className="role-list">
        {filteredRoles?.map((role) => <button type="button" key={role.roleId} className={`role-list-item ${role.roleId === selectedRoleId ? 'active' : ''}`} onClick={() => setSelectedRoleId(role.roleId)}>
          <Avatar size={36} className="role-avatar">{displayRole(role).charAt(0).toUpperCase()}</Avatar>
          <span className="role-list-copy"><span><strong>{displayRole(role)}</strong>{systemRoles.has(role.roleName) && <Tooltip title="Vai trò hệ thống"><LockOutlined /></Tooltip>}</span><small>{role.description || role.roleName}</small><span className="role-meta"><Tag>{role.permissions.length} quyền</Tag><code>{role.roleName}</code></span></span>
        </button>)}
        {!filteredRoles?.length && <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Không tìm thấy vai trò" />}
      </div>
    </Card></Col>
    <Col xs={24} xl={16}><Card className="permission-editor" title={selectedRole ? <div><Space><SafetyCertificateOutlined /><Typography.Text strong>{displayRole(selectedRole)}</Typography.Text>{selectedLocked && <Tag icon={<LockOutlined />}>Bảo vệ</Tag>}</Space><Typography.Text type="secondary" className="permission-subtitle">{selectedRole.description || selectedRole.roleName}</Typography.Text></div> : 'Chi tiết quyền'} extra={<Space><Button disabled={!canManage || selectedLocked || permissionDraft.length === 0} onClick={() => setPermissionDraft([])}>Bỏ chọn</Button><Button type="primary" icon={<CheckOutlined />} loading={updatePermissions.isPending} disabled={!canManage || selectedLocked || !dirty} onClick={() => updatePermissions.mutate()}>Lưu thay đổi</Button></Space>}>
      {!selectedRole ? <Empty description="Chọn một vai trò để cấu hình" /> : <>
        {selectedLocked && <Alert showIcon type="info" message="Quản trị tối cao luôn có toàn bộ quyền" description="Vai trò này được bảo vệ và không thể giảm quyền từ giao diện hoặc API." />}
        <div className="permission-toolbar"><Input allowClear prefix={<SearchOutlined />} placeholder="Tìm theo mã, mô tả hoặc module..." value={permissionQuery} onChange={(event) => setPermissionQuery(event.target.value)} /><div><Typography.Text strong>{permissionDraft.length}/{permissions.data?.length ?? 0} quyền đã chọn</Typography.Text><Progress percent={permissions.data?.length ? Math.round(permissionDraft.length / permissions.data.length * 100) : 0} showInfo={false} size="small" /></div></div>
        <Space direction="vertical" size={12} style={{ width: '100%' }} className="permission-groups">
          {groupedPermissions.map(([module, items]) => {
            const selectedCount = items.filter((item) => permissionDraft.includes(item.code)).length;
            return <div className="permission-group" key={module}>
              <div className="permission-group-heading"><Checkbox disabled={!canManage || selectedLocked} checked={selectedCount === items.length} indeterminate={selectedCount > 0 && selectedCount < items.length} onChange={(event) => toggleModule(items, event.target.checked)}><Typography.Text strong>{moduleLabels[module] ?? module}</Typography.Text></Checkbox><Tag color={selectedCount === items.length ? 'green' : undefined}>{selectedCount}/{items.length}</Tag></div>
              <Checkbox.Group disabled={!canManage || selectedLocked} value={permissionDraft} onChange={(values) => setPermissionDraft(values as string[])}>
                <Row gutter={[10, 10]}>{items.map((permission) => <Col xs={24} md={12} key={permission.code}><label className={`permission-item ${permissionDraft.includes(permission.code) ? 'selected' : ''}`}><Checkbox value={permission.code} /><span className="permission-label"><strong>{permission.code}</strong><small>{permission.description || permission.action}</small></span></label></Col>)}</Row>
              </Checkbox.Group>
            </div>;
          })}
          {!groupedPermissions.length && <Empty description="Không tìm thấy quyền phù hợp" />}
        </Space>
      </>}
    </Card></Col>
  </Row>;

  return <>
    <div className="page-heading"><div><Typography.Title level={2}>Nhân viên & phân quyền</Typography.Title><Typography.Text type="secondary">Quản lý vai trò rõ ràng, phân quyền theo nhóm chức năng và nguyên tắc quyền tối thiểu</Typography.Text></div></div>
    <Tabs items={[{ key: 'staff', label: <Space><TeamOutlined />Nhân viên</Space>, children: staffTab }, { key: 'roles', label: <Space><SafetyCertificateOutlined />Vai trò & quyền</Space>, children: roleTab }]} />
    <Modal width={680} title="Tạo vai trò mới" open={createOpen} okText="Tạo vai trò" cancelText="Đóng" okButtonProps={{ icon: <PlusOutlined /> }} confirmLoading={createRole.isPending} onCancel={() => setCreateOpen(false)} onOk={() => roleForm.submit()}>
      <Alert showIcon type="info" message="Nên bắt đầu với ít quyền nhất" description="Bạn có thể sao chép quyền từ một vai trò gần giống rồi tinh chỉnh sau khi tạo." style={{ marginBottom: 18 }} />
      <Form form={roleForm} layout="vertical" onFinish={(values) => createRole.mutate(values)}>
        <Form.Item name="roleName" label="Mã vai trò" extra="Ví dụ: SALES_SUPERVISOR. Mã sẽ được tự động viết hoa." normalize={(value) => String(value ?? '').toUpperCase().replace(/[^A-Z0-9_]/g, '_')} rules={[{ required: true, message: 'Nhập mã vai trò' }, { pattern: /^[A-Z][A-Z0-9_]*$/, message: 'Bắt đầu bằng chữ và chỉ dùng A-Z, 0-9, dấu gạch dưới' }]}><Input maxLength={80} placeholder="SALES_SUPERVISOR" /></Form.Item>
        <Form.Item name="description" label="Tên hiển thị / mô tả" rules={[{ required: true, message: 'Nhập tên hiển thị' }, { max: 255 }]}><Input placeholder="Giám sát bán vé" /></Form.Item>
        <Form.Item name="templateRoleId" label="Sao chép quyền từ vai trò" extra="Không bắt buộc; chỉ sao chép danh sách quyền."><Select allowClear showSearch optionFilterProp="label" onChange={copyTemplate} options={roles.data?.map((role) => ({ value: role.roleId, label: `${displayRole(role)} · ${role.permissions.length} quyền` }))} /></Form.Item>
        <Form.Item label={`Quyền ban đầu (${createPermissionDraft.length})`}><Select mode="multiple" allowClear showSearch optionFilterProp="label" value={createPermissionDraft} onChange={setCreatePermissionDraft} maxTagCount="responsive" placeholder="Chọn các quyền cần thiết" options={permissions.data?.map((permission) => ({ value: permission.code, label: `${moduleLabels[permission.module] ?? permission.module} · ${permission.code}` }))} /></Form.Item>
      </Form>
    </Modal>
    <Modal width={760} title={<Space><UserAddOutlined />Thêm nhân viên</Space>} open={createStaffOpen} okText="Tạo nhân viên" cancelText="Đóng" okButtonProps={{ icon: <UserAddOutlined /> }} confirmLoading={createStaff.isPending} onCancel={() => setCreateStaffOpen(false)} onOk={() => staffForm.submit()} destroyOnHidden>
      <Alert showIcon type="info" message="Tạo tài khoản quản trị nội bộ" description="Nhân viên sẽ đăng nhập bằng email và mật khẩu tạm thời bên dưới. Vai trò quyết định chức năng, phạm vi bãi quyết định dữ liệu được phép truy cập." style={{ marginBottom: 18 }} />
      <Form form={staffForm} layout="vertical" onFinish={(values) => createStaff.mutate(values)} requiredMark="optional">
        <Typography.Text strong>Thông tin nhân viên</Typography.Text>
        <Row gutter={16} style={{ marginTop: 12 }}>
          <Col xs={24} md={12}><Form.Item name="fullName" label="Họ và tên" rules={[{ required: true, message: 'Nhập họ và tên' }, { max: 100 }]}><Input placeholder="Nguyễn Văn An" /></Form.Item></Col>
          <Col xs={24} md={12}><Form.Item name="employeeCode" label="Mã nhân viên" normalize={(value) => String(value ?? '').toUpperCase().replace(/[^A-Z0-9_-]/g, '')} rules={[{ required: true, message: 'Nhập mã nhân viên' }, { max: 30 }]}><Input placeholder="NV-0012" /></Form.Item></Col>
          <Col xs={24} md={12}><Form.Item name="jobTitle" label="Chức danh"><Input placeholder="Điều hành viên" maxLength={100} /></Form.Item></Col>
          <Col xs={24} md={12}><Form.Item name="phone" label="Số điện thoại"><Input placeholder="0901 234 567" maxLength={30} /></Form.Item></Col>
        </Row>
        <Typography.Text strong>Tài khoản đăng nhập</Typography.Text>
        <Row gutter={16} style={{ marginTop: 12 }}>
          <Col xs={24} md={12}><Form.Item name="email" label="Email" rules={[{ required: true, message: 'Nhập email' }, { type: 'email', message: 'Email không hợp lệ' }]}><Input autoComplete="off" placeholder="nhanvien@busbooking.vn" /></Form.Item></Col>
          <Col xs={24} md={12}><Form.Item name="password" label="Mật khẩu tạm thời" extra="Tối thiểu 8 ký tự" rules={[{ required: true, message: 'Nhập mật khẩu tạm thời' }, { min: 8, message: 'Mật khẩu cần ít nhất 8 ký tự' }]}><Input.Password autoComplete="new-password" placeholder="Ít nhất 8 ký tự" /></Form.Item></Col>
        </Row>
        <Typography.Text strong>Vai trò và phạm vi dữ liệu</Typography.Text>
        <Row gutter={16} style={{ marginTop: 12 }}>
          <Col xs={24}><Form.Item name="roleIds" label="Vai trò" extra="Có thể gán nhiều vai trò; quyền hiệu lực là tổng quyền của các vai trò." rules={[{ required: true, message: 'Chọn ít nhất một vai trò' }]}><Select mode="multiple" showSearch optionFilterProp="label" placeholder="Chọn vai trò" options={roles.data?.filter((role) => role.roleName !== 'CUSTOMER').map((role) => ({ value: role.roleId, label: displayRole(role) }))} /></Form.Item></Col>
          <Col xs={24} md={12}><Form.Item name="primaryDepotId" label="Bãi làm việc chính"><Select allowClear showSearch optionFilterProp="label" placeholder="Không giới hạn bãi chính" options={depots.data?.map((depot) => ({ value: depot.depotId, label: `${depot.code} — ${depot.name}` }))} /></Form.Item></Col>
          <Col xs={24} md={12}><Form.Item name="depotIds" label="Phạm vi bãi" extra="Để trống nếu vai trò được phép làm việc toàn hệ thống."><Select mode="multiple" allowClear showSearch optionFilterProp="label" placeholder="Chọn các bãi được truy cập" options={depots.data?.map((depot) => ({ value: depot.depotId, label: `${depot.code} — ${depot.name}` }))} /></Form.Item></Col>
        </Row>
      </Form>
    </Modal>
    <Modal title={`Phân quyền · ${editingStaff?.fullName ?? ''}`} open={!!editingStaff} okText="Lưu vai trò" cancelText="Đóng" okButtonProps={{ icon: <CheckOutlined />, disabled: staffRoleDraft.length === 0 }} confirmLoading={updateStaffRoles.isPending} onCancel={() => setEditingStaff(undefined)} onOk={() => updateStaffRoles.mutate()}>
      <Form layout="vertical"><Form.Item label="Vai trò được gán" extra="Một nhân viên có thể đảm nhiệm nhiều vai trò."><Select mode="multiple" value={staffRoleDraft} onChange={setStaffRoleDraft} optionFilterProp="label" options={roles.data?.filter((role) => role.roleName !== 'CUSTOMER').map((role) => ({ value: role.roleId, label: displayRole(role) }))} /></Form.Item></Form>
    </Modal>
  </>;
}
