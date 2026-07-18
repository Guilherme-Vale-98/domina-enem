create extension if not exists unaccent;

create text search configuration portuguese_unaccent (copy = portuguese);
alter text search configuration portuguese_unaccent
  alter mapping for hword, hword_part, word
  with unaccent, portuguese_stem;

alter table question add column search_vector tsvector
  generated always as (
    to_tsvector('portuguese_unaccent',
      coalesce(title, '') || ' ' || coalesce(context, '') || ' ' || coalesce(alternatives_introduction, ''))
  ) stored;

create index idx_question_search on question using gin (search_vector);
