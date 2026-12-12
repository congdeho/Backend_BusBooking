import { useNavigate } from 'react-router-dom';
import { AppstoreOutlined, ArrowRightOutlined, CheckCircleOutlined, EditOutlined, PlayCircleOutlined, PlusOutlined, ReloadOutlined, SendOutlined, StopOutlined, TeamOutlined, UndoOutlined, UsergroupAddOutlined } from '@ant-design/icons';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Alert, Button, DatePicker, Drawer, Empty, Form, Input, message, Modal, Pagination, Select, Spin, Table, Tag, Tooltip, Typography } from 'antd';
import dayjs, { type Dayjs } from 'dayjs';
import { useState, type ReactNode } from 'react';
import { api, type PageResponse } from '../../shared/api/client';
import { useAuth } from '../../shared/auth/AuthContext';
import { hasPermission } from '../../shared/auth/permissions';

type Trip={tripId:number;routeName:string;routeCode?:string;routeId:number;busId:number;licensePlate:string;depotId?:number;depotName?:string;boardingGate?:string;departureTime:string;arrivalTime:string;availableSeats:number;status:string;crew:{driverId:number;driverName:string;role:string}[]};
type Inventory={inventoryId:number;seatId:number;seatNumber:string;status:string;priceSnapshot:number;holdExpiresAt?:string};
type Opt={value:number;label:string}; type BusOpt=Opt&{status:string;seatCount:number}; type TF={routeId:number;busId:number;depotId?:number;boardingGate?:string;period:[Dayjs,Dayjs]};

const tripStates = {
 DRAFT: { label: 'Bản nháp', color: 'default' },
 OPEN_FOR_SALE: { label: 'Đang mở bán', color: 'green' },
 BOARDING: { label: 'Đang đón khách', color: 'blue' },
 DEPARTED: { label: 'Đã khởi hành', color: 'cyan' },
 ARRIVED: { label: 'Đã đến nơi', color: 'default' },
 CANCELLED: { label: 'Đã hủy', color: 'red' },
 SCHEDULED: { label: 'Đã lên lịch', color: 'blue' },
 DELAYED: { label: 'Trễ chuyến', color: 'orange' },
 COMPLETED: { label: 'Hoàn tất', color: 'default' },
} satisfies Record<string, { label: string; color: string }>;

const seatStates: Record<string, { label: string; color: string }> = {
 AVAILABLE: { label: 'Còn trống', color: 'green' },
 HELD: { label: 'Đang giữ', color: 'orange' },
 BOOKED: { label: 'Đã đặt', color: 'blue' },
 BLOCKED: { label: 'Đã khóa', color: 'default' },
};

function TripIdentity({ trip }: { trip: Trip }) {
 return <div className="ops-cell">
  <strong>{trip.routeName}</strong>
  <span className="ops-detail">#{trip.tripId}{trip.routeCode && ` · ${trip.routeCode}`}</span>
 </div>;
}

function TripTimes({ trip }: { trip: Trip }) {
 const departure = dayjs(trip.departureTime);
 const arrival = dayjs(trip.arrivalTime);
 return <div className="ops-cell trip-times">
  <strong>{departure.format('HH:mm')} <ArrowRightOutlined aria-label="đến" /> {arrival.format('HH:mm')}</strong>
  <span className="ops-detail">{departure.format('DD/MM/YYYY')}{!departure.isSame(arrival, 'day') && ` → ${arrival.format('DD/MM/YYYY')}`}</span>
 </div>;
}

function TripDispatch({ trip }: { trip: Trip }) {
 const driverNames = trip.crew?.map(driver => driver.driverName).join(', ');
 return <div className="ops-cell">
  <strong className="ops-plate">{trip.licensePlate || 'Chưa có xe'}</strong>
  <span className="ops-detail">{driverNames || 'Chưa phân công tài xế'}</span>
  {(trip.depotName || trip.boardingGate) && <span className="ops-detail">{[trip.depotName, trip.boardingGate].filter(Boolean).join(' · ')}</span>}
 </div>;
}

function TripAvailability({ trip }: { trip: Trip }) {
 const state = tripStates[trip.status as keyof typeof tripStates];
 const pastDeparture = ['OPEN_FOR_SALE', 'SCHEDULED'].includes(trip.status) && dayjs(trip.departureTime).isBefore(dayjs());
 return <div className="ops-cell">
  <Tag className="ops-status" color={state?.color}>{state?.label ?? trip.status}</Tag>
  <span className="ops-detail">{Math.max(0, trip.availableSeats ?? 0)} ghế trống</span>
  {pastDeparture && <span className="ops-attention">Đã qua giờ khởi hành</span>}
 </div>;
}

type CancellationImpact = { activeBookings: number; unsettledPayments: number; boardedPassengers: boolean; cancellableStatus: boolean };

export function TripsPage(){
 const { user } = useAuth();
 const navigate = useNavigate();
 const can = (permission: string) => hasPermission(user, permission);
 const [cancellingTrip, setCancellingTrip] = useState<Trip | null>(null);
 const [cancelReason, setCancelReason] = useState('');
 const impact = useQuery({
  queryKey: ['trip-cancellation-impact', cancellingTrip?.tripId],
  enabled: !!cancellingTrip,
  staleTime: 0,
  queryFn: async () => (await api.get<CancellationImpact>(`/api/admin/v1/trips/${cancellingTrip!.tripId}/cancellation-impact`)).data,
 });
 const cancellationAllowed = impact.data?.cancellableStatus && !impact.data.activeBookings && !impact.data.unsettledPayments && !impact.data.boardedPassengers;
 const canCompleteTickets = !!user && (
  user.permissions.includes('ticket.scan') ||
  [user.role, ...(user.roles ?? [])].some(role => role === 'ADMIN' || role === 'SUPER_ADMIN')
 );
 const qc=useQueryClient(),[open,setOpen]=useState(false),[editing,setEditing]=useState<Trip|null>(null),[inventoryTrip,setInventoryTrip]=useState<Trip|null>(null),[selectedSeats,setSelectedSeats]=useState<React.Key[]>([]),[boardingAction,setBoardingAction]=useState<{trip:Trip;mode:'start'|'undo'}|null>(null),[assigningTrip,setAssigningTrip]=useState<Trip|null>(null),[assignedDriverId,setAssignedDriverId]=useState<number>(),[saleBlockers,setSaleBlockers]=useState<string[]>([]),[undoReason,setUndoReason]=useState(''),[form]=Form.useForm<TF>();
 const canHold = can('trip.inventory.manage') && !!inventoryTrip
   && ['OPEN_FOR_SALE', 'SCHEDULED', 'BOARDING'].includes(inventoryTrip.status);
 const [page, setPage] = useState(0);
 const [pageSize, setPageSize] = useState(10);
 const [searchInput, setSearchInput] = useState('');
 const [search, setSearch] = useState('');
 const [statusFilter, setStatusFilter] = useState<string>();
 const [depotFilter, setDepotFilter] = useState<number>();
 const [departureDate, setDepartureDate] = useState<Dayjs | null>(null);
 const from = departureDate?.startOf('day').format('YYYY-MM-DDTHH:mm:ss');
 const to = departureDate?.endOf('day').format('YYYY-MM-DDTHH:mm:ss.SSS');
 const trips = useQuery({
  queryKey: ['admin-trips', page, pageSize, search, statusFilter, depotFilter, from],
  queryFn: async () => (await api.get<PageResponse<Trip>>('/api/admin/v1/trips', {
   params: { page, size: pageSize, q: search || undefined, status: statusFilter, depotId: depotFilter, from, to },
  })).data,
 });
 const inventory=useQuery({queryKey:['trip-inventory',inventoryTrip?.tripId],enabled:!!inventoryTrip,queryFn:async()=>(await api.get<Inventory[]>(`/api/admin/v1/trips/${inventoryTrip!.tripId}/seat-inventory`)).data});
 const opts=async(url:string,map:(x:any)=>Opt)=>(await api.get<PageResponse<any>>(url,{params:{page:0,size:200}})).data.content.map(map);
 const routes=useQuery({queryKey:['route-options'],enabled:open&&can('route.read'),queryFn:()=>opts('/api/admin/v1/routes',x=>({value:x.routeId,label:`${x.code} — ${x.startPoint} → ${x.endPoint}`}))});
 const buses=useQuery({queryKey:['bus-options'],enabled:can('fleet.read'),queryFn:async()=>(await api.get<PageResponse<any>>('/api/admin/v1/fleet/buses',{params:{page:0,size:200}})).data.content.map((x):BusOpt=>({value:x.busId,label:`${x.licensePlate} — ${x.busType}`,status:x.status,seatCount:x.seatNumbers?.length??0}))});
 const depots=useQuery({queryKey:['trip-depot-options'],enabled:can('depot.read'),queryFn:()=>opts('/api/admin/v1/depots',x=>({value:x.depotId,label:`${x.code} — ${x.name}`}))});
 const drivers=useQuery({queryKey:['driver-options'],enabled:!!assigningTrip&&can('driver.read'),queryFn:()=>opts('/api/admin/v1/drivers?status=ACTIVE',x=>({value:x.driverId,label:`${x.fullName} — ${x.licenseNumber}`}))});
 const save=useMutation({mutationFn:(v:TF)=>{const p={routeId:v.routeId,busId:v.busId,depotId:v.depotId,boardingGate:v.boardingGate,departureTime:v.period[0].format('YYYY-MM-DDTHH:mm:ss'),arrivalTime:v.period[1].format('YYYY-MM-DDTHH:mm:ss')};return editing?api.put(`/api/admin/v1/trips/${editing.tripId}`,p):api.post('/api/admin/v1/trips',p)},onSuccess:()=>{message.success('Đã lưu chuyến');setOpen(false);qc.invalidateQueries({queryKey:['admin-trips']})},onError:()=>message.error('Không thể lưu chuyến; hãy kiểm tra lịch xe')});
 const status=useMutation({mutationFn:({id,target,reason}:{id:number;target:string;reason?:string})=>api.post(`/api/admin/v1/trips/${id}/status`,{status:target,reason}),onSuccess:(_,v)=>{message.success(v.target==='BOARDING'?'Đã bắt đầu đón khách':v.target==='OPEN_FOR_SALE'?(v.reason?'Đã hoàn tác, chuyến trở lại trạng thái mở bán':'Đã mở bán chuyến'):'Đã cập nhật trạng thái chuyến');return qc.invalidateQueries({queryKey:['admin-trips']})},onError:(error:any)=>message.error(error.response?.data?.detail||'Không thể chuyển trạng thái; hãy kiểm tra xe, giấy tờ và tổ lái')});
 const crewAssignment=useMutation({mutationFn:({tripId,driverId}:{tripId:number;driverId:number})=>api.post(`/api/admin/v1/trips/${tripId}/crew`,{driverId,role:'PRIMARY_DRIVER'}),onSuccess:async()=>{message.success('Đã phân công tài xế chính');setAssigningTrip(null);setAssignedDriverId(undefined);await qc.invalidateQueries({queryKey:['admin-trips']})},onError:(error:any)=>message.error(error.response?.data?.detail||'Không thể phân công tài xế; hãy kiểm tra GPLX và lịch chạy')});
 const hold=useMutation({mutationFn:()=>api.post(`/api/admin/v1/trips/${inventoryTrip!.tripId}/seat-inventory/holds`,{seatIds:selectedSeats,minutes:10}),onSuccess:async r=>{message.success(`Đã giữ ghế đến ${dayjs(r.data.expiresAt).format('HH:mm:ss')}`);setSelectedSeats([]);await qc.invalidateQueries({queryKey:['trip-inventory',inventoryTrip?.tripId]})},onError:()=>message.error('Ghế vừa được người khác chọn hoặc không còn khả dụng')});
 function edit(t?:Trip){setEditing(t||null);form.resetFields();if(t)form.setFieldsValue({routeId:t.routeId,busId:t.busId,depotId:t.depotId,boardingGate:t.boardingGate,period:[dayjs(t.departureTime),dayjs(t.arrivalTime)]});setOpen(true)}
 function assign(t:Trip){setAssignedDriverId(t.crew?.find(x=>x.role==='PRIMARY_DRIVER')?.driverId);setAssigningTrip(t)}
 function confirmAssignment(){if(!assigningTrip)return;if(!assignedDriverId){message.warning('Vui lòng chọn tài xế');return}crewAssignment.mutate({tripId:assigningTrip.tripId,driverId:assignedDriverId})}
 function cancel(t:Trip){setCancelReason('');setCancellingTrip(t)}
 async function confirmCancel() {
  if (!cancellingTrip || !cancellationAllowed || !cancelReason.trim()) return;
  try {
   await status.mutateAsync({ id: cancellingTrip.tripId, target: 'CANCELLED', reason: cancelReason.trim() });
   setCancellingTrip(null);
  } catch { void impact.refetch(); }
 }
 function startBoarding(t:Trip){setBoardingAction({trip:t,mode:'start'})}
 function undoBoarding(t:Trip){setUndoReason('');setBoardingAction({trip:t,mode:'undo'})}
 function openForSale(t:Trip){const bus=buses.data?.find(x=>x.value===t.busId),blockers:string[]=[];if(bus&&bus.status!=='ACTIVE')blockers.push(`Xe ${t.licensePlate} đang ở trạng thái ${bus.status}, chưa sẵn sàng khai thác.`);if(bus&&bus.seatCount===0)blockers.push('Xe chưa có sơ đồ ghế. Mở Đội xe và lưu hồ sơ để tạo sơ đồ.');if(!t.crew?.some(x=>x.role==='PRIMARY_DRIVER'))blockers.push('Chuyến chưa có tài xế chính.');if(blockers.length){setSaleBlockers(blockers);return}status.mutate({id:t.tripId,target:'OPEN_FOR_SALE'})}
 async function confirmBoardingAction(){if(!boardingAction)return;if(boardingAction.mode==='undo'&&!undoReason.trim()){message.warning('Vui lòng nhập lý do hoàn tác');return}await status.mutateAsync({id:boardingAction.trip.tripId,target:boardingAction.mode==='start'?'BOARDING':'OPEN_FOR_SALE',reason:boardingAction.mode==='undo'?undoReason.trim():undefined});setBoardingAction(null);setUndoReason('')}
 const completeTickets = useMutation({
  mutationFn: (tripId: number) =>
   api.post<{ tripId: number; completedTickets: number }>(`/api/admin/v1/tickets/trips/${tripId}/complete`),
  onSuccess: ({ data }) => {
   message.success(data.completedTickets > 0
    ? `Đã hoàn tất ${data.completedTickets} vé của chuyến #${data.tripId}`
    : 'Chuyến này không còn vé đã lên xe cần hoàn tất');
   void qc.invalidateQueries({ queryKey: ['admin-tickets'] });
  },
  onError: (error: { response?: { data?: { detail?: string } } }) =>
   message.error(error.response?.data?.detail || 'Không thể hoàn tất vé của chuyến'),
 });

 function confirmTicketCompletion(trip: Trip) {
  Modal.confirm({
   title: `Hoàn tất vé chuyến #${trip.tripId}?`,
   content: <p>{trip.routeName}. Sau khi xác nhận khách đã xuống xe, thao tác này chuyển tất cả vé đã lên xe của chuyến sang Đã sử dụng.</p>,
   okText: 'Hoàn tất vé',
   cancelText: 'Quay lại',
   onOk: () => completeTickets.mutateAsync(trip.tripId),
  });
 }

 function actions(t:Trip){
  const next:Record<string,{target:string;label:string;icon:ReactNode}>={
   DRAFT:{target:'OPEN_FOR_SALE',label:'Mở bán',icon:<PlayCircleOutlined/>},
   OPEN_FOR_SALE:{target:'BOARDING',label:'Bắt đầu đón',icon:<UsergroupAddOutlined/>},
   BOARDING:{target:'DEPARTED',label:'Khởi hành',icon:<SendOutlined/>},
   DEPARTED:{target:'ARRIVED',label:'Hoàn tất',icon:<CheckCircleOutlined/>},
  };
  const primary=next[t.status];
  const changingThisTrip=status.isPending&&status.variables?.id===t.tripId;
  return <div className="trip-actions">
   {can('trip.inventory.read') && <Tooltip title="Xem sơ đồ và tồn kho ghế">
    <Button icon={<AppstoreOutlined/>} onClick={()=>{setInventoryTrip(t);setSelectedSeats([])}}>Ghế</Button>
   </Tooltip>}
   {can('trip.update')&&t.status==='DRAFT'&&<Button icon={<EditOutlined/>} onClick={()=>edit(t)}>Sửa</Button>}
   {can('trip.update')&&['DRAFT','OPEN_FOR_SALE'].includes(t.status)&&<Button icon={<TeamOutlined/>} onClick={()=>assign(t)}>Tài xế</Button>}
   {can('trip.update')&&t.status==='BOARDING'&&<Button icon={<UndoOutlined/>} onClick={()=>undoBoarding(t)}>Hoàn tác</Button>}
   {canCompleteTickets && (t.status === 'ARRIVED' || t.status === 'COMPLETED') && (
    <Button icon={<CheckCircleOutlined />} onClick={() => confirmTicketCompletion(t)}>Hoàn tất vé</Button>
   )}
   {can('trip.update')&&primary&&<Button className="trip-action-primary" type="primary" icon={primary.icon} loading={changingThisTrip} onClick={()=>primary.target==='OPEN_FOR_SALE'?openForSale(t):primary.target==='BOARDING'?startBoarding(t):status.mutate({id:t.tripId,target:primary.target})}>{primary.label}</Button>}
   {can('trip.cancel')&&['DRAFT','OPEN_FOR_SALE','SCHEDULED','BOARDING','DELAYED'].includes(t.status)&&<Button danger icon={<StopOutlined/>} onClick={()=>cancel(t)}>Hủy</Button>}
  </div>;
 }
 const hasFilters = !!(search || searchInput || statusFilter || depotFilter || departureDate);
 const visibleTrips = trips.data?.content ?? [];
 const emptyText = hasFilters ? 'Không tìm thấy chuyến phù hợp' : 'Chưa có chuyến xe';
 function resetFilters() {
  setSearchInput('');
  setSearch('');
  setStatusFilter(undefined);
  setDepotFilter(undefined);
  setDepartureDate(null);
  setPage(0);
 }

 return <>
 <div className="page-heading"><div><Typography.Title level={2}>Chuyến xe</Typography.Title><Typography.Text type="secondary">Theo dõi lịch chạy, điều phối xe và quản lý ghế</Typography.Text></div>{can('trip.create')&&<Button type="primary" icon={<PlusOutlined/>} onClick={()=>edit()}>Tạo chuyến</Button>}</div>
 <div className="ops-toolbar" role="group" aria-label="Bộ lọc chuyến xe">
  <Input.Search aria-label="Tìm theo mã tuyến hoặc biển số" className="ops-search" allowClear value={searchInput}
   placeholder="Tìm mã tuyến hoặc biển số" onChange={event => {
    setSearchInput(event.target.value);
    if (!event.target.value) { setSearch(''); setPage(0); }
   }} onSearch={value => { setSearch(value.trim()); setPage(0); }} />
  <Select aria-label="Lọc theo trạng thái" placeholder="Trạng thái" allowClear value={statusFilter}
   options={Object.entries(tripStates).map(([value, state]) => ({ value, label: state.label }))}
   onChange={value => { setStatusFilter(value); setPage(0); }} />
  <Select aria-label="Lọc theo bãi xuất phát" placeholder="Bãi xuất phát" allowClear showSearch optionFilterProp="label"
   value={depotFilter} options={depots.data} onChange={value => { setDepotFilter(value); setPage(0); }} />
  <DatePicker aria-label="Lọc theo ngày khởi hành" placeholder="Ngày khởi hành" format="DD/MM/YYYY"
   value={departureDate} onChange={value => { setDepartureDate(value); setPage(0); }} />
  {hasFilters && <Button icon={<ReloadOutlined />} onClick={resetFilters}>Xóa lọc</Button>}
 </div>
 {trips.isError ? <Alert type="error" showIcon message="Không thể tải chuyến xe"
  action={<Button size="small" onClick={() => void trips.refetch()}>Thử lại</Button>} /> :
  <div className="ops-responsive">
   <Table<Trip> className="ops-table trip-desktop" size="middle" tableLayout="fixed" rowKey="tripId"
    dataSource={visibleTrips} loading={trips.isLoading} pagination={false} locale={{ emptyText }}
    columns={[
     { title: 'Hành trình', key: 'route', width: '20%', render: (_, trip) => <TripIdentity trip={trip} /> },
     { title: 'Lịch chạy', key: 'time', width: '17%', render: (_, trip) => <TripTimes trip={trip} /> },
     { title: 'Điều phối', key: 'dispatch', width: '21%', render: (_, trip) => <TripDispatch trip={trip} /> },
     { title: 'Trạng thái', key: 'status', width: '17%', render: (_, trip) => <TripAvailability trip={trip} /> },
     { title: 'Thao tác', key: 'actions', width: '25%', render: (_, trip) => actions(trip) },
    ]} />
   <div className="trip-cards">
    {trips.isLoading ? <div className="ops-loading"><Spin aria-label="Đang tải chuyến xe" /></div> :
     visibleTrips.length ? visibleTrips.map(trip => (
      <article className="trip-card" key={trip.tripId}>
       <div className="trip-card-header"><TripIdentity trip={trip} /><TripAvailability trip={trip} /></div>
       <div className="trip-card-details"><TripTimes trip={trip} /><TripDispatch trip={trip} /></div>
       {actions(trip)}
      </article>
     )) : <Empty description={emptyText} image={Empty.PRESENTED_IMAGE_SIMPLE} />}
   </div>
  </div>}
 {trips.data && <div className="ops-pagination">
  <span className="ops-detail" aria-live="polite">{trips.data.totalElements} chuyến</span>
  <Pagination size="small" current={page + 1} pageSize={pageSize} total={trips.data.totalElements}
   showSizeChanger pageSizeOptions={[10, 20, 50]} onChange={(next, size) => {
    setPage(size === pageSize ? next - 1 : 0);
    setPageSize(size);
   }} />
 </div>}
 <Modal title={`Hủy chuyến #${cancellingTrip?.tripId ?? ''}`} open={!!cancellingTrip}
  okText="Hủy chuyến" cancelText="Quay lại" okButtonProps={{ danger:true, disabled:!cancellationAllowed || !cancelReason.trim() || impact.isFetching }}
  confirmLoading={status.isPending} onOk={confirmCancel} onCancel={()=>setCancellingTrip(null)}>
  {impact.isFetching && <Spin aria-label="Đang kiểm tra đơn của chuyến" />}
  {impact.isError && <Alert type="error" showIcon message="Không thể kiểm tra điều kiện hủy" action={<Button onClick={()=>void impact.refetch()}>Thử lại</Button>} />}
  {impact.data?.boardedPassengers && <Alert type="error" showIcon message="Chuyến đã có hành khách lên xe." />}
  {!!impact.data?.activeBookings && <Alert type="warning" showIcon
   message={`Còn ${impact.data.activeBookings} đơn chờ thanh toán hoặc đã xác nhận`}
   description="Hãy xử lý các đơn và khoản tiền liên quan trước khi hủy chuyến."
   action={can('booking.read') && <Button size="small" onClick={()=>navigate(`/bookings?tripId=${cancellingTrip?.tripId}`)}>Xem đơn của chuyến</Button>} />}
  {!!impact.data?.unsettledPayments && <Alert type="warning" showIcon
   message={`Còn ${impact.data.unsettledPayments} giao dịch cần đối soát hoặc hoàn tiền`} />}
  {impact.data && !impact.data.cancellableStatus && <Alert type="warning" showIcon message="Trạng thái chuyến hiện tại không cho phép hủy." />}
  {cancellationAllowed && <Input.TextArea aria-label="Lý do hủy chuyến" maxLength={255} showCount autoSize
   placeholder="Nhập lý do hủy chuyến" value={cancelReason} onChange={event=>setCancelReason(event.target.value)} />}
 </Modal>
 <Modal open={!!assigningTrip} title="Phân công tài xế chính" okText="Xác nhận phân công" cancelText="Đóng" confirmLoading={crewAssignment.isPending} onOk={confirmAssignment} onCancel={()=>{setAssigningTrip(null);setAssignedDriverId(undefined)}}><Typography.Paragraph type="secondary">Chuyến {assigningTrip?.routeName} · {assigningTrip&&dayjs(assigningTrip.departureTime).format('DD/MM/YYYY HH:mm')}</Typography.Paragraph><Select autoFocus showSearch optionFilterProp="label" value={assignedDriverId} loading={drivers.isLoading} placeholder="Chọn tài xế đang hoạt động" style={{width:'100%'}} options={drivers.data} onChange={setAssignedDriverId}/></Modal>
 <Modal open={saleBlockers.length>0} title="Chưa thể mở bán chuyến" width={520} okText="Đã hiểu" cancelButtonProps={{style:{display:'none'}}} onOk={()=>setSaleBlockers([])} onCancel={()=>setSaleBlockers([])}><Typography.Paragraph type="secondary">Vui lòng xử lý các điều kiện sau:</Typography.Paragraph><ul className="trip-sale-blockers">{saleBlockers.map(x=><li key={x}>{x}</li>)}</ul><Typography.Text>Dùng <strong>Sửa</strong> để đổi xe và <strong>Tài xế</strong> để phân công tài xế chính.</Typography.Text></Modal>
 <Modal open={boardingAction?.mode==='start'} title="Bắt đầu đón khách?" okText="Bắt đầu đón khách" cancelText="Kiểm tra lại" confirmLoading={status.isPending} onOk={confirmBoardingAction} onCancel={()=>setBoardingAction(null)}>
  {boardingAction && <div className="ops-confirm-details"><TripIdentity trip={boardingAction.trip} /><TripTimes trip={boardingAction.trip} /><TripDispatch trip={boardingAction.trip} /></div>}
  <Typography.Text type="secondary">Có thể quét mã QR để xác nhận khách lên xe sau khi bắt đầu đón.</Typography.Text>
 </Modal>
 <Modal open={boardingAction?.mode==='undo'} title="Hoàn tác đón khách?" okText="Hoàn tác" cancelText="Không" confirmLoading={status.isPending} onOk={confirmBoardingAction} onCancel={()=>setBoardingAction(null)}><Typography.Paragraph type="secondary">Chuyến sẽ trở lại trạng thái mở bán. Không thể hoàn tác nếu đã có hành khách lên xe.</Typography.Paragraph><Input.TextArea autoFocus value={undoReason} maxLength={255} showCount placeholder="Nhập lý do hoàn tác (bắt buộc)" onChange={e=>setUndoReason(e.target.value)}/></Modal>
 <Drawer forceRender width="min(600px, 100vw)" title={editing?'Sửa chuyến':'Tạo chuyến'} open={open} onClose={()=>setOpen(false)} extra={<Button type="primary" loading={save.isPending} onClick={()=>form.submit()}>Lưu</Button>}><Form form={form} layout="vertical" onFinish={v=>save.mutate(v)}><Form.Item name="routeId" label="Tuyến" rules={[{required:true}]}><Select showSearch optionFilterProp="label" options={routes.data}/></Form.Item><Form.Item name="busId" label="Xe" rules={[{required:true}]}><Select showSearch optionFilterProp="label" options={buses.data}/></Form.Item><Form.Item name="depotId" label="Bãi xuất phát"><Select allowClear options={depots.data}/></Form.Item><Form.Item name="boardingGate" label="Cửa đón"><Input/></Form.Item><Form.Item name="period" label="Thời gian chuyến" rules={[{required:true}]}><DatePicker.RangePicker showTime format="DD/MM/YYYY HH:mm" style={{width:'100%'}}/></Form.Item></Form></Drawer>
 <Drawer width="min(700px, 100vw)" title={`Tồn kho ghế — ${inventoryTrip?.licensePlate||''}`} open={!!inventoryTrip}
  onClose={()=>setInventoryTrip(null)}
  footer={canHold && <Button type="primary" disabled={!selectedSeats.length} loading={hold.isPending} onClick={()=>hold.mutate()}>
   {selectedSeats.length ? `Giữ ${selectedSeats.length} ghế trong 10 phút` : 'Giữ ghế trong 10 phút'}
  </Button>}>
  {inventoryTrip && <div className="ops-confirm-details"><TripIdentity trip={inventoryTrip} /><TripTimes trip={inventoryTrip} /></div>}
  {inventoryTrip?.status === 'DRAFT' && <Alert type="info" showIcon message="Đây là sơ đồ xem trước của xe đang gán." />}
  {inventory.isError ? <Alert type="error" showIcon message="Không thể tải sơ đồ ghế"
   action={<Button size="small" onClick={() => void inventory.refetch()}>Thử lại</Button>} /> :
   <Table<Inventory> size="small" className="ops-table" rowKey="seatId" loading={inventory.isLoading} dataSource={inventory.data}
    rowSelection={canHold ? {selectedRowKeys:selectedSeats,onChange:setSelectedSeats,getCheckboxProps:seat=>({disabled:seat.status!=='AVAILABLE'})} : undefined}
    locale={{ emptyText: 'Chuyến chưa có tồn kho ghế' }} pagination={false}
    columns={[
     {title:'Ghế',dataIndex:'seatNumber'},
     {title:'Trạng thái',dataIndex:'status',render: value => <Tag className="ops-status" color={seatStates[value]?.color}>{seatStates[value]?.label ?? value}</Tag>},
     {title:'Giá ghế',dataIndex:'priceSnapshot',render: value => Number(value).toLocaleString('vi-VN') + ' ₫'},
     {title:'Giữ đến',dataIndex:'holdExpiresAt',render: value => value ? dayjs(value).format('HH:mm:ss') : '—'},
    ]} />}
 </Drawer></>;
}
