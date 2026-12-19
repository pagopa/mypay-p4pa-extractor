package it.gov.pagopa.mypay2pu.extractor.connector.mydictionary;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
@ExtendWith(MockitoExtension.class)
class MyDictionaryClientTest {

  private final RestClient.Builder restClientBuilder = Mockito.spy(RestClient.builder());
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).ignoreExpectOrder(true).build();

  private final MyDictionaryClient client = new MyDictionaryClient(restClientBuilder, "https://mydictionary.test");

  @Test
  void givenConfiguredBaseUrlWhenGetSpontaneousFormStructureThenInvokeExpectedUrl() {
    String expectedResponse = "{\"key\":\"value\"}";
    String expectedUrl = "https://mydictionary.test/get.html?codice=TAX_CODE";
    server.expect(ExpectedCount.once(),
        request -> {
          assertEquals(HttpMethod.GET, request.getMethod());
          assertEquals(expectedUrl, request.getURI().toString());
        })
      .andRespond(MockRestResponseCreators.withSuccess(expectedResponse, MediaType.APPLICATION_JSON));

    String result = client.getSpontaneousFormStructure("TAX_CODE");

    assertEquals(expectedResponse, result);
    server.verify();
  }
}
