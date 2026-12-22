(()=>{

"use strict";
const $=sel=>document.querySelector(sel);
const app=$("#app"),modal=$("#modal");
const icon=(k,size=20)=>`<svg class="icon" aria-hidden="true" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">${glyphs[k]||glyphs.Tag}</svg>`;
const btn=(a,txt,cls="",v="",title="")=>`<button type="button" data-act="${a}" data-val="${e(v)}" class="${cls}" ${title?`aria-label="${e(title)}" title="${e(title)}"`:""}>${txt}</button>`;
const brand=`<span class="brand"><img src="assets/bruni.png" alt=""><span>Bruni<span>Gastos</span></span></span>`;
const moneyToggle=(selected,a="currency")=>`<div class="switch currency" role="group" aria-label="Moneda">${Object.keys(MONEY).map(k=>btn(a,MONEY[k],k===selected?"active":"",k,k==="DOP"?"Pesos dominicanos":"Dólares estadounidenses")).join("")}</div>`;
const navItems=[["home","LayoutDashboard","Resumen"],["list","ArrowLeftRight","Movimientos"],["bills","CalendarDays","Gastos fijos"],["cats","Shapes","Categorías"]];
const today=()=>localDay().slice(0,7);
let data=empty(),period=today(),cur="DOP",page="home",visible=true,demo=false,ready=false,authMode="login",busy=false,loading=false;
let filter={q:"",type:"",cat:""},draft,cdraft,fromEntry=false,notifyTimer,calendarYear,catType="out";
const sum=()=>summarize(data,period,cur);
const money=(n,small=false)=>visible?cash(n,cur,small):MONEY[cur]+" ••••";
const uuid=()=>crypto.randomUUID();
const initials=()=>demo?"BG":(Cloud.user||"BG").split("@")[0].slice(0,2).toUpperCase();
const accountStatus=()=>demo?"Ejemplo":loading?"Sincronizando…":"Mi cuenta";
function toast(s){
 const n=$("#notice");n.textContent=s;n.classList.add("show");clearTimeout(notifyTimer);
 notifyTimer=setTimeout(()=>n.classList.remove("show"),3800);
}
function dialog(title,body,cls=""){
 modal.className=cls;
 modal.innerHTML=`<div class="dialog-head"><h2 id="modaltitle">${title}</h2>${btn("close",icon("X"),"mini","","Cerrar")}</div>${body}<div id="formerror" role="alert"></div>`;
 if(!modal.open)modal.showModal();
 modal.scrollTop=0;
}
function close(){modal.close();modal.innerHTML="";fromEntry=false}
function showError(err){
 if(!demo&&!Cloud.user&&ready){ready=false;data=empty();close();render()}
 const error=$("#formerror");
 if(error)error.textContent=err.message;else toast(err.message)
}
function waves(){
 return `<svg class="waves" viewBox="0 0 460 200" preserveAspectRatio="none" aria-hidden="true"><defs><linearGradient id="wave"><stop stop-color="white" stop-opacity="0"/><stop offset=".6" stop-color="#CDC4FF" stop-opacity=".65"/><stop offset="1" stop-color="#A3F5F1" stop-opacity=".8"/></linearGradient></defs>
 <g fill="none" stroke="url(#wave)" stroke-width=".9">${Array.from({length:34},(_,i)=>`<path d="M 120 ${244+i*1.1} C 315 ${204-i*3.3}, 333 ${-62+i*7.4}, 488 ${112-i*4.7}"/>`).join("")}</g></svg>`
}
function header(){
 const links=navItems.map(([a,k,s])=>btn("nav",icon(k,18)+s,page===a?"current":"",a));
 return `<header><div class="wrap head">${btn("nav",brand,"brandlink","home")}<nav>${links.join("")}</nav><div class="actions">${moneyToggle(cur)}${btn("export",icon("Download",19),"mini mobile-export","","Exportar")}
 ${btn("account",`<span class="avatar">${e(initials())}</span>${icon("ChevronDown",15)}`,"profile","",accountStatus())}</div></div></header>
 <nav class="mobile">${links[0]}${links[1]}${btn(page==="cats"?"newcat":page==="bills"?"newbill":"add",icon("Plus",24),"plus","out",page==="cats"?"Nueva categoría":page==="bills"?"Nuevo gasto fijo":"Nuevo movimiento")}${links[2]}${links[3]}</nav>`
}
function titleRow(){
 const cats=page==="cats",bills=page==="bills";
 const switcher=`<div class="month">${btn("jump",icon("ChevronLeft",17),"","-1","Mes anterior")}${btn("months",icon("CalendarDays",17)+periodTitle(period))}${btn("jump",icon("ChevronRight",17),"","1","Mes siguiente")}</div>`;
 return `<section class="title-row"><div class="cluster"><h1>${page==="home"?"Resumen mensual":cats?"Categorías":bills?"Gastos fijos":"Movimientos"}</h1>${!cats?switcher:""}</div>
 <div class="cluster right">${!cats?btn("export",icon("Download",17)+"Exportar","btn"):""}${btn(cats?"newcat":bills?"newbill":"add",icon("Plus",20)+(cats?"Nueva categoría":bills?"Nuevo gasto fijo":"Nuevo movimiento"),"btn primary","out")}</div></section>`
}
function spark(s,type,color){
 const lines=s.entries.filter(t=>t.type===type);
 if(!lines.length||!visible)return "";
 const days=new Date(+period.slice(0,4),+period.slice(5),0).getDate();
 const end=period===today()?Math.max(+localDay().slice(8),...lines.map(t=>+t.date.slice(8))):days;
 let total=0,max=type==="in"?s.income:s.spent;
 const points=[];
 for(let d=0;d<=end;d++){
   total+=lines.filter(t=>Number(t.date.slice(8))===d).reduce((a,t)=>a+t.value,0);
   points.push([d/end*118,36-30*total/max]);
 }
 let path="M0 36";
 for(let i=1;i<points.length;i++){
   let [x,y]=points[i], [prev,b]=points[i-1],mid=(x+prev)/2;
   path+=`C${mid},${b} ${mid},${y} ${x},${y}`
 }
 return `<svg class="spark" viewBox="0 0 122 45" aria-label="Acumulado del mes" role="img"><defs><linearGradient id="${type}" x2="0" y2="1"><stop stop-color="${color}" stop-opacity=".21"/><stop offset="1" stop-color="${color}" stop-opacity="0"/></linearGradient></defs><path fill="url(#${type})" d="${path}V45H0Z"/><path fill="none" stroke="${color}" stroke-width="2.5" stroke-linejoin="round" d="${path}"/><circle cx="118" cy="6" r="3.5" fill="${color}"/></svg>`
}
function kpi(s,type){
 const incoming=type==="in", n=incoming?s.nIn:s.nOut, title=incoming?"Ingresos":"Gastos";
 const amount=incoming?s.income:s.spent;
 return `<div class="panel kpi ${type}"><div class="k-head"><span class="chip">${icon(incoming?"ArrowDownLeft":"ArrowUpRight",21)}</span>${title}${btn("add",icon("Plus",18),"mini",type,incoming?"Añadir ingreso":"Añadir gasto")}</div>
 <strong class="number ${String(amount).length>9?"long":""}">${money(amount)}</strong>
 <div class="k-foot">${n} ${n===1?"movimiento":"movimientos"}${spark(s,type,incoming?"#00B78C":"#FC7167")}</div></div>`
}
function summaryPanel(s){
 const fraction=s.income?s.spent/s.income:0;
 const label=s.income?(s.balance>=0?`Te queda el <b>${percent(s.balance/s.income)}</b> de tus ingresos`:`Superaste tus ingresos en <b>${percent(-s.balance/s.income)}</b>`):"Registra tus ingresos de este mes";
 return `<section class="top"><div class="balance panel">${waves()}<div class="k-head">Saldo disponible ${btn("eye",icon(visible?"Eye":"EyeOff",18),"mini","",visible?"Ocultar montos":"Mostrar montos")}</div>
 <strong class="number ${String(s.balance).length>10?"long":""}">${money(s.balance)}</strong>
 <div class="bar"><i style="width:${Math.max(0,s.income?1-fraction:0)*100}%"></i></div><div class="balance-note">${label}</div></div>
 ${kpi(s,"in")}${kpi(s,"out")}</section>`
}
function ring(s){
 let start=0;
 const seg=s.groups.map(g=>{
  const length=g.share*100,gap=s.groups.length>1?Math.min(.66,length*.16):0;
  const part=`<circle pathLength="100" cx="110" cy="110" r="91" fill="none" stroke="${g.color}" stroke-width="30" stroke-dasharray="${length-gap} ${100-length+gap}" stroke-dashoffset="${-start-gap/2}" transform="rotate(-90 110 110)"><title>${e(g.name)} · ${percent(g.share)}</title></circle>`;start+=length;return part;
 }).join("");
 return `<div class="ring"><svg viewBox="0 0 220 220" role="img" aria-label="Distribución de gastos">${seg||'<circle fill="none" stroke="#F1F0FA" cx="110" cy="110" r="91" stroke-width="30"/>'}</svg>
 <div><span>Total gastado</span><b>${money(s.spent,true)}</b></div></div>`
}
function chart(s){
 const first=s.groups[0];
 return `<article class="panel chart"><div class="section-title"><h2>Gastos por categoría</h2>${btn("nav",icon("Shapes",19),"mini","cats","Gestionar categorías")}</div>
 <div class="chart-body">${ring(s)}
 <div class="legend">${s.groups.map(g=>btn("group",`<i style="background:${g.color}"></i><span>${e(g.name)}</span><strong>${money(g.value,true)}</strong><b>${percent(g.share)}</b>`,"",g.id)).join("")||`<p>Aquí verás cómo se distribuyen tus gastos del mes.</p>${btn("add",icon("Plus",17)+"Registrar gasto","text-link","out")}`}</div></div>
 <div class="insight">${icon("ChartPie",19)}<span>${first?`Destinaste el <b>${percent(first.share)}</b> de tus gastos a <b>${e(first.name)}</b>.`:"Cada gasto se descuenta del saldo del mes."}</span></div></article>`
}
function badge(c){return `<span class="chip" style="--tone:${c.color}">${icon(c.icon,20)}</span>`}
function rows(s,entries,detail=false){
 return entries.map(t=>{
 const c=s.byId.get(t.cat),info=`${shortDate(t.date)} <span>·</span> ${e(c.name)}`;
 return btn("edit",`${badge(c)}<span class="entry-text"><b>${e(t.note)}</b><small>${info}</small></span>${detail?`<span class="payment">${e(t.method)}</span>`:""}<strong class="price ${t.type}">${visible?(t.type==="in"?"+":"−"):""}${money(t.value,true)}</strong>${icon("ChevronRight",16)}`,"entry",t.id)
 }).join("");
}
function emptyState(type){
 return `<div class="empty">${icon(type?"Search":"Wallet",36)}<h3>${type?"No hay coincidencias":"Aún no hay movimientos"}</h3><p>${type?"Prueba con otro filtro.":"Agrega tu sueldo o tu primer gasto del mes."}</p>${type?btn("clear","Limpiar filtros","btn"):btn("add",icon("Plus",18)+"Registrar ingreso","btn primary","in")}</div>`
}
function home(s){
 return summaryPanel(s)+billSummary(s)+`<section class="dashboard">${chart(s)}<article class="panel recent"><div class="section-title"><h2>Últimos movimientos</h2>${btn("nav","Ver todos"+icon("ArrowRight",16),"text-link","list")}</div>
 ${rows(s,s.entries.slice(0,5))||emptyState(false)}</article></section>`
}
function options(items,selected){return items.map(([value,label])=>`<option value="${e(value)}" ${value===selected?"selected":""}>${e(label)}</option>`).join("")}
function listing(s){
 return `<article class="panel listing"><div class="filters">
 <label class="search">${icon("Search",18)}<input id="search" type="search" placeholder="Buscar movimiento" aria-label="Buscar movimiento" value="${e(filter.q)}"></label>
 <select id="filtertype" aria-label="Tipo de movimiento">${options([["","Todos los tipos"],["in","Ingresos"],["out","Gastos"]],filter.type)}</select>
 <select id="filtercat" aria-label="Categoría">${options([["","Todas las categorías"],...s.categories.filter(c=>!filter.type||c.type===filter.type).map(c=>[c.id,c.name])],filter.cat)}</select></div><div id="results">${results(s)}</div></article>`
}
function results(s){
 const matched=s.entries.filter(t=>(!filter.type||t.type===filter.type)&&(!filter.cat||t.cat===filter.cat)&&norm([t.note,s.byId.get(t.cat).name,t.method].join(" ")).includes(norm(filter.q)));
 const balance=matched.reduce((a,t)=>a+t.value*(t.type==="in"?1:-1),0);
 return `<div class="match-count"><span>${matched.length} ${matched.length===1?"movimiento":"movimientos"}</span><span>Saldo de la selección <b>${money(balance)}</b></span></div>`+(rows(s,matched,true)||emptyState(filter.q||filter.type||filter.cat));
}
function types(t,a){return `<div class="switch types">${btn(a,icon("ArrowUpRight",17)+"Gasto",t==="out"?"active out":"","out")}${btn(a,icon("ArrowDownLeft",17)+"Ingreso",t==="in"?"active in":"","in")}</div>`}
function cats(){
 const list=(cs,edit)=>cs.filter(c=>c.type===catType).map(c=>edit?btn("editcat",badge(c)+`<b>${e(c.name)}</b>`+icon("Pencil",16),"cat-item",c.id):`<div class="cat-item">${badge(c)}<b>${e(c.name)}</b></div>`).join("");
 return `<article class="panel categories">${types(catType,"cattype")}<h2>Mis categorías</h2><div class="catgrid">${list(data.categories,true)}
 ${btn("newcat",icon("Plus",18)+"Crear categoría","cat-item custom")}</div><h2>Categorías comunes</h2><div class="catgrid">${list(BASE,false)}</div></article>`
}
function render(){
 if(!ready)return loginScreen();
 const s=sum();
 app.innerHTML=header()+`<main class="wrap">${demo?`<div class="demobar"><span>Modo de prueba · Los cambios son temporales.</span>${btn("exit","Salir","text-link")}</div>`:""}${titleRow()}${page==="home"?home(s):page==="list"?listing(s):page==="bills"?billsPage(s):cats()}
 <footer><span>${icon(demo?"Info":"CheckCheck",16)}${demo?"Datos de ejemplo":loading?"Sincronizando…":"Guardado en Supabase"}</span><span>${cur==="DOP"?"Pesos dominicanos":"Dólares estadounidenses"} · ${cur}</span></footer></main>`;
}



let chosenDay=0,billFilter="all",billDraft;
function returnToForm(){
 const bill=fromEntry==="bill";fromEntry=false;
 if(bill){billDraft=draft;return editBillForm()}
 entryDialog()
}
function billSummary(s){
 const f=billsFor(data,period,cur);
 return `<button class="panel fixedstrip" data-act="nav" data-val="bills">
 <span class="b-title"><span class="chip">${icon("CalendarDays",20)}</span><span>Gastos fijos<small>${f.bills.length?`${f.done.length} de ${f.bills.length} pagados`:"Crear lista mensual"}</small></span></span>
 ${f.bills.length?`<span class="b-progress"><span class="bar"><i style="width:${100*f.done.length/f.bills.length}%"></i></span></span>
 <span class="b-stat"><small>Por pagar</small>${money(f.due,true)}</span><span class="b-stat"><small>Después de pagar</small>${money(s.balance-f.due,true)}</span>`:""}
 <span class="text-link">Ver calendario ${icon("ArrowRight",17)}</span></button>`
}
function billsPage(s){
 const f=billsFor(data,period,cur);
 const start=(new Date(period+"-01T12:00:00").getDay()+6)%7;
 const days=Array.from({length:monthDays(period)},(_,i)=>{
   const day=i+1,items=f.bills.filter(b=>b.day===day),due=items.some(b=>!b.payment),paid=items.some(b=>b.payment);
   return btn("day",`<span>${day}</span><small>${due?"<i></i>":""}${paid?'<i class="done"></i>':""}</small>`,(day===chosenDay?"chosen ":"")+(period+"-"+pad(day)===localDay()?"today ":"")+(items.length?"marked":""),day,`${day} de ${MONTHS[+period.slice(5)-1]} · ${items.length} vencimientos`)
 }).join("");
 const list=f.bills.filter(b=>(!chosenDay||b.day===chosenDay)&&(billFilter==="all"||!!b.payment===(billFilter==="paid"))).sort((a,b)=>Number(!!a.payment)-Number(!!b.payment));
 const row=b=>{
   const done=!!b.payment,late=!done&&period+"-"+pad(b.day)<localDay(),c=s.byId.get(b.payment?.cat||b.cat);
   let label=done?"Pagado el "+shortDate(b.payment.date):(late?"Venció el ":"Vence el ")+shortDate(period+"-"+pad(b.day));
   return `<div class="billrow ${done?"settled":""}">${btn(done?"undo":"paybill",done?icon("Check",15):"","tick",done?b.payment.id:b.id,(done?"Desmarcar ":"Pagar ")+b.note)}
   ${badge(c)}${btn(done?"edit":"paybill",`<span class="entry-text"><b>${e(b.payment?.note||b.note)}</b><small class="${late?"late":""}">${label}</small></span><strong class="price">${money(b.payment?.value||b.value,true)}</strong>`,"billmain",done?b.payment.id:b.id)}
   ${btn("editbill",icon("Pencil",16),"mini",b.id,"Editar gasto fijo "+b.note)}</div>`
 };
 return `<div class="billtotals panel">${[["Pendiente",f.due],["Pagado",f.paid],["Después de pagar",s.balance-f.due]].map(([k,v])=>`<span><small>${k}</small><b>${money(v,true)}</b></span>`).join("")}</div>
 <div class="dashboard bills">
 <section class="panel tasks"><div class="section-title"><h2>Pagos del mes</h2><span class="count">${f.done.length} de ${f.bills.length} pagados</span></div>
 <div class="taskfilters">${[["all","Todos"],["pending","Pendientes"],["paid","Pagados"]].map(([v,t])=>btn("billfilter",t,billFilter===v?"selected":"",v)).join("")}</div>
 ${chosenDay?btn("day",shortDate(period+"-"+pad(chosenDay))+" "+icon("X",14),"text-link dateclear",chosenDay):""}
 ${list.map(row).join("")||`<div class="empty">${icon("CalendarDays",32)}<h3>${f.bills.length?"Sin pagos para esta selección":"Organiza tus gastos fijos"}</h3><p>${f.bills.length?"Cambia el día o el filtro para ver otros pagos.":"Añade el primer pago y su fecha de vencimiento."}</p>${btn("newbill",icon("Plus",16)+"Nuevo gasto fijo","btn primary")}</div>`}</section>
 <section class="panel calendar"><div class="section-title"><h2>Calendario de pagos</h2>${btn("billfilter","Ver mes","text-link","all")}</div>
 <div class="days">${["Lu","Ma","Mi","Ju","Vi","Sá","Do"].map(x=>`<b>${x}</b>`).join("")}${"<span></span>".repeat(start)}${days}</div>
 <div class="key"><i></i>Pendiente<i class="done"></i>Pagado</div>
 <div class="insight">${icon("Info",18)}<span>El saldo disponible solo cambia cuando marcas un pago. Cada mes empieza con su propia lista.</span></div></section></div>`
}
function openBill(id){
 const b=data.bills.find(b=>b.id===id);
 billDraft=b?{...b,amount:(b.value/100).toFixed(2)}:{cur,type:"out",amount:"",note:"",starts:chosenDay?period+"-"+pad(chosenDay):period===today()?localDay():period+"-01",ends:"",method:METHODS[0],cat:"bill"};
 fromEntry=false;editBillForm()
}
function editBillForm(){
 const b=billDraft,cs=sum().categories.filter(c=>c.type==="out"),paid=b.id&&data.entries.some(t=>t.bill_id===b.id);
 const amount=`<div class="amount"><input id="amount" inputmode="decimal" maxlength="18" placeholder="0.00" required value="${e(b.amount)}">${paid?`<b class="fixedcur">${MONEY[b.cur]}</b>`:moneyToggle(b.cur,"billcur")}</div>`;
 dialog(b.id?"Editar gasto fijo":"Nuevo gasto fijo",`<form id="billform">
 ${field("note","Nombre del pago",`<input id="note" placeholder="Ej. Internet" required maxlength="80" value="${e(b.note)}">`)}
 ${field("amount","Monto mensual",amount)}
 <div class="field"><div class="labelbar"><label for="category">Categoría</label>${btn("billcat",icon("Plus",15)+"Crear categoría","text-link")}</div>
 <div class="categoryselect">${badge(sum().byId.get(b.cat))}<select id="category">${options(cs.map(c=>[c.id,c.name]),b.cat)}</select></div></div>
 ${field("method","Método de pago",`<select id="method">${options(METHODS.map(m=>[m,m]),b.method)}</select>`)}
 <div class="twocol">${field("starts","Primer vencimiento",`<input type="date" required min="1900-01-01" max="2199-12-31" id="starts" value="${b.starts}">`)}
 ${field("ends","Último mes (opcional)",`<input type="month" min="1900-01" max="2199-12" id="ends" value="${b.ends?.slice(0,7)||""}">`)}</div>
 <p class="fine">Se repite cada mes el mismo día o el último día disponible. ${b.id?"Los cambios se aplican a los pagos pendientes. Los pagos realizados se conservan.":"Solo se descuenta al marcarlo como pagado."}</p>
 <div class="savebar">${b.id&&!paid?btn("removebill",icon("Trash2",18),"btn danger",b.id,"Eliminar gasto fijo"):""}<button class="btn primary">${b.id?"Guardar cambios":"Crear gasto fijo"}</button></div></form>`,"formmodal")
}
function captureBill(){
 Object.assign(billDraft,{note:$("#note").value.trim(),amount:$("#amount").value,starts:$("#starts").value,ends:$("#ends").value,cat:$("#category").value,method:$("#method").value});
}
async function saveBill(){
 captureBill();
 const b=billDraft,value=parseMoney(b.amount);
 if(!value||!b.note)throw Error("Escribe el nombre y un monto válido.");
 if(!validDate(b.starts)||(b.ends&&(!validDate(b.ends+"-01")||b.ends<b.starts.slice(0,7))))throw Error("Verifica el primer vencimiento y el último mes.");
 const {note,starts,cat,method,rev}=b;
 const item={id:b.id||uuid(),cur:b.cur,type:"out",value,note,cat,method,starts,rev,ends:b.ends?b.ends+"-"+pad(monthDays(b.ends)):null};
 await write("bills",item);
 if(!b.id||starts.slice(0,7)>period)period=starts.slice(0,7);
 cur=b.cur;chosenDay=0;billFilter="all";close();render();toast(b.id?"Gasto fijo actualizado":"Gasto fijo creado")
}
function payBill(id){
 const b=billsFor(data,period,cur).pending.find(b=>b.id===id);
 if(!b)throw Error("Este pago ya está registrado.");
 draft={bill_id:b.id,linkedCur:cur,linkedMonth:period,cur,type:"out",amount:(b.value/100).toFixed(2),date:period===today()?localDay():period+"-"+pad(b.day),note:b.note,method:b.method,cat:b.cat};
 fromEntry=false;entryDialog()
}
function undoPayment(id){
 const t=data.entries.find(t=>t.id===id);
 dialog("Desmarcar pago",`<p>Se quitará el movimiento de <b>${e(t.note)}</b> por ${cash(t.value,t.cur)} y se devolverá ese monto al saldo del mes.</p><div class="savebar">${btn("close","Cancelar","btn")}${btn("del","Desmarcar pago","btn danger",id)}</div>`)
}
function removeBill(id){
 const bill=data.bills.find(b=>b.id===id);
 dialog("Eliminar gasto fijo",`<p>Se quitará <b>${e(bill.note)}</b> de todas las listas mensuales.</p><div class="savebar">${btn("close","Cancelar","btn")}${btn("deletebill","Eliminar","btn danger",id)}</div>`)
}


function newEntry(type,id){
 const old=data.entries.find(t=>t.id===id);
 draft=old?{...old,linkedCur:old.cur,linkedMonth:old.date.slice(0,7),amount:amountText(old.value).replaceAll(",","")}:{type,amount:"",note:"",cur,date:period===today()?localDay():period+"-01",cat:type==="in"?"pay":"food",method:METHODS[0]};
 fromEntry=false;entryDialog()
}
function field(name,label,html,cls=""){return `<label class="field ${cls}" for="${name}"><span>${label}</span>${html}</label>`}
function entryDialog(){
 const d=draft,isIn=d.type==="in",cats=[...BASE,...data.categories].filter(c=>c.type===d.type);
 const selected=cats.find(c=>c.id===d.cat)||cats[0];
 const amount=`<div class="amount"><input id="amount" inputmode="decimal" maxlength="18" placeholder="0.00" required value="${e(d.amount)}" autocomplete="off">${d.bill_id?`<b class="fixedcur">${MONEY[d.cur]}</b>`:moneyToggle(d.cur,"draftcur")}</div>`;
 dialog(d.bill_id?(d.id?"Editar pago fijo":"Pagar gasto fijo"):d.id?"Editar movimiento":"Nuevo movimiento",`<form id="entryform">
 ${d.bill_id?`<p class="fine">Pago de ${periodTitle(d.linkedMonth)} · ${d.linkedCur}. Puedes ajustar el monto de este mes.</p>`:types(d.type,"entrytype")}
 ${field("amount","Monto",amount)}
 ${field("note","Descripción",`<input id="note" maxlength="80" placeholder="${isIn?"Ej. Primera quincena":"Ej. Supermercado"}" value="${e(d.note)}">`)}
 <div class="field"><div class="labelbar"><label for="category">Categoría</label>${btn("inlinecat",icon("Plus",15)+"Crear categoría","text-link")}</div>
 <div class="categoryselect">${badge(selected)}<select id="category" aria-label="Categoría">${options(cats.map(c=>[c.id,c.name]),d.cat)}</select></div></div>
 <div class="twocol">${field("date","Fecha",`<input id="date" type="date" min="1900-01-01" max="2199-12-31" required value="${d.date}">`)}
 ${field("method",isIn?"Método de cobro":"Método de pago",`<select id="method">${options(METHODS.map(m=>[m,m]),d.method)}</select>`)}</div>
 <div class="savebar">${d.id?btn("remove",icon("Trash2",19),"btn danger",d.id,"Eliminar movimiento"):""}<button class="btn primary">${d.id?"Guardar cambios":d.bill_id?"Marcar como pagado":isIn?"Guardar ingreso":"Guardar gasto"}</button></div></form>`,"formmodal");
}
function capture(){
 Object.assign(draft,{amount:$("#amount").value,date:$("#date").value,note:$("#note").value,cat:$("#category").value,method:$("#method").value})
}
function catDialog(id,nested){
 fromEntry=nested;
 cdraft={...(data.categories.find(c=>c.id===id)||{type:nested?draft.type:catType,icon:"Tag",color:PALETTE[0],name:""})};
 paintCat()
}
function paintCat(){
 const d=cdraft;
 dialog(d.id?"Editar categoría":"Nueva categoría",`<form id="catform">
 ${!fromEntry&&!d.id?types(d.type,"newtype"):""}
 ${field("cname","Nombre de la categoría",`<input id="cname" maxlength="32" placeholder="Ej. Gimnasio" value="${e(d.name)}" required>`)}
 <fieldset><legend>Color</legend><div class="palette">${PALETTE.map((c,i)=>btn("color",`<span style="background:${c}">${c===d.color?icon("Check",17):""}</span>`,d.color===c?"picked":"",c,"Color "+(i+1))).join("")}</div></fieldset>
 <fieldset><legend>Ícono</legend><div class="iconset" style="--tone:${d.color}">${ICONSET.map(k=>btn("icon",icon(k,19),k===d.icon?"picked":"",k,k)).join("")}</div></fieldset>
 <div class="savebar">${d.id?btn("removecat",icon("Trash2",19),"btn danger",d.id,"Eliminar categoría"):""}<button class="btn primary">${d.id?"Guardar cambios":fromEntry?"Crear y usar categoría":"Crear categoría"}</button></div></form>`,"formmodal")
}
function months(){
 dialog("Elige el mes",`<div class="years">${btn("year",icon("ChevronLeft"),"mini","-1","Año anterior")}<b>${calendarYear}</b>${btn("year",icon("ChevronRight"),"mini","1","Año siguiente")}</div><div class="monthgrid">${MONTHS.map((m,i)=>{const val=calendarYear+"-"+pad(i+1);return btn("period",cap(m),period===val?"chosen":"",val)}).join("")}</div>${btn("period","Ir al mes actual","text-link",today())}`)
}
function exportsDialog(){
 const s=sum();
 const item=(k,n,label,info)=>btn("download",`<span class="chip">${icon(k,21)}</span><span><b>${label}</b><small>${info}</small></span>${icon("Download",18)}`,"format",n);
 dialog("Exportar el mes",`<p>${periodTitle(period)} · ${cur} · ${s.entries.length} ${s.entries.length===1?"movimiento":"movimientos"}</p>`+
 item("FileText","pdf","PDF","Resumen, gráfico y movimientos")+
 item("FileSpreadsheet","xlsx","Excel (.xlsx)","Resumen y movimientos en dos hojas")+
 item("FileDown","csv","CSV","Movimientos para importar en otra app")+
 `<p class="fine">Incluye todos los movimientos del mes en ${MONEY[cur]}, con sus montos completos.</p>`);
}
function accountDialog(){
 dialog(demo?"Modo de prueba":"Mi cuenta",demo?`<p>Estos movimientos son ficticios. Al salir o recargar la página se descartan todos los cambios.</p>${btn("exit","Salir del ejemplo","btn primary")}`:
 `<p>${e(Cloud.user)}</p><p>Tus movimientos, gastos fijos y categorías se guardan en Supabase.</p><p>${Cloud.remembered?"Este dispositivo recuerda tu sesión hasta que cierres sesión o caduque el acceso.":"Tu sesión se cerrará cuando cierres esta pestaña."}</p>
 ${btn("refresh",icon("RefreshCcw",17)+"Sincronizar ahora","btn wide")}${btn("exit","Cerrar sesión","btn danger wide")}`)
}
function confirmRemove(kind,id){
 const t=data[kind].find(t=>t.id===id);
 const category=kind==="categories";
 if(category&&[...data.entries,...data.bills].some(x=>x.cat===id))throw Error("Hay movimientos en esta categoría. Cámbialos de categoría antes de eliminarla.");
 dialog(category?"Eliminar categoría":"Eliminar movimiento",`<p>Se eliminará <b>${e(t.note||t.name)}</b>${category?"":" por "+cash(t.value,t.cur)}. Esta acción no se puede deshacer.</p><div class="savebar">${btn("close","Cancelar","btn")}${btn(category?"delcat":"del","Eliminar","btn danger",id)}</div>`)
}
async function write(kind,item,remove=false){
 const previous=data[kind].find(x=>x.id===item.id);
 if(previous&&previous.rev!==item.rev)throw Error("El registro cambió. Ábrelo de nuevo.");
 const stored=demo?item:await Cloud.change(kind,item,previous,remove);
 if(remove)data[kind]=data[kind].filter(x=>x.id!==item.id);
 else if(previous)data[kind]=data[kind].map(x=>x.id===item.id?stored:x);
 else data[kind].push(stored);
}
function clearFilters(){filter={type:"",q:"",cat:""}}
async function submitForm(id){
 if(id==="loginform"){
   const email=$("#email").value.trim();
   const persisted=$("#remember").checked;
   if(!await Cloud.account(authMode,email,$("#pass").value,persisted)){
     authMode="login";loginScreen();$("#email").value=email;$("#remember").checked=persisted;$("#formerror").textContent="Revisa tu correo, confirma la cuenta y vuelve aquí para entrar.";return
   }
   await sync();return
 }
 if(id==="billform")return saveBill();
 if(id==="entryform"){
   capture();
   const d=draft,value=parseMoney(d.amount),category=sum().byId.get(d.cat);
   if(!value)throw Error("Escribe un monto mayor de cero con hasta dos decimales.");
   if(!validDate(d.date))throw Error("Verifica la fecha.");
   if(!category||category.type!==d.type)throw Error("Elige una categoría.");
   const {type,cat,cur:currency,date,method,rev}=d;
   const item={id:d.id||uuid(),date,type,cat,cur:currency,value,note:d.note.trim()||category.name,method,rev,bill_id:d.bill_id||null};
   if(d.bill_id&&(type!=="out"||currency!==d.linkedCur||date.slice(0,7)!==d.linkedMonth))throw Error("Mantén el mes, la moneda y el tipo de este pago fijo.");
   await write("entries",item);
   period=date.slice(0,7);cur=currency;clearFilters();close();render();
   toast(d.id?"Cambios guardados":type==="in"?"Ingreso registrado":"Gasto registrado");return
 }
 if(id==="catform"){
   const d=cdraft;d.name=$("#cname").value.trim();
   if(!d.name)throw Error("Escribe el nombre de la categoría.");
   if(sum().categories.some(c=>c.type===d.type&&c.id!==d.id&&norm(c.name)===norm(d.name)))throw Error("Ya tienes esa categoría.");
   const c={...d,id:d.id||uuid()};await write("categories",c);
   catType=c.type;render();
   if(fromEntry){draft.cat=c.id;returnToForm()}else close();
   toast(d.id?"Categoría actualizada":"Categoría creada")
 }
}
function loginScreen(){
 const register=authMode==="signup";
 app.innerHTML=`<main class="login"><section class="intro">${brand}<div><h1>Tus cuentas,<br>mes a mes.</h1><p>Registra lo que cobras, descubre en qué gastas y consulta cuánto te queda en pesos o dólares.</p></div>${waves()}</section>
 <section class="signin">${brand}<div>${Cloud.user?`<h2>${loading?"Sincronizando…":"Tus movimientos"}</h2><p>${e(Cloud.user)}</p>${btn("refresh","Volver a conectar","btn primary wide")}${btn("exit","Cerrar sesión","btn wide")}`:
 `<h2>${register?"Crea tu cuenta":"Inicia sesión"}</h2><p>${register?"Guarda tus movimientos y consúltalos desde cualquier dispositivo.":"Entra para ver tu resumen mensual."}</p>
 <form id="loginform">${field("email","Correo electrónico",`<input id="email" type="email" autocomplete="email" required maxlength="254" placeholder="tu@correo.com">`)}
 ${field("pass","Contraseña",`<input id="pass" type="password" ${register?'minlength="8"':""} required autocomplete="${register?"new-password":"current-password"}" placeholder="${register?"Mínimo 8 caracteres":"Tu contraseña"}">`)}
 <label class="remember"><input id="remember" type="checkbox" checked> Recordarme en este dispositivo</label>
 <button class="btn primary wide">${register?"Crear cuenta":"Entrar"}${icon("ArrowRight",18)}</button></form>
 <div class="signlinks">${register?"¿Ya tienes cuenta?":"¿Primera vez aquí?"} ${btn("auth",register?"Inicia sesión":"Crea una cuenta","text-link")}</div>
 ${btn("demo",icon("LayoutDashboard",17)+"Probar con datos de ejemplo","btn wide")}`}<div id="formerror" role="alert"></div></div></section></main>`
}
async function sync(silent=false){
 if(demo||loading||!Cloud.id||silent&&(modal.open||busy))return;
 const who=Cloud.id;loading=true;
 try{
   const fresh=await Cloud.read();
   if(who!==Cloud.id||demo||silent&&(modal.open||busy))return;
   const dirty=!ready||JSON.stringify(data)!==JSON.stringify(fresh);
   data=fresh;ready=true;loading=false;
   if(!silent||dirty)render();
 }catch(err){
   loading=false;if(!Cloud.id||!ready){ready=false;data=empty();close();render()}
   if(silent&&Cloud.id&&ready){const f=$("footer span");if(f)f.textContent="Sin sincronizar · Revisa tu conexión"}
   else throw err
 }finally{loading=false}
}
function enterDemo(){
 demo=true;period=today();data=sample(period);ready=true;cur="DOP";page="home";render()
}
async function action(a,v){
 switch(a){
 case "newbill":return openBill();
 case "editbill":return openBill(v);
 case "billcur":captureBill();billDraft.cur=v;return editBillForm();
 case "billcat":captureBill();draft=billDraft;return catDialog(null,"bill");
 case "paybill":return payBill(v);
 case "removebill":return removeBill(v);
 case "deletebill":await write("bills",data.bills.find(b=>b.id===v),true);close();toast("Gasto fijo eliminado");break;
 case "day":chosenDay=chosenDay===+v?0:+v;break;
 case "billfilter":chosenDay=0;billFilter=v;break;
 case "undo":return undoPayment(v);
 case "auth":authMode=authMode==="login"?"signup":"login";return render();
 case "demo":return enterDemo();
 case "exit":{
   close();const real=!demo;
   ready=demo=false;page="home";cur="DOP";period=today();data=empty();draft=cdraft=null;clearFilters();authMode="login";visible=true;
   const ending=real?Cloud.logout():null;
   render();await ending;return
 }
 case "nav":chosenDay=0;billFilter="all";page=v;clearFilters();window.scrollTo(0,0);break;
 case "currency":chosenDay=0;cur=v;break;
 case "account":return accountDialog();
 case "refresh":close();await sync();toast("Datos sincronizados");return;
 case "eye":visible=!visible;break;
 case "jump":chosenDay=0;period=shiftMonth(period,+v);break;
 case "months":calendarYear=+period.slice(0,4);return months();
 case "year":calendarYear=Math.min(2199,Math.max(1900,calendarYear+Number(v)));return months();
 case "period":chosenDay=0;period=v;close();break;
 case "group":page="list";filter={type:"out",cat:v,q:""};window.scrollTo(0,0);break;
 case "add":return newEntry(v);
 case "edit":return newEntry(null,v);
 case "entrytype":case "draftcur":
   capture();if(a==="draftcur")draft.cur=v;
   else if(draft.type!==v){draft.type=v;draft.cat=v==="in"?"pay":"food"}
   return entryDialog();
 case "cattype":catType=v;break;
 case "inlinecat":capture();return catDialog(null,true);
 case "newcat":return catDialog(null,false);
 case "editcat":return catDialog(v,false);
 case "color":case "icon":case "newtype":
   cdraft.name=$("#cname").value;cdraft[a==="newtype"?"type":a]=v;return paintCat();
 case "remove":case "removecat":return confirmRemove(a==="remove"?"entries":"categories",v);
 case "del":case "delcat":{
   const k=a==="del"?"entries":"categories";
   await write(k,data[k].find(t=>t.id===v),true);close();clearFilters();toast("Registro eliminado");break
 }
 case "clear":clearFilters();break;
 case "close":if(fromEntry)return returnToForm();return close();
 case "export":return exportsDialog();
 case "download":await exportMonth(sum(),v);close();toast("Reporte generado");return
 }
 render()
}
async function run(fn){
 if(busy)return;busy=true;
 const error=$("#formerror");if(error)error.textContent="";
 try{document.body.setAttribute("aria-busy","true");await fn()}catch(err){showError(err)}
 finally{document.body.removeAttribute("aria-busy");busy=false}
}
document.addEventListener("click",ev=>{
 const b=ev.target.closest("[data-act]");if(b)run(()=>action(b.dataset.act,b.dataset.val))
});
document.addEventListener("submit",ev=>{ev.preventDefault();run(()=>submitForm(ev.target.id))});
document.addEventListener("input",ev=>{
 if(ev.target.id==="search"){filter.q=ev.target.value;$("#results").innerHTML=results(sum())}
});
document.addEventListener("change",ev=>{
 const t=ev.target;
 if(t.id==="filtertype"){filter.type=t.value;filter.cat="";render()}
 if(t.id==="filtercat"){filter.cat=t.value;render()}
 if(t.id==="category"){$(".categoryselect .chip").outerHTML=badge(sum().byId.get(t.value))}
});
modal.addEventListener("cancel",ev=>{ev.preventDefault();run(()=>action("close"))});
window.addEventListener("focus",()=>sync(true).catch(showError));
window.addEventListener("online",()=>sync(true).catch(showError));
// Confirmation links can carry a fragment. Require an explicit sign-in and clear the URL.
const fragment=new URLSearchParams(location.hash.slice(1));
const confirmed=fragment.get("type")==="signup";
if(fragment.has("access_token")||fragment.has("error"))history.replaceState(null,"",location.pathname);
render();
if(Cloud.user)run(()=>sync());
else if(confirmed)toast("Correo confirmado. Inicia sesión con tu contraseña.");

})();
