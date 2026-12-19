package am.hhovhann.adapters.onprem;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

/**
 * @param maxMessageSize a larger message is refused before it is read completely
 */
@Validated
@ConfigurationProperties("app.onprem")
record OnPremProperties(@NotNull DataSize maxMessageSize) {}
