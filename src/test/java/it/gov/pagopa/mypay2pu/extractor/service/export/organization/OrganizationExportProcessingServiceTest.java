package it.gov.pagopa.mypay2pu.extractor.service.export.organization;

import it.gov.pagopa.mypay2pu.extractor.config.ExtractorExportProperties;
import it.gov.pagopa.mypay2pu.extractor.dao.OrganizationDao;
import it.gov.pagopa.mypay2pu.extractor.dto.ExportFileResult;
import it.gov.pagopa.mypay2pu.extractor.dto.export.PuOrganizationDTO;
import it.gov.pagopa.mypay2pu.extractor.dto.generated.ExtractionFilters;
import it.gov.pagopa.mypay2pu.extractor.dto.generated.ExtractionRequest;
import it.gov.pagopa.mypay2pu.extractor.dto.generated.MigrationFileType;
import it.gov.pagopa.mypay2pu.extractor.exception.CsvRowMappingException;
import it.gov.pagopa.mypay2pu.extractor.mapper.organization.OrganizationMapper;
import it.gov.pagopa.mypay2pu.extractor.model.mp4.Organization;
import it.gov.pagopa.mypay2pu.extractor.service.FileArchiverService;
import it.gov.pagopa.mypay2pu.extractor.service.export.BaseExportProcessingService;
import it.gov.pagopa.mypay2pu.extractor.service.export.CsvPartitionWriterService;
import it.gov.pagopa.mypay2pu.extractor.service.files.CsvService;
import it.gov.pagopa.mypay2pu.extractor.service.files.ZipFileService;
import it.gov.pagopa.mypay2pu.extractor.utils.ZipUtils;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationAdditionalLanguage;
import it.gov.pagopa.pu.organization.dto.generated.OrganizationStatus;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationExportProcessingServiceTest {

  @TempDir
  Path tempDir;

  @Mock
  private OrganizationDao organizationDaoMock;
  @Mock
  private OrganizationMapper organizationMapperMock;

  private OrganizationExportProcessingService service;

  @BeforeEach
  void setUp() {
    CsvService csvService = new CsvService(';', '"');
    service = new OrganizationExportProcessingService(
      organizationDaoMock,
      organizationMapperMock,
      csvService,
      new CsvPartitionWriterService(csvService),
      new FileArchiverService(false, "test-password", new ZipFileService()),
      Validation.buildDefaultValidatorFactory().getValidator(),
      exportProperties()
    );
  }

  @AfterEach
  void tearDown() {
    verifyNoMoreInteractions(organizationDaoMock, organizationMapperMock);
  }

  @Test
  void whenDataIsAvailableThenExportPagedOrganizationsToArchive() throws Exception {
    ExtractionRequest request = new ExtractionRequest(List.of("ORG_IPA", "ORG_IPA_2"), MigrationFileType.ORGANIZATIONS);
    Organization first = organization("first");
    Organization second = invalidOrganization();
    PuOrganizationDTO firstDto = dto("first");
    PuOrganizationDTO secondDto = invalidDto();
    when(organizationDaoMock.findByFilters(List.of("ORG_IPA", "ORG_IPA_2"), null, null, 2, 0)).thenReturn(List.of(first, second));
    when(organizationDaoMock.findByFilters(List.of("ORG_IPA", "ORG_IPA_2"), null, null, 2, 2)).thenReturn(List.of());
    when(organizationMapperMock.map(first)).thenReturn(firstDto);
    when(organizationMapperMock.map(second)).thenReturn(secondDto);

    ExportFileResult result = service.executeExport("BROKER_IPA", request);

    assertNull(result.error());
    assertEquals(2, result.files().size());
    String exportFileName = result.files().stream()
      .filter(fileName -> !fileName.contains(".errors."))
      .findFirst()
      .orElseThrow();
    String errorFileName = result.files().stream()
      .filter(fileName -> fileName.contains(".errors."))
      .findFirst()
      .orElseThrow();
    assertTrue(exportFileName.matches("BROKER_IPA-ORGANIZATIONS-\\d{14}-1_0\\.zip"));
    assertTrue(errorFileName.matches("BROKER_IPA-ORGANIZATIONS-\\d{14}-1_0\\.errors\\.zip"));

    Path exportArchivePath = tempDir.resolve("BROKER_IPA").resolve(exportFileName);
    Path errorArchivePath = tempDir.resolve("BROKER_IPA").resolve(errorFileName);
    assertTrue(Files.exists(exportArchivePath));
    assertTrue(Files.exists(errorArchivePath));

    List<String> exportArchiveEntries = ZipUtils.readZipEntries(exportArchivePath);
    assertEquals(1, exportArchiveEntries.size());
    assertTrue(exportArchiveEntries.get(0).matches("BROKER_IPA-ORGANIZATIONS-\\d{14}-1_0\\.csv"));

    List<String> errorArchiveEntries = ZipUtils.readZipEntries(errorArchivePath);
    assertEquals(1, errorArchiveEntries.size());
    assertTrue(errorArchiveEntries.get(0).matches("BROKER_IPA-ORGANIZATIONS-\\d{14}-1_0\\.errors\\.csv"));
    InOrder inOrder = inOrder(organizationDaoMock);
    inOrder.verify(organizationDaoMock).findByFilters(List.of("ORG_IPA", "ORG_IPA_2"), null, null, 2, 0);
    inOrder.verify(organizationDaoMock).findByFilters(List.of("ORG_IPA", "ORG_IPA_2"), null, null, 2, 2);
  }

  @Test
  void whenNoValidationErrorsThenArchiveContainsOnlyExportCsv() throws Exception {
    ExtractionRequest request = new ExtractionRequest(List.of("ORG_IPA"), MigrationFileType.ORGANIZATIONS);
    Organization first = organization("first");
    Organization second = organization("second");
    when(organizationDaoMock.findByFilters(List.of("ORG_IPA"), null, null, 2, 0)).thenReturn(List.of(first, second));
    when(organizationDaoMock.findByFilters(List.of("ORG_IPA"), null, null, 2, 2)).thenReturn(List.of());
    when(organizationMapperMock.map(first)).thenReturn(dto("first"));
    when(organizationMapperMock.map(second)).thenReturn(dto("second"));

    ExportFileResult result = service.executeExport("BROKER_IPA", request);

    assertNull(result.error());
    Path archivePath = tempDir.resolve("BROKER_IPA").resolve(result.files().get(0));
    List<String> archiveEntries = ZipUtils.readZipEntries(archivePath);
    assertEquals(1, archiveEntries.size());
    assertTrue(archiveEntries.get(0).matches("BROKER_IPA-ORGANIZATIONS-\\d{14}-1_0\\.csv"));

    InOrder inOrder = inOrder(organizationDaoMock);
    inOrder.verify(organizationDaoMock).findByFilters(List.of("ORG_IPA"), null, null, 2, 0);
    inOrder.verify(organizationDaoMock).findByFilters(List.of("ORG_IPA"), null, null, 2, 2);
  }

  @Test
  void givenLogicalKeyAndDatesWhenRetrieveDataThenUseLogicalKeyIpaCodesAndDates() {
    OffsetDateTime dateFrom = OffsetDateTime.parse("2026-01-10T00:00:00Z");
    OffsetDateTime dateTo = OffsetDateTime.parse("2026-01-12T00:00:00Z");
    ExtractionRequest request = new ExtractionRequest(
      List.of("REQUEST_IPA"),
      MigrationFileType.ORGANIZATIONS,
      null,
      new ExtractionFilters().logicalKey("KEY_IPA,KEY_IPA_2").dateFrom(dateFrom).dateTo(dateTo)
    );
    List<String> logicalKeyIpaCodes = List.of("KEY_IPA", "KEY_IPA_2");
    when(organizationDaoMock.findByFilters(logicalKeyIpaCodes, dateFrom, dateTo, 10, 0)).thenReturn(List.of());

    List<Organization> result = service.retrieveData(request, 10, 0);

    assertEquals(List.of(), result);
    verify(organizationDaoMock).findByFilters(logicalKeyIpaCodes, dateFrom, dateTo, 10, 0);
  }

  @Test
  void whenRowsExceedThresholdThenArchiveContainsCsvPartsInOrder() throws Exception {
    ExtractionRequest request = new ExtractionRequest(List.of("ORG_IPA"), MigrationFileType.ORGANIZATIONS);
    Organization first = organization("first");
    Organization second = organization("second");
    Organization third = organization("third");

    when(organizationDaoMock.findByFilters(List.of("ORG_IPA"), null, null, 2, 0)).thenReturn(List.of(first, second));
    when(organizationDaoMock.findByFilters(List.of("ORG_IPA"), null, null, 2, 2)).thenReturn(List.of(third));
    when(organizationMapperMock.map(first)).thenReturn(dto("first"));
    when(organizationMapperMock.map(second)).thenReturn(dto("second"));
    when(organizationMapperMock.map(third)).thenReturn(dto("third"));

    ExportFileResult result = service.executeExport("BROKER_IPA", request);

    assertNull(result.error());
    assertEquals(1, result.files().size());
    String exportFileName = result.files().get(0);
    assertTrue(exportFileName.matches("BROKER_IPA-ORGANIZATIONS-\\d{14}-1_0\\.zip"));

    Path exportArchivePath = tempDir.resolve("BROKER_IPA").resolve(exportFileName);
    assertTrue(Files.exists(exportArchivePath));

    List<String> exportArchiveEntries = ZipUtils.readZipEntries(exportArchivePath);
    assertEquals(2, exportArchiveEntries.size());
    assertTrue(exportArchiveEntries.get(0).matches("BROKER_IPA-ORGANIZATIONS-\\d{14}-part001-1_0\\.csv"));
    assertTrue(exportArchiveEntries.get(1).matches("BROKER_IPA-ORGANIZATIONS-\\d{14}-part002-1_0\\.csv"));

    InOrder inOrder = inOrder(organizationDaoMock);
    inOrder.verify(organizationDaoMock).findByFilters(List.of("ORG_IPA"), null, null, 2, 0);
    inOrder.verify(organizationDaoMock).findByFilters(List.of("ORG_IPA"), null, null, 2, 2);
  }

  @Test
  void whenRowMappingThrowsCsvRowMappingExceptionThenDiscardRowAndCompleteExportSuccessfully() {
    ExtractionRequest request = new ExtractionRequest(List.of("ORG_IPA"), MigrationFileType.ORGANIZATIONS);
    Organization first = organization("first");
    Organization second = organization("second");

    when(organizationDaoMock.findByFilters(List.of("ORG_IPA"), null, null, 2, 0)).thenReturn(List.of(first, second));
    when(organizationDaoMock.findByFilters(List.of("ORG_IPA"), null, null, 2, 2)).thenReturn(List.of());
    when(organizationMapperMock.map(first)).thenThrow(
      new CsvRowMappingException("EnumMapping", "status", "UNKNOWN", "Unrecognized value 'UNKNOWN'", null));
    when(organizationMapperMock.map(second)).thenReturn(dto("second"));

    ExportFileResult result = service.executeExport("BROKER_IPA", request);

    assertNull(result.error());
    assertEquals(2, result.files().size());
    String exportFileName = result.files().stream()
      .filter(fileName -> !fileName.contains(".errors."))
      .findFirst()
      .orElseThrow();
    String errorFileName = result.files().stream()
      .filter(fileName -> fileName.contains(".errors."))
      .findFirst()
      .orElseThrow();

    Path exportArchivePath = tempDir.resolve("BROKER_IPA").resolve(exportFileName);
    Path errorArchivePath = tempDir.resolve("BROKER_IPA").resolve(errorFileName);
    assertTrue(Files.exists(exportArchivePath));
    assertTrue(Files.exists(errorArchivePath));
  }

  @Test
  void whenRowMappingThrowsUnexpectedRuntimeExceptionThenDiscardRowAndCompleteExportSuccessfully() {
    ExtractionRequest request = new ExtractionRequest(List.of("ORG_IPA"), MigrationFileType.ORGANIZATIONS);
    Organization first = organization("first");

    when(organizationDaoMock.findByFilters(List.of("ORG_IPA"), null, null, 2, 0)).thenReturn(List.of(first));
    when(organizationMapperMock.map(first)).thenThrow(new RuntimeException("mapping failure"));

    ExportFileResult result = service.executeExport("BROKER_IPA", request);

    assertNull(result.error());
    assertEquals(2, result.files().size());
    assertTrue(result.files().stream().anyMatch(fileName -> fileName.contains(".errors.")));
  }

  @Test
  void whenCheckingSuperclassThenServiceIsAggregated() {
    assertEquals(BaseExportProcessingService.class, service.getClass().getSuperclass());
  }

  private ExtractorExportProperties exportProperties() {
    return new ExtractorExportProperties(
      tempDir.toString(),
      tempDir.toString(),
      "12345678901",
      "BROKER_IPA",
      Map.of(MigrationFileType.ORGANIZATIONS, new ExtractorExportProperties.FileTypeConfiguration(2))
    );
  }

  private Organization organization(String suffix) {
    return new Organization(
      "ORG_IPA", "12345678901", suffix, "TYPE", "mail@example.com",
      null, null, null, null, null, "ACTIVE", null, null, false, false, false, null
    );
  }

  private PuOrganizationDTO dto(String suffix) {
    return PuOrganizationDTO.builder()
      .ipaCode("ORG_IPA")
      .orgFiscalCode("12345678901")
      .orgName(suffix)
      .flagNotifyIo(false)
      .flagNotifyOutcomePush(false)
      .status(OrganizationStatus.ACTIVE)
      .brokerCf("12345678901")
      .brokerIpaCode("BROKER_IPA")
      .flagTreasury("false")
      .build();
  }

  private Organization invalidOrganization() {
    return new Organization(
      "ORG_IPA", "NOT_A_FISCAL_CODE", "", "TYPE", "not-an-email",
      "invalid-iban", null, "999", "abcde", null, "ACTIVE", "TOOLONG",
      null, false, false, false, null
    );
  }

  private PuOrganizationDTO invalidDto() {
    return PuOrganizationDTO.builder()
      .ipaCode("ORG_IPA")
      .orgFiscalCode("NOT_A_FISCAL_CODE")
      .orgName("")
      .orgTypeCode("TYPE")
      .orgEmail("not-an-email")
      .iban("invalid-iban")
      .segregationCode("999")
      .cbillInterBankCode("abcde")
      .additionalLanguage(OrganizationAdditionalLanguage.EN)
      .flagNotifyIo(false)
      .flagNotifyOutcomePush(false)
      .status(OrganizationStatus.ACTIVE)
      .brokerCf("12345678901")
      .brokerIpaCode("BROKER_IPA")
      .flagTreasury("false")
      .build();
  }
}
