
"use strict";
const Cloud=(()=>{
 const key="bg.session."+new URL(PROJECT_URL).hostname, auth="/auth/v1/", rest="/rest/v1/";
 let session=null,renewing=null;
 let remember=true;
 function loadStored(){
   try{
     const tab=sessionStorage.getItem(key);
     remember=!tab;session=JSON.parse(tab||localStorage.getItem(key)||"null");
   }catch{session=null}
 }
 loadStored();
 function keep(s){
   session=s?{token:s.access_token,refresh:s.refresh_token,expires:Date.now()+s.expires_in*1000,email:s.user.email,id:s.user.id}:null;
   try{
     sessionStorage.removeItem(key);
     if(!session&&remember)localStorage.removeItem(key);
     if(session)(remember?localStorage:sessionStorage).setItem(key,JSON.stringify(session))
   }catch{try{if(session)sessionStorage.setItem(key,JSON.stringify(session))}catch{}}
 
 }
 async function request(path,{method="POST",payload,token}={}){
   const headers={apikey:PROJECT_KEY,"Content-Type":"application/json"};
   if(token)headers.Authorization="Bearer "+token;
   if(path.startsWith(rest)&&!path.includes("rpc/"))headers.Prefer="return=representation";
   let r;
   try{r=await fetch(PROJECT_URL+path,{method,headers,body:JSON.stringify(payload),credentials:"omit",signal:AbortSignal.timeout(18000)})}
   catch{throw Error("No se pudo confirmar la operación. Revisa tu conexión y vuelve a sincronizar.")}
   const obj=await r.json().catch(()=>null);
   if(!r.ok){
     const reason=obj?.error_code||obj?.code;
     if(reason==="invalid_credentials")throw Error("Verifica tu correo y contraseña.");
     if(reason==="email_not_confirmed")throw Error("Confirma tu correo antes de entrar.");
     if(reason==="weak_password")throw Error("Usa una contraseña más segura.");
     if(reason==="23505")throw Error("Ese registro ya existe. Actualiza tus datos.");
     if(reason==="23503")throw Error("La categoría está en uso o ha cambiado. Actualiza tus datos.");
     if(r.status===429)throw Error("Demasiados intentos. Espera un poco y vuelve a intentarlo.");
     if((r.status===401&&token)||path.includes("grant_type=refresh_token")&&r.status===400){
       keep(null);throw Error("Tu sesión caducó. Inicia sesión otra vez.")
     }
     throw Error("No se pudo completar la operación. Revisa los datos e inténtalo de nuevo.");
   }
   return obj
 }
 async function access(){
   if(!session)throw Error("Inicia sesión para continuar.");
   if(remember){
     let stored;
     try{stored=JSON.parse(localStorage.getItem(key)||"null")}catch{}
     if(stored&&stored.id===session.id&&stored.expires>session.expires)session=stored;
   }
   if(session.expires<Date.now()+60000){
     if(!renewing){
       const old=session;
       const rotate=async()=>{
         if(session!==old)return;
         if(remember){
           let latest;try{latest=JSON.parse(localStorage.getItem(key))}catch{}
           if(latest?.id===old.id&&latest.refresh!==old.refresh){session=latest;return}
         }
         const s=await request(auth+"token?grant_type=refresh_token",{payload:{refresh_token:old.refresh}});
         if(session===old&&s.user.id===old.id)keep(s);
       };
       renewing=(navigator.locks&&remember?navigator.locks.request(key,rotate):rotate()).finally(()=>renewing=null)
     }
     await renewing;
   }
   if(!session)throw Error("Vuelve a iniciar sesión.");
   return session.token;
 }
 async function account(mode,email,password,persist){
   const back=location.protocol==="https:"?"?redirect_to="+encodeURIComponent(location.origin+"/"):"";
   const url=mode==="signup"?"signup"+back:"token?grant_type=password";
   const s=await request(auth+url,{payload:{email,password}});
   if(!s?.access_token)return false;
   remember=persist;keep(s);return true;
 }
 async function logout(){
   const token=session?.token;keep(null);
   if(token)await request(auth+"logout?scope=local",{token}).catch(()=>{});
 }
 async function read(){
   const d=await request(rest+"rpc/bruni_read",{payload:{},token:await access()});
   return readData(JSON.stringify(d));
 }
 async function change(kind,item,previous,remove=false){
   const url=rest+({entries:"bruni_entries",categories:"bruni_categories",bills:"bruni_bills"})[kind];
   const token=await access();
   let path=url,method="POST";
   if(previous){
     if(!previous.rev)throw Error("Sincroniza tus datos antes de guardar.");
     path+="?id=eq."+encodeURIComponent(previous.id)+"&rev=eq."+encodeURIComponent(previous.rev);
     method=remove?"DELETE":"PATCH";
   }
   const payload={...item,rev:crypto.randomUUID()};
   if(kind==="entries"||kind==="bills"){
     const standard=BASE.some(c=>c.id===item.cat);
     payload.base_cat=standard?item.cat:null;
     payload.custom_cat=standard?null:item.cat;
     delete payload.cat;
   }
   const rows=await request(path,{method,payload:remove?undefined:payload,token});
   if(rows?.length!==1)throw Error("Este registro cambió en otro dispositivo. Cierra y sincroniza antes de editarlo.");
   return {...item,rev:rows[0].rev};
 }
 window.addEventListener("storage",event=>{
   if(remember&&event.key===key){
     let next;try{next=JSON.parse(localStorage.getItem(key))}catch{}
     if(next?.id!==session?.id)location.reload();
     else if(next)session=next;
   }
 });
 return {read,change,account,logout,get remembered(){return remember},get user(){return session?.email},get id(){return session?.id}};
})();

