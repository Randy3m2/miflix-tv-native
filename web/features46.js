'use strict';
const words46=(es,en)=>language==='en'?en:es;
function validMedia46(raw){try{publicLiveURL(raw);return true;}catch{return false;}}
const sourcePolicy49='torrentio-comet-v53';
function factorySources49(result){if(result?.sourcePolicy!==sourcePolicy49)throw Error(words46('Actualiza la función brunio-downloads en Supabase. El servidor aún no confirmó Torrentio y Comet.','Update the brunio-downloads function in Supabase. The server has not confirmed Torrentio and Comet yet.'));return (result.sources||[]).filter(s=>['torrentio','comet'].includes(s.providerId)).sort((a,b)=>Number(a.providerId==='torrentio')-Number(b.providerId==='torrentio'));}
// Provider stream titles may include language labels; these badges describe
// provider metadata, NOT verified audio tracks. Unknown stays unlabelled.
function sourceLanguageBadge46(source){
 const label=[source.name,source.filename].filter(v=>typeof v==='string').join(' ');
 const normalized=label.normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase();
 const has=pattern=>pattern.test(normalized);
 const latin=has(/(?:^|[^a-z])(?:latino|latam|latin[ ._-]?american|es[ ._-]?419|es[ ._-]?(?:mx|lat|ar)|dual[ ._-]?latino)(?:$|[^a-z])/);
 const spanish=has(/(?:^|[^a-z])(?:castellano|spanish|espanol|espana|es[ ._-]?es|spa)(?:$|[^a-z])/);
 const english=has(/(?:^|[^a-z])(?:english|ingles|eng|en[ ._-]?us)(?:$|[^a-z])/);
 if(latin&&spanish)return {flag:'🇲🇽 🇪🇸',name:'Latino + castellano'};
 if(latin)return {flag:'🇲🇽',name:'Español latino (indicado por fuente)'};
 if(spanish)return {flag:'🇪🇸',name:'Español (indicado por fuente)'};
 if(english)return {flag:'🇺🇸',name:'Inglés (indicado por fuente)'};
 return null;
}
const sourceCache46=new Map();
let sourceRun46=0;
function scope46(){return session?.user.id+':'+selected();}
function target46(item){return {...item,season:item.type==='series'?Number($('castSeason').value||1):0,episode:item.type==='series'?Number($('castEpisode').value||1):0};}
async function sources46(target){const scope=scope46(),key=[scope,target.cloudId,target.season,target.episode,downloadMaxGb,language].join(':');let entry=sourceCache46.get(key);if(!entry||Date.now()-entry.at>8*60000){entry={at:Date.now(),promise:sourceDeadline44(api('/functions/v1/brunio-downloads','POST',{action:'sources',sourcePolicy:sourcePolicy49,cloud:target.cloudId,season:target.season||1,episode:target.episode||1,profile:selected(),maxGb:downloadMaxGb,language}))};sourceCache46.set(key,entry);entry.promise.catch(()=>sourceCache46.delete(key));if(sourceCache46.size>30)sourceCache46.delete(sourceCache46.keys().next().value);}const data=await entry.promise;if(scope!==scope46())throw Error('Profile changed');try{return factorySources49(data);}catch(error){sourceCache46.delete(key);throw error;}}
async function resolve46(source,profile=selected()){const data=await sourceDeadline44(api('/functions/v1/brunio-downloads','POST',{action:'link',ticket:source.ticket,profile,maxGb:downloadMaxGb,language}));if(!validMedia46(data.url))throw Error(words46('Enlace inválido','Invalid source'));return data;}
function downloadLink46(raw,name){
 if(!validMedia46(raw))throw Error('Invalid download');
 const apple=isAppleMobile();
 const link=el('a',apple?words46('↓ Descargar en iPhone/iPad','↓ Download on iPhone/iPad'):words46('↓ Descargar','↓ Download'),'quiet download-link');
 link.href=raw;
 // Cross-origin servers decide whether Safari downloads or previews. The
 // download attribute is a best-effort hint, not a promise of local storage.
 link.download=name||'';
 link.target='_blank';
 link.rel='noopener noreferrer';
 link.referrerPolicy='no-referrer';
 if(apple){
  link.setAttribute('aria-label',words46('Abrir enlace de descarga en Safari y guardar en Archivos','Open download in Safari and save in Files'));
  link.title=words46('En Safari usa Compartir → Guardar en Archivos si el video se abre en lugar de descargarse.','In Safari use Share → Save to Files if the video opens instead of downloading.');
 }
 return link;
}
function showAppleDownloadHelp46(container){
 if(!isAppleMobile()||container.querySelector('.apple-download-help46'))return;
 const note=el('p',words46('iPhone/iPad: pulsa el enlace de descarga. Si Safari reproduce el archivo en otra pestaña, usa Compartir → Guardar en Archivos. Después: Archivos → Descargas → Compartir → VLC. La descarga depende del servidor de origen.','iPhone/iPad: tap the download link. If Safari plays the file in a tab, choose Share → Save to Files. Then Files → Downloads → Share → VLC. Download behavior depends on the source server.'),'apple-download-help46');
 note.setAttribute('role','note');
 container.append(note);
}
function loading48(host){const overlay=el('div',undefined,'brunio-loading48'),logo=el('img'),dots=el('div',undefined,'brunio-loading-dots48');logo.src='brunio-logo.png';logo.alt='BruniO';overlay.setAttribute('role','status');overlay.setAttribute('aria-live','polite');for(let i=0;i<3;i++)dots.append(el('i'));dots.setAttribute('aria-hidden','true');overlay.append(logo,dots,el('p',words46('Preparando reproducción…','Preparing playback…')));host.append(overlay);const clear=()=>overlay.remove();host.addEventListener('close',clear,{once:true});return ()=>{host.removeEventListener('close',clear);clear();};}
// A browser cannot force iOS to open another app after asynchronous source resolution.
// Attempt the VLC app handoff and always leave a tappable fallback link.
function launchVlcFromSource46(raw){
 const url=vlcStreamLink(raw);
 const detail=$('detailBody');
 detail.querySelector('#brunio-vlc-fallback')?.remove();
 const fallback=el('div',undefined,'external-player-actions');
 fallback.id='brunio-vlc-fallback';
 const link=el('a',words46('▶ Abrir en VLC','▶ Open in VLC'),'quiet external-player-link');
 link.href=url;link.target='_top';link.rel='noreferrer';
 fallback.append(link,el('p',words46('Si Safari no abre VLC automáticamente, pulsa Abrir en VLC. Requiere tener VLC instalado.','If Safari does not open VLC automatically, tap Open in VLC. VLC must be installed.')));
 detail.append(fallback);
 try{window.location.assign(url);}
 catch{toast(words46('Pulsa Abrir en VLC para continuar.','Tap Open in VLC to continue.'));}
}
async function autoPlay46(item){const run=++sourceRun46,scope=scope46(),target=target46(item),clearLoading=loading48($('detail'));try{const sources=(await sources46(target)).slice(0,5);if(run!==sourceRun46||scope!==scope46()||!$('detail').open||currentDetail?.cloudId!==item.cloudId)return;const queue={sources,index:0,target,scope,run,busy:false};await advance46(queue);}catch(e){if(run===sourceRun46&&scope===scope46())toast(e.message);}finally{clearLoading();}}
async function advance46(queue,current=null){if(queue.busy)return;queue.busy=true;try{while(queue.index<queue.sources.length){if(queue.run!==sourceRun46||queue.scope!==scope46()||(current&&activeWebPlayer!==current)||(!current&&(!$('detail').open||currentDetail?.cloudId!==queue.target.cloudId)))return;const source=queue.sources[queue.index++];try{const data=await resolve46(source);if(queue.run!==sourceRun46||queue.scope!==scope46()||(current&&activeWebPlayer!==current)||(!current&&(!$('detail').open||currentDetail?.cloudId!==queue.target.cloudId)))return;const target={...queue.target,sourceFilename:data.filename||source.filename||''};if(isAppleMobile()&&!current){launchVlcFromSource46(data.url);return;}openBrowserPlayer(data.url,target.title,target.backdrop||target.poster,target);activeWebPlayer.auto46=queue;activeWebPlayer.download46=data.url;return;}catch{}}
 if(queue.scope===scope46()&&queue.run===sourceRun46&&(!current||activeWebPlayer===current)){toast(words46('Los primeros cinco enlaces no iniciaron. Elige otro enlace.','The first five sources could not start. Choose another source.'));if(current)current.auto46=null;await manualSources46(queue.target);}
 }finally{queue.busy=false;}}
// External playback uses the same verified resolved source as BruniO playback.
// Browser applications cannot launch arbitrary desktop executables; on desktop
// the link can be pasted into VLC/MPV's Open Network Stream.
async function openExternalSource46(source,target,row,button,isCurrent){
 button.disabled=true;
 const previous=row.querySelector('.external-player-actions');
 previous?.remove();
 try{
  const result=await resolve46(source);
  if(!isCurrent())return;
  if(typeof appendExternalPlayerActions!=='function')throw Error(words46('No se pudo abrir el selector de reproductores.','Could not open external player options.'));
  appendExternalPlayerActions(row,result.url);
  // On iOS, the selected source is already resolved: request VLC immediately.
  // Keep the explicit VLC link in the source row if Safari blocks app handoff
  // or VLC is not installed. No attempt is made before an actual user click.
  if(isAppleMobile()){
   launchVlcFromSource46(result.url);
  }
  const actions=row.querySelector('.external-player-actions');
  if(actions){
   actions.prepend(el('strong',words46('Reproducir en otro dispositivo o app','Play in another app or device')));
   actions.scrollIntoView({behavior:'smooth',block:'nearest'});
  }
 }catch(e){if(isCurrent())toast(e.message);}
 finally{button.disabled=false;}
}
// Keep source tickets in memory and resolve their URLs only when exporting.
const vlcQueues46 = new Map();
function vlcQueuePanel46(panel, target, isCurrent) {
 const key = scope46() + ':' + target.cloudId;
 if (!vlcQueues46.has(key)) vlcQueues46.set(key, new Map());
 const queue = vlcQueues46.get(key);
 const section = el('section',undefined,'season-downloads46');
 panel.append(section);
 let busy = false;
 function render() {
  section.replaceChildren(el('h3',words46('Cola de VLC','VLC queue') + ' (' + queue.size + ')'));
  for (const [episodeKey, entry] of queue) {
   const row = el('div',undefined,'source-row46');
   const remove = el('button',words46('Quitar','Remove'),'quiet');
   remove.type = 'button';
   remove.disabled = busy;
   remove.onclick = () => { queue.delete(episodeKey); render(); };
   row.append(el('span',entry.label),remove);
   section.append(row);
  }
  if (!queue.size) return;
  const label = el('p',words46(
   'En iPhone o iPad, guarda la lista en Archivos → En mi iPhone/iPad → VLC. Ábrela desde Listas de reproducción en VLC.',
   'On iPhone or iPad, save the playlist in Files → On My iPhone/iPad → VLC. Open it from Playlists in VLC.'));
  const prepare = el('button',words46('Preparar lista para VLC','Prepare VLC playlist'),'primary');
  prepare.type = 'button';
  prepare.disabled = busy;
  prepare.onclick = async () => {
   busy = true;
   render();
   try {
    const lines = ['#EXTM3U'];
    for (const entry of queue.values()) {
     let result;
     try { result = await resolve46(entry.source); }
     catch { throw Error(words46('Vuelve a elegir la fuente para ','Choose the source again for ') + entry.label); }
     if (!isCurrent()) return;
     vlcStreamLink(result.url);
     lines.push('#EXTINF:-1,' + entry.label.replace(/[\r\n]/g,' '), new URL(result.url).href);
    }
    const file = new File([lines.join('\n') + '\n'],'BruniO-episodios.m3u',{type:'audio/x-mpegurl'});
    busy = false;
    render();
    const url = URL.createObjectURL(file);
    const download = el('a',words46('Descargar lista .m3u','Download .m3u playlist'),'quiet');
    download.href = url;
    download.download = file.name;
    section.append(download);
    setTimeout(() => URL.revokeObjectURL(url),300000);
    if (navigator.canShare?.({files:[file]})) {
     const share = el('button',words46('Compartir lista','Share playlist'),'quiet');
     share.type = 'button';
     share.onclick = () => navigator.share({files:[file]}).catch(error => {
      if (error.name !== 'AbortError') toast(words46('Usa Descargar lista.','Use Download playlist.'));
     });
     section.append(share);
    }
   } catch (error) {
    if (isCurrent()) toast(error.message);
   } finally {
    if (busy) { busy = false; if (isCurrent()) render(); }
   }
  };
  section.append(label,prepare);
 }
 render();
 return source => {
  if (busy || !isCurrent()) return;
  const label = target.title + ' · T' + target.season + ' E' + target.episode;
  queue.set(target.season + ':' + target.episode,{label,source});
  render();
  toast(words46('Episodio en la cola de VLC','Episode added to the VLC queue'));
 };
}
async function manualSources46(item){++sourceRun46;if(activeWebPlayer)activeWebPlayer.auto46=null;const run=sourceRun46,scope=scope46(),target=target46(item);let panel=$('downloadPanel');panel?.remove();panel=el('section',undefined,'download-panel source-panel46');panel.id='downloadPanel';const heading=el('div',undefined,'sources-heading46'),status=el('p',t('Cargando…'),'source-note46');heading.append(el('h3',words46('Elige un enlace','Choose a source')));panel.append(heading,status);$('detailBody').append(panel);
 const options=el('div',undefined,'source-options46');const cap=el('input');cap.type='number';cap.required=true;cap.min='0';cap.max='1000';cap.step='any';cap.value=downloadMaxGb;const label=el('label',words46('Límite por archivo (GB)','File size limit (GB)'));label.append(cap);const apply=el('button',words46('Aplicar','Apply'),'quiet');apply.onclick=()=>{if(!cap.reportValidity())return;downloadMaxGb=Number(cap.value);try{localStorage.setItem('brunio-download-max-gb',String(downloadMaxGb));}catch{}manualSources46(item);};options.append(label,apply,el('small',words46('0 = sin límite. Se permiten enlaces sin tamaño informado.','0 = unlimited. Sources without a reported size are allowed.')));panel.append(options);
 if(item.type==='series'){const season=el('button',words46('↓ Descargar temporada','↓ Download season'),'quiet');season.onclick=()=>seasonDownloads46(target,panel,season);heading.append(season);}
 const valid=()=>run===sourceRun46&&scope===scope46()&&$('detail').open&&currentDetail?.cloudId===item.cloudId;
 const enqueue = item.type==='series' ? vlcQueuePanel46(panel,target,valid) : null;
 try{const sources=await sources46(target);if(!valid())return;status.textContent=sources.length?words46('Elige una fuente para reproducir en BruniO, abrir en otra app o descargar.','Choose a source to play in BruniO, open in another app, or download.'):words46('No hay enlaces disponibles.','No sources available.');for(const source of sources){const row=el('article',undefined,'source-row46'),meta=el('div');const languageBadge=sourceLanguageBadge46(source);
 const headline=el('strong',source.provider||source.name);
 if(languageBadge){
  const badge=el('span',languageBadge.flag+' '+languageBadge.name,'source-language-badge');
  badge.title=words46('Idioma indicado por el proveedor; audio no verificado','Language advertised by source; audio not verified');
  headline.append(' ',badge);
 }
 meta.append(headline,el('span',[source.name,source.size>0?(source.size/1e9).toFixed(1)+' GB':''].filter(Boolean).join(' · ')));const actions=el('div',undefined,'source-actions46');for(const download of [false,true]){const b=el('button',download?words46('Descargar','Download'):words46('▶ Reproducir','▶ Play'),download?'quiet':'primary');b.onclick=async()=>{b.disabled=true;const clearLoading=download?()=>{}:loading48($('detail'));try{const result=await resolve46(source);if(!valid())return;if(download){b.replaceWith(downloadLink46(result.url,result.filename));showAppleDownloadHelp46(row);}else if(isAppleMobile()){launchVlcFromSource46(result.url);}else openBrowserPlayer(result.url,target.title,target.backdrop||target.poster,{...target,sourceFilename:result.filename||source.filename});}catch(e){if(valid())toast(e.message);}finally{clearLoading();b.disabled=false;}};actions.append(b);}
 const external=el('button',words46('↗ Reproductor externo','↗ External player'),'quiet');
 external.type='button';
 external.onclick=()=>openExternalSource46(source,target,row,external,valid);
 actions.append(external);
 if(enqueue) {
  const add = el('button',words46('+ Cola VLC','+ VLC queue'),'quiet');
  add.type = 'button';
  add.onclick = () => enqueue(source);
  actions.append(add);
 }
 row.append(meta,actions);panel.append(row);}panel.scrollIntoView({behavior:'smooth',block:'start'});}
 catch(e){if(valid())status.textContent=e.message;}}
async function seasonDownloads46(target,panel,button){const scope=scope46(),run=sourceRun46,valid=()=>scope===scope46()&&run===sourceRun46&&panel.isConnected&&$('detail').open;button.disabled=true;const list=el('div',undefined,'season-downloads46');panel.append(list);try{let episodes=[];for(let page=1;page<=40;page++){const result=await catalog({action:'episodes',cloud:target.cloudId,season:target.season,page});if(!valid())return;episodes.push(...(result.episodes||[]).filter(e=>e.date&&e.date<=todayLocal()));if(!result.hasMore)break;}for(const episode of episodes){if(!valid())return;const number=Number(episode.episode),row=el('div',undefined,'source-row46');row.append(el('span','E'+number+' · '+(episode.name||episode.title||'')));const state=el('span',t('Cargando…'));row.append(state);list.append(row);try{const next={...target,episode:number},sources=await sources46(next);if(!sources.length)throw Error(words46('Sin enlace','No source'));const data=await resolve46(sources[0]);if(!valid())return;state.replaceWith(downloadLink46(data.url,data.filename));showAppleDownloadHelp46(row);}catch(e){if(valid())state.textContent=e.message;}}}catch(e){if(valid())toast(e.message);}finally{button.disabled=false;}}
// Only explicit entry/refresh reads social state; no heartbeat or polling.
let socialIdentity46=null,socialPending46=null;
async function social46(path,body={}){const scope=scope46(),profile=selected(),headers={'x-brunio-profile':profile};if(socialIdentity46?.scope!==scope){if(socialPending46?.scope!==scope){const promise=api('/rest/v1/rpc/brunio_rp1_ensure','POST',{p_profile:profile},true,headers);socialPending46={scope,promise};promise.catch(()=>{if(socialPending46?.promise===promise)socialPending46=null;});}const identity=await socialPending46.promise;if(scope!==scope46())throw Error('Profile changed');socialIdentity46={scope,actor:identity.actor};}const data=await api('/rest/v1/'+path,'POST',body,true,headers);if(scope!==scope46())throw Error('Profile changed');return data;}

loadFriends=async function(){const ticket=++generation,scope=scope46();$('status').textContent=t('Cargando amigos…');$('more').hidden=true;try{const [activity,recs]=await Promise.all([social46('rpc/rp1_miflix_friend_activity_v30'),social46('rpc/rp1_miflix_friend_recommendations')]);if(ticket!==generation||scope!==scope46()||view!=='friends')return;const cards=(activity||[]).map(a=>{const c=el('button',undefined,'friend friend46');c.append(el('div',(a.nickname||'?').slice(0,1),'avatar'),el('h3',a.nickname||t('Usuario')),el('p',a.online?t('● En línea'):t('Desconectado')),el('p',a.title?t('Viendo ')+a.title:t('Sin actividad para mostrar')));c.onclick=()=>friendDetail46(a);return c;});$('friendsList').replaceChildren(...(cards.length?cards:[el('p',t('Todavía no tienes amigos agregados. Puedes agregarlos desde BruniO TV.'))]));$('recommendations').replaceChildren(...(recs||[]).filter(x=>/^tmdb:(movie|series):\d+$/.test(x.cloud_id)).map(x=>{const [,type,id]=x.cloud_id.split(':');return card({cloudId:x.cloud_id,type,id:Number(id),title:x.title,poster:x.poster,overview:t('Recomendado por ')+x.nickname});}));const relations=await api('/rest/v1/rp1_miflix_friendships?select=sender_id,receiver_id,status','GET',undefined,true,{'x-brunio-profile':selected()});if(ticket!==generation||scope!==scope46()||view!=='friends')return;$('requests').replaceChildren(...relations.filter(x=>x.status==='pending').map(x=>el('p',x.receiver_id===socialIdentity46.actor?words46('Solicitud recibida','Incoming request'):words46('Solicitud enviada','Request sent'))));$('status').textContent=words46('Actualizado. Usa Actualizar para ver cambios.','Updated. Use Refresh to see changes.');}catch(e){if(ticket===generation)$('status').textContent=e.message;}};
$('friendsRefresh').onclick=loadFriends;
async function friendDetail46(friend){if(!/^tmdb:(movie|series):\d+$/.test(friend.cloud_id||'')){toast(words46('Este amigo no tiene una película o serie disponible.','No movie or series is available for this friend.'));return;}const scope=scope46();try{const result=await catalog({action:'details',cloud:friend.cloud_id});if(scope!==scope46()||view!=='friends'||!result.item)return;await openDetail(result.item);$('castSeason').value=String(friend.season||1);$('castEpisode').value=String(friend.episode||1);$('detailBody').querySelector('.web-content-sections')?.remove();const actions=$('detailBody').querySelector('.detail-actions');actions.replaceChildren();for(const [label,action] of [[words46('▶ Ver','▶ Watch'),()=>autoPlay46(result.item)],[words46('Ver detalles','View details'),()=>openDetail(result.item)],[words46('Recomendaciones','Recommendations'),async()=>{await openDetail(result.item);$('detailBody').querySelector('.web-related-grid')?.scrollIntoView({behavior:'smooth'});} ]]){const b=el('button',label,'quiet');b.onclick=action;actions.append(b);}}catch(e){toast(e.message);}}
let presenceQueue46=Promise.resolve(),presenceSeq46=Date.now();
const presenceDevice46='web-'+(crypto.randomUUID?.()||Math.random().toString(36).slice(2));
function presence46(current,active){const scope=current.owner+':'+current.profile;if(scope!==scope46()||!current.target?.cloudId)return;const body={active,title:active?current.target.title:'',media:active?current.target.cloudId:'',s:current.target.season||0,e:current.target.episode||0,room:null,device:presenceDevice46,seq:++presenceSeq46,expiry:new Date(Date.now()+(active?4*3600000:0)).toISOString()};presenceQueue46=presenceQueue46.catch(()=>{}).then(()=>{if(scope===scope46())return social46('rpc/rp1_brunio_presence_event',body);}).catch(()=>{});}
const closePlayer46=closeBrowserPlayer;
closeBrowserPlayer=function(){const current=activeWebPlayer;if(current?.presence46)presence46(current,false);return closePlayer46();};
window.addEventListener('message',event=>{const current=activeWebPlayer,data=event.data;if(!current||event.origin!==location.origin||event.source!==current.frame.contentWindow||data?.channel!==current.channel||scope46()!==current.owner+':'+current.profile)return;if(data.brunio==='player-started46'){current.auto46=null;if(!current.presence46){current.presence46=true;presence46(current,true);}}if(data.brunio==='player-ended46'&&current.presence46){current.presence46=false;presence46(current,false);}if(data.brunio==='player-failed46'&&current.auto46)advance46(current.auto46,current);if(data.brunio==='player-manual46'){++sourceRun46;current.auto46=null;}});
