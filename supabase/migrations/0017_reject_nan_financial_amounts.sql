-- F18-07: PostgreSQL numeric treats NaN as greater than ordinary numbers,
-- so existing positive-value checks alone do not reject it. Constrain every
-- persisted rent/payment amount against NaN at the database boundary.
alter table public.tenancies
  add constraint tenancies_monthly_rent_not_nan
  check (monthly_rent <> 'NaN'::numeric);

alter table public.rent_records
  add constraint rent_records_rent_due_not_nan
  check (rent_due <> 'NaN'::numeric);

alter table public.payments
  add constraint payments_amount_not_nan
  check (amount <> 'NaN'::numeric);
