package am.hhovhann.adapters;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Calls to other systems, each with a time limit, so a slow one cannot block us. */
public final class Http {

  private Http() {}

  public static RestClient client(URI baseUrl, Duration timeout) {
    HttpClient http = HttpClient.newBuilder().connectTimeout(timeout).build();
    JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(http);
    requests.setReadTimeout(timeout);
    return RestClient.builder().baseUrl(baseUrl).requestFactory(requests).build();
  }
}
