-- Tables for the LOCAL development database (generated from the JPA entities).
-- Runs automatically the first time the Docker Postgres container starts.

create table public.bid (bidid integer not null, bid_date timestamp(6), status varchar(255), paperid integer, reviewerid integer, primary key (bidid));
create table public.blacklist_paper (paperid integer not null, reviewerid integer not null, primary key (paperid, reviewerid));
create table public.file (fileid integer not null, file_data_id varchar(255), file_type varchar(255), primary key (fileid));
create table public.paper (paperid integer not null, reviewed_time integer, status varchar(255), file_info_id integer, paper_info_id integer, primary key (paperid));
create table public.paper_info (paperid integer not null, description varchar(255), filename varchar(255), title varchar(255), upload timestamp(6), authorid integer, primary key (paperid));
create table public.review (reviewid integer not null, comment varchar(255), rate integer, review_date timestamp(6), bidid integer, primary key (reviewid));
create table public.reviewer (reviewerid integer not null, is_active integer, user_id integer, primary key (reviewerid));
create table public.roles (roles varchar(255) not null, description varchar(255), primary key (roles));
create table public."user" (id integer not null, active integer, password varchar(255), username varchar(255), roles varchar(255), user_id integer, primary key (id));
create table public.user_details (id integer not null, email varchar(255), first_name varchar(255), height integer not null, last_name varchar(255), weight integer not null, primary key (id));
create sequence bid_id_seq start with 1 increment by 1;
create sequence file_id_seq start with 1 increment by 1;
create sequence paper_id_seq start with 1 increment by 1;
create sequence paper_info_id_seq start with 1 increment by 1;
create sequence review_id_seq start with 1 increment by 1;
create sequence user_details_id_seq start with 1 increment by 1;
create sequence user_id_seq start with 1 increment by 1;
alter table public.bid add constraint FKl4sdx1d3jiys6ejx1twfabdxh foreign key (paperid) references public.paper on delete cascade;
alter table public.bid add constraint FK8tavrteqwop1g85u9l1um6uj foreign key (reviewerid) references public.reviewer;
alter table public.blacklist_paper add constraint FK2m8jo9qbyxst2g4b2qpmvpd9s foreign key (paperid) references public.paper on delete cascade;
alter table public.blacklist_paper add constraint FKfk06wrg9he7iwis4bc6768ibs foreign key (reviewerid) references public.reviewer;
alter table public.paper add constraint FKcded5bq4e2qnuyv8yxc8pin43 foreign key (file_info_id) references public.file;
alter table public.paper add constraint FKpwraar1avbginfgntp1nal5j7 foreign key (paper_info_id) references public.paper_info;
alter table public.paper_info add constraint FK5el0gvo6t7ypktrs9nvwux1vt foreign key (authorid) references public.user_details;
alter table public.review add constraint FKj3wtvp2snyvr2n9fcqi2kiu7f foreign key (bidid) references public.bid on delete cascade;
alter table public.reviewer add constraint FK9vstxwvkj6lm7eqduk9poj21g foreign key (user_id) references public.user_details;
alter table public."user" add constraint FK80arpbfw0s3pak04c050u0si1 foreign key (roles) references public.roles;
alter table public."user" add constraint FKm72cxruyhx8tc8ng4swho0i0h foreign key (user_id) references public.user_details;
