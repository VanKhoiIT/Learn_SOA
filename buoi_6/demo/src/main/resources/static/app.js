'use strict';
const $ = id => document.getElementById(id);
const state = { token: '', products: [], quantities: new Map(), order: null, itemsVerified: false, busy: false, reportReady: false, orderWriteUncertain: false };
const reconcileKey='soa6-reconcile-order';
let reconciliationChecked=false;
function marker(){try{const value=localStorage.getItem(reconcileKey);return value?JSON.parse(value):null;}catch{return {orderId:null};}}
function markPending(id=null){localStorage.setItem(reconcileKey,JSON.stringify({orderId:id,at:new Date().toISOString()}));state.orderWriteUncertain=true;reconciliationChecked=false;}
function clearMarker(){localStorage.removeItem(reconcileKey);state.orderWriteUncertain=false;reconciliationChecked=false;}
window.addEventListener('storage',e=>{if(e.key===reconcileKey){reconciliationChecked=false;controls();}});
const cents = value => Math.round(Number(value) * 100);
const decimal = value => (value / 100).toFixed(2);
const money = value => new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 2 }).format(Number(value));
const text = (el, value) => { el.textContent = String(value); };
const notice = (message, kind = '') => { text($('notice'), message); $('notice').className = kind; };
function appendCell(row, value) { const cell = document.createElement('td'); if (value instanceof Node) cell.append(value); else text(cell, value ?? '—'); row.append(cell); return cell; }
function servicePort(path) { return /^\/(login|auth)$/.test(path) ? 8080 : path.startsWith('/products') ? 8081 : path.startsWith('/reports') ? 8083 : 8082; }
function trace(method, path, status) {
  const port = /^\/(login|auth)$/.test(path) ? 8080 : path.startsWith('/products') ? 8081 : path.startsWith('/reports') ? 8083 : 8082;
  const li = document.createElement('li'); text(li, method + ' localhost:' + port + path + ' → ' + status);
  if (String(status).startsWith('4') || String(status).startsWith('5') || status === 'Lỗi mạng') li.className = 'failed';
  $('trace').prepend(li);
}
async function api(method, path, payload) {
  const headers = { Accept: 'application/json' };
  if (state.token) headers.Authorization = 'Bearer ' + state.token;
  if (payload !== undefined) headers['Content-Type'] = 'application/json';
  let res;
  try { res = await fetch('/api' + path, { method, headers, body: payload === undefined ? undefined : JSON.stringify(payload), cache: 'no-store' }); }
  catch (e) { trace(method, path, 'Lỗi mạng'); throw new Error('Không kết nối được: ' + path); }
  trace(method, path, res.status);
  const raw = await res.text(); let result;
  try { result = JSON.parse(raw); } catch { result = raw; }
  const svc = $('svc-'+servicePort(path)); if (svc) text(svc, svc.textContent.split(' · ')[0] + ' · ' + (res.status >= 500 ? 'Lỗi kết nối' : 'Đã phản hồi'));
  if (!res.ok) { if(res.status===401 && path!=='/login'){state.token='';text($('auth-state'),'JWT không hợp lệ / hết hạn');} const error=new Error((result && result.message) || raw || ('HTTP ' + res.status)); error.status=res.status; throw error; }
  return result;
}
function controls() {
  const ready = !!state.token && !state.busy;
  const pending=marker(); state.orderWriteUncertain=!!pending;
  $('reconcile').hidden=!pending;
  if(pending)text($('reconcile-info'),pending.orderId?'Đơn #'+pending.orderId+' có thể đã lưu một phần. Đọc lại đơn và kiểm tra kho trước khi tiếp tục.':'Có yêu cầu tạo đơn chưa rõ kết quả. Đọc danh sách để xác định có đơn mới hay không.');
  $('check-order').disabled=!ready||!pending;
  $('reconcile-done').disabled=!ready||!pending||!reconciliationChecked;

  ['load-products', 'load-reports'].forEach(id => $(id).disabled = !ready);
  $('create-order').disabled = !ready || !!state.order || state.orderWriteUncertain;
  $('logout').disabled = !ready;
  $('new-order').disabled = !ready || !state.reportReady;
  $('complete-order').disabled = !ready || !state.itemsVerified || state.order?.status !== 'pending';
  $('create-reports').disabled = !ready || !state.itemsVerified || state.order?.status !== 'completed' || state.reportReady;
  document.querySelectorAll('#products input,#costs input').forEach(el => el.disabled = state.busy);
  document.querySelector('#login-form button').disabled = state.busy;
}
async function run(fn) {
  if (state.busy) return;
  state.busy = true; controls(); notice('Đang xử lý…');
  try { await fn(); }
  catch (e) { notice(e.message || String(e), 'bad'); }
  finally { state.busy = false; controls(); }
}
function updateTotal() {
  let total = 0;
  for (const p of state.products) {
    const n = state.quantities.get(p.id) || 0;
    const line = cents(p.price) * n;
    total += line; text($('line-' + p.id), money(line / 100));
  }
  text($('basket-total'), money(total / 100));
}
async function products() {
  state.products = await api('GET','/products'); state.quantities.clear(); $('products').replaceChildren();
  for (const p of state.products) {
    const row = document.createElement('tr'); appendCell(row, p.name + ' (#' + p.id + ')'); appendCell(row, money(p.price)); appendCell(row, p.quantity);
    const input = document.createElement('input'); input.type = 'number'; input.min = '0'; input.max = String(p.quantity); input.step='1'; input.value='0'; input.dataset.productId = p.id; input.setAttribute('aria-label', 'Số lượng ' + p.name);
    input.addEventListener('input', () => { const n=Number(input.value); state.quantities.set(p.id, Number.isInteger(n) && n >= 0 ? n : 0); updateTotal(); });
    appendCell(row,input); const line=appendCell(row,money(0)); line.id='line-'+p.id; $('products').append(row);
  }
  updateTotal();
}
function showOrder() {
  const o = state.order;
  text($('order-state'), o ? 'Đơn #' + o.id + ' • ' + o.status + ' • ' + money(o.totalAmount) + '\n' + (o.items || []).map(i => i.productName + ' × ' + i.quantity + ' = ' + money(i.totalPrice)).join('\n') : 'Chưa tạo đơn hàng.');
}
function showCosts() {
  $('costs').replaceChildren();
  for (const i of state.order.items || []) {
    const row = document.createElement('tr'); appendCell(row, i.productName); appendCell(row,i.quantity); appendCell(row,money(i.totalPrice));
    const input = document.createElement('input'); input.type='number'; input.min='0'; input.step='0.01'; input.value=decimal(Math.round(cents(i.unitPrice)*0.70)); input.dataset.productId=i.productId; input.setAttribute('aria-label','Giá vốn của '+i.productName);
    appendCell(row,input); $('costs').append(row);
  }
}
$('login-form').addEventListener('submit', e => { e.preventDefault(); run(async () => {
  state.token=''; text($('auth-state'),'Chưa xác thực');
  const data = await api('POST','/login',{userName:$('username').value,password:$('password').value}); state.token=data.token;
  try {await api('GET','/auth');} catch(e){state.token='';text($('auth-state'),'Chưa xác thực');throw e;} $('password').value=''; text($('auth-state'),'Đã xác thực JWT'); await products(); notice(marker()?'Đăng nhập thành công; có yêu cầu cũ cần đối soát trước khi tạo đơn.':'Đăng nhập thành công; danh mục đã tải trực tiếp từ Product Service.', marker()?'bad':'ok');
}); });
$('load-products').addEventListener('click', () => run(async()=>{await products();notice('Đã tải danh mục.', 'ok');}));
$('order-form').addEventListener('submit', e => {e.preventDefault();run(async()=>{
  if (state.order || state.orderWriteUncertain) throw new Error('Đơn hiện tại đã được tạo hoặc chưa rõ kết quả. Không gửi lại.');
  const lines = [];
  for (const p of state.products) {
    const input = document.querySelector('#products input[data-product-id="' + p.id + '"]');
    const n=Number(input.value);
    if(input.value==='' || !Number.isSafeInteger(n) || n<0 || n>p.quantity)throw new Error('Số lượng không hợp lệ: '+p.name);
    if (!n) continue;
    const actual=await api('GET','/products/'+p.id);
    if (actual.quantity<n || cents(actual.price)!==cents(p.price)) throw new Error('Tồn kho hoặc giá đã thay đổi: '+p.name+'. Hãy tải lại danh mục.');
    lines.push({productId:p.id,quantity:n,price:cents(actual.price),before:actual.quantity});
  }
  if (!lines.length) throw new Error('Chọn ít nhất một sản phẩm.');
  if (lines.reduce((sum,l)=>sum+l.price*l.quantity,0)>9999999999) throw new Error('Tổng tiền vượt giới hạn lưu trữ của bài 4.');
  markPending();
  let created; try {created=await api('POST','/orders',{customerName:$('customer-name').value.trim(),customerEmail:$('customer-email').value.trim(),status:'pending'});} catch(e){if(e.status>=400&&e.status<500&&e.status!==408)clearMarker();else throw new Error('Chưa rõ đơn đã lưu hay chưa; không gửi lại trước khi đối chiếu. '+e.message);throw e;}
  state.order=created.data; markPending(state.order.id); showOrder();
  try {
    for (const l of lines) {
      await api('POST','/order_items',{orderId:state.order.id,productId:l.productId,quantity:l.quantity,unitPrice:decimal(l.price)});
      // PUT /products/{id} được Order Service thực hiện; kiểm tra stock thực, không trừ lần nữa.
      const after=await api('GET','/products/'+l.productId);
      trace('PUT (Order Service, kiểm tra tồn kho)','/products/'+l.productId,after.quantity===l.before-l.quantity?'Đã xác nhận':'Chưa xác nhận');
      if (after.quantity!==l.before-l.quantity) throw new Error('Tồn kho không khớp cho sản phẩm #'+l.productId);
    }
    const saved=await api('GET','/orders/'+state.order.id);
    const items=await api('GET','/order_items?order_id='+state.order.id);
    if(items.length!==lines.length || lines.some(l=>!items.some(i=>i.productId===l.productId && i.quantity===l.quantity && cents(i.unitPrice)===l.price)) || cents(saved.totalAmount)!==lines.reduce((s,l)=>s+l.price*l.quantity,0)) throw new Error('Chi tiết hoặc tổng tiền đơn hàng không khớp.');
    state.order=saved; state.itemsVerified=true; clearMarker(); showOrder(); showCosts(); await products();
    notice('Đã lưu đơn và mặt hàng; tồn kho cập nhật đúng. Tiếp tục xác nhận thanh toán/vận chuyển.', 'ok');
  } catch(e) {
    try { state.order=await api('GET','/orders/'+state.order.id); showOrder(); } catch {}
    throw new Error('Đơn #' + state.order.id + ' có thể đã lưu một phần. Không tạo lại hoặc trừ kho lại. Kiểm tra chi tiết trước khi xử lý: '+e.message);
  }
});});
$('complete-order').addEventListener('click',()=>run(async()=>{
  if(!state.itemsVerified)throw new Error('Đơn chưa được đối chiếu đầy đủ.');
  await api('PUT','/orders/'+state.order.id,{status:'completed'});
  state.order=await api('GET','/orders/'+state.order.id); showOrder();
  if(state.order.status!=='completed')throw new Error('Trạng thái chưa được cập nhật.');
  notice('Đơn đã hoàn thành (giả lập thanh toán và vận chuyển).', 'ok');
}));
$('create-reports').addEventListener('click',()=>run(async()=>{
  const o=await api('GET','/orders/'+state.order.id); if(o.status!=='completed')throw new Error('Đơn chưa hoàn thành.');
  const lines=o.items.map(i=>{
    const input=document.querySelector('#costs input[data-product-id="'+i.productId+'"]');
    if(!input || !/^\d+(\.\d{1,2})?$/.test(input.value) || !Number.isFinite(Number(input.value)) || Number(input.value)<0)throw new Error('Giá vốn không hợp lệ: '+i.productName);
    const cost=cents(input.value)*i.quantity; if(!Number.isSafeInteger(cost)||cost>9999999999)throw new Error('Giá vốn vượt giới hạn lưu trữ.');
    return {productId:i.productId,totalSold:i.quantity,revenue:cents(i.unitPrice)*i.quantity,cost};
  });
  const revenue=lines.reduce((s,r)=>s+r.revenue,0), cost=lines.reduce((s,r)=>s+r.cost,0);
  if(cost>9999999999||revenue!==cents(o.totalAmount))throw new Error('Tổng báo cáo không hợp lệ.');
  const existing=(await api('GET','/reports/orders')).filter(r=>r.orderId===o.id);
  if(existing.length>1)throw new Error('Đơn đã có nhiều báo cáo; cần kiểm tra, không tạo trùng.');
  const report=existing[0] || (await api('POST','/reports/orders',{orderId:o.id,totalRevenue:decimal(revenue),totalCost:decimal(cost),createProductReports:false})).data;
  if(cents(report.totalRevenue)!==revenue || cents(report.totalCost)!==cost)throw new Error('Báo cáo đơn đã có số liệu khác; không ghi đè.');
  const old=(await api('GET','/reports/products')).filter(r=>r.orderReportId===report.id);
  const ids=[];
  for(const l of lines){
    const matches=old.filter(r=>r.productId===l.productId);
    if(matches.length>1)throw new Error('Đã có báo cáo sản phẩm trùng; không tạo thêm.');
    const r=matches[0] || (await api('POST','/reports/products',{orderReportId:report.id,productId:l.productId,totalSold:l.totalSold,revenue:decimal(l.revenue),cost:decimal(l.cost)})).data;
    if(r.totalSold!==l.totalSold || cents(r.revenue)!==l.revenue || cents(r.cost)!==l.cost)throw new Error('Báo cáo sản phẩm không khớp; kiểm tra trước khi tiếp tục.');
    ids.push(r.id);
  }
  const exact=(await api('GET','/reports/products')).filter(r=>r.orderReportId===report.id);
  if(exact.length!==lines.length || exact.some(r=>!ids.includes(r.id)) || exact.reduce((sum,r)=>sum+cents(r.revenue),0)!==revenue || exact.reduce((sum,r)=>sum+cents(r.cost),0)!==cost)throw new Error('Tập báo cáo sản phẩm không khớp, cần đối soát.');
  const confirmed=await api('GET','/reports/orders/'+report.id);
  for(const id of ids)await api('GET','/reports/products/'+id);
  state.reportReady=true; text($('report-state'),'Báo cáo đơn #'+confirmed.id+' · '+ids.length+' báo cáo sản phẩm\nDoanh thu: '+money(confirmed.totalRevenue)+' | Chi phí: '+money(confirmed.totalCost)+' | Lợi nhuận: '+money(confirmed.totalProfit));
  await reports();notice('Đã tạo và đọc lại báo cáo từ Reporting Service.','ok');
}));
async function reports() {
  const order=await api('GET','/reports/orders'), product=await api('GET','/reports/products'), summary=await api('GET','/reports/summary');
  $('metrics').replaceChildren();
  for(const [label,value] of [['Số báo cáo đơn',summary.totalOrdersReported],['Sản phẩm đã bán',summary.totalUnitsSold],['Doanh thu',money(summary.totalRevenue)],['Chi phí',money(summary.totalCost)],['Lợi nhuận',money(summary.totalProfit)]]) {
    const card=document.createElement('div'); card.className='metric'; text(card,label);const large=document.createElement('strong');text(large,value);card.append(large);$('metrics').append(card);
  }
  function draw(rows, target, type, fields){
    $(target).replaceChildren();
    for(const r of rows){const row=document.createElement('tr');for(const f of fields)appendCell(row,f[1]?money(r[f[0]]):r[f[0]]);
      const b=document.createElement('button');b.className='secondary';text(b,'Xem');b.addEventListener('click',()=>run(async()=>{const detail=await api('GET','/reports/'+type+'/'+r.id);text($('report-detail'),JSON.stringify(detail,null,2));notice('Đã tải chi tiết báo cáo #'+r.id,'ok');}));appendCell(row,b);$(target).append(row);}
  }
  draw(order,'order-reports','orders',[['id'],['orderId'],['totalRevenue',true],['totalCost',true],['totalProfit',true]]);
  draw(product,'product-reports','products',[['id'],['productId'],['totalSold'],['revenue',true],['cost',true],['profit',true]]);
}
$('load-reports').addEventListener('click',()=>run(async()=>{await reports();notice('Đã cập nhật thống kê bán hàng.','ok');}));
function clearOrder() {state.order=null;state.itemsVerified=false;state.reportReady=false;$('costs').replaceChildren();text($('report-state'),'Chưa có báo cáo của đơn hiện tại.');$('customer-name').value='';$('customer-email').value='';showOrder();}
$('check-order').addEventListener('click',()=>run(async()=>{
  const pending=marker();if(!pending)return;
  if(pending.orderId){const order=await api('GET','/orders/'+pending.orderId);const items=await api('GET','/order_items?order_id='+pending.orderId);text($('reconcile-details'),JSON.stringify({orderId:order.id,status:order.status,totalAmount:order.totalAmount,items:items.map(i=>({productId:i.productId,quantity:i.quantity,unitPrice:i.unitPrice}))},null,2));}
  else {const orders=await api('GET','/orders');text($('reconcile-details'),JSON.stringify(orders.map(o=>({id:o.id,status:o.status,totalAmount:o.totalAmount,customerName:o.customerName})),null,2));}
  reconciliationChecked=true;notice('Đã đọc dữ liệu. Kiểm tra tồn kho/chi tiết thực tế; chỉ xác nhận đối soát khi chắc chắn.','ok');
}));
$('reconcile-done').addEventListener('click',()=>{if(!reconciliationChecked||state.busy)return;if(!window.confirm('Tôi đã đối chiếu đơn và kho, không gửi lặp yêu cầu trước. Xóa dấu hiệu cần đối soát?'))return;clearMarker();clearOrder();text($('reconcile-details'),'');notice('Đã ghi nhận xác nhận đối soát của bạn.','ok');controls();});
$('new-order').addEventListener('click',()=>run(async()=>{if(!state.reportReady)return;clearOrder();await products();notice('Sẵn sàng tạo đơn tiếp theo.','ok');}));
$('logout').addEventListener('click',()=>{if(state.busy)return;state.token='';clearOrder();state.products=[];state.quantities.clear();$('products').replaceChildren();$('order-reports').replaceChildren();$('product-reports').replaceChildren();$('metrics').replaceChildren();text($('report-detail'),'Chọn chi tiết một báo cáo.');text($('basket-total'),money(0));text($('auth-state'),'Chưa xác thực');$('password').value='';notice('Đã đăng xuất khỏi client. Các dữ liệu đã lưu tại service vẫn còn.','ok');controls();});
$('clear-log').addEventListener('click',()=>$('trace').replaceChildren());
controls();
