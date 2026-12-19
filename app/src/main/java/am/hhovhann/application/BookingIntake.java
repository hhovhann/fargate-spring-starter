package am.hhovhann.application;

import am.hhovhann.core.Booking;

/** Every booking enters here, whichever Opera version sent it. */
public interface BookingIntake {

  void receive(Booking booking);
}
