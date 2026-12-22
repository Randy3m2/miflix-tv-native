// Simulate the Supabase HTTP contract in memory. No account or credential is used.
const vm=require("node:vm"),fs=require("node:fs"),path=require("node:path"),assert=require("node:assert/strict");
const src=fs.readFileSync(path.join(__dirname,"../dist/cloud.js"),"utf8");
const makeStorage=()=>{const map=new Map();return {map,getItem:k=>map.get(k)||null,setItem:(k,v)=>map.set(k,v),removeItem:k=>map.delete(k)}};
const localStorage=makeStorage();let rotations=0;
const mock=async(url,args)=>{
 let result={access_token:"sample",refresh_token:"dummy",user:{id:"preview",email:"account@example.invalid"},expires_in:1};
 if(url.includes("grant_type=refresh_token")){rotations++;result.expires_in=3600;result.refresh_token="rotated"}
 if(url.includes("bruni_read"))result={entries:[]};
 if(url.includes("bruni_entries")){
   const p=JSON.parse(args.body);assert.equal(p.base_cat,"food");assert.equal(p.custom_cat,null);assert.ok(!("cat" in p));result=[p];
 }
 return {ok:true,json:async()=>result}
};
const open=(sessionStorage=makeStorage())=>vm.runInNewContext(src+"\nCloud",{PROJECT_URL:"https://example.invalid",PROJECT_KEY:"test",URL,sessionStorage,localStorage,location:{protocol:"https:",origin:"https://app.invalid"},window:{addEventListener(){}},fetch:mock,navigator:{},AbortSignal,readData:JSON.parse,BASE:[{id:"food"}],crypto:globalThis.crypto});
(async()=>{
 const tab=open();assert.ok(!tab.user);
 await tab.account("login","account@example.invalid","mock-test-input",true);
 const again=open();assert.equal(again.id,"preview");assert.ok(again.remembered);assert.ok(!JSON.stringify([...localStorage.map]).includes("mock-test-input"));
 await Promise.all([again.read(),again.read()]);assert.equal(rotations,1);
 assert.ok((await again.change("entries",{cat:"food",id:"test"})).rev);
 await again.logout();assert.ok(!open().id);
 const ss=makeStorage();await open(ss).account("login","account@example.invalid","mock-test-input",false);
 assert.ok(!open().id);assert.equal(open(ss).id,"preview");
 console.log("OK: recordatorio por dispositivo, renovación, salida y sesión de pestaña.");
})().catch(e=>{console.error(e);process.exitCode=1});
