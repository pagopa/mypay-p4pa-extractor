package it.gov.pagopa.mypay2pu.extractor.utils.logicalkey;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LogicalKeyParserTest {
  @ParameterizedTest
  @MethodSource("pairedLogicalKeys")
  void givenLogicalKeyWhenParsePairedThenReturnValuesAndPairs(String key, LogicalKeyCollection expected) {
    assertEquals(expected, LogicalKeyParser.parsePaired(key));
  }

  private static Stream<Arguments> pairedLogicalKeys() {
    return Stream.of(
      Arguments.of(null, new LogicalKeyCollection.Single(List.of())),
      Arguments.of("left|right", new LogicalKeyCollection.Paired(List.of(new LogicalKeyPair("left", "right")))),
      Arguments.of("2025|A,2025|B,2026|C",
        new LogicalKeyCollection.Paired(List.of(
          new LogicalKeyPair("2025", "A"), new LogicalKeyPair("2025", "B"), new LogicalKeyPair("2026", "C")))),
      Arguments.of("2025,2026", new LogicalKeyCollection.Single(List.of("2025", "2026"))),
      Arguments.of(" 2025 | A , 2027 | C ",
        new LogicalKeyCollection.Paired(List.of(new LogicalKeyPair("2025", "A"), new LogicalKeyPair("2027", "C"))))
    );
  }

  @ParameterizedTest
  @MethodSource("singleLogicalKeys")
  void givenLogicalKeyWhenParseValuesThenReturnTrimmedValues(String key, List<String> expected) {
    assertEquals(expected, LogicalKeyParser.parseValues(key));
  }

  private static Stream<Arguments> singleLogicalKeys() {
    return Stream.of(
      Arguments.of(null, List.of()),
      Arguments.of("value", List.of("value")),
      Arguments.of(" value1 , value2 ", List.of("value1", "value2"))
    );
  }

  @ParameterizedTest
  @MethodSource("invalidPairedLogicalKeys")
  void givenInvalidLogicalKeyWhenParsePairedThenThrow(String key) {
    assertThrows(IllegalArgumentException.class, () -> LogicalKeyParser.parsePaired(key));
  }

  private static Stream<String> invalidPairedLogicalKeys() {
    return Stream.of("", " ", "|value", "value|", "value| ", "value|other|third", "value,,other", "value|other,",
      "2025|A,2026", "2026,2025|A", "2025,2025,2026|A,B,C", "2025,A|2025,B|2026,C");
  }

  @ParameterizedTest
  @MethodSource("invalidSingleLogicalKeys")
  void givenInvalidLogicalKeyWhenParseValuesThenThrow(String key) {
    assertThrows(IllegalArgumentException.class, () -> LogicalKeyParser.parseValues(key));
  }

  private static Stream<String> invalidSingleLogicalKeys() {
    return Stream.of("", " ", "value|other", "1|a,2|b", ",value", "value,", "value,,other");
  }

}
