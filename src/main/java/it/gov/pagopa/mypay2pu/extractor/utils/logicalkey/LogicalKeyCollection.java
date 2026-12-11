package it.gov.pagopa.mypay2pu.extractor.utils.logicalkey;

import java.util.List;

/** A homogeneous collection of single or paired logical keys. */
public sealed interface LogicalKeyCollection {
  boolean isEmpty();

  record Single(List<String> values) implements LogicalKeyCollection {
    public Single(List<String> values) {
      this.values = List.copyOf(values);
    }

    @Override
    public boolean isEmpty() {
      return values.isEmpty();
    }
  }

  record Paired(List<LogicalKeyPair> pairs) implements LogicalKeyCollection {
    public Paired(List<LogicalKeyPair> pairs) {
      this.pairs = List.copyOf(pairs);
    }

    @Override
    public boolean isEmpty() {
      return pairs.isEmpty();
    }
  }
}
