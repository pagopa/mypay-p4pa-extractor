package it.gov.pagopa.mypay2pu.extractor.validation;

import it.gov.pagopa.mypay2pu.extractor.dto.generated.ExtractionFilters;
import it.gov.pagopa.mypay2pu.extractor.dto.generated.ExtractionRequest;
import it.gov.pagopa.mypay2pu.extractor.dto.generated.MigrationFileType;
import it.gov.pagopa.mypay2pu.extractor.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PairedLogicalKeyValidatorTest {

  private static final String EMPTY_LIST_MESSAGE =
    "filters.logicalKey must be a non-empty comma-separated list";
  private static final String INVALID_SEPARATOR_MESSAGE =
    "filters.logicalKey values must contain at most one vertical bar";
  private static final String EMPTY_VALUE_MESSAGE =
    "filters.logicalKey must not contain empty values";

  private final PairedLogicalKeyValidator validator = new PairedLogicalKeyValidator();

  private static Stream<Arguments> invalidLogicalKeys() {
    return Stream.of(
      Arguments.of("", EMPTY_LIST_MESSAGE),
      Arguments.of(" ", EMPTY_LIST_MESSAGE),
      Arguments.of("value|other|third", INVALID_SEPARATOR_MESSAGE),
      Arguments.of("value|", EMPTY_VALUE_MESSAGE),
      Arguments.of("|value", EMPTY_VALUE_MESSAGE),
      Arguments.of("value| ", EMPTY_VALUE_MESSAGE),
      Arguments.of("value|other,", EMPTY_VALUE_MESSAGE),
      Arguments.of("value,,other", EMPTY_VALUE_MESSAGE),
      Arguments.of("2025|A,2026", "filters.logicalKey must not mix single values and pairs"),
      Arguments.of("2026,2025|A", "filters.logicalKey must not mix single values and pairs")
    );
  }

  @ParameterizedTest
  @MethodSource("validLogicalKeys")
  void givenValidRequestWhenValidateThenNoExceptionThrown(String logicalKey) {
    assertDoesNotThrow(() -> validator.validate(requestWithLogicalKey(logicalKey)));
  }

  private static Stream<String> validLogicalKeys() {
    return Stream.of("2025|A,2025|B,2026|C", "2025,2026");
  }

  @ParameterizedTest
  @MethodSource("invalidLogicalKeys")
  void givenInvalidNonNullLogicalKeyRequestWhenValidateThenThrowBadRequestException(
    String logicalKey, String expectedMessage) {
    ExtractionRequest request = requestWithLogicalKey(logicalKey);
    BadRequestException exception = assertThrows(
      BadRequestException.class,
      () -> validator.validate(request)
    );

    assertEquals("INVALID_EXTRACTION_FILTERS", exception.getCode());
    assertEquals(expectedMessage, exception.getMessage());
  }

  @Test
  void givenRequestWithoutFiltersWhenValidateThenNoExceptionIsThrown() {
    assertDoesNotThrow(
      () -> validator.validate(
        new ExtractionRequest(
          List.of("IPA_CODE"),
          MigrationFileType.DEBT_POSITIONS_TYPE_ORG_OPERATORS,
          null,
          null
        )
      )
    );
  }

  @Test
  void givenRequestWithNullLogicalKeyWhenValidateThenNoExceptionIsThrown() {
    assertDoesNotThrow(() -> validator.validate(requestWithLogicalKey(null)));
  }

  @Test
  void givenNullRequestWhenValidateThenNoExceptionIsThrown() {
    assertDoesNotThrow(() -> validator.validate(null));
  }

  private ExtractionRequest requestWithLogicalKey(String logicalKey) {
    return new ExtractionRequest(
      List.of("IPA_CODE"),
      MigrationFileType.DEBT_POSITIONS_TYPE_ORG_OPERATORS,
      null,
      new ExtractionFilters().logicalKey(logicalKey)
    );
  }
}
