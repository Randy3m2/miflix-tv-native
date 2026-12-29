// No network or real credentials: exercise the Edge handler with two mock Auth users and a mock database.
import {readFileSync} from "node:fs";
import {stripTypeScriptTypes} from "node:module";
import assert from "node:assert/strict";
import {randomBytes} from "node:crypto";
const env={SUPABASE_URL:"https://example.invalid",SUPABASE_ANON_KEY:"mock-public",SUPABASE_SERVICE_ROLE_KEY:"mock-service",BRUNIO_TORBOX_SYNC_KEY:randomBytes(32).toString("base64")};
const ids={a:"aaaaaaaa-1111-2222-3333-444444444444",b:"bbbbbbbb-1111-2222-3333-444444444444"};
const db=new Map();
let handler;
globalThis.Deno={env:{get:k=>env[k]},serve:fn=>{handler=fn}};
globalThis.fetch=async (raw,init={})=>{
  const url=new URL(raw);
  if(url.pathname==="/auth/v1/user") {
    const uid=ids[init.headers.Authorization.replace("Bearer ","")];
    return uid?Response.json({id:uid}):Response.json({}, {status:401});
  }
  assert.equal(init.headers.Authorization,"Bearer mock-service");
  const uid=url.searchParams.get("user_id")?.slice(3);
  if(init.method==="POST") {const row=JSON.parse(init.body);db.set(row.user_id,row);return new Response(null,{status:201});}
  if(init.method==="PATCH") {
    const row=db.get(uid);
    if(!row?.encrypted_token) return Response.json([]);
    Object.assign(row,JSON.parse(init.body));return Response.json([row]);
  }
  return Response.json(db.has(uid)?[db.get(uid)]:[]);
};
const js=stripTypeScriptTypes(readFileSync(new URL("../supabase/functions/brunio-torbox-sync/index.ts",import.meta.url),"utf8"));
await import("data:text/javascript;base64,"+Buffer.from(js).toString("base64"));
const request=(user,body)=>handler(new Request("https://example.invalid/functions/v1/brunio-torbox-sync",{method:"POST",headers:{Authorization:"Bearer "+user},body:JSON.stringify(body)}));
const token="test-only-credential-not-a-real-key";
assert.equal((await request("invalid",{action:"read"})).status,401);
assert.deepEqual(await (await request("a",{action:"read"})).json(),{state:"absent"});
assert.equal((await request("a",{action:"link",token,enabled:true,user_id:ids.b})).status,200);
assert.ok(db.has(ids.a));assert.ok(!db.has(ids.b));assert.ok(!JSON.stringify(db.get(ids.a)).includes(token));
assert.deepEqual(await (await request("b",{action:"read",user_id:ids.a})).json(),{state:"absent"});
assert.deepEqual(await (await request("a",{action:"read"})).json(),{state:"linked",token,enabled:true});
assert.equal((await request("a",{action:"enable",enabled:false})).status,200);
assert.equal((await (await request("a",{action:"read"})).json()).enabled,false);
assert.equal((await request("a",{action:"unlink"})).status,200);
assert.equal(db.get(ids.a).encrypted_token,null);
assert.deepEqual(await (await request("a",{action:"read"})).json(),{state:"unlinked"});
assert.equal((await request("a",{action:"enable",enabled:true})).status,409);
console.log("PASS: authenticated owner isolation, encrypted storage, link/read/enable/unlink, no resurrection on enable.");
