-- Only the last four digits, never more of a card number. Empty when we were not told, and for the old version
-- during a release.
alter table payment
  add column card_last_four char(4) null;
