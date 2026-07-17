alter table discipline rename to area;
alter table question rename column discipline_id to area_id;
alter index idx_question_discipline rename to idx_question_area;

create index idx_alternative_question on alternative (question_id);
create index idx_question_file_question on question_file (question_id);
