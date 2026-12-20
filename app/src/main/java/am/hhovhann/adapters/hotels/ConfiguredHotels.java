package am.hhovhann.adapters.hotels;

import am.hhovhann.core.HotelDirectory;
import am.hhovhann.core.InvalidFieldException;
import am.hhovhann.core.OperaVersion;
import org.springframework.stereotype.Component;

@Component
class ConfiguredHotels implements HotelDirectory {

  private final HotelsProperties properties;

  ConfiguredHotels(HotelsProperties properties) {
    this.properties = properties;
  }

  @Override
  public boolean knows(String hotel) {
    return properties.hotels().containsKey(hotel);
  }

  @Override
  public OperaVersion operaOf(String hotel) {
    OperaVersion opera = properties.hotels().get(hotel);
    if (opera == null) {
      throw new InvalidFieldException("hotel");
    }
    return opera;
  }
}
