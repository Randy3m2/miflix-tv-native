// Credential sync only. Playback, search, and CDN traffic remain device-to-provider.
const reply = (value: unknown, status = 200) => new Response(JSON.stringify(value), {
  status, headers: {"Content-Type": "application/json", "Cache-Control": "no-store, private"},
});
const url = Deno.env.get("SUPABASE_URL") ?? "";
const anon = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
const service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const table = "brunio_torbox_accounts_rp295";
const bytes = (v: string) => Uint8Array.from(atob(v), c => c.charCodeAt(0));
const b64 = (v: Uint8Array) => btoa(String.fromCharCode(...v));
const encoder = new TextEncoder();
const validToken = (value: unknown): value is string =>
  typeof value === "string" && value.length >= 16 && value.length <= 256 && !/\s/.test(value);
async function key() {
  const raw = bytes(Deno.env.get("BRUNIO_TORBOX_SYNC_KEY") ?? "");
  if (raw.length !== 32) throw Error("Configuration unavailable");
  return await crypto.subtle.importKey("raw", raw, "AES-GCM", false, ["encrypt", "decrypt"]);
}
function dbHeaders() {
  return {apikey: service, Authorization: "Bearer " + service, "Content-Type": "application/json"};
}
Deno.serve(async req => {
  if (req.method !== "POST") return reply({error: "Method not allowed"}, 405);
  const auth = req.headers.get("Authorization") ?? "";
  if (!auth.startsWith("Bearer ") || !url || !anon || !service) return reply({error: "Unauthorized"}, 401);
  try {
    // Auth server verifies access token. Never accept an owner ID or identity from the request body.
    const userResponse = await fetch(url + "/auth/v1/user", {
      headers: {apikey: anon, Authorization: auth}, redirect: "error", signal: AbortSignal.timeout(5000),
    });
    if (!userResponse.ok) return reply({error: "Unauthorized"}, 401);
    const user = await userResponse.json();
    const uid = user.id;
    if (typeof uid !== "string" || !/^[0-9a-f-]{36}$/i.test(uid)) return reply({error: "Unauthorized"}, 401);
    const input = await req.text();
    if (input.length > 2048) return reply({error:"Request too large"},413);
    const body = JSON.parse(input);
    if (!body || typeof body !== "object" || !["read","link","enable","unlink"].includes(body.action)) return reply({error:"Invalid request"},400);
    const endpoint = url + "/rest/v1/" + table;
    const where = "?user_id=eq." + encodeURIComponent(uid);
    const aad = encoder.encode("brunio-torbox-rp295:" + uid);
    if (body.action === "read") {
      const res = await fetch(endpoint + where + "&select=encrypted_token,nonce,enabled", {
        headers: dbHeaders(), redirect: "error", signal: AbortSignal.timeout(5000),
      });
      if (!res.ok) throw Error("Read failed");
      const rows = await res.json();
      if (!rows.length) return reply({state:"absent"});
      const row = rows[0];
      if (!row.encrypted_token) return reply({state:"unlinked"});
      const token = new TextDecoder().decode(await crypto.subtle.decrypt(
        {name:"AES-GCM", iv: bytes(row.nonce), additionalData: aad}, await key(), bytes(row.encrypted_token)));
      if (!validToken(token)) throw Error("Invalid secret");
      return reply({state:"linked", token, enabled:row.enabled === true});
    }
    if (body.action === "enable") {
      if (typeof body.enabled !== "boolean") return reply({error:"Invalid request"},400);
      // State only; does not recreate a credential deleted on another device.
      const res = await fetch(endpoint + where + "&encrypted_token=not.is.null", {
        method:"PATCH", headers:{...dbHeaders(),Prefer:"return=representation"},
        body:JSON.stringify({enabled:body.enabled,updated_at:new Date().toISOString()}),
        redirect:"error", signal:AbortSignal.timeout(5000),
      });
      if (!res.ok || (await res.json()).length !== 1) return reply({error:"Not linked"},409);
      return reply({state:"linked"});
    }
    let row: Record<string, unknown> = {user_id:uid,encrypted_token:null,nonce:null,enabled:false,updated_at:new Date().toISOString()};
    if (body.action === "link") {
      if (!validToken(body.token) || typeof body.enabled !== "boolean") return reply({error:"Invalid request"},400);
      const iv = crypto.getRandomValues(new Uint8Array(12));
      const encrypted = await crypto.subtle.encrypt({name:"AES-GCM",iv,additionalData:aad},await key(),encoder.encode(body.token));
      row = {...row,encrypted_token:b64(new Uint8Array(encrypted)),nonce:b64(iv),enabled:body.enabled};
    }
    // Unlink stores only a tombstone, so a previously synchronized device can clear its local copy.
    const res = await fetch(endpoint + "?on_conflict=user_id", {
      method:"POST",headers:{...dbHeaders(),Prefer:"resolution=merge-duplicates,return=minimal"},
      body:JSON.stringify(row),redirect:"error",signal:AbortSignal.timeout(5000),
    });
    if (!res.ok) throw Error("Write failed");
    return reply({state:body.action === "link" ? "linked" : "unlinked"});
  } catch {
    // Never log auth tokens, decrypted secrets, bodies, ciphertext or upstream response text.
    return reply({error:"TorBox account sync unavailable"},503);
  }
});
