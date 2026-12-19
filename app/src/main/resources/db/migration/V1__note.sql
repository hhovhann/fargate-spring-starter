create table note (
  id         bigint auto_increment primary key,
  text       varchar(500) not null,
  created_at timestamp(6) not null default current_timestamp(6)
);
