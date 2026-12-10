package it.gov.pagopa.mypay2pu.extractor.dao;

import it.gov.pagopa.mypay2pu.extractor.model.mp4.DebtPositionsTypeOrgOperators;
import it.gov.pagopa.mypay2pu.extractor.utils.QueryUtils;
import it.gov.pagopa.mypay2pu.extractor.service.SqlLoader;
import it.gov.pagopa.mypay2pu.extractor.utils.logicalkey.LogicalKeyCollection;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

@Repository
public class DebtPositionsTypeOrgOperatorsDao {

  protected static final String FIND_BY_FILTERS_SQL_PATH = "mypay/debt-positions-type-org-operators/debt-positions-type-org-operators.sql";
  protected static final RowMapper<DebtPositionsTypeOrgOperators> ROW_MAPPER =
    DataClassRowMapper.newInstance(DebtPositionsTypeOrgOperators.class);

  private final NamedParameterJdbcTemplate mp4JdbcTemplate;
  private final String findByFiltersSql;

  public DebtPositionsTypeOrgOperatorsDao(@Qualifier("mp4NamedParameterJdbcTemplate") NamedParameterJdbcTemplate mp4JdbcTemplate,
                                          SqlLoader sqlLoader) {
    this.mp4JdbcTemplate = mp4JdbcTemplate;
    this.findByFiltersSql = sqlLoader.load(FIND_BY_FILTERS_SQL_PATH);
  }

  public List<DebtPositionsTypeOrgOperators> findByFilters(String ipaCode,
                                                           LogicalKeyCollection logicalKeys,
                                                           int limit,
                                                           int offset) {
    return mp4JdbcTemplate.query(
      findByFiltersSql,
      buildParams(ipaCode, logicalKeys, limit, offset),
      ROW_MAPPER
    );
  }

  private MapSqlParameterSource buildParams(String ipaCode,
                                            LogicalKeyCollection logicalKeys,
                                            int limit,
                                            int offset) {
    List<String> values = logicalKeys instanceof LogicalKeyCollection.Single(var singleValues) ? singleValues : List.of();
    List<Object[]> pairs = logicalKeys instanceof LogicalKeyCollection.Paired(var keyPairs)
      ? QueryUtils.pairValues(keyPairs)
      : List.of();
    return QueryUtils.buildPaginatedFilterParams(limit, offset)
      .addValue("ipaCode", ipaCode)
      .addValue(
        "skipDPTOrgCode2operatorFCPairsFilter",
        logicalKeys.isEmpty()
      )
      .addValue(
        "standaloneDebtPositionTypeOrgCodes",
        values.isEmpty()
          ? Collections.singletonList(null)
          : values
      )
      .addValue(
        "DPTypeOrgCode2operatorFCPairs",
        pairs.isEmpty()
        ? Collections.singletonList(new Object[]{null, null})
        : pairs);
  }
}
