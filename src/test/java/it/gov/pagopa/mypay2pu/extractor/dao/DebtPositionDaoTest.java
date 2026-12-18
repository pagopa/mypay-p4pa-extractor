package it.gov.pagopa.mypay2pu.extractor.dao;

import it.gov.pagopa.mypay2pu.extractor.config.ExtractorExportProperties;
import it.gov.pagopa.mypay2pu.extractor.model.mp4.DebtPosition;
import it.gov.pagopa.mypay2pu.extractor.service.SqlLoader;
import it.gov.pagopa.mypay2pu.extractor.utils.SqlTestUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.math.BigDecimal;
import java.time.*;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DebtPositionDaoTest {

  private static final String FIND_DEBT_POSITIONS_SQL = "SELECT open debt positions";
  private static final String FIND_CANCELLED_DEBT_POSITIONS_SQL = "SELECT cancelled debt positions";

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
    List<String> openDebtPositionsParameters = List.of(
      "codIpaEnte",
      "skipCodIudFilter",
      "iuds",
      "skipDateFromFilter",
      "dateFrom",
      "skipDateToExclusiveFilter",
      "dateToExclusive",
      "skipGpdEnabledFilter",
      "limit",
      "offset"
    );
    List<String> cancelledDebtPositionsParameters = List.of(
      "codIpaEnte",
      "skipCodIudFilter",
      "iuds",
      "skipDateFromFilter",
      "dateFrom",
      "skipDateToExclusiveFilter",
      "dateToExclusive",
      "limit",
      "offset"
    );

    SqlTestUtils.assertQueryParameters(DebtPositionDao.FIND_DEBT_POSITIONS_SQL_PATH, openDebtPositionsParameters);
    SqlTestUtils.assertQueryParameters(DebtPositionDao.FIND_CANCELLED_DEBT_POSITIONS_SQL_PATH, cancelledDebtPositionsParameters);
  }

  @Test
  void queriesFilterByIudRatherThanIuv() {
    SqlLoader loader = new SqlLoader();
    assertTrue(loader.load(DebtPositionDao.FIND_DEBT_POSITIONS_SQL_PATH)
      .contains(":skipCodIudFilter = TRUE OR d.cod_iud IN (:iuds)"));
    assertTrue(loader.load(DebtPositionDao.FIND_CANCELLED_DEBT_POSITIONS_SQL_PATH)
      .contains(":skipCodIudFilter = TRUE OR de.cod_iud IN (:iuds)"));
  }

  @Test
  void givenOpenFiltersWhenFindDebtPositionsThenQueryMp4Database() {
    DebtPositionDao dao = buildDao(false);
    List<DebtPosition> expected = List.of(buildDebtPosition());
    List<String> iuds = List.of("IUD-1", "IUD-2");
    OffsetDateTime dateFrom = OffsetDateTime.of(LocalDateTime.of(2026, Month.JANUARY, 10, 8, 45), ZoneOffset.ofHours(1));
    OffsetDateTime dateTo = OffsetDateTime.of(LocalDateTime.of(2026, Month.JANUARY, 12, 17, 30), ZoneOffset.ofHours(1));

    when(mp4JdbcTemplateMock.query(
      eq(FIND_DEBT_POSITIONS_SQL),
      ArgumentMatchers.<MapSqlParameterSource>argThat(params ->
        "IPA1".equals(params.getValue("codIpaEnte"))
          && Boolean.FALSE.equals(params.getValue("skipCodIudFilter"))
          && List.of("IUD-1", "IUD-2").equals(params.getValue("iuds"))
          && Boolean.FALSE.equals(params.getValue("skipDateFromFilter"))
          && LocalDateTime.of(2026, Month.JANUARY, 10, 8, 45).equals(params.getValue("dateFrom"))
          && Boolean.FALSE.equals(params.getValue("skipDateToExclusiveFilter"))
          && LocalDateTime.of(2026, Month.JANUARY, 12, 17, 30).equals(params.getValue("dateToExclusive"))
          && Boolean.TRUE.equals(params.getValue("skipGpdEnabledFilter"))
          && Integer.valueOf(50).equals(params.getValue("limit"))
          && Integer.valueOf(100).equals(params.getValue("offset"))
      ),
      same(DebtPositionDao.DEBT_POSITION_ROW_MAPPER)
    )).thenReturn(expected);

    List<DebtPosition> result = dao.findDebtPositions(
      "IPA1",
      iuds,
      dateFrom,
      dateTo,
      50,
      100
    );

    assertEquals(expected, result);
  }

  @Test
  void givenGpdEnabledWhenFindDebtPositionsThenApplyGpdFilter() {
    DebtPositionDao dao = buildDao(true);
    List<DebtPosition> expected = List.of(buildDebtPosition());

    when(mp4JdbcTemplateMock.query(
      eq(FIND_DEBT_POSITIONS_SQL),
      ArgumentMatchers.<MapSqlParameterSource>argThat(params ->
        Boolean.FALSE.equals(params.getValue("skipGpdEnabledFilter"))
      ),
      same(DebtPositionDao.DEBT_POSITION_ROW_MAPPER)
    )).thenReturn(expected);

    assertEquals(expected, dao.findDebtPositions("IPA1", List.of(), null, null, 50, 0));
  }

  @Test
  void givenNullOptionalFiltersWhenFindCancelledDebtPositionsThenQueryMp4Database() {
    DebtPositionDao dao = buildDao(false);
    List<DebtPosition> expected = List.of(buildDebtPosition());
    List<String> iuds = List.of("IUD-2");

    when(mp4JdbcTemplateMock.query(
      eq(FIND_CANCELLED_DEBT_POSITIONS_SQL),
      ArgumentMatchers.<MapSqlParameterSource>argThat(params ->
        "IPA2".equals(params.getValue("codIpaEnte"))
          && Boolean.FALSE.equals(params.getValue("skipCodIudFilter"))
          && List.of("IUD-2").equals(params.getValue("iuds"))
          && Boolean.TRUE.equals(params.getValue("skipDateFromFilter"))
          && params.hasValue("dateFrom")
          && params.getValue("dateFrom") == null
          && Boolean.TRUE.equals(params.getValue("skipDateToExclusiveFilter"))
          && params.hasValue("dateToExclusive")
          && params.getValue("dateToExclusive") == null
          && Boolean.TRUE.equals(params.getValue("skipGpdEnabledFilter"))
          && Integer.valueOf(Integer.MAX_VALUE).equals(params.getValue("limit"))
          && Integer.valueOf(0).equals(params.getValue("offset"))
      ),
      same(DebtPositionDao.DEBT_POSITION_ROW_MAPPER)
    )).thenReturn(expected);

    List<DebtPosition> result = dao.findCancelledDebtPositions("IPA2", iuds, null, null, Integer.MAX_VALUE, 0);

    assertEquals(expected, result);
  }

  @Test
  void givenEmptyIudsWhenFindDebtPositionsThenQueryMp4DatabaseWithoutIudFilter() {
    DebtPositionDao dao = buildDao(false);
    List<DebtPosition> expected = List.of(buildDebtPosition());

    when(mp4JdbcTemplateMock.query(
      eq(FIND_DEBT_POSITIONS_SQL),
      ArgumentMatchers.<MapSqlParameterSource>argThat(params ->
        "IPA1".equals(params.getValue("codIpaEnte"))
          && Boolean.TRUE.equals(params.getValue("skipCodIudFilter"))
          && Collections.singletonList(null).equals(params.getValue("iuds"))
          && Boolean.TRUE.equals(params.getValue("skipDateFromFilter"))
          && params.getValue("dateFrom") == null
          && Boolean.TRUE.equals(params.getValue("skipDateToExclusiveFilter"))
          && params.getValue("dateToExclusive") == null
          && Boolean.TRUE.equals(params.getValue("skipGpdEnabledFilter"))
          && Integer.valueOf(50).equals(params.getValue("limit"))
          && Integer.valueOf(0).equals(params.getValue("offset"))
      ),
      same(DebtPositionDao.DEBT_POSITION_ROW_MAPPER)
    )).thenReturn(expected);

    List<DebtPosition> result = dao.findDebtPositions("IPA1", List.of(), null, null, 50, 0);

    assertEquals(expected, result);
  }

  @Test
  void givenInvalidLimitWhenFindDebtPositionsThenThrowIllegalArgumentException() {
    DebtPositionDao dao = buildDao(false);
    List<String> iuds = List.of("IUD-1");

    assertThrows(
      IllegalArgumentException.class,
      () -> {
        dao.findDebtPositions("IPA1", iuds, null, null, 0, 0);
      },
      "limit must be greater than 0"
    );

  }

  @Test
  void givenEmptyCodIpaEnteWhenFindCancelledDebtPositionsThenThrowIllegalArgumentException() {
    DebtPositionDao dao = buildDao(false);

    IllegalArgumentException exception = assertThrows(
      IllegalArgumentException.class,
      () -> dao.findCancelledDebtPositions("", null, null, null, 10, 0)
    );

    assertEquals("codIpaEnte must not be blank", exception.getMessage());
  }

  private DebtPositionDao buildDao(boolean gpdEnabled) {
    when(sqlLoaderMock.load(DebtPositionDao.FIND_DEBT_POSITIONS_SQL_PATH)).thenReturn(FIND_DEBT_POSITIONS_SQL);
    when(sqlLoaderMock.load(DebtPositionDao.FIND_CANCELLED_DEBT_POSITIONS_SQL_PATH)).thenReturn(FIND_CANCELLED_DEBT_POSITIONS_SQL);
    return new DebtPositionDao(
      mp4JdbcTemplateMock,
      new ExtractorExportProperties(
        "./build", "./build", "12345678901", "IPA_CODE", gpdEnabled, Collections.emptyMap()
      ),
      sqlLoaderMock
    );
  }

  private DebtPosition buildDebtPosition() {
    return new DebtPosition(
      "IUPD-1",
      "description",
      LocalDate.of(2026, Month.JANUARY, 15),
      false,
      LocalDate.of(2026, Month.JANUARY, 16),
      1,
      "SINGLE_INSTALLMENT",
      "Pagamento Singolo Avviso",
      "IUD-1",
      "IUV-1",
      "F",
      "CF123",
      "John Doe",
      "Street",
      "10",
      "00100",
      "Rome",
      "RM",
      "IT",
      "john.doe@example.com",
      LocalDate.of(2026, Month.JANUARY, 20),
      BigDecimal.TEN,
      "TAX",
      "remittance",
      "metadata",
      true,
      "balance",
      false,
      "CFMAIN",
      "Main Entity",
      "IT60X0542811101000000123456",
      true,
      "CFENTE",
      "Ente",
      "IT60X0542811101000000123456",
      "causale",
      BigDecimal.ONE,
      "9/0101101IM/",
      LocalDate.of(2026, Month.JANUARY, 10).atStartOfDay(),
      LocalDate.of(2026, Month.JANUARY, 11).atStartOfDay()
    );
  }
}
