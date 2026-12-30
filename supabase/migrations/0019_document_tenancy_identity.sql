-- M19: ensure a document's tenant and property match its linked tenancy.
-- Keep the composite identity on the tenancy so document metadata cannot
-- combine unrelated tenant, property, and tenancy identifiers.
alter table public.tenancies
    add constraint tenancies_document_identity_unique
    unique (id, landlord_id, tenant_id, property_id);

alter table public.property_documents
    drop constraint property_documents_tenancy_owner_fk;

alter table public.property_documents
    add constraint property_documents_tenancy_identity_fk
    foreign key (tenancy_id, landlord_id, tenant_id, property_id)
    references public.tenancies (id, landlord_id, tenant_id, property_id)
    on update restrict on delete restrict;
