import '/js/shared/main.js'

const samples = {list:'Xét duyệt đăng ký',detail:'Chi tiết đồ án',review:'Chấm điểm',
  dashboard:'Tổng quan',form:'Thêm học kỳ',auth:'Đăng nhập'}
const menus = [
 [
  "Quản lý đào tạo",
  "Tài khoản",
  "Danh mục đào tạo",
  "Lớp học phần",
  "Phân bổ sinh viên"
 ],
 [
  "Điều phối",
  "Nguồn lực hướng dẫn",
  "Kế hoạch lớp",
  "Xử lý ngoại lệ"
 ],
 [
  "Kết quả",
  "Kiểm tra và công bố điểm",
  "Kết thúc lớp"
 ],
 [
  "Lớp học phần",
  "Cấu hình lớp",
  "Đề tài",
  "Xét duyệt đăng ký",
  "Phân công GVHD"
 ],
 [
  "Đánh giá",
  "Lịch nộp",
  "Tiêu chí đánh giá",
  "Kết quả"
 ],
 [
  "Xử lý cuối đợt",
  "Hồ sơ không hoàn thành",
  "Sinh viên chưa tham gia"
 ],
 [
  "Hướng dẫn",
  "Đồ án được phân công",
  "Bài nộp và phản hồi"
 ],
 [
  "Đánh giá",
  "Chấm điểm",
  "Kết quả"
 ],
 [
  "Đăng ký đồ án",
  "Nhóm của tôi",
  "Lời mời",
  "Danh sách đề tài",
  "Hồ sơ đăng ký"
 ],
 [
  "Thực hiện đồ án",
  "Đồ án của tôi",
  "Bài nộp và phản hồi",
  "Tiêu chí đánh giá"
 ],
 [
  "Kết quả",
  "Điểm của tôi"
 ]
]
const icons = 'f007 f02d f19d f0c0 f51c f073 f071 f0ae f11e f013 f02d f46c f0c0 f073 f03a f080 f15c f007 f07b f086 f044 f080'.split(' ')
const icon = code => `<i class="icon" aria-hidden="true">&#x${code};</i>`
const logo = '<img src="/images/brand/logo.svg" alt="" width="36">Đồ án môn học'
const badge = (label,tone='information') => `<span class="badge ${tone}">${label}</span>`
const alertBox = (message,tone='warning') => `<p role="alert" class="alert ${tone}">${message}</p>`
const stats = data => `<div class="stats">${data.map(([label,value],i)=>`
  <section class="card stat ${['information','warning','success'][i]}">
    ${icon(['f017','f304','f058'][i])}<div><span class="muted">${label}</span><strong>${value}</strong></div>
  </section>`).join('')}</div>`
const select = (label,items,id) => `<select id="${id}" aria-label="${label}">${items.map(s=>`<option>${s}</option>`).join('')}</select>`
const dialog = (id,title,body) => `<dialog id="${id}" aria-labelledby="${id}-title"><div class="stack pad">
  <header class="between"><h2 id="${id}-title">${title}</h2><button type="button" data-close aria-label="Đóng">✕</button></header>
  ${body}</div></dialog>`
const tabs = names => `<div class="tabs" role="tablist" aria-label="Nội dung">${names.map((name,i)=>`
  <button type="button" role="tab" id="tab${i}" aria-selected="${!i}" tabindex="${i?-1:0}" aria-controls="panel${i}">${name}</button>`).join('')}</div>`
const panel = (i,body) => `<div role="tabpanel" id="panel${i}" aria-labelledby="tab${i}" ${i?'hidden':''}>${body}</div>`
const table = (title,headers,rows,style='') => `<div class="scroll" tabindex="0" role="region" aria-label="${title}">
  <table class="${style}" aria-label="${title}"><thead><tr>${headers.map(h=>`<th scope="col">${h}</th>`).join('')}</tr></thead>
  <tbody>${rows}</tbody></table></div>`
const sampleSelect = () => `<select aria-label="Mẫu giao diện" id="samples">${Object.entries(samples).map(([key,label])=>
  `<option value="${key}" ${key===sample?'selected':''}>Mẫu · ${label}</option>`).join('')}</select>`
let sample
function render() {
  sample = Object.hasOwn(samples,location.hash.slice(1)) ? location.hash.slice(1) : 'list'
  document.title = samples[sample]+' · Đồ án môn học'
  document.body.className = sample==='auth'?'auth':'shell'
  if(sample==='auth') return auth()
  const office=sample==='form', advisor=['review','detail'].includes(sample)
  const active=({detail:'Đồ án được phân công',form:'Danh mục đào tạo'})[sample] || samples[sample]
  const nav=(label,code)=>{
    const route=({'Tổng quan':'dashboard','Xét duyệt đăng ký':'list','Đồ án được phân công':'detail','Danh mục đào tạo':'form','Chấm điểm':'review'})[label]
    const text=icon(code)+'<span>'+label+'</span>'
    return route?`<a href="#${route}" ${label===active?'aria-current="page"':''}>${text}</a>`:`<span class="item">${text}</span>`
  }
  let index=office?0:advisor?18:9
  const groups=office?menus.slice(0,3):advisor?menus.slice(6,8):menus.slice(3,6)
  const classes=advisor?['L05 · Kỹ thuật phần mềm']:['L04 · Cơ sở dữ liệu','L02 · Kỹ thuật phần mềm','L06 · Cơ sở dữ liệu']
  document.body.innerHTML=`
    <aside class="sidebar" id="sidebar">
      <div class="brand">${logo}<button type="button" class="drawer-toggle" data-close-nav aria-label="Đóng menu">✕</button></div>
      <nav aria-label="Điều hướng chính">${nav('Tổng quan','f015')}
        ${groups.map(([name,...items])=>`<section><h2>${name}</h2>${items.map(label=>nav(label,icons[index++])).join('')}</section>`).join('')}
      </nav>
      <div class="pad"><small>Bản minh họa · Dữ liệu giả</small></div>
    </aside>
    <div class="scrim" data-close-nav></div>
    <div class="workspace">
      <header class="navbar">
        <button class="drawer-toggle" data-open-nav aria-expanded="false" aria-label="Mở menu" aria-controls="sidebar">☰</button>
        ${office?'':`<span class="context-label muted">Lớp học phần</span>${select('Lớp học phần',classes,'course')}`}
        <div class="account dropdown">
          <button class="row" aria-expanded="false" aria-label="Tài khoản"><span class="avatar">MA</span>
            <span class="identity"><strong>Nguyễn Minh Anh</strong><br><small>${office?'Giáo vụ':advisor?'GV hướng dẫn':'GV phụ trách lớp'}</small></span>${icon('f107')}</button>
          <div class="menu" hidden><span>Tài khoản minh họa</span></div>
        </div>
      </header>
      <main class="content stack"><header class="between page-heading">
        <div><h1>${samples[sample]}</h1><p class="muted" id="semester">${office?'Danh mục đào tạo':'Học kỳ 2 · Năm học 2026–2027'}</p></div>
        ${sampleSelect()}</header><div class="stack" id="view"></div>
      </main>
    </div>`
  const course=document.querySelector('#course')
  function load(){
    const i=course?.selectedIndex || 0
    document.querySelector('#semester').textContent=office?'Danh mục đào tạo':i===2?'Học kỳ 1 · Năm học 2025–2026':'Học kỳ 2 · Năm học 2026–2027'
    const view=document.querySelector('#view')
    if(i && sample==='list') view.innerHTML=alertBox(i===1?'Chưa mở đăng ký thực tế.':'Lớp đã kết thúc. Chỉ tra cứu lịch sử.')+
      (i===2?'<section class="card pad">Nhóm 6 · Không hoàn thành</section>':'')
    else ({list,detail,review,dashboard,form})[sample](view,i)
  }
  course?.addEventListener('change',load)
  load()
}
window.addEventListener('hashchange',render)
document.addEventListener('change',e=>{if(e.target.id==='samples') location.hash=e.target.value})
document.addEventListener('submit',e=>{
  if(e.defaultPrevented)return
  e.preventDefault()
  const output=e.target.querySelector('output')
  if(output) output.textContent='Bản minh họa không ghi dữ liệu.'
})
const topics=['Quản lý thư viện','Cổng thực tập','Lịch phòng máy','Quản lý kho','Sổ tay học tập','Đặt lịch tư vấn','Theo dõi chi phí','Quản lý ký túc xá','Đăng ký hội thảo','Quản lý học liệu']
function list(view) {
  view.innerHTML=`<div id="totals"></div><section class="card">
    ${tabs(['Hàng chờ','Lịch sử'])}${panel(0,'')}${panel(1,'')}
    </section><div id="review"></div>`
  let history=false,large=true
  function activate() {
    const container=view.querySelector('#panel'+Number(history))
    view.querySelector('#panel'+Number(!history)).replaceChildren()
    view.querySelector('#totals').innerHTML=stats([['Chờ xét duyệt',large?8:1],['Yêu cầu sửa',1],['Đã duyệt',2]])
    container.innerHTML=`<div class="between pad">
        <label class="search">${icon('f002')}<input type="search" aria-label="Tìm theo nhóm hoặc đề tài" placeholder="Tìm theo nhóm hoặc đề tài"></label>
        <div class="row">${select('Dữ liệu',['Mở rộng','CPM01'],'dataset')}${select('Sắp xếp',['Mới nhất','Cũ nhất'],'sort')}</div>
      </div><div id="result"></div>`
    const data=container.querySelector('#dataset')
    data.selectedIndex=large?0:1
    data.onchange=()=>{large=!data.selectedIndex;activate();document.querySelector('#dataset').focus()}
    const search=container.querySelector('input'),sort=container.querySelector('#sort')
    search.oninput=sort.onchange=()=>draw(0)
    function draw(page) {
      const match=(history?[2,3,4,5]:large?[1,7,8,9,10,11,12,13]:[1]).filter(n=>
        ('Nhóm '+n+' '+title(n)).toLowerCase().includes(search.value.toLowerCase().trim()))
      if(sort.selectedIndex) match.reverse()
      const start=page*5,shown=match.slice(start,start+5)
      const result=container.querySelector('#result')
      result.innerHTML=shown.length?table('Hồ sơ đăng ký',['Nhóm','Đề tài','Lần gửi','Thời điểm gửi','Trạng thái','Thao tác'],
        shown.map(n=>`<tr><td class="nowrap"><strong>Nhóm ${n}</strong></td><td>${title(n)}</td><td>${n===1?2:1}</td>
          <td><time>${28-n}/12/2026 · 09:30</time></td><td>${status(n)}</td>
          <td><button type="button" class="link" data-row="${n}" aria-label="Xem hồ sơ Nhóm ${n}">Xem hồ sơ</button></td></tr>`).join(''))+`
        <nav class="between pad pagination" aria-label="Phân trang">
          <span class="muted">Hiển thị ${start+1}–${start+shown.length} trong ${match.length} hồ sơ</span>
          <div class="row"><button class="btn" aria-label="Trang trước" ${page?'':'disabled'}>${icon('f104')}</button>
          <span class="btn" aria-current="page">${page+1}</span>
          <button class="btn" aria-label="Trang sau" ${start+5>=match.length?'disabled':''}>${icon('f105')}</button></div>
        </nav>`:'<div class="empty">Không tìm thấy hồ sơ phù hợp. <button class="link" id="clear">Xóa lọc</button></div>'
      result.querySelectorAll('nav button').forEach((b,i)=>b.onclick=()=>draw(page+(i?1:-1)))
      result.querySelectorAll('[data-row]').forEach(b=>b.onclick=()=>openReview(Number(b.dataset.row),b))
      const clear=result.querySelector('#clear')
      if(clear) clear.onclick=()=>{search.value='';draw(0);search.focus()}
    }
    draw(0)
  }
  function title(n){return topics[n-1] || ['Quản lý phòng thí nghiệm và thiết bị thực hành','Học liệu số','Điểm danh theo lớp'][n-11]}
  function status(n){return !history?badge('Đã gửi đăng ký'):n===2?badge('Yêu cầu sửa','warning'):n===3?badge('Từ chối','danger'):badge('Đã duyệt','success')}
  function openReview(n,button){
    const slot=view.querySelector('#review')
    slot.innerHTML=dialog('decision','Hồ sơ đăng ký · Nhóm '+n,`
      <div class="between"><strong>${title(n)}</strong>${status(n)}</div>
      <dl><dt>Lần gửi</dt><dd>${n===1?2:1} · ${28-n}/12/2026 · 09:30</dd>
      <dt>Hạn xét duyệt</dt><dd>17:00 · 31/12/2026</dd><dt>Định mức</dt><dd>Đã phân công 2 / 4 nhóm</dd>
      <dt>Thông báo</dt><dd>Đã gửi cách đây 2 ngày</dd>
      <dt>Mục tiêu</dt><dd>Xây dựng hệ thống ${title(n).toLowerCase()} theo yêu cầu học phần.</dd></dl>
      ${history?'<p>Lịch sử xét duyệt · Chỉ đọc</p>':`<form class="stack">
      <label class="field">Quyết định${select('Quyết định',['Duyệt','Yêu cầu sửa','Từ chối'],'decisionType')}</label>
      <label class="field">Lý do khi yêu cầu sửa hoặc từ chối<textarea maxlength="500"></textarea></label>
      <div class="row"><button class="btn primary">Xác nhận</button><button type="button" class="btn" data-close>Hủy</button></div>
      <output></output></form>`}`)
    const d=slot.querySelector('dialog')
    d.onclose=()=>button.focus()
    d.showModal()
  }
  view.querySelectorAll('[role=tab]').forEach((tab,i)=>tab.onclick=()=>{history=Boolean(i);activate()})
  activate()
}

function auth(){
  document.body.innerHTML=`<main class="card stack">
    <div class="row"><strong class="row">${logo}</strong></div>${sampleSelect()}
    <h1>Đăng nhập</h1>
    ${select('Tình huống',['Thông tin không đúng','Phiên hết hạn','Đổi mật khẩu tạm'],'scenario')}
    <div id="message"></div><p class="muted">Bản minh họa · Không nhập thông tin thật</p>
    <label class="field">Tên đăng nhập<input disabled></label>
    <label class="field">Mật khẩu<input disabled type="password"></label>
    <button class="btn primary" disabled>${icon('f023')} Đăng nhập</button></main>`
  const scenario=document.querySelector('#scenario')
  scenario.onchange=()=>{
    const change=scenario.selectedIndex===2
    document.querySelector('#message').innerHTML=alertBox(['Tên đăng nhập hoặc mật khẩu không đúng.','Phiên đã hết hạn. Hãy đăng nhập lại.','Bạn cần đổi mật khẩu tạm trước khi tiếp tục.'][scenario.selectedIndex],'danger')
    document.querySelector('h1').textContent=change?'Đổi mật khẩu tạm':'Đăng nhập'
    document.querySelectorAll('label').forEach((label,i)=>{
      label.firstChild.textContent=change?['Mật khẩu mới','Nhập lại mật khẩu mới'][i]:['Tên đăng nhập','Mật khẩu'][i]
    })
    document.querySelector('.primary').lastChild.textContent=change?' Đổi mật khẩu':' Đăng nhập'
  }
  scenario.onchange()
}
function dashboard(view,i){
  view.innerHTML=i===1?alertBox('L02 đã hoạt động nhưng chưa mở đăng ký thực tế.')+'<section class="card empty">Chưa có hồ sơ đăng ký</section>':
    i===2?alertBox('L06 đã kết thúc. Chỉ tra cứu lịch sử.')+stats([['Hoàn thành',5],['Không hoàn thành',1],['Chưa tham gia',1]]):
    stats([['Chờ xét duyệt',1],['Yêu cầu sửa',1],['Đã duyệt',2]])+alertBox('Có 1 hồ sơ đang chờ xét duyệt.')+
    '<section class="card pad stack"><h2>Việc chờ xử lý</h2><a href="#list">Nhóm 1 · Quản lý thư viện · Lần gửi 2</a></section>'
}
function form(view){
  view.innerHTML=`<form class="card stack pad">
    <div class="alert danger" role="alert"><a href="#end">Ngày kết thúc phải sau ngày bắt đầu.</a></div>
    <label class="field">Mã học kỳ<input required value="HK02"></label>
    <label class="field">Tên học kỳ<input required value="Học kỳ 2"></label>
    <label class="field">Ngày bắt đầu<input required type="date" value="2026-12-01"></label>
    <label class="field">Ngày kết thúc<input required type="date" id="end" aria-invalid="true" aria-describedby="end-error" value="2026-11-30"></label>
    <p class="error" id="end-error">Kiểm tra lại ngày kết thúc.</p>
    <div class="row"><button class="btn primary">Lưu</button><a href="#dashboard" class="btn">Hủy</a></div><output></output>
  </form>`
}
function detail(view){
  view.innerHTML=select('Hồ sơ',['Nhóm 1 · Hạn riêng','Nhóm 3 · Hai phiên bản','Nhóm 4 · Khóa chấm','Chưa có GVHD','Chưa mở','Quá hạn','Xung đột'],'scenario')+'<div class="columns" id="project"></div>'
  const scenario=view.querySelector('#scenario')
  scenario.onchange=()=>{
    const i=scenario.selectedIndex
    const notes=['Áp dụng lịch riêng cho Nhóm 1.','Đã nhận hai phiên bản cuối kỳ.','Đã khóa bản cuối kỳ để chấm.','Chưa phân công GVHD.','Chưa đến thời điểm mở nhận bài.','Đã quá hạn đúng hạn. Kiểm tra mốc đóng nhận.','Dữ liệu đã thay đổi. Hãy tải lại hồ sơ.']
    const submissions=i===1?['Cuối kỳ · Phiên bản 2','Cuối kỳ · Phiên bản 1']:i===2?['Cuối kỳ · Bản khóa']:i===4?[]:['Tiến độ · Phiên bản 1']
    view.querySelector('#project').innerHTML=`
      <div class="stack">
        ${alertBox(notes[i],i===6?'danger':i>2?'warning':'information')}
        <section class="card">
          ${tabs(['Tổng quan','Bài nộp','Phản hồi'])}
          ${panel(0,`<div class="pad stack"><header class="between"><h2>${topics[[0,2,3][i]||0]}</h2>
            ${i===2?badge('Đang chấm điểm','processing'):i===1?badge('Đã nộp cuối kỳ'):badge('Đang thực hiện','processing')}</header>
            <p>Phân tích yêu cầu, thiết kế cơ sở dữ liệu và triển khai ứng dụng.</p></div>`)}
          ${panel(1,`<div class="pad stack">${submissions.map(s=>'<strong>'+s+'</strong>').join('')||'Chưa có bài nộp'}</div>`)}
          ${panel(2,`<div class="pad">${i===0?'Tiến độ · Phiên bản 1 — Bổ sung sơ đồ dữ liệu.':'Chưa có phản hồi'}</div>`)}
        </section>
      </div>
      <aside class="stack">
        <section class="card pad stack"><h2>Thành viên</h2><p>Trần Bảo Ngọc · Trưởng nhóm</p><p>Phạm Anh Tuấn</p>
        <h2>Giảng viên hướng dẫn</h2><p>${i===3?'Chưa phân công':'Nguyễn Minh Anh'}</p></section>
        <section class="card pad stack"><h2>Lịch nộp ${i===0?'riêng':''}</h2>
        <dl><dt>Đúng hạn</dt><dd>${i===5?'26':'30'}/12/2026 · 17:00</dd>
        <dt>Đóng nhận</dt><dd>31/12/2026 · 17:00</dd></dl></section>
      </aside>`
  }
  scenario.onchange()
}
function review(view){
  view.innerHTML=select('Bảng điểm',['Nhóm 4 · Chấm lần đầu','Nhóm 5 · Đã trả lại','Nhóm 5 · Thiếu điểm','Nhóm 5 · Cần rà soát'],'scenario')+'<div id="grades" class="stack"></div>'
  const scenario=view.querySelector('#scenario')
  scenario.onchange=()=>{
    const i=scenario.selectedIndex
    const criteria=['Tiến độ · 30%','Sản phẩm · 40%','Báo cáo · 30%']
    const names=['Trần Bảo Ngọc','Phạm Anh Tuấn','Lê Hải Nam'].slice(0,i?3:2)
    const action=i?'Chốt lại bảng điểm':'Chốt bảng điểm'
    const rows=names.map((name,n)=>`<tr><th scope="row">${name}</th>
      ${criteria.map((c,k)=>`<td><input type="number" aria-label="${name} · ${c}" min="0" max="10" step="0.01" required
      value="${i===2&&n===2?'':i===3&&n===0&&k===0?'10.01':[8,9,7][k]}" name="p${n}${k}"></td>`).join('')}
      <td>${i===2&&n===2||i===3&&n===0?'—':'8,10'}</td></tr>`).join('')
    view.querySelector('#grades').innerHTML=`
      <section class="card pad stack"><header class="between"><h2>${topics[i?4:3]}</h2>${badge('Nháp','neutral')}</header>
        <p>${icon('f023')} Bài cuối kỳ đã khóa · Phiên bản 1 · 24/12/2026</p></section>
      ${i?alertBox('Lý do trả lại · Kiểm tra lại điểm tiến độ của từng thành viên.'):''}
      ${i>1?alertBox(i===2?'Chưa đủ điểm của Lê Hải Nam.':'Rà soát điểm Tiến độ của Trần Bảo Ngọc. Điểm tối đa là 10.','danger'):''}
      <form class="card" method="post">
        <input type="hidden" value="1" name="version">
        <div class="between pad"><h2>Điểm thành viên</h2><small>Tổng theo dữ liệu mẫu đã lưu</small></div>
        ${table('Bảng điểm',['Sinh viên',...criteria,'Tổng'],rows,'matrix')}
        <div class="between pad"><button class="btn" type="submit" name="action" value="draft" formnovalidate>Lưu nháp</button>
        <button class="btn primary" type="submit" name="action" value="final" data-confirm="finalize">${action}</button></div>
        <output class="muted"></output>
      </form>
      ${dialog('finalize',action,`<p>Nhóm ${i?5:4} · L05 · Bản khóa 1</p><p>Sau khi chốt, bảng điểm sẽ chuyển đến Giáo vụ kiểm tra.</p>
      <div class="row"><button class="btn" autofocus data-close>Hủy</button><button class="btn primary" data-accept>${action}</button></div>`)}`
  }
  scenario.onchange()
}
render()
