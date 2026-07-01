create table discipline (
  id    bigint generated always as identity primary key,
  value varchar(64)  not null unique,
  label varchar(255) not null
);

create table language (
  id    bigint generated always as identity primary key,
  value varchar(64)  not null unique,
  label varchar(255) not null
);

create table question (
  id                        bigint generated always as identity primary key,
  public_id                 uuid not null unique default gen_random_uuid(),
  year                      smallint not null,
  question_index            smallint not null,
  title                     varchar(255) not null,
  discipline_id             bigint references discipline(id),
  language_id               bigint references language(id),
  context                   text,
  alternatives_introduction text,
  correct_alternative       varchar(1) not null,
  created_at                timestamptz not null default now(),
  updated_at                timestamptz not null default now(),
  constraint uq_question_natural
    unique nulls not distinct (year, question_index, language_id)
);

create table alternative (
  id          bigint generated always as identity primary key,
  question_id bigint not null references question(id) on delete cascade,
  letter      varchar(1) not null,
  text        text,
  file        text,
  is_correct  boolean not null,
  constraint uq_alternative_letter unique (question_id, letter)
);

create table question_file (
  id          bigint generated always as identity primary key,
  question_id bigint not null references question(id) on delete cascade,
  url         text not null,
  position    smallint not null,
  constraint uq_question_file_position unique (question_id, position)
);

create index idx_question_year on question (year);
create index idx_question_discipline on question (discipline_id);
