// Isolated UI smoke test. Intercept every request and serve only checked-out web files.
const {chromium}=require('playwright-core'), fs=require('node:fs'), path=require('node:path');
const assert=require('node:assert/strict');
const web=path.resolve(__dirname,'../../web');
(async()=>{
 const browser=await chromium.launch({executablePath:process.env.CHROME_BIN||'/usr/bin/google-chrome',headless:true});
 try {
 for (const width of [392,1440]){
  const page=await browser.newPage({viewport:{width,height:920},serviceWorkers:'block'});
  const errors=[];page.on('pageerror',err=>{errors.push(err.message);console.log('error',err.message.slice(0,140))});
  await page.route('**/*',async route=>{
    const url=new URL(route.request().url());
    const file=path.join(web,url.pathname==='/'?'index.html':path.basename(url.pathname));
    if(url.host==='brunio.test'&&fs.existsSync(file)&&fs.statSync(file).isFile())return route.fulfill({path:file});
    return route.abort();
  });
  await page.goto('http://brunio.test/',{waitUntil:'load'});
  await page.evaluate(async ()=>{
    session={user:{id:'test'}};profiles=[{id:'test-profile',name:'Test'}];language='en';
    $('app').hidden=false;$('login').hidden=true;$('account').hidden=false;
    $('search').value='';$('year').value='';$('genre').value='';$('sort').value='popularity.desc';
    view='explore';filter='all';activeProvider='';recentProgress={};
    const title=(id,kind='movie')=>({cloudId:'tmdb:'+kind+':'+id,type:kind,
      title:kind==='series'?'Series '+id:({1:'Avengers: Doomsday',2:'Dune: Part Three',3:'Spider-Man: Brand New Day'}[id]||'Movie '+id),
      poster:'',backdrop:'',year:'2026',rating:8,genres:[1,2],date:'2026-01-01'});
    window.testData={title,resume:[],calls:[]};
    loadContinue44=async()=>activeProvider?[]:testData.resume.map(i=>({...title(i),resume44:{position:50,percent:50}}));
    requestHomeShelves41=async({offset,type})=>{
      testData.calls.push(offset);
      const titles=Array.from({length:17},(_,i)=>title(i+1));
      const shelves=offset?[{id:'page2',title:'More',items:[title(1),title(2),title(3),title(18),title(19)]}]:
        type==='series'?[{id:'series',title:'TV',items:[title(1,'series'),title(2,'series')]}]:
        ['Popular movies','New movies','Action','Sci-fi'].map(id=>({id,title:id,items:titles}));
      return {shelves,nextOffset:offset+4,hasMore:!offset};
    };
    await load(true);
  });
  const state=()=>page.evaluate(()=>{
    const hero=cinemaHero.hidden?null:cinemaHero.querySelector('h2')?.textContent;
    const cards=r=>Array.from(r.querySelectorAll('.card h3'),i=>i.textContent);
    const resume=continueShelf44.hidden?[]:cards(continueShelf44);
    const rows=Array.from(cinemaRails.querySelectorAll('.cinema-shelf'),r=>cards(r));
    const all=[hero,...resume,...rows.flat()].filter(Boolean);
    return {hero,rows,resume,n:all.length,unique:new Set(all).size,more:!$('more').hidden,status:$('status').textContent};
  });
  const check=async(n,description)=>{
    const view=await state();
    console.log(description,width,view.n,view.unique,view.rows.map(r=>r.length),view.resume.length,view.status.slice(0,70));
    assert.equal(view.n,n);assert.equal(view.unique,n);return view;
  };
  let first=await check(17,'initial');assert.equal(first.rows.length,4);assert.ok(first.more);
  await page.locator('#more').click({timeout:4000});
  let second=await check(19,'more');assert.deepEqual(second.rows.slice(0,4),first.rows);assert.ok(!second.more);
  await page.evaluate(async()=>{testData.resume=[1,3];continue44.items=await loadContinue44();render()});
  const withResume=await check(19,'resume');assert.deepEqual(withResume.resume,['Avengers: Doomsday','Spider-Man: Brand New Day']);
  await page.evaluate(async()=>{activeProvider='disney';await load(true)});
  let provider=await check(17,'provider');assert.equal(provider.resume.length,0);
  await page.evaluate(async()=>{filter='series';await load(true)});await check(2,'series');
  await page.evaluate(async()=>{activeProvider='';filter='all';testData.resume=[];await load(true)});await check(17,'return');
  await page.evaluate(()=>{
    $('sort').value='vote_average.desc';catalogConfig={genres:{movie:[{id:1,name:'Action'}]}};
    items=[1,1,2,3,4,5,6].map(n=>testData.title(n));render();
  });
  await check(6,'generic browse');
  assert.deepEqual(errors,[]);
  await page.close();
 }
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1})
