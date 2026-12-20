-- Each booking goes on to the payment system, waiting here like a payment does. The bookings saved before this version
-- count as sent: the old system has taken care of them. New ones wait, also those of an old copy during a release.
alter table booking
  add column state           varchar(8)   not null default 'SENT',  -- PENDING, SENT or FAILED
  add column attempts        int          not null default 0,
  add column next_attempt_at timestamp(6) not null default current_timestamp(6),
  add key ix_booking_due (state, next_attempt_at),
  add key ix_booking_reservation (hotel, reservation);

alter table booking alter column state set default 'PENDING';
