package am.hhovhann.adapters.hotels;

import am.hhovhann.core.OperaVersion;
import jakarta.validation.constraints.NotEmpty;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param hotels hotel code to Opera version. There is no default: we must know our hotels
 */
@Validated
@ConfigurationProperties("app")
record HotelsProperties(@NotEmpty Map<String, OperaVersion> hotels) {}
