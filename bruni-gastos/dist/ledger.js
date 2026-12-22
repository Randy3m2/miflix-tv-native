"use strict";
const MONEY={DOP:"RD$", USD:"US$"};
const MONTHS="enero febrero marzo abril mayo junio julio agosto septiembre octubre noviembre diciembre".split(" ");
const PALETTE=["#6748EC","#19B69B","#FF9950","#4591F6","#EE6996","#DBAC32","#9F69E4","#3AB3DA","#F76C60","#6678A4","#72AA36","#BA6A4F"];
const BASE=[
  ["food","Alimentación","ShoppingCart",0],["ride","Transporte","CarFront",2],["home","Vivienda","House",1],
  ["bill","Servicios","Zap",3],["fun","Ocio","Popcorn",4],["health","Salud","HeartPulse",8],
  ["sub","Suscripciones","Smartphone",6],["buy","Compras","ShoppingBag",5],["study","Educación","GraduationCap",7],
  ["family","Familia","HandHeart",10],["pet","Mascotas","PawPrint",11],["travel","Viajes","Plane",9],
  ["other","Otros gastos","Tag",9],["pay","Salario","BriefcaseBusiness",1,1],["side","Trabajo extra","Laptop",0,1],
  ["bonus","Bonificación","Gift",4,1],["ret","Reembolso","Undo2",3,1],["misc","Otros ingresos","Banknote",10,1]
].map(([id,name,icon,color,income])=>({id,name,icon,color:PALETTE[color],type:income?"in":"out"}));
const EXTRA_ICONS=["Tag","Utensils","Coffee","Gamepad2","Music","Wallet","Dumbbell","Wifi","PiggyBank","Bus","Headphones","Fuel","Bike","Wrench","CreditCard","BookOpen","Pill","Coins","Store","Shirt"];
const ICONSET=[...new Set([...EXTRA_ICONS,...BASE.map(c=>c.icon)])];
const METHODS=["Sin especificar","Tarjeta de débito","Efectivo","Transferencia","Tarjeta de crédito","Otro"];
const empty=()=>({version:1,categories:[],entries:[],bills:[]});
const pad=n=>String(n).padStart(2,"0");
const cap=s=>s[0].toUpperCase()+s.slice(1);
const periodTitle=p=>cap(MONTHS[Number(p.slice(5))-1])+" "+p.slice(0,4);
const shortDate=d=>Number(d.slice(8))+" "+MONTHS[Number(d.slice(5,7))-1].slice(0,3);
const norm=s=>s.normalize("NFD").replace(/[\u0300-\u036f]/g,"").trim().toLowerCase();
const e=s=>String(s).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const validDate=s=>typeof s==="string"&&/^(19|20|21)\d\d-\d\d-\d\d$/.test(s)&&Number.isFinite(Date.parse(s))&&new Date(s+"T12:00:00Z").toISOString().slice(0,10)===s;
const localDay=()=>{let d=new Date();return [d.getFullYear(),pad(d.getMonth()+1),pad(d.getDate())].join("-")};
function shiftMonth(p,n){
  let d=new Date(+p.slice(0,4),+p.slice(5)-1+n,1);
  return d.getFullYear()<1900||d.getFullYear()>2199?p:d.getFullYear()+"-"+pad(d.getMonth()+1);
}
const amountText=(cents,compact=false)=>new Intl.NumberFormat("en-US",{minimumFractionDigits:compact&&cents%100===0?0:2,maximumFractionDigits:2}).format(Math.abs(cents)/100);
const cash=(cents,cur,compact=false)=>(cents<0?"−":"")+MONEY[cur]+" "+amountText(cents,compact);
function parseMoney(raw){
  let s=String(raw).trim().replace(/[\s\u00a0]/g,"");
  if(/^\d{1,3}(,\d{3})+(\.\d{1,2})?$/.test(s))s=s.replaceAll(",","");
  else if(/^\d{1,3}(\.\d{3})+,\d{1,2}$/.test(s))s=s.replaceAll(".","").replace(",",".");
  else s=s.replace(",",".");
  if(!/^(?:\d{1,10}|)(?:\.\d{1,2})?$/.test(s))return null;
  const [whole,decimal=""]=s.split(".");
  const n=Number(whole)*100+Number(decimal.padEnd(2,"0"));
  return n>0&&Number.isSafeInteger(n)?n:null;
}
function summarize(data,period,cur){
  const categories=[...BASE,...data.categories];
  const byId=new Map(categories.map(c=>[c.id,c]));
  const entries=data.entries.filter(t=>t.date.startsWith(period+"-")&&t.cur===cur)
    .reverse().sort((a,b)=>b.date.localeCompare(a.date));
  let income=0,spent=0,nIn=0; const totals=new Map();
  for(const t of entries){
    if(t.type==="in"){income+=t.value;nIn++}
    else{spent+=t.value;totals.set(t.cat,(totals.get(t.cat)||0)+t.value)}
  }
  const groups=[...totals].map(([id,value])=>({...byId.get(id),value,share:value/spent})).sort((a,b)=>b.value-a.value);
  return {period,cur,entries,income,spent,balance:income-spent,nIn,nOut:entries.length-nIn,groups,byId,categories};
}
function readData(json){
  const v=JSON.parse(json);
  const check=ok=>{if(!ok)throw Error("El archivo de respaldo no es válido.")};
  const textOk=(s,n)=>typeof s==="string"&&s.trim()&&s.length<=n&&!/[\u0000-\u001f]/.test(s);
  const idOk=s=>typeof s==="string"&&/^[A-Za-z0-9_-]{1,64}$/.test(s);
  check(v?.version===1&&Array.isArray(v.categories)&&Array.isArray(v.entries)&&v.entries.length<=100000);
  const map=new Map(BASE.map(c=>[c.id,c])), ids=new Set(), sums=new Map();
  const data=empty();
  for(const {id,name,icon,color,type,rev} of v.categories){
    check(idOk(id)&&!map.has(id)&&textOk(name,32)&&ICONSET.includes(icon)&&PALETTE.includes(color)&&["in","out"].includes(type));
    const c={id,name,icon,color,type,rev};map.set(id,c);data.categories.push(c);
  }
  for(const {id,cat,cur,value,note,method,rev,starts,ends} of (v.bills||[])){
    check(idOk(id)&&!ids.has(id)&&validDate(starts)&&(!ends||(validDate(ends)&&ends>=starts))&&map.get(cat)?.type==="out"&&
      ["DOP","USD"].includes(cur)&&Number.isSafeInteger(value)&&value>0&&value<=999999999999&&textOk(note,80)&&METHODS.includes(method));
    ids.add(id);data.bills.push({id,cat,cur,value,note,method,rev,starts,ends:ends||null,type:"out"});
  }
  for(const {id,date,type,cat,cur,value,note,method,rev,bill_id} of v.entries){
    check(idOk(id)&&!ids.has(id)&&validDate(date)&&map.get(cat)?.type===type&&["in","out"].includes(type)&&
      Object.hasOwn(MONEY,cur)&&typeof cur==="string"&&Number.isSafeInteger(value)&&value>0&&value<=999999999999&&textOk(note,80)&&METHODS.includes(method));
    const k=date.slice(0,7)+cur+type, sum=(sums.get(k)||0)+value; check(Number.isSafeInteger(sum));sums.set(k,sum);
    ids.add(id);data.entries.push({id,date,type,cat,cur,value,note,method,rev,bill_id:bill_id||null});
  }
  return data;
}
function sample(period){
  const d=empty();
  function add(day,cat,n,note,method=1,cur="DOP"){
    d.entries.push({id:"sample"+d.entries.length,type:BASE.find(c=>c.id===cat).type,cat,cur,value:Math.round(n*100),date:period+"-"+pad(day),note,method:METHODS[method]});
  }
  add(1,"pay",20000,"Primera quincena",3);add(2,"home",5400,"Alquiler",3);add(3,"ride",1950,"Combustible");
  add(5,"food",3400,"Compra semanal");add(7,"fun",1150,"Cine",2);add(9,"bill",1200,"Internet");
  add(10,"ride",2100,"Transporte al trabajo",2);add(12,"food",1400,"Almuerzo",2);add(14,"bill",1950,"Factura de luz",3);
  add(15,"pay",20000,"Segunda quincena",3);add(18,"ride",450,"Viaje en Uber");add(20,"fun",650,"Salida al cine",2);
  add(21,"food",2850,"Supermercado");
  add(2,"side",650,"Proyecto web",3,"USD");add(7,"sub",14.99,"Música",4,"USD");
  add(11,"study",45,"Curso en línea",1,"USD");add(16,"buy",98.5,"Audífonos",4,"USD");
  for(const [day,cat,n,note,idx] of [[2,"home",5400,"Alquiler",1],[9,"bill",1200,"Internet",5],[14,"bill",1950,"Factura de luz",8],[23,"sub",490,"Música en línea"],[26,"health",1450,"Gimnasio"],[29,"ride",2100,"Transporte"]]){
    const bill={id:"b"+day,note,value:n*100,cat,cur:"DOP",type:"out",starts:period+"-"+pad(Math.min(day,monthDays(period))),ends:null,method:METHODS[1]};
    d.bills.push(bill);if(idx!=null)d.entries[idx].bill_id=bill.id;
  }
  return d;
}
function monthDays(p){return new Date(+p.slice(0,4),+p.slice(5),0).getDate()}
function billsFor(data,p,cur){
 const paid=new Map(data.entries.filter(t=>t.bill_id&&t.date.startsWith(p)&&t.cur===cur).map(t=>[t.bill_id,t]));
 const bills=data.bills.filter(b=>b.cur===cur&&((b.starts.slice(0,7)<=p&&(!b.ends||b.ends.slice(0,7)>=p))||paid.has(b.id)))
  .map(b=>({...b,day:Math.min(monthDays(p),+b.starts.slice(8)),payment:paid.get(b.id)})).sort((a,b)=>a.day-b.day);
 const pending=bills.filter(b=>!b.payment),done=bills.filter(b=>b.payment);
 return {bills,pending,done,due:pending.reduce((a,b)=>a+b.value,0),paid:done.reduce((a,b)=>a+b.payment.value,0)}
}
const percent=n=>(n*100).toLocaleString("es-DO",{maximumFractionDigits:1})+"%";
if(typeof module!=="undefined")module.exports={billsFor,empty,BASE,parseMoney,readData,summarize,sample,shiftMonth,cash,validDate};
