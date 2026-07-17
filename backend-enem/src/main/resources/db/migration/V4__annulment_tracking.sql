alter table question add column annulled boolean not null default false;
alter table question add column annulment_reason text;
alter table question alter column correct_alternative drop not null;

alter table question add constraint ck_question_annulment_reason
  check (annulment_reason is null or annulled);

create index idx_question_answerable on question(year)
  where correct_alternative is not null;
