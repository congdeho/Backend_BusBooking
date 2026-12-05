import { CheckOutlined, ClockCircleOutlined, PlayCircleOutlined, PlusOutlined, StopOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Button, DatePicker, Drawer, Form, Input, InputNumber, message, Modal, Select, Table, Tag, Typography } from 'antd';
import dayjs from 'dayjs';
import type { Dayjs } from 'dayjs';
import { useState } from 'react';
import { api, type PageResponse } from '../../shared/api/client';

type WorkOrder = { workOrderId:number; code:string; busId:number; licensePlate:string; type:string; status:string; description:string; scheduledAt?:string; totalCost:number };
type BusOption = { busId:number; licensePlate:string };
type WorkOrderForm = { busId:number; type:string; description:string; scheduledAt?:Dayjs; odometerKm?:number; totalCost?:number };
const transitions: Record<string,string[]> = { DRAFT:['SCHEDULED','CANCELLED'], SCHEDULED:['IN_PROGRESS','CANCELLED'], IN_PROGRESS:['COMPLETED','CANCELLED'] };
const types: Record<string, string> = { PERIODIC: 'Định kỳ', REPAIR: 'Sửa chữa', INSPECTION: 'Kiểm tra', EMERGENCY: 'Khẩn cấp' };
const statuses: Record<string, { label: string; color: string }> = {
  DRAFT: { label: 'Bản nháp', color: 'default' },
  SCHEDULED: { label: 'Đã lên lịch', color: 'blue' },
  IN_PROGRESS: { label: 'Đang thực hiện', color: 'orange' },
  COMPLETED: { label: 'Đã hoàn tất', color: 'green' },
  CANCELLED: { label: 'Đã hủy', color: 'red' },
};
const statusActions = {
  SCHEDULED: { label: 'Lên lịch', icon: <ClockCircleOutlined /> },
  IN_PROGRESS: { label: 'Bắt đầu', icon: <PlayCircleOutlined /> },
  COMPLETED: { label: 'Hoàn tất', icon: <CheckOutlined /> },
  CANCELLED: { label: 'Hủy phiếu', icon: <StopOutlined /> },
};
const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });

export function MaintenancePage(){
  const [page,setPage]=useState(0); const [open,setOpen]=useState(false); const [form]=Form.useForm<WorkOrderForm>(); const client=useQueryClient();
  const orders=useQuery({queryKey:['work-orders',page],queryFn:async()=>(await api.get<PageResponse<WorkOrder>>('/api/admin/v1/maintenance/work-orders',{params:{page,size:20}})).data});
  const buses=useQuery({queryKey:['fleet-options'],queryFn:async()=>(await api.get<PageResponse<BusOption>>('/api/admin/v1/fleet/buses',{params:{page:0,size:200}})).data.content});
  const create=useMutation({mutationFn:async(v:WorkOrderForm)=>api.post('/api/admin/v1/maintenance/work-orders',{...v,scheduledAt:v.scheduledAt?.toISOString()}),onSuccess:async()=>{message.success('Đã tạo phiếu bảo trì');setOpen(false);form.resetFields();await client.invalidateQueries({queryKey:['work-orders']});},onError:()=>message.error('Không thể tạo phiếu')});
  const transition=useMutation({mutationFn:async({id,status}:{id:number;status:string})=>api.post(`/api/admin/v1/maintenance/work-orders/${id}/status`,{status}),onSuccess:async()=>{message.success('Đã cập nhật trạng thái');await client.invalidateQueries({queryKey:['work-orders']});},onError:()=>message.error('Không thể cập nhật phiếu bảo trì')});
  return <>
    <div className="page-heading"><div><Typography.Title level={2}>Bảo trì đội xe</Typography.Title><Typography.Text type="secondary">Phiếu bảo dưỡng, sửa chữa và trạng thái ngừng xe</Typography.Text></div><Button type="primary" icon={<PlusOutlined/>} onClick={()=>setOpen(true)}>Tạo phiếu</Button></div>
    {orders.isError ? <Alert type="error" showIcon message="Không thể tải phiếu bảo trì" action={<Button size="small" onClick={()=>void orders.refetch()}>Thử lại</Button>} /> :
    <Table<WorkOrder> className="ops-table" size="middle" rowKey="workOrderId" loading={orders.isLoading} dataSource={orders.data?.content}
      scroll={{ x: 650 }} locale={{ emptyText: 'Chưa có phiếu bảo trì' }}
      pagination={{current:page+1,pageSize:20,total:orders.data?.totalElements,onChange:n=>setPage(n-1),hideOnSinglePage:true}} columns={[
      {title:'Phiếu / xe',width:140,render:(_,order)=><div className="ops-cell"><strong>{order.code}</strong><span className="ops-detail ops-plate">{order.licensePlate}</span></div>},
      {title:'Hạng mục',render:(_,order)=><div className="ops-cell"><strong>{types[order.type] ?? order.type}</strong><span className="ops-detail">{order.description}</span>{order.scheduledAt && <span className="ops-detail">{dayjs(order.scheduledAt).format('DD/MM/YYYY HH:mm')}</span>}</div>},
      {title:'Chi phí',dataIndex:'totalCost',align:'right',width:120,render:value=><span className="ops-money">{currency.format(value ?? 0)}</span>},
      {title:'Trạng thái',dataIndex:'status',width:125,render:value=><Tag className="ops-status" color={statuses[value]?.color}>{statuses[value]?.label ?? value}</Tag>},
      {title:'Thao tác',width:205,render:(_,order)=><div className="trip-actions">{(transitions[order.status]??[]).map(target=>{
        const action = statusActions[target as keyof typeof statusActions];
        return <Button size="small" key={target} type={target==='CANCELLED'?'default':'primary'}
          className={target==='CANCELLED'?undefined:'trip-action-primary'} danger={target==='CANCELLED'} icon={action.icon}
          loading={transition.isPending && transition.variables?.id===order.workOrderId && transition.variables.status===target}
          onClick={()=>{
            const command = { id: order.workOrderId, status: target };
            if(target==='CANCELLED') {
              Modal.confirm({ title: `Hủy phiếu ${order.code}?`, okText:'Hủy phiếu', cancelText:'Quay lại', okButtonProps:{ danger:true }, onOk:()=>transition.mutateAsync(command) });
            } else transition.mutate(command);
          }}>{action.label}</Button>;
      })}</div>}
    ]}/>}
    <Drawer width="min(520px, 100vw)" title="Tạo phiếu bảo trì" open={open} onClose={()=>setOpen(false)} extra={<Button type="primary" loading={create.isPending} onClick={()=>form.submit()}>Lưu</Button>}>
      <Form form={form} layout="vertical" onFinish={v=>create.mutate(v)}>
        <Form.Item name="busId" label="Xe" rules={[{required:true}]}><Select showSearch optionFilterProp="label" options={buses.data?.map(b=>({value:b.busId,label:b.licensePlate}))}/></Form.Item>
        <Form.Item name="type" label="Loại" rules={[{required:true}]}><Select options={Object.entries(types).map(([value,label])=>({value,label}))}/></Form.Item>
        <Form.Item name="description" label="Mô tả" rules={[{required:true}]}><Input.TextArea rows={3}/></Form.Item>
        <Form.Item name="scheduledAt" label="Thời gian dự kiến"><DatePicker showTime style={{width:'100%'}}/></Form.Item>
        <Form.Item name="odometerKm" label="Số km"><InputNumber min={0} style={{width:'100%'}}/></Form.Item>
        <Form.Item name="totalCost" label="Chi phí dự kiến"><InputNumber min={0} style={{width:'100%'}} addonAfter="VND"/></Form.Item>
      </Form>
    </Drawer>
  </>;
}
