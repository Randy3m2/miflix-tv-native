begin;
insert into auth.users (id) values ('ad390000-0000-4455-bbbb-123400000001'),('ad390000-0000-4455-bbbb-123400000002');
set local role authenticated;
select set_config('request.jwt.claims','{"sub":"ad390000-0000-4455-bbbb-123400000001","role":"authenticated"}',true);
insert into public.bruni_categories(id,name,icon,color,type) values ('e1000000-0000-4455-bbbb-123400000100','Prueba','Coffee','#6748EC','out');
insert into public.bruni_entries(date,cur,type,value,note,method,custom_cat) values ('2026-12-01','DOP','out',3199,'Prueba','Efectivo','e1000000-0000-4455-bbbb-123400000100');
insert into public.bruni_entries(date,cur,type,value,note,method,base_cat) values ('2026-12-02','USD','in',29000,'Prueba','Transferencia','pay');
insert into public.bruni_bills(id,note,cur,value,base_cat,starts,method) values ('1daa0000-0000-4455-bbbb-123400000008','Prueba mensual','DOP',2200,'bill','2026-11-30','Efectivo');
update public.bruni_entries set bill_id='1daa0000-0000-4455-bbbb-123400000008' where type='out';
do $$ begin
 if jsonb_array_length(public.bruni_read()->'bills') <> 1 then raise exception 'bill read failed'; end if;
 begin
 insert into public.bruni_entries(date,cur,type,value,note,method,base_cat,bill_id) values ('2026-12-28','DOP','out',2200,'Pago repetido','Efectivo','bill','1daa0000-0000-4455-bbbb-123400000008');
 raise exception 'duplicate payment allowed';
 exception when unique_violation then null; end;
 insert into public.bruni_entries(date,cur,type,value,note,method,base_cat,bill_id) values ('2027-01-28','DOP','out',2200,'Enero','Efectivo','bill','1daa0000-0000-4455-bbbb-123400000008');
 delete from public.bruni_entries where date='2027-01-28'; if not found then raise exception 'undo failed';end if;
 if jsonb_array_length(public.bruni_read()->'entries') <> 2 then raise exception 'read failed'; end if;
 update public.bruni_entries set value=3299 where cur='DOP';
 if not found then raise exception 'write failed'; end if;
end $$;
select set_config('request.jwt.claims','{"sub":"ad390000-0000-4455-bbbb-123400000002","role":"authenticated"}',true);
do $$ begin
 if jsonb_array_length(public.bruni_read()->'entries') <> 0 or exists(select from public.bruni_categories) or exists(select from public.bruni_bills) then raise exception 'cross read'; end if;
 update public.bruni_entries set note='other'; if found then raise exception 'cross update'; end if;
 delete from public.bruni_entries; if found then raise exception 'cross delete'; end if;
 begin
  insert into public.bruni_categories(owner_id,name,icon,color,type) values('ad390000-0000-4455-bbbb-123400000001','X','Coffee','#6748EC','out');
  raise exception 'cross add';
 exception when insufficient_privilege then null; end;
end $$;
select true as isolation_and_bills_ok,has_table_privilege('anon','public.bruni_entries','select') as anonymous_read,has_function_privilege('anon','public.bruni_read()','execute') as anonymous_rpc;
rollback;


