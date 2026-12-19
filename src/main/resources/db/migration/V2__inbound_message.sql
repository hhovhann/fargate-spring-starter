create table inbound_message (
  id          bigint auto_increment primary key,
  format      varchar(10)  not null,            -- JSON or XML
  body        mediumtext   not null,
  forwarded   boolean      not null default false,
  received_at timestamp(6) not null default current_timestamp(6)
);
