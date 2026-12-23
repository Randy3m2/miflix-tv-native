import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';

const web = path => readFileSync(new URL('../../web/' + path, import.meta.url), 'utf8');
const noop = () => {};
const hooks = {load:noop, render:noop, setView:noop, document:{querySelector:()=>null},
  $:()=>({addEventListener:noop}),session:null};
runInNewContext(web('home39.js'), hooks);
const select = (rows, resume=[]) => structuredClone(hooks.homeSelection39(rows,resume));
const title = (id,type='movie') => ({cloudId:'tmdb:'+type+':'+id,title:'Title '+id,type});
const row = (id,items,homePage=0) => ({id,items,homePage});
const ids = view => [view.hero,...view.shelves.flatMap(r=>r.items)].filter(Boolean).map(i=>i.cloudId);

test('four overlapping rails share the whole pool, without consuming the raw feed',()=>{
  const pool = Array.from({length:17},(_,i)=>title(i+1));
  const shelves = ['popular','new','action','scifi'].map(key=>row(key,[pool[0],...pool]));
  const original = structuredClone(shelves);
  const view = select(shelves);
  assert.equal(view.hero.cloudId,pool[0].cloudId);
  assert.deepEqual(view.shelves.map(r=>r.items.length),[4,4,4,4]);
  assert.equal(ids(view).length,17);
  assert.equal(new Set(ids(view)).size,17);
  assert.deepEqual(shelves,original);
  assert.deepEqual(select(shelves),view);
});

test('visible resume items win, number gaps retain real weekly ranks and series stay distinct',()=>{
  const movie = title(1), series = title(1,'series');
  const ranked = {...row('weekly',[movie, title(2),{...title(3),weeklyRank:7}]),ranked:true};
  const shelves = [row('popular',[movie,title(2),series,title(9)]),ranked,row('empty',[movie])];
  const view = select(shelves,[movie]);
  assert.equal(view.hero.cloudId,series.cloudId);
  assert.deepEqual(view.shelves.map(r=>r.id),['popular','weekly']);
  assert.deepEqual(view.shelves[1].items.map(i=>i.weeklyRank),[2,7]);
  assert.ok(!ids(view).includes(movie.cloudId));
  assert.equal(ids(select(shelves)).filter(id=>id===movie.cloudId).length,1);
  assert.deepEqual(select([row('only',[movie])],[movie]),{hero:null,shelves:[]});
});

test('appending another page never reallocates earlier titles, even to a later ranked feed',()=>{
  const initial = [row('movies',[title(1),title(2),title(3)]),row('action',[title(2),title(4)])];
  const before = select(initial);
  const next = select([...initial,row('comedy',[title(1),title(5),title(6)],2),
    {...row('weekly',[title(2),title(3),title(6)],2),ranked:true}]);
  assert.deepEqual(next.hero,before.hero);
  assert.deepEqual(next.shelves.slice(0,2),before.shelves);
  assert.equal(new Set(ids(next)).size,6);
  assert.equal(ids(next).length,6);
});

test('cached shell matches the versions requested by the page',()=>{
  const worker=web('sw.js');
  for(const [,asset] of web('index.html').matchAll(/(?:src|href)="([\w.-]+\?v=\d+)"/g)){
    assert.ok(worker.includes("'"+asset+"'"),asset);
  }
});
