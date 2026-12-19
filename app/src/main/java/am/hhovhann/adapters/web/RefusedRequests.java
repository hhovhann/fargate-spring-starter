package am.hhovhann.adapters.web;

import am.hhovhann.core.InvalidFieldException;
import am.hhovhann.core.PaymentConflictException;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

/** Says which field was refused, and never repeats what was in it. */
@RestControllerAdvice
class RefusedRequests {

  private static final Logger log = LoggerFactory.getLogger(RefusedRequests.class);

  // A field name comes from outside as well, and could itself be a card number or a fake line.
  private static final Pattern PLAIN_NAME = Pattern.compile("[A-Za-z]{1,40}");

  @ExceptionHandler
  ProblemDetail invalidField(InvalidFieldException e) {
    return refuse(e.field(), e.getMessage());
  }

  @ExceptionHandler
  ProblemDetail unreadable(HttpMessageNotReadableException e) {
    if (e.getMostSpecificCause() instanceof InvalidFieldException field) {
      return invalidField(field);
    }
    if (e.getCause() instanceof UnrecognizedPropertyException unknown) {
      String name = unknown.getPropertyName();
      String shown = PLAIN_NAME.matcher(name).matches() ? name : "(unreadable name)";
      return refuse(shown, "The field '" + shown + "' is not accepted");
    }
    return refuse("(none)", "The message cannot be read");
  }

  @ExceptionHandler
  ProblemDetail conflict(PaymentConflictException e) {
    log.warn("payment refused, transactionId used before");
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
  }

  /** Never answer "OK" for something we did not save: the sender has to try again. */
  @ExceptionHandler({DataAccessException.class, TransactionException.class})
  ProblemDetail notSaved(RuntimeException e) {
    log.error("message not saved cause={}", e.getClass().getSimpleName());
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.SERVICE_UNAVAILABLE, "Not saved, please send it again");
  }

  /** Says where it broke, but not why: the reason could hold SQL or a part of the message. */
  @ExceptionHandler
  ProblemDetail unexpected(RuntimeException e) {
    StackTraceElement[] steps = e.getStackTrace();
    log.error(
        "request failed cause={} at={}",
        e.getClass().getSimpleName(),
        steps.length == 0 ? "unknown" : steps[0]);
    return ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
  }

  private static ProblemDetail refuse(String field, String detail) {
    log.warn("request refused field={}", field);
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
  }
}
