package it.gov.pagopa.mypay2pu.extractor.dao;

import it.gov.pagopa.mypay2pu.extractor.model.mpv4.TreasuryCsvComplete;
import it.gov.pagopa.mypay2pu.extractor.service.SqlLoader;
import it.gov.pagopa.mypay2pu.extractor.utils.SqlTestUtils;
import it.gov.pagopa.mypay2pu.extractor.utils.TestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatcher;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TreasuryCsvCompleteDaoTest {

  private static final String FIND_BY_FILTERS_SQL = "SELECT treasury flows";

  @Mock
  private NamedParameterJdbcTemplate mypivotJdbcTemplateMock;
  @Mock
  private SqlLoader sqlLoaderMock;

  @AfterEach
  void verifyMocks() {
    verifyNoMoreInteractions(mypivotJdbcTemplateMock, sqlLoaderMock);
  }

  @Test
  void testSqlParameters() {
    List<String> parameters = List.of(
      "ipaCode",
      "skipYear2codeBollettaPairsFilter",
      "billYears",
      "year2codeBollettaPairs",
      "skipUpdatedFromFilter",
      "updatedFrom",
      "skipUpdatedToFilter",
      "updatedTo",
      "limit",
      "offset"
    );

    SqlTestUtils.assertQueryParameters(TreasuryCsvCompleteDao.FIND_BY_FILTERS_SQL_PATH, parameters);
  }

  @Test
  void givenNoOptionalFiltersWhenFindByFiltersThenQueryCompleteExport() {
    TreasuryCsvCompleteDao dao = buildDao();
    mockQuery(params ->
      "IPA1".equals(params.getValue("ipaCode"))
        && Boolean.TRUE.equals(params.getValue("skipYear2codeBollettaPairsFilter"))
        && java.util.Collections.singletonList(null).equals(params.getValue("billYears"))
        && hasPair(params, "year2codeBollettaPairs", null, null)
        && Boolean.TRUE.equals(params.getValue("skipUpdatedFromFilter"))
        && params.getValue("updatedFrom") == null
        && Boolean.TRUE.equals(params.getValue("skipUpdatedToFilter"))
        && params.getValue("updatedTo") == null
        && Integer.valueOf(50).equals(params.getValue("limit"))
        && Integer.valueOf(0).equals(params.getValue("offset"))
    );

    assertEquals(List.of(), dao.findByFilters("IPA1", null, 50, 0));
  }

  @Test
  void givenIpaCodeWhenFindByFiltersThenApplyOrganizationFilter() {
    TreasuryCsvCompleteDao dao = buildDao();
    mockQuery(params -> "IPA1".equals(params.getValue("ipaCode")));

    assertEquals(List.of(), dao.findByFilters("IPA1", null, 50, 0));
  }

  @Test
  void givenBollettaFilterWhenFindByFiltersThenApplyPairedBollettaComponents() {
    TreasuryCsvCompleteDao dao = buildDao();
    mockQuery(params ->
      Boolean.FALSE.equals(params.getValue("skipYear2codeBollettaPairsFilter"))
        && hasPairs(params, "year2codeBollettaPairs",
          new Object[]{"2024", "BOL001"},
          new Object[]{"2024", "BOL002"},
          new Object[]{"2025", "BOL003"})
    );

    assertEquals(List.of(), dao.findByFilters(
      "IPA1",
      filters("2024|BOL001,2024|BOL002,2025|BOL003", null, null),
      50,
      0
    ));
  }

  @Test
  void givenMixedBollettaFilterWhenFindByFiltersThenThrowBeforeQuery() {
    TreasuryCsvCompleteDao dao = buildDao();
    TreasuryCsvCompleteDao.TreasuryCsvCompleteFilters filters = filters("2025|A,2026", null, null);

    assertThrows(IllegalArgumentException.class, () -> dao.findByFilters("IPA1", filters, 50, 0));
  }

  @Test
  void givenYearsOnlyWhenFindByFiltersThenApplyYearFilter() {
    TreasuryCsvCompleteDao dao = buildDao();
    mockQuery(params ->
      Boolean.FALSE.equals(params.getValue("skipYear2codeBollettaPairsFilter"))
        && List.of("2025", "2026").equals(params.getValue("billYears"))
        && hasPair(params, "year2codeBollettaPairs", null, null)
    );

    assertEquals(List.of(), dao.findByFilters("IPA1", filters("2025,2026", null, null), 50, 0));
  }

  @Test
  void givenUpdatedFromWhenFindByFiltersThenApplyModificationLowerBound() {
    TreasuryCsvCompleteDao dao = buildDao();
    OffsetDateTime updatedFrom = dateTime(10);
    mockQuery(params ->
      updatedFrom.toLocalDateTime().equals(params.getValue("updatedFrom"))
        && Boolean.FALSE.equals(params.getValue("skipUpdatedFromFilter"))
        && params.getValue("updatedTo") == null
        && Boolean.TRUE.equals(params.getValue("skipUpdatedToFilter"))
    );

    assertEquals(List.of(), dao.findByFilters("IPA1", filters(null, updatedFrom, null), 50, 0));
  }

  @Test
  void givenUpdatedToWhenFindByFiltersThenApplyModificationUpperBound() {
    TreasuryCsvCompleteDao dao = buildDao();
    OffsetDateTime updatedTo = dateTime(11);
    mockQuery(params ->
      params.getValue("updatedFrom") == null
        && Boolean.TRUE.equals(params.getValue("skipUpdatedFromFilter"))
        && updatedTo.toLocalDateTime().equals(params.getValue("updatedTo"))
        && Boolean.FALSE.equals(params.getValue("skipUpdatedToFilter"))
    );

    assertEquals(List.of(), dao.findByFilters("IPA1", filters(null, null, updatedTo), 50, 0));
  }

  @Test
  void givenDisabledMyPivotDatasourceWhenFindByFiltersThenThrowIllegalStateException() {
    TreasuryCsvCompleteDao dao = buildDao(null);
    String ipaCode = "IPA1";

    IllegalStateException exception = assertThrows(
      IllegalStateException.class,
      () -> dao.findByFilters(ipaCode, null, 50, 0)
    );

    assertEquals("MyPivot datasource must be enabled for treasury extraction", exception.getMessage());
  }

  @Test
  void givenTreasurySqlWhenLoadedThenIncludeAllMandatoryFiltersAndNullColumns() throws Exception {
    String sql = Files.readString(Path.of("src/main/resources/db/mypivot/treasury-csv-complete/treasury-csv-complete.sql"));

    assertTrue(sql.contains("FROM mygov_flusso_tesoreria ft"));
    assertTrue(sql.contains("JOIN mygov_ente e"));
    assertTrue(sql.contains("ON ft.mygov_ente_id = e.mygov_ente_id"));
    assertTrue(sql.contains("NULL AS cod_ente_bt"));
    assertTrue(sql.contains("NULL AS cod_istat_ente"));
    assertTrue(sql.contains("e.cod_ipa_ente = :ipaCode"));
    assertTrue(sql.contains("ft.cod_id_univoco_flusso IS NOT NULL"));
    assertTrue(sql.contains(":skipYear2codeBollettaPairsFilter = TRUE"));
    assertTrue(sql.contains("OR ft.de_anno_bolletta IN (:billYears)"));
    assertTrue(sql.contains("(ft.de_anno_bolletta, ft.cod_bolletta) IN (:year2codeBollettaPairs)"));
    assertTrue(!sql.contains("skipAnnoBollettaFilter"));
    assertTrue(!sql.contains("skipCodBollettaFilter"));
    assertTrue(sql.contains(":skipUpdatedFromFilter = TRUE OR ft.dt_ultima_modifica >= :updatedFrom"));
    assertTrue(sql.contains(":skipUpdatedToFilter = TRUE OR ft.dt_ultima_modifica < :updatedTo"));
    assertTrue(sql.contains("ORDER BY ft.de_anno_bolletta, ft.cod_bolletta"));
  }

  @Test
  void givenTreasuryProjectionWhenCreatedThenExposeAllMappedFieldsAndLogicalKey() {
    TreasuryCsvComplete treasury = new TreasuryCsvComplete(
      "2026", "BOLLETTA-1", null, null, "IPA1", "IUF", "IUV", "CONTO", "DOMINIO", "MOVIMENTO",
      "CAUSALE", "Causale", BigDecimal.TEN, LocalDateTime.of(2026, Month.JANUARY, 10, 10, 0),
      LocalDateTime.of(2026, Month.JANUARY, 10, 10, 1), "2026", "DOCUMENTO", "BOLLO", "Cognome",
      "Nome", "Via", "00100", "Roma", "CF", "PIVA", "ABI", "CAB", "IBAN", "CONTO-ANAGRAFICA",
      "Provvisorio", "COD-PROVVISORIO", "TIPO-CONTO", "PROCESSO", "PG-ESECUZIONE", "PG-TRASFERIMENTO",
      1L, LocalDateTime.of(2026, Month.JANUARY, 10, 10, 2), true,
      LocalDateTime.of(2026, Month.JANUARY, 10, 10, 3), "GESTIONALE", "END-TO-END"
    );

    TestUtils.checkNotNullFields(treasury, "codEnteBt", "codIstatEnte");
    assertEquals("2026|BOLLETTA-1", treasury.logicalKey());
    assertNull(treasury.codEnteBt());
    assertNull(treasury.codIstatEnte());
  }

  private void mockQuery(ArgumentMatcher<MapSqlParameterSource> paramsMatcher) {
    when(mypivotJdbcTemplateMock.query(
      eq(FIND_BY_FILTERS_SQL),
      ArgumentMatchers.argThat(paramsMatcher),
      same(TreasuryCsvCompleteDao.TREASURY_CSV_COMPLETE_ROW_MAPPER)
    )).thenReturn(List.of());
  }

  private boolean hasPair(MapSqlParameterSource params, String parameterName, String first, String second) {
    return hasPairs(params, parameterName, new Object[]{first, second});
  }

  private boolean hasPairs(MapSqlParameterSource params, String parameterName, Object[]... expectedPairs) {
    Object value = params.getValue(parameterName);
    return value instanceof List<?> pairs
      && pairs.size() == expectedPairs.length
      && java.util.stream.IntStream.range(0, expectedPairs.length)
        .allMatch(index -> pairs.get(index) instanceof Object[] pair && Arrays.equals(expectedPairs[index], pair));
  }

  private TreasuryCsvCompleteDao buildDao() {
    return buildDao(mypivotJdbcTemplateMock);
  }

  private TreasuryCsvCompleteDao buildDao(NamedParameterJdbcTemplate mypivotJdbcTemplate) {
    when(sqlLoaderMock.load(TreasuryCsvCompleteDao.FIND_BY_FILTERS_SQL_PATH)).thenReturn(FIND_BY_FILTERS_SQL);
    return new TreasuryCsvCompleteDao(mypivotJdbcTemplate, sqlLoaderMock);
  }

  private OffsetDateTime dateTime(int day) {
    return OffsetDateTime.of(LocalDateTime.of(2026, Month.JANUARY, day, 10, 30), ZoneOffset.ofHours(1));
  }

  private TreasuryCsvCompleteDao.TreasuryCsvCompleteFilters filters(
    String bollettaFilter,
    OffsetDateTime updatedFrom,
    OffsetDateTime updatedTo
  ) {
    return new TreasuryCsvCompleteDao.TreasuryCsvCompleteFilters(
      bollettaFilter,
      updatedFrom,
      updatedTo
    );
  }
}
