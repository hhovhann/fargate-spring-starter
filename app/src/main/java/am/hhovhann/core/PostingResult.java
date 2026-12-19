package am.hhovhann.core;

/** What Opera answered to a payment. */
public enum PostingResult {
  POSTED,
  /** Opera had this transaction already, so nothing is missing and nothing is doubled. */
  ALREADY_POSTED,
  FAILED
}
