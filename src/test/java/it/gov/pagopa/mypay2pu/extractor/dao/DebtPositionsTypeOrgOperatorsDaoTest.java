package it.gov.pagopa.mypay2pu.extractor.dao;

import it.gov.pagopa.mypay2pu.extractor.model.mp4.DebtPositionsTypeOrgOperators;
import it.gov.pagopa.mypay2pu.extractor.service.SqlLoader;
import it.gov.pagopa.mypay2pu.extractor.utils.SqlTestUtils;
import it.gov.pagopa.mypay2pu.extractor.utils.logicalkey.LogicalKeyCollection;
import it.gov.pagopa.mypay2pu.extractor.utils.logicalkey.LogicalKeyPair;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DebtPositionsTypeOrgOperatorsDaoTest {

  private static final String FIND_BY_FILTERS_SQL = "SELECT debt position type org operators";

  @Mock
  private NamedParameterJdbcTemplate mp4JdbcTemplateMock;
  @Mock
  private SqlLoader sqlLoaderMock;

  @AfterEach
  void tearDown() {
    verifyNoMoreInteractions(mp4JdbcTemplateMock, sqlLoaderMock);
  }

  @Test
  void testSqlParameters() {
    List<String> parameters = List.of(
      "ipaCode",
      "skipDPTOrgCode2operatorFCPairsFilter",
      "standaloneDebtPositionTypeOrgCodes",
      "DPTypeOrgCode2operatorFCPairs",
      "limit",
      "offset"
    );

    SqlTestUtils.assertQueryParameters(DebtPositionsTypeOrgOperatorsDao.FIND_BY_FILTERS_SQL_PATH, parameters);
  }

  @Test
  void givenConfiguredValuesWhenFindByFiltersThenQueryMp4Database() {
    DebtPositionsTypeOrgOperatorsDao dao = buildDao();
    List<DebtPositionsTypeOrgOperators> expected = List.of(
      new DebtPositionsTypeOrgOperators("IPA_CODE", "OPERATOR_CF", "TYPE_ORG_CODE")
    );
    when(mp4JdbcTemplateMock.query(
      eq(FIND_BY_FILTERS_SQL),
      ArgumentMatchers.<MapSqlParameterSource>argThat(params ->
        "IPA_CODE".equals(params.getValue("ipaCode"))
          && Boolean.FALSE.equals(params.getValue("skipDPTOrgCode2operatorFCPairsFilter"))
          && hasPairs(params, "DPTypeOrgCode2operatorFCPairs",
            new Object[]{"TYPE_ORG_CODE_1", "OPERATOR_CF_1"},
            new Object[]{"TYPE_ORG_CODE_2", "OPERATOR_CF_2"})
          && Integer.valueOf(50).equals(params.getValue("limit"))
          && Integer.valueOf(100).equals(params.getValue("offset"))
      ),
      same(DebtPositionsTypeOrgOperatorsDao.ROW_MAPPER)
    )).thenReturn(expected);

    List<DebtPositionsTypeOrgOperators> result = dao.findByFilters(
      "IPA_CODE",
      new LogicalKeyCollection.Paired(List.of(
        new LogicalKeyPair("TYPE_ORG_CODE_1", "OPERATOR_CF_1"),
        new LogicalKeyPair("TYPE_ORG_CODE_2", "OPERATOR_CF_2"))),
      50,
      100
    );

    assertEquals(expected, result);
  }

  @Test
  void givenNoFiltersWhenFindByFiltersThenDoNotRestrictResults() {
    DebtPositionsTypeOrgOperatorsDao dao = buildDao();
    when(mp4JdbcTemplateMock.query(
      eq(FIND_BY_FILTERS_SQL),
      ArgumentMatchers.<MapSqlParameterSource>argThat(params ->
        Boolean.TRUE.equals(params.getValue("skipDPTOrgCode2operatorFCPairsFilter"))
          && java.util.Collections.singletonList(null).equals(params.getValue("standaloneDebtPositionTypeOrgCodes"))
          && hasPairs(params, "DPTypeOrgCode2operatorFCPairs", new Object[]{null, null})
      ),
      same(DebtPositionsTypeOrgOperatorsDao.ROW_MAPPER)
    )).thenReturn(List.of());

    LogicalKeyCollection keys = new LogicalKeyCollection.Single(List.of());
    assertEquals(List.of(), dao.findByFilters("IPA_CODE", keys, 50, 0));
  }

  @Test
  void givenOperatorSqlWhenLoadedThenCombineSinglesAndPairsWithOr() throws Exception {
    String sql = Files.readString(Path.of("src/main/resources/db/mypay/debt-positions-type-org-operators/debt-positions-type-org-operators.sql"));

    assertTrue(sql.contains("OR etd.cod_tipo IN (:standaloneDebtPositionTypeOrgCodes)"));
    assertTrue(sql.contains("OR (etd.cod_tipo, o.cod_fed_user_id) IN (:DPTypeOrgCode2operatorFCPairs)"));
  }

  @Test
  void givenOnlyTypeCodesWhenFindByFiltersThenApplyTypeFilter() {
    DebtPositionsTypeOrgOperatorsDao dao = buildDao();
    when(mp4JdbcTemplateMock.query(
      eq(FIND_BY_FILTERS_SQL),
      ArgumentMatchers.<MapSqlParameterSource>argThat(params ->
        Boolean.FALSE.equals(params.getValue("skipDPTOrgCode2operatorFCPairsFilter"))
          && List.of("TYPE_1", "TYPE_2").equals(params.getValue("standaloneDebtPositionTypeOrgCodes"))
          && hasPairs(params, "DPTypeOrgCode2operatorFCPairs", new Object[]{null, null})
      ),
      same(DebtPositionsTypeOrgOperatorsDao.ROW_MAPPER)
    )).thenReturn(List.of());

    LogicalKeyCollection keys = new LogicalKeyCollection.Single(List.of("TYPE_1", "TYPE_2"));
    assertEquals(List.of(), dao.findByFilters("IPA_CODE", keys, 50, 0));
  }

  @Test
  void givenInvalidLimitWhenFindByFiltersThenThrowIllegalArgumentException() {
    DebtPositionsTypeOrgOperatorsDao dao = buildDao();
    LogicalKeyCollection keys = new LogicalKeyCollection.Paired(List.of(new LogicalKeyPair("TYPE_ORG_CODE", "OPERATOR_CF")));

    IllegalArgumentException exception = assertThrows(
      IllegalArgumentException.class,
      () -> {
        dao.findByFilters("IPA_CODE", keys, 0, 100);
      }
    );

    assertEquals("limit must be greater than 0", exception.getMessage());
  }

  private DebtPositionsTypeOrgOperatorsDao buildDao() {
    when(sqlLoaderMock.load(DebtPositionsTypeOrgOperatorsDao.FIND_BY_FILTERS_SQL_PATH))
      .thenReturn(FIND_BY_FILTERS_SQL);
    return new DebtPositionsTypeOrgOperatorsDao(mp4JdbcTemplateMock, sqlLoaderMock);
  }

  private boolean hasPairs(MapSqlParameterSource params, String parameterName, Object[]... expectedPairs) {
    Object value = params.getValue(parameterName);
    return value instanceof List<?> pairs
      && pairs.size() == expectedPairs.length
      && java.util.stream.IntStream.range(0, expectedPairs.length)
        .allMatch(index -> pairs.get(index) instanceof Object[] pair && Arrays.equals(expectedPairs[index], pair));
  }
}
