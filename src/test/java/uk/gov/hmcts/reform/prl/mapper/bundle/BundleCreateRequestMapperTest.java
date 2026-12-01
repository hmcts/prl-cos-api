package uk.gov.hmcts.reform.prl.mapper.bundle;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import uk.gov.hmcts.reform.prl.constants.PrlAppsConstants;
import uk.gov.hmcts.reform.prl.enums.DocTypeOtherDocumentsEnum;
import uk.gov.hmcts.reform.prl.enums.FurtherEvidenceDocumentType;
import uk.gov.hmcts.reform.prl.enums.State;
import uk.gov.hmcts.reform.prl.enums.bundle.BundlingDocGroupEnum;
import uk.gov.hmcts.reform.prl.enums.managedocuments.DocumentPartyEnum;
import uk.gov.hmcts.reform.prl.models.Element;
import uk.gov.hmcts.reform.prl.models.OrderDetails;
import uk.gov.hmcts.reform.prl.models.OtherOrderDetails;
import uk.gov.hmcts.reform.prl.models.common.dynamic.DynamicList;
import uk.gov.hmcts.reform.prl.models.common.dynamic.DynamicListElement;
import uk.gov.hmcts.reform.prl.models.complextypes.FL401OtherProceedingDetails;
import uk.gov.hmcts.reform.prl.models.complextypes.FL401Proceedings;
import uk.gov.hmcts.reform.prl.models.complextypes.FurtherEvidence;
import uk.gov.hmcts.reform.prl.models.complextypes.OtherDocuments;
import uk.gov.hmcts.reform.prl.models.complextypes.ProceedingDetails;
import uk.gov.hmcts.reform.prl.models.complextypes.QuarantineLegalDoc;
import uk.gov.hmcts.reform.prl.models.complextypes.citizen.documents.ResponseDocuments;
import uk.gov.hmcts.reform.prl.models.complextypes.citizen.documents.UploadedDocuments;
import uk.gov.hmcts.reform.prl.models.complextypes.managedocuments.ManageDocuments;
import uk.gov.hmcts.reform.prl.models.documents.Document;
import uk.gov.hmcts.reform.prl.models.dto.bundle.BundleCreateRequest;
import uk.gov.hmcts.reform.prl.models.dto.bundle.BundlingInformation;
import uk.gov.hmcts.reform.prl.models.dto.bundle.BundlingRequestDocument;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;
import uk.gov.hmcts.reform.prl.models.dto.ccd.DocumentManagementDetails;
import uk.gov.hmcts.reform.prl.models.dto.ccd.MiamDetails;
import uk.gov.hmcts.reform.prl.models.dto.ccd.ReviewDocuments;
import uk.gov.hmcts.reform.prl.models.dto.hearings.CaseHearing;
import uk.gov.hmcts.reform.prl.models.dto.hearings.HearingDaySchedule;
import uk.gov.hmcts.reform.prl.models.dto.hearings.Hearings;
import uk.gov.hmcts.reform.prl.services.CaseNameService;
import uk.gov.hmcts.reform.prl.services.CourtPrefixDataLoader;
import uk.gov.hmcts.reform.prl.services.FeatureToggleService;
import uk.gov.hmcts.reform.prl.utils.ElementUtils;
import uk.gov.hmcts.reform.prl.utils.csv.CsvReader;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.prl.constants.ManageDocumentsCategoryConstants.FM5_STATEMENTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.ANY_OTHER_DOCUMENTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.APPLICANT_C1A_RESPONSE;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.CAFCASS_OTHER_DOCUMENTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.CAFCASS_REPORTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.CANCELLED;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.CASE_SUMMARY;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.DNA_REPORTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.DRUG_AND_ALCOHOL_TESTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.EXPERT_REPORTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.GUARDIAN_REPORT;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.LA_OTHER_DOCUMENTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.LETTERS_FROM_SCHOOL;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.LISTED;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.MAGISTRATES_FACTS_AND_REASONS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.MAIL_SCREENSHOTS_MEDIA_FILES;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.MEDICAL_RECORDS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.MEDICAL_REPORTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.MIAM_CERTIFICATE;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.OTHER_WITNESS_STATEMENTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.PATERNITY_TEST_REPORTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.POLICE_DISCLOSURES;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.POLICE_REPORTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.PREVIOUS_ORDERS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.RESPONDENT_C1A_RESPONSE;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.RESULTS_OF_HAIR_STRAND_BLOOD_TESTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.SAFEGUARDING_LETTER;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.SECTION_37_REPORT;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.SECTION_7_REPORT;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.SOLICITOR_RESPONDENT_APPLCATION;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.SOLICITOR_RESPONDENT_C1A_APPLCATION;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.SPECIAL_GUARDIANSHIP_REPORT;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.TRANSCRIPTS_OF_JUDGEMENTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.YOUR_POSITION_STATEMENTS;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.YOUR_WITNESS_STATEMENTS;
import static uk.gov.hmcts.reform.prl.enums.LanguagePreference.english;
import static uk.gov.hmcts.reform.prl.enums.RestrictToCafcassHmcts.restrictToGroup;
import static uk.gov.hmcts.reform.prl.enums.YesOrNo.No;
import static uk.gov.hmcts.reform.prl.enums.YesOrNo.Yes;
import static uk.gov.hmcts.reform.prl.utils.CommonUtils.getBundleDateTime;
import static uk.gov.hmcts.reform.prl.utils.ElementUtils.element;
import static uk.gov.hmcts.reform.prl.utils.ElementUtils.wrapElements;


@RunWith(MockitoJUnitRunner.class)
public class BundleCreateRequestMapperTest {

    private HearingDetailsMapperUtil hearingDetailsMapperUtil;

    private BundleCreateRequestMapper bundleCreateRequestMapper;

    private LocalDateTime futureHearingDateTime;

    private CaseNameService caseNameService;

    private FeatureToggleService featureToggleService;

    private CourtPrefixDataLoader courtPrefixDataLoader;

    private ObjectMapper objectMapper;

    @Before
    public void setUp() {
        hearingDetailsMapperUtil = new HearingDetailsMapperUtil();
        featureToggleService = mock(FeatureToggleService.class);

        courtPrefixDataLoader = new CourtPrefixDataLoader(new CsvReader());
        objectMapper = new ObjectMapper();
        caseNameService = new CaseNameService(featureToggleService, courtPrefixDataLoader, objectMapper);
        bundleCreateRequestMapper = new BundleCreateRequestMapper(hearingDetailsMapperUtil, caseNameService);
        futureHearingDateTime = LocalDateTime.now().plusDays(7);
    }

    @Test
    public void testAddOtherDocument_excludesRedactedByUrl() {
        Document redactedDoc = Document.builder()
            .documentUrl(BundleCreateRequestMapper.REDACTED_DOCUMENT_URL)
            .documentBinaryUrl("someBinaryUrl")
            .documentFileName("file.pdf")
            .build();
        BundlingRequestDocument brd = BundlingRequestDocument.builder().documentLink(redactedDoc).documentFileName("file.pdf").build();
        List<Element<BundlingRequestDocument>> allOtherDocuments = new ArrayList<>();
        Element<BundlingRequestDocument> element = ElementUtils.element(brd);
        bundleCreateRequestMapper.addOtherDocument(allOtherDocuments, element);
        assertTrue(allOtherDocuments.isEmpty());
    }

    @Test
    public void testAddOtherDocument_excludesRedactedByBinaryUrl() {
        Document redactedDoc = Document.builder()
            .documentUrl("someUrl")
            .documentBinaryUrl(BundleCreateRequestMapper.REDACTED_DOCUMENT_URL_BINARY)
            .documentFileName("file.pdf")
            .build();
        BundlingRequestDocument brd = BundlingRequestDocument.builder().documentLink(redactedDoc).documentFileName("file.pdf").build();
        List<Element<BundlingRequestDocument>> allOtherDocuments = new ArrayList<>();
        Element<BundlingRequestDocument> element = ElementUtils.element(brd);
        bundleCreateRequestMapper.addOtherDocument(allOtherDocuments, element);
        assertTrue(allOtherDocuments.isEmpty());
    }

    @Test
    public void testAddOtherDocument_excludesRedactedByFileName() {
        Document redactedDoc = Document.builder()
            .documentUrl("someUrl")
            .documentBinaryUrl("someBinaryUrl")
            .documentFileName("*redacted*")
            .build();
        BundlingRequestDocument brd = BundlingRequestDocument.builder().documentLink(redactedDoc).documentFileName("redacted-file.pdf").build();
        List<Element<BundlingRequestDocument>> allOtherDocuments = new ArrayList<>();
        Element<BundlingRequestDocument> element = ElementUtils.element(brd);
        bundleCreateRequestMapper.addOtherDocument(allOtherDocuments, element);
        assertTrue(allOtherDocuments.isEmpty());
    }

    @Test
    public void testAddOtherDocument_includesValidDocument() {
        Document validDoc = Document.builder()
            .documentUrl("validUrl")
            .documentBinaryUrl("validBinaryUrl")
            .documentFileName("valid-file.pdf")
            .build();
        BundlingRequestDocument brd = BundlingRequestDocument.builder().documentLink(validDoc).documentFileName("valid-file.pdf").build();
        List<Element<BundlingRequestDocument>> allOtherDocuments = new ArrayList<>();
        Element<BundlingRequestDocument> element = ElementUtils.element(brd);
        bundleCreateRequestMapper.addOtherDocument(allOtherDocuments, element);
        assertEquals(1, allOtherDocuments.size());
    }

    @Test
    public void testMapAllOtherDocuments_withAllBranches() {
        CaseData caseData = CaseData.builder()
            .fl401UploadSupportDocuments(List.of(ElementUtils.element(Document.builder().documentUrl("validUrl")
                                                                          .documentBinaryUrl("validBinaryUrl")
                                                                          .documentFileName("valid-file.pdf").build())))
            .fl401UploadWitnessDocuments(List.of(ElementUtils.element(Document.builder().documentUrl("validUrl")
                                                                          .documentBinaryUrl("validBinaryUrl")
                                                                          .documentFileName("valid-file.pdf").build())))
            .fl401OtherProceedingDetails(FL401OtherProceedingDetails
                                             .builder()
                                             .fl401OtherProceedings(
                                                 List.of(ElementUtils
                                                             .element(FL401Proceedings.builder()
                                                                          .uploadRelevantOrder(Document.builder()
                                                                                                   .documentUrl("validUrl")
                                                                                                   .documentBinaryUrl("validBinaryUrl")
                                                                                                   .documentFileName("valid-file.pdf")
                                                                                                   .build()).build()))).build())
            .existingProceedingsWithDoc(
                List.of(ElementUtils.element(ProceedingDetails
                                                 .builder()
                                                 .uploadRelevantOrder(Document.builder()
                                                                          .documentUrl("validUrl")
                                                                          .documentBinaryUrl("validBinaryUrl")
                                                                          .documentFileName("valid-file.pdf")
                                                                          .build()).build())))
            .furtherEvidences(List.of(ElementUtils.element(FurtherEvidence
                                                               .builder()
                                                               .typeOfDocumentFurtherEvidence(FurtherEvidenceDocumentType.miamCertificate)
                                                               .documentFurtherEvidence(Document
                                                                                            .builder()
                                                                                            .documentUrl("validUrl")
                                                                                            .documentBinaryUrl("validBinaryUrl")
                                                                                            .documentFileName("valid-file.pdf")
                                                                                            .build())
                                                               .restrictCheckboxFurtherEvidence(new ArrayList<>()).build())))
            .miamDetails(MiamDetails
                             .builder()
                             .miamCertificationDocumentUpload(Document
                                                                  .builder()
                                                                  .documentUrl("validUrl")
                                                                  .documentBinaryUrl("validBinaryUrl")
                                                                  .documentFileName("valid-file.pdf").build()).build())
            .reviewDocuments(ReviewDocuments.builder().courtStaffUploadDocListDocTab(new ArrayList<>()).build())
            .build();
        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);
        assertFalse(result.isEmpty());
    }

    @Test
    public void testMapOrdersFromCaseData_excludesRedactedOrderDocuments() {
        OrderDetails orderDetails = OrderDetails.builder()
            .orderDocument(Document.builder().documentUrl(BundleCreateRequestMapper.REDACTED_DOCUMENT_URL)
                               .documentBinaryUrl("validBinaryUrl").documentFileName("valid-file.pdf").build())
            .orderDocumentWelsh(Document.builder().documentUrl("validUrl").documentBinaryUrl(BundleCreateRequestMapper.REDACTED_DOCUMENT_URL_BINARY)
                                    .documentFileName("valid-file.pdf").build())
            .build();
        List<Element<OrderDetails>> orders = new ArrayList<>(List.of(ElementUtils.element(orderDetails)));
        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapOrdersFromCaseData(orders);
        assertTrue(result.isEmpty());
    }

    @Test
    public void testMapOrdersFromCaseData_includesValidOrderDocuments() {
        OrderDetails orderDetails = OrderDetails.builder()
            .orderDocument(Document.builder().documentUrl("validUrl").documentBinaryUrl("validBinaryUrl")
                               .documentFileName("valid-file.pdf").build())
            .orderDocumentWelsh(Document.builder().documentUrl("validUrl2").documentBinaryUrl("validBinaryUrl2")
                                    .documentFileName("valid-file2.pdf").build())
            .build();
        List<Element<OrderDetails>> orders = new ArrayList<>(List.of(ElementUtils.element(orderDetails)));
        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapOrdersFromCaseData(orders);
        assertEquals(2, result.size());
        assertEquals("valid-file.pdf", result.get(0).getValue().getDocumentFileName());
        assertEquals("valid-file2.pdf", result.get(1).getValue().getDocumentFileName());
    }

    @Test
    public void testMapOrdersFromCaseData_includesOrderTitleAndMadeDateForBundleIndex() {
        OrderDetails orderDetails = OrderDetails.builder()
            .orderTypeId("Directions on issue")
            .otherDetails(OtherOrderDetails.builder().orderMadeDate("5 Aug 2026").build())
            .orderDocument(Document.builder().documentUrl("validUrl").documentBinaryUrl("validBinaryUrl")
                               .documentFileName("valid-file.pdf").build())
            .orderDocumentWelsh(Document.builder().documentUrl("validUrl2").documentBinaryUrl("validBinaryUrl2")
                                    .documentFileName("valid-file2.pdf").build())
            .build();
        List<Element<OrderDetails>> orders = new ArrayList<>(List.of(ElementUtils.element(orderDetails)));
        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapOrdersFromCaseData(orders);
        assertEquals(2, result.size());
        assertEquals("valid-file.pdf : 05-08-26", result.get(0).getValue().getDocumentFileName());
        assertEquals("valid-file2.pdf : 05-08-26", result.get(1).getValue().getDocumentFileName());
    }

    @Test
    public void testMapApplicationsFromFurtherEvidences_withRestrictCheckbox() {
        FurtherEvidence restrictedEvidence = FurtherEvidence.builder()
            .typeOfDocumentFurtherEvidence(FurtherEvidenceDocumentType.miamCertificate)
            .documentFurtherEvidence(Document.builder().documentUrl("validUrl").documentBinaryUrl("validBinaryUrl")
                                         .documentFileName("valid-file.pdf").build())
            .restrictCheckboxFurtherEvidence(List.of(restrictToGroup))
            .build();
        List<Element<FurtherEvidence>> furtherEvidences = List.of(ElementUtils.element(restrictedEvidence));
        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapApplicationsFromFurtherEvidences(furtherEvidences);
        assertTrue(result.isEmpty());

    }

    @Test
    public void testMapApplicationsFromFurtherEvidences_withMiamCertificateAndPreviousOrders() {
        FurtherEvidence miamEvidence = FurtherEvidence.builder()
            .typeOfDocumentFurtherEvidence(FurtherEvidenceDocumentType.miamCertificate)
            .documentFurtherEvidence(Document.builder().documentUrl("validUrl").documentBinaryUrl("validBinaryUrl")
                                         .documentFileName("valid-file.pdf").build())
            .restrictCheckboxFurtherEvidence(new ArrayList<>())
            .build();
        FurtherEvidence previousOrdersEvidence = FurtherEvidence.builder()
            .typeOfDocumentFurtherEvidence(FurtherEvidenceDocumentType.previousOrders)
            .documentFurtherEvidence(Document.builder().documentUrl("validUrl2").documentBinaryUrl("validBinaryUrl2")
                                         .documentFileName("valid-file2.pdf").build())
            .restrictCheckboxFurtherEvidence(new ArrayList<>())
            .build();
        List<Element<FurtherEvidence>> furtherEvidences = List.of(ElementUtils.element(miamEvidence), ElementUtils.element(previousOrdersEvidence));
        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapApplicationsFromFurtherEvidences(furtherEvidences);
        assertEquals(2, result.size());
    }

    @Test
    public void testMapMiamDetails_withBothCertificates() {
        MiamDetails miamDetails = MiamDetails.builder()
            .miamCertificationDocumentUpload(Document.builder().documentUrl("validUrl").documentBinaryUrl("validBinaryUrl")
                                                 .documentFileName("valid-file.pdf").build())
            .miamCertificationDocumentUpload1(Document.builder().documentUrl("validUrl2").documentBinaryUrl("validBinaryUrl2")
                                                  .documentFileName("valid-file2.pdf").build())
            .build();
        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapMiamDetails(miamDetails);
        assertEquals(2, result.size());
    }

    @Test
    public void testMapMiamDetails_withNoCertificates() {
        MiamDetails miamDetails = MiamDetails.builder().build();
        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapMiamDetails(miamDetails);
        assertTrue(result.isEmpty());
    }

    @Test
    public void testMapC7DocumentsFromCaseData_emptyAndNonEmpty() {
        List<Element<ResponseDocuments>> emptyList = new ArrayList<>();
        List<BundlingRequestDocument> resultEmpty = bundleCreateRequestMapper.mapC7DocumentsFromCaseData(emptyList);
        assertTrue(resultEmpty.isEmpty());

        ResponseDocuments responseDoc = ResponseDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("validUrl").documentBinaryUrl("validBinaryUrl")
                                 .documentFileName("valid-file.pdf").build())
            .build();
        List<Element<ResponseDocuments>> nonEmptyList = List.of(ElementUtils.element(responseDoc));
        List<BundlingRequestDocument> resultNonEmpty = bundleCreateRequestMapper.mapC7DocumentsFromCaseData(nonEmptyList);
        assertEquals(1, resultNonEmpty.size());
    }




    @Test
    public void testBundleCreateRequestMapper() {
        List<FurtherEvidence> furtherEvidences = new ArrayList<>();
        furtherEvidences.add(FurtherEvidence.builder().typeOfDocumentFurtherEvidence(FurtherEvidenceDocumentType.miamCertificate)
            .documentFurtherEvidence(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("Sample1.pdf").build())
            .restrictCheckboxFurtherEvidence(new ArrayList<>()).build());

        furtherEvidences.add(FurtherEvidence.builder().typeOfDocumentFurtherEvidence(FurtherEvidenceDocumentType.previousOrders)
            .documentFurtherEvidence(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("Sample1.pdf").build())
            .restrictCheckboxFurtherEvidence(new ArrayList<>()).build());

        List<OtherDocuments> otherDocuments = new ArrayList<>();
        otherDocuments.add(OtherDocuments.builder().documentName("Application docu")
            .documentOther(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("Sample2.pdf").build()).documentTypeOther(
                DocTypeOtherDocumentsEnum.applicantStatement).restrictCheckboxOtherDocuments(new ArrayList<>()).build());

        List<OrderDetails> orders = new ArrayList<>();
        String redactedUrl = BundleCreateRequestMapper.REDACTED_DOCUMENT_URL;
        String redactedUrlBinary = BundleCreateRequestMapper.REDACTED_DOCUMENT_URL_BINARY;
        orders.add(OrderDetails.builder().orderType("orders")
                       .orderDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName(
                           "Order.pdf").build())
                       .orderDocument(Document.builder().documentUrl(redactedUrl).documentBinaryUrl(redactedUrlBinary).documentFileName(
                           "*Redacted*").build())
                       .orderDocumentWelsh(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName(
                           "welshOrder.pdf").build())
                       .orderDocumentWelsh(Document.builder().documentUrl(redactedUrl).documentBinaryUrl(
                           redactedUrlBinary).documentFileName(
                           BundleCreateRequestMapper.REDACTED_DOCUMENT_FILE_NAME).build())
                       .build());

        List<ResponseDocuments> citizenC7uploadedDocs = new ArrayList<>();
        citizenC7uploadedDocs.add(ResponseDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("C7Document.pdf").build()).build());

        List<UploadedDocuments> uploadedDocuments = new ArrayList<>();
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("PositionStatement.pdf").build())
            .documentType(YOUR_POSITION_STATEMENTS).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("PositionStatement.pdf").build())
            .documentType(YOUR_POSITION_STATEMENTS).isApplicant("Yes").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("WitnessStatement.pdf").build())
            .documentType(YOUR_WITNESS_STATEMENTS).isApplicant("Yes").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("WitnessStatement.pdf").build())
            .documentType(YOUR_WITNESS_STATEMENTS).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("LettersFromSchool.pdf").build())
            .documentType(LETTERS_FROM_SCHOOL).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("LettersFromSchool.pdf").build())
            .documentType(LETTERS_FROM_SCHOOL).isApplicant("Yes").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("LettersFromSchool.pdf").build())
            .documentType(EXPERT_REPORTS).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("CAFCASSReports.pdf").build())
            .documentType(CAFCASS_REPORTS).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("OtherWitnessDocuments.pdf").build())
            .documentType(OTHER_WITNESS_STATEMENTS).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("MedicalRecords.pdf").build())
            .documentType(MEDICAL_RECORDS).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("MedicalReports.pdf").build())
            .documentType(MEDICAL_REPORTS).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("PaternityReports.pdf").build())
            .documentType(PATERNITY_TEST_REPORTS).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("DrugAndAlchol.pdf").build())
            .documentType(DRUG_AND_ALCOHOL_TESTS).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("PoliceReports.pdf").build())
            .documentType(POLICE_REPORTS).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("MediaScreenshots.pdf").build())
            .documentType(MAIL_SCREENSHOTS_MEDIA_FILES).isApplicant("No").build());
        uploadedDocuments.add(UploadedDocuments.builder()
            .citizenDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("MediaScreenshots.pdf").build())
            .documentType(MAIL_SCREENSHOTS_MEDIA_FILES).isApplicant("Yes").build());
        List<Document> fl401UploadWitnessDocuments = new ArrayList<>();
        fl401UploadWitnessDocuments.add(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("witnessDoc.pdf").build());

        List<Document> fl401UploadSupportingDocuments = new ArrayList<>();
        fl401UploadSupportingDocuments.add(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("supportingDoc.pdf")
            .build());

        List<ManageDocuments> otherManageDocuments = new ArrayList<>();
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("position.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder().value(DynamicListElement.defaultListItem("Position statements"))
                                                             .build())
                                     .documentParty(DocumentPartyEnum.APPLICANT)
                                    .build());
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("witness.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder()
                                                             .value(DynamicListElement.defaultListItem("Your witness statements")).build())
                                     .documentParty(DocumentPartyEnum.APPLICANT).build());
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("otherwitness.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder()
                                                             .value(DynamicListElement.defaultListItem("Other witness Statements")).build())
                                     .documentParty(DocumentPartyEnum.APPLICANT)
                                     .build());
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("otherwitness.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder().value(DynamicListElement.defaultListItem("Medical reports"))
                                                             .build())
                                     .documentParty(DocumentPartyEnum.APPLICANT)
                                     .build());
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("otherwitness.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder().value(DynamicListElement.defaultListItem("Medical Records"))
                                                             .build())
                                     .documentParty(DocumentPartyEnum.APPLICANT)
                                     .build());
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("otherwitness.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder().value(DynamicListElement.defaultListItem("Paternity test reports"))
                                                             .build())
                                     .documentParty(DocumentPartyEnum.APPLICANT)
                                     .build());
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("otherwitness.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder()
                                                             .value(DynamicListElement.defaultListItem("Drug and alcohol test (toxicology)"))
                                                             .build())
                                     .documentParty(DocumentPartyEnum.APPLICANT)
                                     .build());
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("otherwitness.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder().value(DynamicListElement.defaultListItem("Police report"))
                                                             .build())
                                     .documentParty(DocumentPartyEnum.APPLICANT)
                                     .build());
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("otherwitness.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder().value(DynamicListElement.defaultListItem("Cafcass reports"))
                                                             .build())
                                     .documentParty(DocumentPartyEnum.APPLICANT)
                                     .build());
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("otherwitness.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder().value(DynamicListElement.defaultListItem("Expert reports"))
                                                             .build())
                                     .documentParty(DocumentPartyEnum.APPLICANT)
                                     .build());
        otherManageDocuments.add(ManageDocuments.builder()
                                     .document(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("otherwitness.pdf")
                                                   .build())
                                     .documentCategories(DynamicList.builder().value(DynamicListElement.defaultListItem("Applicant's statements"))
                                                             .build())
                                     .documentParty(DocumentPartyEnum.APPLICANT)
                                     .build());

        QuarantineLegalDoc respStatement = QuarantineLegalDoc.builder()
            .respondentStatementsDocument(Document.builder().documentFileName("respondentStatements").build())
            .documentParty("Respondent").categoryName("Respondent's statements").categoryId("respondentStatements").build();
        List<Element<QuarantineLegalDoc>> courtStaffDoc = new ArrayList<>();
        courtStaffDoc.add(element(respStatement));

        QuarantineLegalDoc applStatement = QuarantineLegalDoc.builder()
            .applicantStatementsDocument(Document.builder().documentFileName("applicantStatements").build())
            .documentParty("Applicant").categoryName("Applicant's statements").categoryId("applicantStatements").build();
        courtStaffDoc.add(element(applStatement));

        QuarantineLegalDoc policeReport = QuarantineLegalDoc.builder()
            .policeReportDocument(Document.builder().documentFileName("policeReport").build())
            .documentParty("Applicant").categoryName("Police report").categoryId("policeReport").build();
        courtStaffDoc.add(element(policeReport));

        List<Element<QuarantineLegalDoc>> citizenDoc = new ArrayList<>();
        QuarantineLegalDoc drugTest = QuarantineLegalDoc.builder()
            .drugAndAlcoholTestDocument(Document.builder().documentFileName("drugTest").build())
            .documentParty("Applicant").categoryName("Drug and alcohol test (toxicology)").categoryId("drugAndAlcoholTest(toxicology)").build();
        citizenDoc.add(element(drugTest));

        QuarantineLegalDoc medicalRecords = QuarantineLegalDoc.builder()
            .medicalRecordsDocument(Document.builder().documentFileName("medicalRecords").build())
            .documentParty("Applicant").categoryName("Medical records").categoryId("medicalRecords").build();
        courtStaffDoc.add(element(medicalRecords));

        QuarantineLegalDoc medicalReports = QuarantineLegalDoc.builder()
            .medicalReportsDocument(Document.builder().documentFileName("medicalReports").build())
            .documentParty("Applicant").categoryName("Medical reports").categoryId("medicalReports").build();
        courtStaffDoc.add(element(medicalReports));

        QuarantineLegalDoc witnessStmnts = QuarantineLegalDoc.builder()
            .otherWitnessStatementsDocument(Document.builder().documentFileName("witnessStmnts").build())
            .documentParty("Applicant").categoryName("Other witness statements").categoryId("otherWitnessStatements").build();
        courtStaffDoc.add(element(witnessStmnts));

        QuarantineLegalDoc positionStmnts = QuarantineLegalDoc.builder()
            .positionStatementsDocument(Document.builder().documentFileName("positionStmnts").build())
            .documentParty("Applicant").categoryName("Position statements").categoryId("positionStatements").build();
        courtStaffDoc.add(element(positionStmnts));

        QuarantineLegalDoc dnaReports = QuarantineLegalDoc.builder()
            .dnaReportsExpertReportDocument(Document.builder().documentFileName("DNAReports").build())
            .documentParty("Applicant").categoryName(DNA_REPORTS).categoryId("DNAReports_expertReport").build();
        courtStaffDoc.add(element(dnaReports));

        List<Element<QuarantineLegalDoc>> legalProfDoc = new ArrayList<>();
        QuarantineLegalDoc resultsOfHairStrandBloodTests = QuarantineLegalDoc.builder()
            .resultsOfHairStrandBloodTestsDocument(Document.builder().documentFileName("resultsOfHairStrandBloodTests").build())
            .documentParty("Applicant").categoryName(RESULTS_OF_HAIR_STRAND_BLOOD_TESTS).categoryId("resultsOfHairStrandBloodTests").build();
        legalProfDoc.add(element(resultsOfHairStrandBloodTests));

        QuarantineLegalDoc policeDisclosures = QuarantineLegalDoc.builder()
            .policeDisclosuresDocument(Document.builder().documentFileName("policeDisclosures").build())
            .documentParty("Applicant").categoryName(POLICE_DISCLOSURES).categoryId("policeDisclosures").build();
        courtStaffDoc.add(element(policeDisclosures));

        QuarantineLegalDoc applicantC1AResponse = QuarantineLegalDoc.builder()
            .applicantC1AResponseDocument(Document.builder().documentFileName("applicantC1AResponse").build())
            .documentParty("Applicant").categoryName(APPLICANT_C1A_RESPONSE).categoryId("applicantC1AResponse").build();
        courtStaffDoc.add(element(applicantC1AResponse));

        QuarantineLegalDoc caseSummary = QuarantineLegalDoc.builder()
            .caseSummaryDocument(Document.builder().documentFileName("caseSummary").build())
            .documentParty("Court").categoryName(CASE_SUMMARY).categoryId("caseSummary").build();
        courtStaffDoc.add(element(caseSummary));

        QuarantineLegalDoc transcriptsOfJudgements = QuarantineLegalDoc.builder()
            .transcriptsOfJudgementsDocument(Document.builder().documentFileName("transcriptsOfJudgements").build())
            .documentParty("Court").categoryName(TRANSCRIPTS_OF_JUDGEMENTS).categoryId("transcriptsOfJudgements").build();
        courtStaffDoc.add(element(transcriptsOfJudgements));

        QuarantineLegalDoc magistratesFactsAndReasons = QuarantineLegalDoc.builder()
            .magistratesFactsAndReasonsDocument(Document.builder().documentFileName("magistratesFactsAndReasons").build())
            .documentParty("Court").categoryName(MAGISTRATES_FACTS_AND_REASONS).categoryId("magistratesFactsAndReasons").build();
        courtStaffDoc.add(element(magistratesFactsAndReasons));

        List<Element<QuarantineLegalDoc>> cafcassDoc = new ArrayList<>();
        QuarantineLegalDoc safeGuardingLetter = QuarantineLegalDoc.builder()
            .safeguardingLetterDocument(Document.builder().documentFileName("safeGuardingLetter").build())
            .documentParty("Cafcass Cymru").categoryName(SAFEGUARDING_LETTER).categoryId("safeguardingLetter").build();
        cafcassDoc.add(element(safeGuardingLetter));

        QuarantineLegalDoc section7Report = QuarantineLegalDoc.builder()
            .section7ReportDocument(Document.builder().documentFileName("section7Report").build())
            .documentParty("Cafcass Cymru").categoryName(SECTION_7_REPORT).categoryId("section7Report").build();
        courtStaffDoc.add(element(section7Report));

        QuarantineLegalDoc guardianReport = QuarantineLegalDoc.builder()
            .guardianReportDocument(Document.builder().documentFileName("guardianReport").build())
            .documentParty("Cafcass Cymru").categoryName(GUARDIAN_REPORT).categoryId("guardianReport").build();
        courtStaffDoc.add(element(guardianReport));

        QuarantineLegalDoc specialGuardianshipReport = QuarantineLegalDoc.builder()
            .specialGuardianshipReportDocument(Document.builder().documentFileName("specialGuardianshipReport").build())
            .documentParty("Cafcass Cymru").categoryName(SPECIAL_GUARDIANSHIP_REPORT).categoryId("specialGuardianshipReport").build();
        courtStaffDoc.add(element(specialGuardianshipReport));

        QuarantineLegalDoc section37Report = QuarantineLegalDoc.builder()
            .section37ReportDocument(Document.builder().documentFileName("section37Report").build())
            .documentParty("Cafcass Cymru").categoryName(SECTION_37_REPORT).categoryId("section37Report").build();
        courtStaffDoc.add(element(section37Report));

        QuarantineLegalDoc cafcassOtherDocuments = QuarantineLegalDoc.builder()
            .otherDocsDocument(Document.builder().documentFileName("otherDocuments").build())
            .documentParty("Cafcass Cymru").categoryName(CAFCASS_OTHER_DOCUMENTS).categoryId("otherDocs").build();
        courtStaffDoc.add(element(cafcassOtherDocuments));

        QuarantineLegalDoc laSection37Report = QuarantineLegalDoc.builder()
            .sec37ReportDocument(Document.builder().documentFileName("laSection37Report").build())
            .documentParty("Local Authority").categoryName(SECTION_37_REPORT).categoryId("sec37Report").build();
        courtStaffDoc.add(element(laSection37Report));

        QuarantineLegalDoc laOtherDocuments = QuarantineLegalDoc.builder()
            .localAuthorityOtherDocDocument(Document.builder().documentFileName("laOtherDocuments").build())
            .documentParty("Cafcass Cymru").categoryName(LA_OTHER_DOCUMENTS).categoryId("localAuthorityOtherDoc").build();
        courtStaffDoc.add(element(laOtherDocuments));

        QuarantineLegalDoc applicantPreviousOrders = QuarantineLegalDoc.builder()
            .previousOrdersSubmittedWithApplicationDocument(Document.builder().documentFileName(
                "applicantPreviousOrders").build())
            .documentParty("Applicant").categoryName(PREVIOUS_ORDERS).categoryId("previousOrdersSubmittedWithApplication").build();
        courtStaffDoc.add(element(applicantPreviousOrders));

        QuarantineLegalDoc respondentPreviousOrders = QuarantineLegalDoc.builder()
            .ordersFromOtherProceedingsDocument(Document.builder().documentFileName("respondentPreviousOrders").build())
            .documentParty("Respondent").categoryName(PREVIOUS_ORDERS).categoryId("ordersFromOtherProceedings").build();
        courtStaffDoc.add(element(respondentPreviousOrders));

        QuarantineLegalDoc anyOtherDocuments = QuarantineLegalDoc.builder()
            .anyOtherDocDocument(Document.builder().documentFileName("anyOtherDocuments").build())
            .documentParty("Court").categoryName(ANY_OTHER_DOCUMENTS).categoryId("anyOtherDoc").build();
        courtStaffDoc.add(element(anyOtherDocuments));

        QuarantineLegalDoc solicitorRespondentApplication = QuarantineLegalDoc.builder()
            .respondentApplicationDocument(Document.builder().documentFileName("respondentApplication").build())
            .categoryName(SOLICITOR_RESPONDENT_APPLCATION).categoryId("respondentApplication").build();
        courtStaffDoc.add(element(solicitorRespondentApplication));

        QuarantineLegalDoc solicitorRespondentC1aApplication = QuarantineLegalDoc.builder()
            .respondentC1AApplicationDocument(Document.builder().documentFileName("respondentC1aApplication").build())
            .categoryName(SOLICITOR_RESPONDENT_C1A_APPLCATION).categoryId("respondentC1AApplication").build();
        courtStaffDoc.add(element(solicitorRespondentC1aApplication));

        QuarantineLegalDoc respondentC1aResponse = QuarantineLegalDoc.builder()
            .respondentC1AResponseDocument(Document.builder().documentFileName("respondentC1aResponse").build())
            .categoryName(RESPONDENT_C1A_RESPONSE).categoryId("respondentC1AResponse").build();
        courtStaffDoc.add(element(respondentC1aResponse));

        QuarantineLegalDoc miamCertificate = QuarantineLegalDoc.builder()
            .miamCertificateDocument(Document.builder().documentFileName("miamCertificate").build())
            .categoryName(MIAM_CERTIFICATE).categoryId("MIAMCertificate").build();
        courtStaffDoc.add(element(miamCertificate));

        QuarantineLegalDoc miamCertificateRedacted = QuarantineLegalDoc.builder()
            .miamCertificateDocument(Document.builder().documentUrl(redactedUrl).documentBinaryUrl(redactedUrlBinary)
                                         .documentFileName("*Redacted*").build())
            .categoryName(MIAM_CERTIFICATE).categoryId("MIAMCertificate").build();
        courtStaffDoc.add(element(miamCertificateRedacted));

        QuarantineLegalDoc fm5Statement = QuarantineLegalDoc.builder()
            .fm5StatementsDocument(Document.builder().documentFileName("fm5Statements").build())
            .categoryName(FM5_STATEMENTS).categoryId("fm5Statements").build();
        courtStaffDoc.add(element(fm5Statement));

        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .languagePreferenceWelsh(No)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.PREPARE_FOR_HEARING_CONDUCT_HEARING)
            .finalDocument(Document.builder().documentFileName("C100AppDoc").documentUrl("Url").build())
            .c1ADocument(Document.builder().documentFileName("c1ADocument").documentUrl("Url").build())
            .otherDocuments(ElementUtils.wrapElements(otherDocuments))
            .documentManagementDetails(DocumentManagementDetails
                                           .builder()
                                           .manageDocuments(ElementUtils.wrapElements(otherManageDocuments))
                                           .build())
            .furtherEvidences(ElementUtils.wrapElements(furtherEvidences))
            .orderCollection(ElementUtils.wrapElements(orders))
            .bundleInformation(BundlingInformation.builder().build())
            .citizenResponseC7DocumentList(ElementUtils.wrapElements(citizenC7uploadedDocs))
            .citizenUploadedDocumentList(ElementUtils.wrapElements(uploadedDocuments))
            .miamDetails(MiamDetails.builder()
                .miamCertificationDocumentUpload(Document.builder().documentFileName("maimCertDoc1").documentUrl("Url").build())
                .miamCertificationDocumentUpload1(Document.builder().documentFileName("maimCertDoc2").documentUrl("Url").build())
                .build())
            .applicantName("ApplicantFirstNameAndLastName")
            .fl401UploadWitnessDocuments(ElementUtils.wrapElements(fl401UploadWitnessDocuments))
            .fl401UploadSupportDocuments(ElementUtils.wrapElements(fl401UploadSupportingDocuments))
            .reviewDocuments(ReviewDocuments.builder()
                                 .courtStaffUploadDocListDocTab(courtStaffDoc)
                                 .cafcassUploadDocListDocTab(cafcassDoc)
                                 .legalProfUploadDocListDocTab(legalProfDoc)
                                 .citizenUploadedDocListDocTab(citizenDoc)
                                 .build())
            .build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(c100CaseData,"eventI",
            Hearings.hearingsWith().build(),"sample.yaml");
        assertNotNull(bundleCreateRequest);
        // Should not contain police disclosures, medical records, anyOtherDocuments, 16A risk assessments,
        // CIR Transfer Requests, or CIR Extension Requests (AC6)
        assertThat(bundleCreateRequest.getCaseDetails().getCaseData().getData().getAllOtherDocuments().stream()
                       .map(Element::getValue)
                       .map(BundlingRequestDocument::getDocumentFileName)
                       .filter(fileName -> List.of("policeDisclosures", "medicalRecords", "anyOtherDocuments",
                                                   "16ARiskAssessment", "cirTransferRequest", "cirExtensionRequest")
                           .contains(fileName)).toList())
            .asInstanceOf(LIST).isEmpty();
    }

    @Test
    public void testBundleCreateRequestMapperForEmptyDetails() {
        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith().hearingJudgeId("123").hearingJudgeName("hearingJudgeName")
            .hearingVenueId("venueId").hearingVenueAddress("venueAddress")
            .hearingStartDateTime(LocalDateTime.now()).build());
        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith().hmcStatus(LISTED).hearingDaySchedule(hearingDaySchedules).build());

        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .languagePreferenceWelsh(Yes)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.DECISION_OUTCOME)
            .finalDocument(Document.builder().documentFileName("C100AppDoc").documentUrl("Url").build())
            .c1ADocument(Document.builder().documentFileName("c1ADocument").documentUrl("Url").build())
            .bundleInformation(BundlingInformation.builder().build())
            .finalWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("finalWelshDoc.pdf").build())
            .c1AWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("C1AWelshDoc.pdf").build())
            .reviewDocuments(ReviewDocuments.builder().build())
            .build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(c100CaseData,"eventI",
            Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");
        assertNotNull(bundleCreateRequest);
    }

    @Test
    public void testBundleCreateRequestMapperWhenReviewDocumentsIsNull() {
        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.PREPARE_FOR_HEARING_CONDUCT_HEARING)
            .bundleInformation(BundlingInformation.builder().build())
            .reviewDocuments(null)
            .build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(
            c100CaseData, "createBundle", null, "sample.yaml");
        assertNotNull(bundleCreateRequest);
        assertNotNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getAllOtherDocuments());
    }

    @Test
    public void testBundleCreateRequestMapperForHearingDateAndTime() {
        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith().hearingJudgeId("123").hearingJudgeName("hearingJudgeName")
                                    .hearingVenueId("venueId").hearingVenueAddress("venueAddress")
                                    .hearingStartDateTime(futureHearingDateTime).build());
        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith().hmcStatus(LISTED).hearingDaySchedule(hearingDaySchedules).build());

        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .languagePreferenceWelsh(Yes)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.DECISION_OUTCOME)
            .finalDocument(Document.builder().documentFileName("C100AppDoc").documentUrl("Url").build())
            .c1ADocument(Document.builder().documentFileName("c1ADocument").documentUrl("Url").build())
            .bundleInformation(BundlingInformation.builder().build())
            .finalWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("finalWelshDoc.pdf").build())
            .c1AWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("C1AWelshDoc.pdf").build())
            .reviewDocuments(ReviewDocuments.builder().build())
            .build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventI", Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");
        assertNotNull(bundleCreateRequest);
        assertEquals(
            getBundleDateTime(futureHearingDateTime),
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime()
        );
    }

    @Test
    public void testBundleCreateRequestMapperForFl401OtherProceedings() {
        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith().hearingJudgeId("123").hearingJudgeName(
                "hearingJudgeName")
                                    .hearingVenueId("venueId").hearingVenueAddress("venueAddress")
                                    .hearingStartDateTime(futureHearingDateTime).build());
        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith().hmcStatus(LISTED).hearingDaySchedule(hearingDaySchedules).build());
        List<FL401Proceedings> fl401Docs = new ArrayList<>();
        Document otherProceedingsDoc = Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName(
            "otherProceedings.pdf").build();
        fl401Docs.add(FL401Proceedings.builder().uploadRelevantOrder(otherProceedingsDoc).build());

        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .languagePreferenceWelsh(Yes)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.DECISION_OUTCOME)
            .finalDocument(Document.builder().documentFileName("C100AppDoc").documentUrl("Url").build())
            .c1ADocument(Document.builder().documentFileName("c1ADocument").documentUrl("Url").build())
            .bundleInformation(BundlingInformation.builder().build())
            .finalWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName(
                "finalWelshDoc.pdf").build())
            .c1AWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName(
                "C1AWelshDoc.pdf").build())
            .fl401OtherProceedingDetails(FL401OtherProceedingDetails.builder().fl401OtherProceedings(wrapElements(
                fl401Docs)).build())
            .reviewDocuments(ReviewDocuments.builder().build())
            .build();

        BundlingRequestDocument otherProceedingsBundleDoc = BundlingRequestDocument.builder().documentLink(
                otherProceedingsDoc).documentFileName(
                otherProceedingsDoc.getDocumentFileName())
            .documentGroup(BundlingDocGroupEnum.applicantPreviousOrdersSubmittedWithApplication).build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper
            .mapCaseDataToBundleCreateRequest(
                c100CaseData,
                "eventI",
                Hearings.hearingsWith().caseHearings(caseHearings).build(),
                "sample.yaml"
            );
        assertNotNull(bundleCreateRequest);
        assertEquals(
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getAllOtherDocuments().get(0).getValue(),
            otherProceedingsBundleDoc
        );
    }

    @Test
    public void testBundleCreateRequestMapperForC100OtherProceedings() {
        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith().hearingJudgeId("123").hearingJudgeName(
                "hearingJudgeName")
                                    .hearingVenueId("venueId").hearingVenueAddress("venueAddress")
                                    .hearingStartDateTime(futureHearingDateTime).build());
        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith().hmcStatus(LISTED).hearingDaySchedule(hearingDaySchedules).build());
        List<ProceedingDetails> c100Docs = new ArrayList<>();
        Document otherProceedingsDoc = Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName(
            "otherProceedings.pdf").build();
        c100Docs.add(ProceedingDetails.builder().uploadRelevantOrder(otherProceedingsDoc).build());

        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .languagePreferenceWelsh(Yes)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.DECISION_OUTCOME)
            .finalDocument(Document.builder().documentFileName("C100AppDoc").documentUrl("Url").build())
            .c1ADocument(Document.builder().documentFileName("c1ADocument").documentUrl("Url").build())
            .bundleInformation(BundlingInformation.builder().build())
            .finalWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName(
                "finalWelshDoc.pdf").build())
            .c1AWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName(
                "C1AWelshDoc.pdf").build())
            .existingProceedingsWithDoc(wrapElements(c100Docs))
            .reviewDocuments(ReviewDocuments.builder().build())
            .build();

        BundlingRequestDocument otherProceedingsBundleDoc = BundlingRequestDocument.builder().documentLink(
                otherProceedingsDoc).documentFileName(
                otherProceedingsDoc.getDocumentFileName())
            .documentGroup(BundlingDocGroupEnum.applicantPreviousOrdersSubmittedWithApplication).build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper
            .mapCaseDataToBundleCreateRequest(
                c100CaseData,
                "eventI",
                Hearings.hearingsWith().caseHearings(caseHearings).build(),
                "sample.yaml"
            );
        assertNotNull(bundleCreateRequest);
        assertEquals(
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getAllOtherDocuments().get(0).getValue(),
            otherProceedingsBundleDoc
        );
    }

    @Test
    public void testBundleCreateRequestMapperForVenueAddressDetails() {
        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith().hearingJudgeId("123").hearingJudgeName("hearingJudgeName")
            .hearingVenueName("venueName").hearingVenueId("venueId").hearingVenueAddress("venueAddress")
            .hearingStartDateTime(futureHearingDateTime).build());
        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith().hmcStatus(LISTED).hearingDaySchedule(hearingDaySchedules).build());

        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .languagePreferenceWelsh(Yes)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.DECISION_OUTCOME)
            .finalDocument(Document.builder().documentFileName("C100AppDoc").documentUrl("Url").build())
            .c1ADocument(Document.builder().documentFileName("c1ADocument").documentUrl("Url").build())
            .bundleInformation(BundlingInformation.builder().build())
            .finalWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("finalWelshDoc.pdf").build())
            .c1AWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("C1AWelshDoc.pdf").build())
            .reviewDocuments(ReviewDocuments.builder().build())
            .build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(c100CaseData,"eventI",
            Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");
        assertNotNull(bundleCreateRequest);
        assertEquals("venueName" + "\n" + "venueAddress",
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
    }

    @Test
    public void testBundleCreateRequestMapperWhenNoHearingScheduleDetails() {
        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith().build());
        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith().hmcStatus(LISTED).hearingDaySchedule(hearingDaySchedules).build());

        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .languagePreferenceWelsh(Yes)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.DECISION_OUTCOME)
            .finalDocument(Document.builder().documentFileName("C100AppDoc").documentUrl("Url").build())
            .c1ADocument(Document.builder().documentFileName("c1ADocument").documentUrl("Url").build())
            .reviewDocuments(ReviewDocuments.builder().build())
            .bundleInformation(BundlingInformation.builder().build())
            .reviewDocuments(ReviewDocuments.builder().build())
            .build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(c100CaseData,"eventI",
            Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");
        assertNotNull(bundleCreateRequest);
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime());
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
    }

    @Test
    public void testBundleCreateRequestMapperWhenNoHearingDetails() {
        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.DECISION_OUTCOME)
            .bundleInformation(BundlingInformation.builder().build())
            .finalWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("finalWelshDoc.pdf").build())
            .c1AWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("C1AWelshDoc.pdf").build())
            .reviewDocuments(ReviewDocuments.builder().build())
            .build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(c100CaseData,"eventI",
            null, "sample.yaml");
        assertNotNull(bundleCreateRequest);
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime());
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
    }

    @Test
    public void testBundleCreateRequestMapperWhenNoCaseHearings() {
        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .languagePreferenceWelsh(Yes)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.DECISION_OUTCOME)
            .finalDocument(Document.builder().documentFileName("C100AppDoc").documentUrl("Url").build())
            .c1ADocument(Document.builder().documentFileName("c1ADocument").documentUrl("Url").build())
            .bundleInformation(BundlingInformation.builder().build())
            .finalWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("finalWelshDoc.pdf").build())
            .c1AWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("C1AWelshDoc.pdf").build())
            .reviewDocuments(ReviewDocuments.builder().build())
            .build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(c100CaseData,"eventI",
            Hearings.hearingsWith().build(), "sample.yaml");
        assertNotNull(bundleCreateRequest);
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime());
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
    }

    @Test
    public void testBundleCreateRequestMapperWhenHmcStatusAsCancelled() {
        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith().build());
        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith().hmcStatus(CANCELLED).hearingDaySchedule(hearingDaySchedules).build());

        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .languagePreferenceWelsh(Yes)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.DECISION_OUTCOME)
            .finalDocument(Document.builder().documentFileName("C100AppDoc").documentUrl("Url").build())
            .c1ADocument(Document.builder().documentFileName("c1ADocument").documentUrl("Url").build())
            .bundleInformation(BundlingInformation.builder().build())
            .finalWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("finalWelshDoc.pdf").build())
            .c1AWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("C1AWelshDoc.pdf").build())
            .reviewDocuments(ReviewDocuments.builder().build())
            .build();

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(c100CaseData,"eventI",
            Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");
        assertNotNull(bundleCreateRequest);
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime());
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        Assert.assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
    }

    @Test
    public void testAddOrderDocument_includesValidDocument() {

        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith().build());
        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith().hmcStatus(CANCELLED).hearingDaySchedule(hearingDaySchedules).build());

        List<OrderDetails> orders = new ArrayList<>();
        String redactedUrl = BundleCreateRequestMapper.REDACTED_DOCUMENT_URL;
        String redactedUrlBinary = BundleCreateRequestMapper.REDACTED_DOCUMENT_URL_BINARY;
        orders.add(OrderDetails.builder().orderType("orders")
                       .orderDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName(
                           "Order.pdf").build())
                       .orderDocument(null)
                       .orderDocument(Document.builder().documentUrl(redactedUrl).documentBinaryUrl(redactedUrlBinary).documentFileName(
                           "*Redacted*").build())
                       .orderDocumentWelsh(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName(
                           "welshOrder.pdf").build())
                       .orderDocumentWelsh(Document.builder().documentUrl(redactedUrl).documentBinaryUrl(
                           redactedUrlBinary).documentFileName(
                           BundleCreateRequestMapper.REDACTED_DOCUMENT_FILE_NAME).build())
                       .build());


        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .languagePreferenceWelsh(Yes)
            .welshLanguageRequirement(Yes)
            .welshLanguageRequirementApplication(english)
            .orderCollection(ElementUtils.wrapElements(orders))
            .languageRequirementApplicationNeedWelsh(Yes)
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .state(State.DECISION_OUTCOME)
            .finalDocument(Document.builder().documentFileName("C100AppDoc").documentUrl("Url").build())
            .c1ADocument(Document.builder().documentFileName("c1ADocument").documentUrl("Url").build())
            .bundleInformation(BundlingInformation.builder().build())
            .finalWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("finalWelshDoc.pdf").build())
            .c1AWelshDocument(Document.builder().documentUrl("url").documentBinaryUrl("url").documentFileName("C1AWelshDoc.pdf").build())
            .reviewDocuments(ReviewDocuments.builder().build())
            .build();

        BundleCreateRequest bundleCreateRequest =
            bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(c100CaseData,"eventI",
                                                                       Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");
        assertNotNull(bundleCreateRequest);

    }

    private Document createDoc(String name) {
        return Document.builder()
            .documentFileName(name)
            .documentUrl("url")
            .documentBinaryUrl("binaryUrl")
            .build();
    }

    @Test
    public void testLocalAuthorityChild1ImpactDocumentsUpdatedInMap() {
        final String categoryId = "childImpactReport1La";
        final String categoryName = "Child Impact Report 1";

        QuarantineLegalDoc quarantineLegalDoc = QuarantineLegalDoc.builder()
            .childImpactReport1LaDocument(createDoc(categoryId))
            .documentParty(DocumentPartyEnum.LOCAL_AUTHORITY.getDisplayedValue())
            .categoryName(categoryName)
            .categoryId(categoryId)
            .build();

        CaseData caseData = CaseData.builder()
            .reviewDocuments(ReviewDocuments.builder()
                                 .courtStaffUploadDocListDocTab(Collections.singletonList(element(
                                     quarantineLegalDoc))).build())
            .build();

        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);

        BundlingRequestDocument expected = result.getFirst().getValue();

        assertFalse(result.isEmpty());
        assertEquals(categoryId, expected.getDocumentFileName());
        assertEquals(BundlingDocGroupEnum.laSectionChildImpactReport1Report, expected.getDocumentGroup());
    }

    @Test
    public void testLocalAuthorityChild2ImpactDocumentsUpdatedInMap() {
        final String categoryId = "childImpactReport2La";
        final String categoryName = "Child Impact Report 2";

        QuarantineLegalDoc quarantineLegalDoc = QuarantineLegalDoc.builder()
            .childImpactReport2LaDocument(createDoc(categoryId))
            .documentParty(DocumentPartyEnum.LOCAL_AUTHORITY.getDisplayedValue())
            .categoryName(categoryName)
            .categoryId(categoryId)
            .build();

        CaseData caseData = CaseData.builder()
            .reviewDocuments(ReviewDocuments.builder()
                                 .courtStaffUploadDocListDocTab(Collections.singletonList(element(
                                     quarantineLegalDoc))).build())
            .build();

        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);

        assertFalse(result.isEmpty());
        assertEquals(categoryId, result.get(0).getValue().getDocumentFileName());
        assertEquals(BundlingDocGroupEnum.laSectionChildImpactReport2Report, result.get(0).getValue().getDocumentGroup());
    }

    @Test
    public void testLocalAuthoritySection37ReportUpdatedInMap() {
        final String categoryId = "sec37Report";
        final String categoryName = "Section 37 (S37) report";

        QuarantineLegalDoc quarantineLegalDoc = QuarantineLegalDoc.builder()
            .sec37ReportDocument(createDoc(categoryId))
            .documentParty(DocumentPartyEnum.LOCAL_AUTHORITY.getDisplayedValue())
            .categoryName(categoryName)
            .categoryId(categoryId)
            .build();

        CaseData caseData = CaseData.builder()
                                .reviewDocuments(ReviewDocuments.builder()
                                                .courtStaffUploadDocListDocTab(Collections.singletonList(element(
                                                    quarantineLegalDoc))).build())
                                .build();

        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);

        assertFalse(result.isEmpty());
        assertEquals(categoryId, result.get(0).getValue().getDocumentFileName());
        assertEquals(BundlingDocGroupEnum.laSection37Report, result.get(0).getValue().getDocumentGroup());
    }

    @Test
    public void testLocalAuthoritySection7ReportUpdatedInMap() {
        final String categoryId = "section7ReportLa";
        final String categoryName = "Section 7 report";

        QuarantineLegalDoc quarantineLegalDoc = QuarantineLegalDoc.builder()
            .section7ReportLaDocument(createDoc(categoryId))
            .documentParty(DocumentPartyEnum.LOCAL_AUTHORITY.getDisplayedValue())
            .categoryName(categoryName)
            .categoryId(categoryId)
            .build();

        CaseData caseData = CaseData.builder()
            .reviewDocuments(ReviewDocuments.builder()
                                 .courtStaffUploadDocListDocTab(Collections.singletonList(element(
                                     quarantineLegalDoc))).build())
            .build();

        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);

        assertFalse(result.isEmpty());
        assertEquals(categoryId, result.get(0).getValue().getDocumentFileName());
        assertEquals(BundlingDocGroupEnum.laSectionSection7ReportReport, result.get(0).getValue().getDocumentGroup());
    }

    @Test
    public void testLocalAuthoritySection7AddendumReportUpdatedInMap() {
        final String categoryId = "section7AddendumReportLa";
        final String categoryName = "Section 7 addendum report";

        QuarantineLegalDoc quarantineLegalDoc = QuarantineLegalDoc.builder()
            .section7AddendumReportLaDocument(createDoc(categoryId))
            .documentParty(DocumentPartyEnum.LOCAL_AUTHORITY.getDisplayedValue())
            .categoryName(categoryName)
            .categoryId(categoryId)
            .build();

        CaseData caseData = CaseData.builder()
            .reviewDocuments(ReviewDocuments.builder()
                                 .courtStaffUploadDocListDocTab(Collections.singletonList(element(
                                     quarantineLegalDoc))).build())
            .build();

        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);

        assertFalse(result.isEmpty());
        assertEquals(categoryId, result.get(0).getValue().getDocumentFileName());
        assertEquals(BundlingDocGroupEnum.laSectionSection7AddendumReportReport, result.get(0).getValue().getDocumentGroup());
    }

    @Test
    public void testLocalAuthoritySectionInvolvementLetterUpdatedInMap() {
        final String categoryId = "localAuthorityInvolvementLa";
        final String categoryName = "Local Authority involvement letter";

        QuarantineLegalDoc quarantineLegalDoc = QuarantineLegalDoc.builder()
            .localAuthorityInvolvementLaDocument(createDoc(categoryId))
            .documentParty(DocumentPartyEnum.LOCAL_AUTHORITY.getDisplayedValue())
            .categoryName(categoryName)
            .categoryId(categoryId)
            .build();

        CaseData caseData = CaseData.builder()
            .reviewDocuments(ReviewDocuments.builder()
                                 .courtStaffUploadDocListDocTab(Collections.singletonList(element(
                                     quarantineLegalDoc))).build())
            .build();

        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);

        assertFalse(result.isEmpty());
        assertEquals(categoryId, result.get(0).getValue().getDocumentFileName());
        assertEquals(BundlingDocGroupEnum.laSectionLocalAuthorityInvolvementReport, result.get(0).getValue().getDocumentGroup());
    }

    @Test
    public void testLocalAuthoritySection47EnquiryUpdatedInMap() {
        final String categoryId = "section47La";
        final String categoryName = "Section 47 enquiry";

        QuarantineLegalDoc quarantineLegalDoc = QuarantineLegalDoc.builder()
            .section47LaDocument(createDoc(categoryId))
            .documentParty(DocumentPartyEnum.LOCAL_AUTHORITY.getDisplayedValue())
            .categoryName(categoryName)
            .categoryId(categoryId)
            .build();

        CaseData caseData = CaseData.builder()
            .reviewDocuments(ReviewDocuments.builder()
                                 .courtStaffUploadDocListDocTab(Collections.singletonList(element(
                                     quarantineLegalDoc))).build())
            .build();

        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);

        assertFalse(result.isEmpty());
        assertEquals(categoryId, result.get(0).getValue().getDocumentFileName());
        assertEquals(BundlingDocGroupEnum.laSectionSection47EnquiryReport, result.get(0).getValue().getDocumentGroup());
    }

    @Test
    public void testLocalAuthorityOtherDocumentsUpdatedInMap() {
        final String categoryId = "localAuthorityOtherDoc";
        final String categoryName = "Other";

        QuarantineLegalDoc quarantineLegalDoc = QuarantineLegalDoc.builder()
            .localAuthorityOtherDocDocument(createDoc(categoryId))
            .documentParty(DocumentPartyEnum.LOCAL_AUTHORITY.getDisplayedValue())
            .categoryName(categoryName)
            .categoryId(categoryId)
            .build();

        CaseData caseData = CaseData.builder()
            .reviewDocuments(ReviewDocuments.builder()
                                 .courtStaffUploadDocListDocTab(Collections.singletonList(element(
                                     quarantineLegalDoc))).build())
            .build();

        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);

        assertFalse(result.isEmpty());
        assertEquals(categoryId, result.get(0).getValue().getDocumentFileName());
        assertEquals(BundlingDocGroupEnum.laOtherDocuments, result.get(0).getValue().getDocumentGroup());
    }

    @Test
    public void testCafcassEnforcementOrderSuitabilityReportUpdatedInMap() {
        final String categoryId = "enforcementOrderSuitabilityReport";
        final String categoryName = "Enforcement Order Suitability Report";

        QuarantineLegalDoc quarantineLegalDoc = QuarantineLegalDoc.builder()
            .enforcementOrderSuitabilityReportDocument(createDoc(categoryId))
            .documentParty(DocumentPartyEnum.CAFCASS.getDisplayedValue())
            .categoryName(categoryName)
            .categoryId(categoryId)
            .build();

        CaseData caseData = CaseData.builder()
            .reviewDocuments(ReviewDocuments.builder()
                                 .courtStaffUploadDocListDocTab(Collections.singletonList(element(
                                     quarantineLegalDoc))).build())
            .build();

        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);

        assertFalse(result.isEmpty());
        assertEquals(categoryId, result.get(0).getValue().getDocumentFileName());
        assertEquals(BundlingDocGroupEnum.enforcementOrderSuitabilityReport, result.get(0).getValue().getDocumentGroup());
    }

    @Test
    public void testCafcassParentalOrderReporterReportUpdatedInMap() {
        final String categoryId = "parentalOrderReporterReport";
        final String categoryName = "Parental Order Reporter Report";

        QuarantineLegalDoc quarantineLegalDoc = QuarantineLegalDoc.builder()
            .parentalOrderReporterReportDocument(createDoc(categoryId))
            .documentParty(DocumentPartyEnum.CAFCASS.getDisplayedValue())
            .categoryName(categoryName)
            .categoryId(categoryId)
            .build();

        CaseData caseData = CaseData.builder()
            .reviewDocuments(ReviewDocuments.builder()
                                 .courtStaffUploadDocListDocTab(Collections.singletonList(element(
                                     quarantineLegalDoc))).build())
            .build();

        List<Element<BundlingRequestDocument>> result = bundleCreateRequestMapper.mapAllOtherDocuments(caseData);

        assertFalse(result.isEmpty());
        assertEquals(categoryId, result.get(0).getValue().getDocumentFileName());
        assertEquals(BundlingDocGroupEnum.parentalOrderReporterReport, result.get(0).getValue().getDocumentGroup());
    }

    @Test
    public void testHmctsCaseNameInternalAddedDuringMappingForCasesIssuedBeforeReleaseDate() {
        CaseData caseData = CaseData.builder()
            .caseNameHmctsInternal("somePrefix - someCaseName")
            .issueDate(LocalDate.of(2023, 6, 1))
            .build();

        when(featureToggleService.isCaseIssuedAfterReleaseDate(caseData.getIssueDate())).thenReturn(false);

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(caseData, "eventI", null, "sample.yaml");
        assertNotNull(bundleCreateRequest);
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getCaseNameHmctsInternal());
    }

    @Test
    public void testHmctsCaseNameInternalAddedDuringMappingForCasesIssuedAfterReleaseDate() {
        CaseData caseData = CaseData.builder()
            .caseNameHmctsInternal("somePrefix - someCaseName")
            .issueDate(LocalDate.of(2026, 11, 1))
            .build();

        when(featureToggleService.isCaseIssuedAfterReleaseDate(caseData.getIssueDate())).thenReturn(true);

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestMapper.mapCaseDataToBundleCreateRequest(caseData, "eventI", null, "sample.yaml");
        assertNotNull(bundleCreateRequest);
        assertEquals("somePrefix - someCaseName", bundleCreateRequest.getCaseDetails().getCaseData().getData().getCaseNameHmctsInternal());
    }

}
