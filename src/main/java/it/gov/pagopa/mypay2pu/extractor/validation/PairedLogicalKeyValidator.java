package it.gov.pagopa.mypay2pu.extractor.validation;

import it.gov.pagopa.mypay2pu.extractor.dto.generated.ExtractionFilters;
import it.gov.pagopa.mypay2pu.extractor.dto.generated.ExtractionRequest;
import it.gov.pagopa.mypay2pu.extractor.exception.BadRequestException;
import it.gov.pagopa.mypay2pu.extractor.utils.logicalkey.LogicalKeyParser;
import org.springframework.stereotype.Component;

/**
 * Validates comma-separated logical-key values, each optionally containing a pair.
 */
@Component
public class PairedLogicalKeyValidator extends ExtractionRequestValidator {

  @Override
  public void validate(ExtractionRequest request) {
    super.validate(request);
    validateLogicalKey(request != null ? request.getFilters() : null);
  }

  protected void validateLogicalKey(ExtractionFilters filters) {
    String logicalKey = filters != null ? filters.getLogicalKey() : null;
    try {
      LogicalKeyParser.parsePaired(logicalKey);
    } catch (IllegalArgumentException exception) {
      throw new BadRequestException("INVALID_EXTRACTION_FILTERS", exception.getMessage());
    }
  }

}
