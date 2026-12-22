
"use strict";
function tableRows(s){
 return [["Fecha","Descripción","Tipo","Categoría","Método","Moneda","Monto"],...s.entries.map(t=>[t.date,t.note,t.type==="in"?"Ingreso":"Gasto",s.byId.get(t.cat).name,t.method,s.cur,(t.type==="in"?1:-1)*t.value/100])];
}
function csvData(s){
 const cell=x=>typeof x==="number"?x.toFixed(2):'"'+(/^[\s]*[=+\-@]/.test(x)?"'":"")+x.replaceAll('"','""')+'"';
 return "\uFEFF"+tableRows(s).map(row=>row.map(cell).join(",")).join("\r\n")+"\r\n";
}
// ZIP in store mode for the Open XML package.
function archive(files){
 const te=new TextEncoder(),parts=[],dir=[];let offset=0,dirsize=0;
 function ints(...a){const b=[];for(const [n,size] of a)for(let i=0;i<size;i++)b.push(n>>>(i*8)&255);return new Uint8Array(b)}
 const crcTable=Array.from({length:256},(_,c)=>{for(let j=0;j<8;j++)c=c&1?0xedb88320^(c>>>1):c>>>1;return c});
 for(const [name,xml] of Object.entries(files)){
  const path=te.encode(name),bytes=te.encode(xml);
  let crc=-1;for(const b of bytes)crc=crcTable[(crc^b)&255]^(crc>>>8);
  const common=ints([20,2],[0,2],[0,2],[0,2],[33,2],[crc^-1,4],[bytes.length,4],[bytes.length,4],[path.length,2],[0,2]);
  const head=ints([0x04034b50,4]),main=ints([0x02014b50,4],[20,2]),tail=ints([0,2],[0,2],[0,2],[0,4],[offset,4]);
  parts.push(head,common,path,bytes);dir.push(main,common,tail,path);
  offset+=head.length+common.length+path.length+bytes.length;dirsize+=main.length+common.length+tail.length+path.length;
 }
 const count=dir.length/4;
 return new Blob([...parts,...dir,ints([0x06054b50,4],[0,4],[count,2],[count,2],[dirsize,4],[offset,4],[0,2])],{type:"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"})
}
function excelData(s){
 const x="http://schemas.openxmlformats.org/spreadsheetml/2006/main",rel="http://schemas.openxmlformats.org/officeDocument/2006/relationships",types="application/vnd.openxmlformats-officedocument.spreadsheetml.";
 const pkg="http://schemas.openxmlformats.org/package/2006/relationships";
 const xml='<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';
 const relations=res=>xml+`<Relationships xmlns="${pkg}">${res.map(([type,target],i)=>`<Relationship Id="rId${i+1}" Type="${rel}/${type}" Target="${target}"/>`).join("")}</Relationships>`;
 function sheet(rows,widths,detail){
  const content=rows.map((row,i)=>`<row r="${i+1}" ht="${i?22:29}" customHeight="1">${row.map((v,j)=>{
   let style=i===0||!detail&&i===5?1:typeof v==="number"?(!detail&&j===2?3:2):0;
   let value=v;
   if(detail&&i&&j===0){value=Math.round(Date.parse(v+"T00:00:00Z")/86400000)+25569;style=4}
   const c=`<c r="${String.fromCharCode(65+j)}${i+1}" s="${style}"`;
   return typeof value==="number"?`${c}><v>${value}</v></c>`:`${c} t="inlineStr"><is><t xml:space="preserve">${e(value)}</t></is></c>`
  }).join("")}</row>`).join("");
  return xml+`<worksheet xmlns="${x}"><sheetViews><sheetView workbookViewId="0" showGridLines="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><cols>${widths.map((w,i)=>`<col min="${i+1}" max="${i+1}" width="${w}" customWidth="1"/>`).join("")}</cols><sheetData>${content}</sheetData>${detail?`<autoFilter ref="A1:G${rows.length}"/>`:""}</worksheet>`
 }
 const overview=[["Bruni Gastos",periodTitle(s.period),s.cur],["Ingresos",s.income/100],["Gastos",s.spent/100],["Saldo disponible",s.balance/100],[],["Gastos por categoría","Monto","Porcentaje"],...s.groups.map(g=>[g.name,g.value/100,g.share])];
 const files={
 "[Content_Types].xml":xml+`<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/>${[["workbook","sheet.main"],["styles","styles"],["worksheets/sheet1","worksheet"],["worksheets/sheet2","worksheet"]].map(([name,t])=>`<Override PartName="/xl/${name}.xml" ContentType="${types}${t}+xml"/>`).join("")}</Types>`,
 "_rels/.rels":relations([["officeDocument","xl/workbook.xml"]]),
 "xl/workbook.xml":xml+`<workbook xmlns="${x}" xmlns:r="${rel}"><sheets><sheet name="Resumen" sheetId="1" r:id="rId1"/><sheet name="Movimientos" sheetId="2" r:id="rId2"/></sheets></workbook>`,
 "xl/_rels/workbook.xml.rels":relations([["worksheet","worksheets/sheet1.xml"],["worksheet","worksheets/sheet2.xml"],["styles","styles.xml"]]),
 "xl/styles.xml":xml+`<styleSheet xmlns="${x}"><numFmts count="1"><numFmt numFmtId="164" formatCode="yyyy-mm-dd"/></numFmts><fonts count="2"><font><sz val="11"/><color rgb="FF1B1B36"/><name val="Calibri"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font></fonts><fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF6041E7"/><bgColor indexed="64"/></patternFill></fill></fills><borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="5">${[0,0,4,10,164].map((n,i)=>`<xf numFmtId="${n}" fontId="${i===1?1:0}" fillId="${i===1?2:0}" borderId="0" xfId="0" applyFont="1" applyFill="1" applyNumberFormat="1" applyAlignment="1"><alignment vertical="center"/></xf>`).join("")}</cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>`,
 "xl/worksheets/sheet1.xml":sheet(overview,[36,26,19],false),
 "xl/worksheets/sheet2.xml":sheet(tableRows(s),[17,52,16,36,26,14,23],true)
 };
 return archive(files)
}
// PDF 1.4 with selectable text, embedded logo, vector plot and page breaks.
function pdfData(s,logo=""){
 const pages=[],objects=[],images=[],purple="#6041E7",ink="#1A1B36",gray="#646A85",mint="#008965",soft="#F3F2FA";
 let body="",y=0;
 const ctx=typeof document==="undefined"?null:document.createElement("canvas").getContext("2d");
 const rgb=color=>[1,3,5].map(i=>(parseInt(color.slice(i,i+2),16)/255).toFixed(3)).join(" ");
 const draw=(x,top,w,h,c)=>body+=`${rgb(c)} rg ${x} ${842-top-h} ${w} ${h} re f\n`;
 function width(t,size,bold){
   if(!ctx)return Array.from(t).length*size*.555;
   ctx.font=`${bold?"bold ":""}${size}px Arial, sans-serif`;return ctx.measureText(t).width;
 }
 function put(x,top,value,size=10,bold=false,c=ink,right=false,max=520){
   let t=String(value).replaceAll("−","-").normalize("NFC");
   const w=width(t,size,bold);
   const scale=Math.min(1,max/Math.max(1,w));if(right)x-=w*scale;
   if(ctx&&/[^\x20-\xff]/.test(t)){
     const canvas=document.createElement("canvas");canvas.width=Math.ceil((w+2)*3);canvas.height=Math.ceil(size*5);
     const raster=canvas.getContext("2d");raster.scale(3,3);raster.fillStyle="white";raster.fillRect(0,0,canvas.width,canvas.height);
     raster.fillStyle=c;raster.font=ctx.font;raster.fillText(t,0,size*1.15);
     image(atob(canvas.toDataURL("image/jpeg",.96).split(",")[1]),canvas.width,canvas.height,x,top-size*1.15,canvas.width/3*scale,canvas.height/3);
     return;
   }
   const safe=t.replace(/[^\x20-\xff]/g,"?").replace(/([()\\])/g,"\\$1");
   body+=`BT /F${bold?2:1} ${size} Tf ${rgb(c)} rg ${(scale*100).toFixed(3)} Tz ${x} ${842-top} Td (${safe}) Tj ET\n`;
 }
 function image(bytes,w,h,x,top,bw,bh){
   const n=images.push({bytes,w,h});
   body+=`q ${bw} 0 0 ${bh} ${x} ${842-top-bh} cm /Im${n} Do Q\n`
 }
 function start(){
   if(body)pages.push(body);body="";
   if(logo)image(logo,144,144,33,22,30,30);
   put(logo?67:36,43,"Bruni",16,true);put(logo?108:77,43,"Gastos",16,true,purple);
   put(559,42,periodTitle(s.period)+"   /   "+s.cur,11,true,gray,true);
   draw(36,63,523,1,"#E7E7F3");y=90;
 }
 function donut(){
   let start=-Math.PI/2;
   for(const g of (s.groups.length?s.groups:[{color:"#EAE9F5",share:1}])){
     const angle=g.share*2*Math.PI,pad=s.groups.length<=1?0:Math.min(.016,angle/9);
     const len=Math.max(3,Math.ceil(angle*44));
     let points=[];
     for(let j=0;j<=len;j++){
       let a=start+pad+(angle-2*pad)*j/len;
       points.push(`${(108+53*Math.cos(a)).toFixed(2)} ${(842-259-53*Math.sin(a)).toFixed(2)} ${j?"l":"m"}`)
     }
     body+=`${rgb(g.color)} RG 18 w ${points.join(" ")} S\n`;start+=angle;
   }
   put(108-width("Gastos",9,true)/2,256,"Gastos",9,true,gray);
   const total=cash(s.spent,s.cur,true);
   put(108-Math.min(74,width(total,10,true))/2,270,total,10,true,ink,false,74);
 }
 start();
 put(36,96,"Resumen mensual",23,true);
 [["Saldo disponible",s.balance,purple],["Ingresos",s.income,mint],["Gastos",s.spent,"#D64E47"]].forEach(([k,n,c],i)=>{
   let x=36+177*i;
   draw(x,112,169,57,i?soft:purple);put(x+12,132,k,9,true,i?gray:"#FFFFFF");
   put(x+12,154,cash(n,s.cur),15,true,i?c:"#FFFFFF",false,145)
 });
 put(202,200,"Gastos por categoría",13,true);donut();
 y=224;
 for(const g of s.groups){
   if(y>780){start();put(36,90,"Gastos por categoría",14,true);y=116}
   draw(202,y-7,8,8,g.color);put(218,y,g.name,10,false,ink,false,174);
   put(494,y,cash(g.value,s.cur),10,true,ink,true,99);put(559,y,percent(g.share),10,true,gray,true);
   y+=21;
 }
 if(!s.groups.length)put(202,226,"Sin gastos registrados.",11,false,gray);
 y=pages.length?y+12:Math.max(y+12,353);
 function tableHead(){
   put(36,y,"Movimientos",14,true);y+=12;draw(36,y,523,24,soft);
   ["Fecha","Descripción","Categoría","Método","Monto"].forEach((k,i)=>put([42,91,265,373,552][i],y+16,k,9,true,gray,i===4));y+=42;
 }
 if(y>722)start();tableHead();
 function lines(t,max){
   const rows=[];let line="";
   for(const ch of t){if(width(line+ch,9,false)>max){rows.push(line);line=""}line+=ch}
   rows.push(line);return rows
 }
 for(const t of s.entries){
   const note=lines(t.note,165),category=lines(s.byId.get(t.cat).name,99),payment=lines(t.method,85);
   const h=Math.max(note.length,category.length,payment.length)*11+12;
   if(y+h>795){start();tableHead()}
   put(42,y,shortDate(t.date),9,false,gray);
   [note,category,payment].forEach((a,i)=>a.forEach((line,j)=>put([91,265,373][i],y+j*11,line,9)));
   put(552,y,(t.type==="in"?"+":"-")+cash(t.value,s.cur),9,true,t.type==="in"?mint:ink,true,91);
   y+=h;draw(36,y-14,523,.55,"#E8E8F2");
 }
 if(!s.entries.length)put(42,y,"Sin movimientos.",10,false,gray);
 pages.push(body);
 const add=obj=>objects.push(obj);
 add("<< /Type /Catalog /Pages 2 0 R >>");add("");
 for(const font of ["Helvetica","Helvetica-Bold"])add(`<< /Type /Font /Subtype /Type1 /BaseFont /${font} /Encoding /WinAnsiEncoding >>`);
 const imageRefs=images.map(({bytes,w,h},i)=>`/Im${i+1} ${add(`<< /Type /XObject /Subtype /Image /Width ${w} /Height ${h} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${bytes.length} >>\nstream\n${bytes}\nendstream`)} 0 R`).join(" ");
 let kids=[];
 pages.forEach((p,i)=>{
   body=p;draw(36,799,523,.65,"#E0E0F1");put(36,819,"Bruni Gastos  /  "+s.cur,9,true,gray);put(559,819,`${i+1} / ${pages.length}`,9,false,gray,true);
   const n=add(`<< /Length ${body.length} >>\nstream\n${body}endstream`);
   kids.push(add(`<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> /XObject << ${imageRefs} >> >> /Contents ${n} 0 R >>`)+" 0 R")
 });
 objects[1]=`<< /Type /Pages /Kids [${kids.join(" ")}] /Count ${pages.length} >>`;
 let result="%PDF-1.4\n%âãÏÓ\n",xref="0000000000 65535 f \n";
 objects.forEach((o,i)=>{xref+=String(result.length).padStart(10,"0")+" 00000 n \n";result+=`${i+1} 0 obj\n${o}\nendobj\n`});
 const startAt=result.length;
 result+=`xref\n0 ${objects.length+1}\n${xref}trailer\n<< /Size ${objects.length+1} /Root 1 0 R >>\nstartxref\n${startAt}\n%%EOF\n`;
 return new Blob([Uint8Array.from(result,ch=>ch.charCodeAt(0))],{type:"application/pdf"})
}
async function exportMonth(s,format){
 let blob;
 if(format==="xlsx")blob=excelData(s);
 else if(format==="csv")blob=new Blob([csvData(s)],{type:"text/csv;charset=utf-8"});
 else{
   let logo="";
   try{
     const img=document.querySelector(".brand img");await img.decode();
     const c=document.createElement("canvas");c.width=c.height=144;
     const surface=c.getContext("2d");surface.fillStyle="white";surface.fillRect(0,0,144,144);
     surface.drawImage(img,0,0,144,144);logo=atob(c.toDataURL("image/jpeg",.95).split(",")[1]);
   }catch{}
   blob=pdfData(s,logo)
 }
 const a=document.createElement("a");a.download=`BruniGastos-${s.period}-${s.cur}.${format}`;
 a.href=URL.createObjectURL(blob);document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(a.href),30000);
}

