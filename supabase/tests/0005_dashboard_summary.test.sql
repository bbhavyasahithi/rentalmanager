-- M5 dashboard aggregates, property scope, reversals and landlord isolation.
-- Keep the fixture aligned with the tenancy end-date schema.
begin;
select plan(41);

insert into auth.users (id,aud,role,email,encrypted_password,email_confirmed_at,created_at,updated_at) values
('75555555-5555-4555-8555-555555555555','authenticated','authenticated','m5-a@example.test','',now(),now(),now()),
('76666666-6666-4666-8666-666666666666','authenticated','authenticated','m5-b@example.test','',now(),now(),now());

insert into public.properties (id,landlord_id,name,full_address,city,state,pin_code) values
('85555555-5555-4555-8555-555555555555','75555555-5555-4555-8555-555555555555','M5 A','5 Example Road','Hyderabad','Telangana','500005'),
('86666666-6666-4666-8666-666666666666','76666666-6666-4666-8666-666666666666','M5 B','6 Example Road','Hyderabad','Telangana','500006');
insert into public.properties (id,landlord_id,name,full_address,city,state,pin_code) values
('85555555-5555-4555-8555-555555555556','75555555-5555-4555-8555-555555555555','M5 A2','7 Example Road','Hyderabad','Telangana','500007');
insert into public.rooms (id,property_id,landlord_id,room_number) values
('95555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555555','75555555-5555-4555-8555-555555555555','501'),
('95555555-5555-4555-8555-555555555556','85555555-5555-4555-8555-555555555555','75555555-5555-4555-8555-555555555555','502'),
('96666666-6666-4666-8666-666666666666','86666666-6666-4666-8666-666666666666','76666666-6666-4666-8666-666666666666','601');
insert into public.rooms (id,property_id,landlord_id,room_number) values
('95555555-5555-4555-8555-555555555557','85555555-5555-4555-8555-555555555556','75555555-5555-4555-8555-555555555555','503');
insert into public.tenants (id,landlord_id,full_name,phone) values
('a5555555-5555-4555-8555-555555555555','75555555-5555-4555-8555-555555555555','M5 Tenant','9876543215');
insert into public.tenancies (id,landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values
('b5555555-5555-4555-8555-555555555555','75555555-5555-4555-8555-555555555555','a5555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555555','95555555-5555-4555-8555-555555555555',current_date - 1,12000);
insert into public.tenancies (id,landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent,end_date) values
('b5555555-5555-4555-8555-555555555556','75555555-5555-4555-8555-555555555555','a5555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555555','95555555-5555-4555-8555-555555555556',current_date - 2,6000,current_date - 1);

insert into public.property_expenses(landlord_id,property_id,category,description,amount,expense_date) values
('75555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555555','maintenance','M5 lift repair',500,current_date),
('75555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555556','utilities','M5 utility bill',750,current_date);

-- Historical tenancy in room 501 must not make the room count twice.
insert into public.tenancies (id,landlord_id,tenant_id,property_id,room_id,start_date,end_date,monthly_rent) values
('b5555555-5555-4555-8555-555555555557','75555555-5555-4555-8555-555555555555','a5555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555555','95555555-5555-4555-8555-555555555555',current_date - 10,current_date - 2,11000);
insert into public.tenancies (id,landlord_id,tenant_id,property_id,room_id,start_date,monthly_rent) values
('b5555555-5555-4555-8555-555555555558','75555555-5555-4555-8555-555555555555','a5555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555556','95555555-5555-4555-8555-555555555557',current_date - 1,5000);

insert into public.rent_records (id,landlord_id,tenancy_id,billing_month,period_start,period_end,rent_due,due_date) values
('c5555555-5555-4555-8555-555555555555','75555555-5555-4555-8555-555555555555','b5555555-5555-4555-8555-555555555555',date_trunc('month',current_date)::date,date_trunc('month',current_date)::date,(date_trunc('month',current_date) + interval '1 month - 1 day')::date,12000,current_date - 1);
insert into public.rent_records (id,landlord_id,tenancy_id,billing_month,period_start,period_end,rent_due,due_date) values
('c5555555-5555-4555-8555-555555555556','75555555-5555-4555-8555-555555555555','b5555555-5555-4555-8555-555555555556',date_trunc('month',current_date)::date,date_trunc('month',current_date)::date,(date_trunc('month',current_date) + interval '1 month - 1 day')::date,6000,current_date - 2);
insert into public.rent_records (id,landlord_id,tenancy_id,billing_month,period_start,period_end,rent_due,due_date) values
('c5555555-5555-4555-8555-555555555557','75555555-5555-4555-8555-555555555555','b5555555-5555-4555-8555-555555555558',date_trunc('month',current_date)::date,date_trunc('month',current_date)::date,(date_trunc('month',current_date) + interval '1 month - 1 day')::date,5000,current_date + 1);

set local role authenticated;
set local request.jwt.claim.sub = '75555555-5555-4555-8555-555555555555';

select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'propertyCount')::integer,2,'dashboard counts only landlord A properties');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'roomCount')::integer,3,'dashboard counts each scoped room once even when a room has historical and current tenancies');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'occupiedRooms')::integer,2,'only rooms with a tenancy active today are occupied');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'vacantRooms')::integer,1,'room whose tenancy ended yesterday is vacant today');

select lives_ok($$select public.record_rent_payment('c5555555-5555-4555-8555-555555555555',3000,current_date,'d5555555-5555-4555-8555-555555555555',null,null)$$,'first partial payment is accepted');
select lives_ok($$select public.record_rent_payment('c5555555-5555-4555-8555-555555555555',2000,current_date,'d5555555-5555-4555-8555-555555555556',null,null)$$,'second partial payment is accepted');
select lives_ok($$select public.reverse_rent_payment((select id from public.payments where idempotency_key='d5555555-5555-4555-8555-555555555555'),'Duplicate entry')$$,'reversal is recorded');

select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'expected')::numeric,23000::numeric,'expected rent is based on selected billing month');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'collected')::numeric,2000::numeric,'reversed payment is excluded from collected total');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'outstanding')::numeric,21000::numeric,'outstanding is derived after reversal');
select is(jsonb_array_length(public.get_dashboard_summary(date_trunc('month',current_date)::date)->'outstandingItems'),3,'same tenant has separate outstanding rows for separate tenancy periods');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date,'85555555-5555-4555-8555-555555555555')->>'propertyCount')::integer,1,'owned property filter is accepted');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date,'85555555-5555-4555-8555-555555555555')->>'expected')::numeric,18000::numeric,'property filter scopes rent totals');
select is(jsonb_array_length(public.get_dashboard_summary(date_trunc('month',current_date)::date,'85555555-5555-4555-8555-555555555555')->'outstandingItems'),2,'property filter excludes outstanding items from another owned property');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date,'85555555-5555-4555-8555-555555555555')->>'occupiedRooms')::integer,1,'property filter scopes occupied room count');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date,'85555555-5555-4555-8555-555555555555')->>'vacantRooms')::integer,1,'property filter scopes vacant room count');
select is(public.get_dashboard_summary(date_trunc('month',current_date)::date)->'outstandingItems'->0->>'tenantName','M5 Tenant','outstanding row includes tenant identity for drill-down');
select is(public.get_dashboard_summary(date_trunc('month',current_date)::date)->'outstandingItems'->0->>'roomNumber','502','older due date is ordered before later due date');
select is(public.get_dashboard_summary(date_trunc('month',current_date)::date)->'outstandingItems'->1->>'roomNumber','501','same tenant and month retain a separate second tenancy row');
select is(public.get_dashboard_summary(date_trunc('month',current_date)::date)->'outstandingItems'->0->>'status','Overdue','unpaid outstanding tenancy is marked overdue');
select is(public.get_dashboard_summary(date_trunc('month',current_date)::date)->'outstandingItems'->1->>'status','Partially paid · Overdue','past-due partially paid balance is marked partially paid and overdue');
select lives_ok($$select public.record_rent_payment('c5555555-5555-4555-8555-555555555555',10000,current_date,'d5555555-5555-4555-8555-555555555557',null,null)$$,'remaining balance payment completes the rent record');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'collected')::numeric,12000::numeric,'fully paid record contributes all valid payments to collected');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'outstanding')::numeric,11000::numeric,'only unpaid tenancies remain outstanding after first is paid');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'totalExpenses')::numeric,1250::numeric,'dashboard sums expenses for the selected billing month');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'netIncome')::numeric,10750::numeric,'net income is collected rent minus monthly expenses');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date,'85555555-5555-4555-8555-555555555555')->>'totalExpenses')::numeric,500::numeric,'property filter scopes expense totals');
select is(jsonb_array_length(public.get_dashboard_summary(date_trunc('month',current_date)::date)->'expensesByProperty'),2,'dashboard returns property-wise expense totals');
select is(jsonb_array_length(public.get_dashboard_summary(date_trunc('month',current_date)::date)->'outstandingItems'),2,'fully paid record is excluded while unpaid tenancies remain');
select throws_ok($$select public.get_dashboard_summary(date_trunc('month',current_date)::date + 1)$$, '22023', null, 'billing month must be the first day');
select is((public.get_dashboard_summary((date_trunc('month',current_date) + interval '1 month')::date)->>'expected')::numeric,0::numeric,'empty billing month has zero expected rent');
select is((public.get_dashboard_summary((date_trunc('month',current_date) + interval '1 month')::date)->>'collected')::numeric,0::numeric,'empty billing month has zero collected rent');
select is((public.get_dashboard_summary((date_trunc('month',current_date) + interval '1 month')::date)->>'outstanding')::numeric,0::numeric,'empty billing month has zero outstanding rent');
select is(jsonb_array_length(public.get_dashboard_summary((date_trunc('month',current_date) + interval '1 month')::date)->'outstandingItems'),0,'empty billing month has no outstanding items');

-- Aggregate totals can exceed the maximum value of an individual numeric(12,2) source row.
insert into public.property_expenses(landlord_id,property_id,category,description,amount,expense_date) values
('75555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555555','maintenance','Large aggregate capacity A',6000000000.00,current_date),
('75555555-5555-4555-8555-555555555555','85555555-5555-4555-8555-555555555556','maintenance','Large aggregate capacity B',6000000000.00,current_date);
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'totalExpenses')::numeric,12000001250.00::numeric,'dashboard expense aggregate exceeds a single source-row numeric(12,2) capacity without overflow');

reset role;
set local role anon;
select throws_ok($$select public.get_dashboard_summary(date_trunc('month',current_date)::date)$$, '42501', null, 'anonymous users cannot execute dashboard summary');
reset role;
set local role authenticated;

select throws_ok($$select public.get_dashboard_summary(date_trunc('month',current_date)::date,'86666666-6666-4666-8666-666666666666')$$, 'P0002', null, 'another landlord property filter is rejected');

set local request.jwt.claim.sub = '76666666-6666-4666-8666-666666666666';
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'propertyCount')::integer,1,'landlord B sees only own dashboard scope');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'roomCount')::integer,1,'landlord B room count is scoped to own property');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'vacantRooms')::integer,1,'landlord B empty room is vacant');
select is((public.get_dashboard_summary(date_trunc('month',current_date)::date)->>'expected')::numeric,0::numeric,'landlord B does not see landlord A rent totals');

select * from finish();
rollback;
