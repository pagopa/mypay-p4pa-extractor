package it.gov.pagopa.mypay2pu.extractor.dao;

import it.gov.pagopa.mypay2pu.extractor.model.mpv4.TreasuryCsvComplete;
import it.gov.pagopa.mypay2pu.extractor.utils.DateTimeUtils;
import it.gov.pagopa.mypay2pu.extractor.utils.QueryUtils;
import it.gov.pagopa.mypay2pu.extractor.service.SqlLoader;
import it.gov.pagopa.mypay2pu.extractor.utils.logicalkey.LogicalKeyCollection;
import it.gov.pagopa.mypay2pu.extractor.utils.logicalkey.LogicalKeyParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;

@Repository
public class TreasuryCsvCompleteDao {

  protected static final String FIND_BY_FILTERS_SQL_PATH = "mypivot/treasury-csv-complete/treasury-csv-complete.sql";
  protected static final RowMapper<TreasuryCsvComplete> TREASURY_CSV_COMPLETE_ROW_MAPPER =
    DataClassRowMapper.newInstance(TreasuryCsvComplete.class);

  private final NamedParameterJdbcTemplate mypivotJdbcTemplate;
  private final String findByFiltersSql;

  public TreasuryCsvCompleteDao(
    @Autowired(required = false) @Qualifier("mpv4NamedParameterJdbcTemplate") NamedParameterJdbcTemplate mypivotJdbcTemplate,
    SqlLoader sqlLoader
  ) {
    this.mypivotJdbcTemplate = mypivotJdbcTemplate;
    this.findByFiltersSql = sqlLoader.load(FIND_BY_FILTERS_SQL_PATH);
  }

  public List<TreasuryCsvComplete> findByFilters(
    String ipaCode,
    TreasuryCsvCompleteFilters filters,
    int limit,
    int offset
  ) {
    if (!StringUtils.hasText(ipaCode)) {
      throw new IllegalArgumentException("ipaCode must not be blank");
    }
    if (mypivotJdbcTemplate == null) {
      throw new IllegalStateException("MyPivot datasource must be enabled for treasury extraction");
    }
    TreasuryCsvCompleteFilters effectiveFilters = filters != null
      ? filters
      : new TreasuryCsvCompleteFilters(null, null, null);
    LogicalKeyCollection logicalKeys = LogicalKeyParser.parsePaired(
      effectiveFilters.bollettaFilter()
    );
    return mypivotJdbcTemplate.query(
      findByFiltersSql,
      buildParams(ipaCode, logicalKeys, effectiveFilters, limit, offset),
      TREASURY_CSV_COMPLETE_ROW_MAPPER
    );
  }

  private MapSqlParameterSource buildParams(
    String ipaCode,
    LogicalKeyCollection logicalKeys,
    TreasuryCsvCompleteFilters filters,
    int limit,
    int offset
  ) {
    List<String> values = logicalKeys instanceof LogicalKeyCollection.Single(var singleValues) ? singleValues : List.of();
    List<Object[]> pairs = logicalKeys instanceof LogicalKeyCollection.Paired(var keyPairs)
      ? QueryUtils.pairValues(keyPairs)
      : List.of();
    return QueryUtils.buildPaginatedFilterParams(limit, offset)
      .addValue("ipaCode", ipaCode)
      .addValue("skipYear2codeBollettaPairsFilter", logicalKeys.isEmpty())
      .addValue("billYears", values.isEmpty()
        ? Collections.singletonList(null)
        : values)
      .addValue("year2codeBollettaPairs", pairs.isEmpty()
        ? Collections.singletonList(new Object[]{null, null})
        : pairs)
      .addValue("skipUpdatedFromFilter", filters.updatedFrom() == null)
      .addValue("updatedFrom", DateTimeUtils.toLocalDateTime(filters.updatedFrom()))
      .addValue("skipUpdatedToFilter", filters.updatedTo() == null)
      .addValue("updatedTo", DateTimeUtils.toLocalDateTime(filters.updatedTo()));
  }

  public record TreasuryCsvCompleteFilters(
    String bollettaFilter,
    OffsetDateTime updatedFrom,
    OffsetDateTime updatedTo
  ) {
  }
}
