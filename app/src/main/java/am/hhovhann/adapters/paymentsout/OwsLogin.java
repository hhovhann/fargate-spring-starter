package am.hhovhann.adapters.paymentsout;

import jakarta.validation.constraints.NotBlank;

/** Who we are to Opera 5.6. It finds the cashier of a payment by the user or by the kiosk. */
record OwsLogin(@NotBlank String kiosk, @NotBlank String user, @NotBlank String password) {

  /** Somebody may print our settings one day. The login must not be in them. */
  @Override
  public String toString() {
    return "OwsLogin[kiosk=" + kiosk + "]";
  }
}
