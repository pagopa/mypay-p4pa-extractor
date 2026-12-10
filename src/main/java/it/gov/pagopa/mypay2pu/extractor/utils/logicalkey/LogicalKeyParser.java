package it.gov.pagopa.mypay2pu.extractor.utils.logicalkey;

import it.gov.pagopa.mypay2pu.extractor.utils.Constants;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class LogicalKeyParser {
  private LogicalKeyParser() {}

  public static List<String> parseValues(String logicalKey) {
    if (logicalKey == null) {
      return List.of();
    }
    if (logicalKey.isBlank() || logicalKey.contains(Constants.LOGICAL_KEY_PAIR_SEPARATOR)) {
      throw new IllegalArgumentException("filters.logicalKey must be a non-empty comma-separated list");
    }
    return List.of(logicalKey.split(Constants.LOGICAL_KEY_VALUE_SEPARATOR, -1)).stream()
      .map(LogicalKeyParser::parseValue)
      .toList();
  }

  public static LogicalKeyCollection parsePaired(String logicalKey) {
    if (logicalKey == null || !logicalKey.contains(Constants.LOGICAL_KEY_PAIR_SEPARATOR)) {
      return new LogicalKeyCollection.Single(parseValues(logicalKey));
    }
    List<LogicalKeyPair> pairs = new ArrayList<>();
    for (String item : logicalKey.split(Constants.LOGICAL_KEY_VALUE_SEPARATOR, -1)) {
      String[] parts = item.split(Pattern.quote(Constants.LOGICAL_KEY_PAIR_SEPARATOR), -1);
      if (parts.length > 2) {
        throw new IllegalArgumentException("filters.logicalKey values must contain at most one vertical bar");
      }
      String first = parseValue(parts[0]);
      if (parts.length != 2) {
        throw new IllegalArgumentException("filters.logicalKey must not mix single values and pairs");
      }
      pairs.add(new LogicalKeyPair(first, parseValue(parts[1])));
    }
    return new LogicalKeyCollection.Paired(pairs);
  }

  private static String parseValue(String value) {
    String trimmed = value.trim();
    if (!StringUtils.hasText(trimmed)) {
      throw new IllegalArgumentException("filters.logicalKey must not contain empty values");
    }
    return trimmed;
  }
}
