-- Never a card number. Both may be empty: for a payment without a card, and for the old version during a release.
alter table payment
  add column card_type     varchar(16) null,
  add column approval_code varchar(10) null;
