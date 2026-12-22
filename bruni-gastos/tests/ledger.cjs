const fs=require("node:fs"),vm=require("node:vm"),assert=require("node:assert/strict"),path=require("node:path");
const read=file=>fs.readFileSync(path.join(__dirname,"../dist",file),"utf8");
const code=read("ledger.js")+"\n"+read("export.js")+"\n;({summarize,sample,readData,parseMoney,shiftMonth,csvData,excelData,pdfData,empty,validDate})";
const {summarize,sample,readData,parseMoney,shiftMonth,csvData,excelData,pdfData,empty,validDate}=vm.runInNewContext(code,{Blob,TextEncoder,Intl});
(async()=>{
 const p="2026-12",data=readData(JSON.stringify(sample(p))),s=summarize(data,p,"DOP"),u=summarize(data,p,"USD");
 assert.equal(s.spent,2250000);assert.equal(s.income,4000000);assert.equal(s.balance,1750000);
 assert.equal(s.groups[0].name,"Alimentación");assert.equal(s.groups[0].share,.34);
 assert.equal(u.balance,49151);assert.equal(u.entries.length,4);assert.equal(s.entries.length,13);
 assert.equal(summarize(data,"2027-01","USD").entries.length,0);
 assert.equal(shiftMonth(p,1),"2027-01");assert.equal(shiftMonth("2026-01",-1),"2025-12");
 assert.equal(parseMoney("1,250.45"),125045);assert.equal(parseMoney("1.250,45"),125045);assert.equal(parseMoney("10,10"),1010);
 for(let bad of ["","1.005","-56","1e4","0.00","NaN","0.001","..1"])assert.equal(parseMoney(bad),null);
 assert.equal(validDate("2026-02-29"),false);
 const tx={...data.entries[0],id:"check",cur:"USD",cat:"food",type:"out",value:2151,note:'=2+5'};
 data.entries.push(tx);const test=summarize(data,p,"USD");assert.equal(test.balance,47000);
 assert.ok(csvData(test).includes("\"'=2+5\""));assert.equal(summarize(data,p,"DOP").balance,s.balance);
 if(process.argv[2]){
   const write=(f,b)=>fs.writeFileSync(path.join(process.argv[2],f),b);
   for(let o of [s,u]){
     write(o.cur+".xlsx",new Uint8Array(await excelData(o).arrayBuffer()));
     write(o.cur+".csv",csvData(o));write(o.cur+".pdf",new Uint8Array(await pdfData(o).arrayBuffer()));
   }
   const stress=sample(p);stress.entries=Array.from({length:125},(_,i)=>({...tx,id:'t'+i,note:"Alimentación y ocio ".repeat(4)}));
   write("stress.pdf",new Uint8Array(await pdfData(summarize(stress,p,"USD")).arrayBuffer()))
 }
 console.log("OK: montos, fechas, períodos, categorías, divisas, CSV y exportaciones.");
})().catch(err=>{console.error(err);process.exitCode=1});
