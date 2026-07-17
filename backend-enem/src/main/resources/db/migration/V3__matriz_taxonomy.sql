create table competencia (
  id          bigint   generated always as identity primary key,
  area_id     bigint   not null references area(id),
  number      smallint not null,
  description text     not null,
  constraint uq_competencia_area_number unique (area_id, number),
  constraint uq_competencia_id_area     unique (id, area_id)
);

create table habilidade (
  id             bigint   generated always as identity primary key,
  area_id        bigint   not null,
  competencia_id bigint   not null,
  number         smallint not null,
  description    text     not null,
  constraint fk_habilidade_competencia
    foreign key (competencia_id, area_id) references competencia (id, area_id),
  constraint uq_habilidade_area_number unique (area_id, number)
);

alter table question add column habilidade_id bigint references habilidade(id);

create index idx_question_habilidade on question (habilidade_id);
create index idx_competencia_area on competencia (area_id);
create index idx_habilidade_area on habilidade (area_id);
