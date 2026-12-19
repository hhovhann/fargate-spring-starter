-- Both belonged to the first version. inbound_message held whole messages, which we no longer keep.
drop table note;
drop table inbound_message;

-- utf8mb4_0900_bin: ids that differ only in upper case or a trailing space are different ids.
create table booking (
  id          bigint auto_increment primary key,
  source      varchar(8)   not null,
  event_id    varchar(64)  not null,
  event       varchar(64)  not null,
  hotel       varchar(64)  not null,
  reservation varchar(64)  not null,
  received_at timestamp(6) not null default current_timestamp(6),
  unique key uq_booking_event (source, event_id)
) character set utf8mb4 collate utf8mb4_0900_bin;

-- How far we have read the stream of each hotel chain. Oracle defines the position as text.
create table stream_position (
  chain    varchar(64) primary key,
  position varchar(64) not null
) character set utf8mb4 collate utf8mb4_0900_bin;

-- Oracle accepts one listener per chain. The copy of the app that holds the lock is the one.
create table listener_lock (
  chain      varchar(64)  primary key,
  owner      varchar(64)  not null,
  held_until timestamp(6) not null
) character set utf8mb4 collate utf8mb4_0900_bin;

create table payment (
  transaction_id  varchar(64)   primary key,
  hotel           varchar(64)   not null,
  reservation     varchar(64)   not null,
  amount          decimal(16,4) not null,
  currency        char(3)       not null,
  state           varchar(8)    not null default 'PENDING',  -- PENDING, POSTED or FAILED
  attempts        int           not null default 0,
  next_attempt_at timestamp(6)  not null default current_timestamp(6),
  received_at     timestamp(6)  not null default current_timestamp(6),
  key ix_payment_due (state, next_attempt_at)
) character set utf8mb4 collate utf8mb4_0900_bin;
