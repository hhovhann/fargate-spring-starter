package am.hhovhann.core;

/** Knows which Opera each hotel uses. */
public interface HotelDirectory {

  /**
   * @throws InvalidFieldException when we do not know the hotel
   */
  OperaVersion operaOf(String hotel);

  boolean knows(String hotel);
}
