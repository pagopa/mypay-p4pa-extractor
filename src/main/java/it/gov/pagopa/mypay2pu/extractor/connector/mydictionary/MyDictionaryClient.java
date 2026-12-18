package it.gov.pagopa.mypay2pu.extractor.connector.mydictionary;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Component
public class MyDictionaryClient {

  private final RestClient.Builder restClientBuilder;
  private final String baseUrl;

  public MyDictionaryClient(RestClient.Builder restClientBuilder,
                            @Value("${rest.mydictionary.base-url}") String baseUrl) {
    this.restClientBuilder = restClientBuilder;
    this.baseUrl = baseUrl;
  }

  public String getSpontaneousFormStructure(String codXsdCausale) {
    URI url = UriComponentsBuilder.fromUriString(baseUrl)
      .path("/get.html")
      .queryParam("codice", codXsdCausale)
      .build().toUri();
    return restClientBuilder.build().get().uri(url).retrieve().body(String.class);
  }
}
