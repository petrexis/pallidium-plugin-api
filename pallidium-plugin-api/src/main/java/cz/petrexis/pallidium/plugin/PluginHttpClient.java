package cz.petrexis.pallidium.plugin;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * An HTTP client limited to the instance's addresses (same scheme, host and port). It follows no redirects, keeps no cookies (the plug-in handles
 * them) and applies its own connect timeout; set {@link HttpRequest.Builder#timeout} on each request. The {@code Host} header cannot be changed.
 */
public interface PluginHttpClient {

    /**
     * @throws IOException       the tool did not answer
     * @throws SecurityException the address is not one of the instance's
     */
    <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> body) throws IOException, InterruptedException;
}
