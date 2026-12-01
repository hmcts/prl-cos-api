package uk.gov.hmcts.reform.prl.mapper.bundle;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.ccd.client.model.Category;
import uk.gov.hmcts.reform.prl.config.BundleCategoryConfig;
import uk.gov.hmcts.reform.prl.models.Element;
import uk.gov.hmcts.reform.prl.models.OrderDetails;
import uk.gov.hmcts.reform.prl.models.OtherOrderDetails;
import uk.gov.hmcts.reform.prl.models.bundle.DocumentProperties;
import uk.gov.hmcts.reform.prl.models.bundle.FilterProperties;
import uk.gov.hmcts.reform.prl.models.bundle.FolderProperties;
import uk.gov.hmcts.reform.prl.models.complextypes.citizen.documents.ResponseDocuments;
import uk.gov.hmcts.reform.prl.models.complextypes.uploadadditionalapplication.AdditionalApplicationsBundle;
import uk.gov.hmcts.reform.prl.models.complextypes.uploadadditionalapplication.C2DocumentBundle;
import uk.gov.hmcts.reform.prl.models.complextypes.uploadadditionalapplication.OtherApplicationsBundle;
import uk.gov.hmcts.reform.prl.models.complextypes.uploadadditionalapplication.SupportingEvidenceBundle;
import uk.gov.hmcts.reform.prl.models.documents.Document;
import uk.gov.hmcts.reform.prl.models.dto.bundle.BundleCreateRequest;
import uk.gov.hmcts.reform.prl.models.dto.bundle.BundlingRequestDocument;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;
import uk.gov.hmcts.reform.prl.models.dto.hearings.CaseHearing;
import uk.gov.hmcts.reform.prl.models.dto.hearings.HearingDaySchedule;
import uk.gov.hmcts.reform.prl.models.dto.hearings.Hearings;
import uk.gov.hmcts.reform.prl.services.CaseNameService;
import uk.gov.hmcts.reform.prl.services.CourtPrefixDataLoader;
import uk.gov.hmcts.reform.prl.services.FeatureToggleService;
import uk.gov.hmcts.reform.prl.services.SystemUserService;
import uk.gov.hmcts.reform.prl.utils.ElementUtils;
import uk.gov.hmcts.reform.prl.utils.csv.CsvReader;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.prl.constants.ManageDocumentsCategoryConstants.APPLICANT_APPLICATION;
import static uk.gov.hmcts.reform.prl.constants.ManageDocumentsCategoryConstants.APPLICATIONS_WITHIN_PROCEEDINGS;
import static uk.gov.hmcts.reform.prl.constants.ManageDocumentsCategoryConstants.FM5_STATEMENTS;
import static uk.gov.hmcts.reform.prl.constants.ManageDocumentsCategoryConstants.ORDERS_SUBMITTED_WITH_APPLICATION;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.AWP_STATUS_CLOSED;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.AWP_STATUS_SUBMITTED;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.CONFIDENTIAL;
import static uk.gov.hmcts.reform.prl.utils.CommonUtils.getBundleDateTime;

@ExtendWith(MockitoExtension.class)
class BundleCreateRequestByCategoryMapperTest {

    public static final String AUTH_TOKEN = "AUTH_TOKEN";
    @Mock
    private CategoriesAndDocumentsHelper categoriesAndDocumentsHelper;

    @Mock
    private SystemUserService systemUserService;

    @Mock
    private BundleCategoryConfig bundleCategoryConfig;

    private HearingDetailsMapperUtil hearingDetailsMapperUtil;

    @InjectMocks
    private BundleCreateRequestByCategoryMapper bundleCreateRequestByCategoryMapper;

    private LocalDateTime futureHearingDateTime;

    private CaseNameService caseNameService;

    private CourtPrefixDataLoader courtPrefixDataLoader;

    private ObjectMapper objectMapper;

    @Mock
    private FeatureToggleService featureToggleService;

    @BeforeEach
    void setUp() {
        hearingDetailsMapperUtil = new HearingDetailsMapperUtil();
        courtPrefixDataLoader = new CourtPrefixDataLoader(new CsvReader());
        objectMapper = new ObjectMapper();
        caseNameService = new CaseNameService(featureToggleService, courtPrefixDataLoader, objectMapper);
        bundleCreateRequestByCategoryMapper = new BundleCreateRequestByCategoryMapper(categoriesAndDocumentsHelper,
                                                                                      systemUserService,
                                                                                      bundleCategoryConfig,
                                                                                      hearingDetailsMapperUtil,
                                                                                      caseNameService);
        futureHearingDateTime = LocalDateTime.now().plusDays(7);
    }

    @Test
    void mapCaseDataToBundleCreateRequest() {
        uk.gov.hmcts.reform.ccd.client.model.Document documents =
            new uk.gov.hmcts.reform.ccd.client.model
                .Document("documentURL", "fileName", "binaryUrl", "attributePath", LocalDateTime.now());

        Document awpDocument = Document.builder().categoryId(APPLICATIONS_WITHIN_PROCEEDINGS).build();

        Category subCategory = new Category(FM5_STATEMENTS, FM5_STATEMENTS, 3, List.of(documents), new ArrayList<>());
        Category applicantApplicationCategory = new Category(APPLICANT_APPLICATION, APPLICANT_APPLICATION, 4, List.of(documents), new ArrayList<>());
        Category orderCategory = new Category(ORDERS_SUBMITTED_WITH_APPLICATION, ORDERS_SUBMITTED_WITH_APPLICATION,
                                              5, List.of(documents), new ArrayList<>());
        Category awpCategory = new Category(APPLICATIONS_WITHIN_PROCEEDINGS, APPLICATIONS_WITHIN_PROCEEDINGS,
                                              6, List.of(documents), new ArrayList<>());
        Category category = new Category("parentCategoryId", "parentCategoryName", 2, List.of(documents), List.of(subCategory));



        ResponseDocuments responseDocuments = ResponseDocuments.builder().citizenDocument(Document.builder().build()).build();
        AdditionalApplicationsBundle additionalApplicationsBundleWithSubmittedState = AdditionalApplicationsBundle.builder()
            .otherApplicationsBundle(OtherApplicationsBundle.builder()
                                         .applicationStatus(AWP_STATUS_SUBMITTED)
                                         .finalDocument(List.of(ElementUtils.element(awpDocument)))
                                         .supportingEvidenceBundle(List.of(
                                             ElementUtils.element(SupportingEvidenceBundle.builder()
                                                                      .document(awpDocument).build())))
                                         .build())
            .build();
        AdditionalApplicationsBundle additionalApplicationsBundleWithCloseState = AdditionalApplicationsBundle.builder()
            .c2DocumentBundle(C2DocumentBundle.builder()
                                  .applicationStatus(AWP_STATUS_CLOSED)
                                  .finalDocument(List.of(ElementUtils.element(awpDocument)))
                                  .supportingEvidenceBundle(List.of(
                                      ElementUtils.element(SupportingEvidenceBundle.builder()
                                                               .document(awpDocument).build())))
                                  .build())
            .otherApplicationsBundle(OtherApplicationsBundle.builder()
                                         .applicationStatus(AWP_STATUS_CLOSED)
                                         .finalDocument(List.of(ElementUtils.element(awpDocument)))
                                         .supportingEvidenceBundle(List.of(
                                             ElementUtils.element(SupportingEvidenceBundle.builder()
                                                                      .document(awpDocument).build())))
                                         .build())
            .build();
        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .orderCollection(List.of(ElementUtils.element(OrderDetails.builder()
                                                       .orderTypeId("Notice of proceedings")
                                                       .otherDetails(OtherOrderDetails.builder()
                                                                         .orderMadeDate("21 Aug 2026")
                                                                         .build())
                                                       .orderDocument(Document.builder()
                                                                          .documentUrl("documentURL")
                                                                          .documentBinaryUrl("binaryUrl")
                                                                          .documentFileName("fileName")
                                                                          .build())
                                                       .build())))
            .citizenResponseC7DocumentList(List.of(Element.<ResponseDocuments>builder().id(UUID.randomUUID())
                                                       .value(responseDocuments).build()))
            .additionalApplicationsBundle(List.of(ElementUtils.element(additionalApplicationsBundleWithSubmittedState),
                                                  ElementUtils.element(additionalApplicationsBundleWithCloseState)))
            .build();

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(List.of(category, subCategory, applicantApplicationCategory, orderCategory, awpCategory));

        FilterProperties fm5StatementsFilterProperties = FilterProperties.builder().value(FM5_STATEMENTS)
            .category(FM5_STATEMENTS).build();
        FilterProperties awpFilterProperties = FilterProperties.builder().value("applicantAWPDocuments")
            .category(APPLICATIONS_WITHIN_PROCEEDINGS).build();
        DocumentProperties documentProperties = DocumentProperties.builder().property("/data/allOtherDocuments")
            .filters(List.of(fm5StatementsFilterProperties, awpFilterProperties)).build();
        FilterProperties applicantApplicationFilterProperties = FilterProperties.builder().value(APPLICANT_APPLICATION)
            .category(APPLICANT_APPLICATION).build();
        DocumentProperties applicationsDocumentProperties = DocumentProperties.builder().property("/data/applications")
            .filters(List.of(applicantApplicationFilterProperties)).build();
        FilterProperties ordersFilterProperties = FilterProperties.builder().value(ORDERS_SUBMITTED_WITH_APPLICATION)
            .category(ORDERS_SUBMITTED_WITH_APPLICATION).build();
        DocumentProperties ordersDocumentProperties = DocumentProperties.builder().property("/data/orders")
            .filters(List.of(ordersFilterProperties)).build();


        FolderProperties folderProperties = FolderProperties.builder().name("folder1")
            .documents(List.of(documentProperties, applicationsDocumentProperties, ordersDocumentProperties)).build();
        when(bundleCategoryConfig.getFolders()).thenReturn(List.of(folderProperties));

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventI",
                                              Hearings.hearingsWith().build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        List<String> allOtherDocs = bundleCreateRequest.getCaseDetails().getCaseData().getData().getAllOtherDocuments().stream()
            .map(Element::getValue)
            .map(BundlingRequestDocument::getDocumentFileName).toList();

        assertEquals(5,allOtherDocs.size());
        List<String> orderDocs = bundleCreateRequest.getCaseDetails().getCaseData().getData().getOrders().stream()
            .map(Element::getValue)
            .map(BundlingRequestDocument::getDocumentFileName).toList();

        assertEquals(List.of("fileName : 21-08-26"), orderDocs);


    }

    @Test
    void mapCaseDataToBundleCreateRequestWhenAwpInNonBundleCategory() {
        uk.gov.hmcts.reform.ccd.client.model.Document documents =
            new uk.gov.hmcts.reform.ccd.client.model
                .Document("documentURL", "fileName", "binaryUrl", "attributePath", LocalDateTime.now());

        Document awpDocument = Document.builder().categoryId(CONFIDENTIAL).build();

        Category subCategory = new Category(FM5_STATEMENTS, FM5_STATEMENTS, 3, List.of(documents), new ArrayList<>());
        Category applicantApplicationCategory = new Category(APPLICANT_APPLICATION, APPLICANT_APPLICATION, 4, List.of(documents), new ArrayList<>());
        Category orderCategory = new Category(ORDERS_SUBMITTED_WITH_APPLICATION, ORDERS_SUBMITTED_WITH_APPLICATION,
                                              5, List.of(documents), new ArrayList<>());
        Category awpCategory = new Category(APPLICATIONS_WITHIN_PROCEEDINGS, APPLICATIONS_WITHIN_PROCEEDINGS,
                                            6, List.of(documents), new ArrayList<>());
        Category category = new Category("parentCategoryId", "parentCategoryName", 2, List.of(documents), List.of(subCategory));



        ResponseDocuments responseDocuments = ResponseDocuments.builder().citizenDocument(Document.builder().build()).build();
        AdditionalApplicationsBundle additionalApplicationsBundleWithSubmittedState = AdditionalApplicationsBundle.builder()
            .otherApplicationsBundle(OtherApplicationsBundle.builder()
                                         .applicationStatus(AWP_STATUS_SUBMITTED)
                                         .finalDocument(List.of(ElementUtils.element(awpDocument)))
                                         .supportingEvidenceBundle(List.of(
                                             ElementUtils.element(SupportingEvidenceBundle.builder()
                                                                      .document(awpDocument).build())))
                                         .build())
            .build();
        AdditionalApplicationsBundle additionalApplicationsBundleWithCloseState = AdditionalApplicationsBundle.builder()
            .c2DocumentBundle(C2DocumentBundle.builder()
                                  .applicationStatus(AWP_STATUS_CLOSED)
                                  .finalDocument(List.of(ElementUtils.element(awpDocument)))
                                  .supportingEvidenceBundle(List.of(
                                      ElementUtils.element(SupportingEvidenceBundle.builder()
                                                               .document(awpDocument).build())))
                                  .build())
            .otherApplicationsBundle(OtherApplicationsBundle.builder()
                                         .applicationStatus(AWP_STATUS_CLOSED)
                                         .finalDocument(List.of(ElementUtils.element(awpDocument)))
                                         .supportingEvidenceBundle(List.of(
                                             ElementUtils.element(SupportingEvidenceBundle.builder()
                                                                      .document(awpDocument).build())))
                                         .build())
            .build();
        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .citizenResponseC7DocumentList(List.of(Element.<ResponseDocuments>builder().id(UUID.randomUUID())
                                                       .value(responseDocuments).build()))
            .additionalApplicationsBundle(List.of(ElementUtils.element(additionalApplicationsBundleWithSubmittedState),
                                                  ElementUtils.element(additionalApplicationsBundleWithCloseState)))
            .build();

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(List.of(category, subCategory, applicantApplicationCategory, orderCategory, awpCategory));

        FilterProperties fm5StatementsFilterProperties = FilterProperties.builder().value(FM5_STATEMENTS)
            .category(FM5_STATEMENTS).build();
        FilterProperties awpFilterProperties = FilterProperties.builder().value("applicantAWPDocuments")
            .category(APPLICATIONS_WITHIN_PROCEEDINGS).build();
        DocumentProperties documentProperties = DocumentProperties.builder().property("/data/allOtherDocuments")
            .filters(List.of(fm5StatementsFilterProperties, awpFilterProperties)).build();
        FilterProperties applicantApplicationFilterProperties = FilterProperties.builder().value(APPLICANT_APPLICATION)
            .category(APPLICANT_APPLICATION).build();
        DocumentProperties applicationsDocumentProperties = DocumentProperties.builder().property("/data/applications")
            .filters(List.of(applicantApplicationFilterProperties)).build();
        FilterProperties ordersFilterProperties = FilterProperties.builder().value(ORDERS_SUBMITTED_WITH_APPLICATION)
            .category(ORDERS_SUBMITTED_WITH_APPLICATION).build();
        DocumentProperties ordersDocumentProperties = DocumentProperties.builder().property("/data/orders")
            .filters(List.of(ordersFilterProperties)).build();


        FolderProperties folderProperties = FolderProperties.builder().name("folder1")
            .documents(List.of(documentProperties, applicationsDocumentProperties, ordersDocumentProperties)).build();
        when(bundleCategoryConfig.getFolders()).thenReturn(List.of(folderProperties));

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventI",
                                              Hearings.hearingsWith().build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        List<String> allOtherDocs = bundleCreateRequest.getCaseDetails().getCaseData().getData().getAllOtherDocuments().stream()
            .map(Element::getValue)
            .map(BundlingRequestDocument::getDocumentFileName).toList();

        assertEquals(1,allOtherDocs.size());

    }


    @Test
    void testMapHearingDetailsWithNullHearings() {
        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .build();

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId", null, "sample.yaml");

        assertNotNull(bundleCreateRequest);
        assertTrue(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime() == null
                   || bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime().isEmpty());
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
    }

    @Test
    void testMapHearingDetailsWithEmptyHearings() {
        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .build();

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId",
                Hearings.hearingsWith().caseHearings(new ArrayList<>()).build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        assertTrue(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime() == null
                   || bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime().isEmpty());
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
    }

    @Test
    void testMapHearingDetailsWithNoListedHearings() {
        final CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .build();

        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith().hmcStatus("ADJOURNED").build());
        caseHearings.add(CaseHearing.caseHearingWith().hmcStatus("CANCELLED").build());

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId",
                Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        assertTrue(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime() == null
                   || bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime().isEmpty());
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
    }

    @Test
    void testMapHearingDetailsWithEmptyHearingDaySchedule() {
        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .build();

        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith()
            .hmcStatus("LISTED")
            .hearingDaySchedule(new ArrayList<>())
            .build());

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId",
                Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        assertTrue(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime() == null
                   || bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime().isEmpty());
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
    }

    @Test
    void testMapHearingDetailsWithCompleteHearingInformation() {
        final CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .build();

        LocalDateTime hearingDateTime = futureHearingDateTime;
        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith()
            .hearingJudgeId("judge123")
            .hearingJudgeName("Judge John Smith")
            .hearingVenueId("venue123")
            .hearingVenueName("Manchester Crown Court")
            .hearingVenueAddress("Judicial Building, Bridge Street, Manchester M2 1RB")
            .hearingStartDateTime(hearingDateTime)
            .build());

        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith()
            .hmcStatus("LISTED")
            .hearingDaySchedule(hearingDaySchedules)
            .build());

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId",
                Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        assertEquals("Judge John Smith", bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        assertEquals(
            getBundleDateTime(hearingDateTime),
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime()
        );
        assertEquals("Manchester Crown Court" + "\n" + "Judicial Building, Bridge Street, Manchester M2 1RB",
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
    }

    @Test
    void testMapHearingDetailsWithVenueAddressOnly() {
        final CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .build();

        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith()
            .hearingJudgeName("Judge Jane Doe")
            .hearingVenueName(null)
            .hearingVenueAddress("123 Court Street, London SW1A 1AA")
            .hearingStartDateTime(futureHearingDateTime)
            .build());

        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith()
            .hmcStatus("LISTED")
            .hearingDaySchedule(hearingDaySchedules)
            .build());

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId",
                Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        assertEquals("Judge Jane Doe", bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        assertEquals("123 Court Street, London SW1A 1AA",
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
        assertNotNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime());
    }

    @Test
    void testMapHearingDetailsWithNullHearingStartDateTime() {
        final CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .build();

        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith()
            .hearingJudgeName("Judge Bob Wilson")
            .hearingVenueName("Bristol County Court")
            .hearingVenueAddress("Small Street, Bristol BS1 1DA")
            .hearingStartDateTime(null)
            .build());

        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith()
            .hmcStatus("LISTED")
            .hearingDaySchedule(hearingDaySchedules)
            .build());

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId",
                Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime());
    }

    @Test
    void testMapHearingDetailsSelectsFirstListedHearingWhenMultipleExist() {
        final CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .build();

        LocalDateTime firstHearingDateTime = futureHearingDateTime;
        LocalDateTime secondHearingDateTime = futureHearingDateTime.plusDays(5);

        List<HearingDaySchedule> firstHearingSchedules = new ArrayList<>();
        firstHearingSchedules.add(HearingDaySchedule.hearingDayScheduleWith()
            .hearingJudgeName("Judge Alice Brown")
            .hearingVenueName("Liverpool Court")
            .hearingVenueAddress("31 Whitechapel, Liverpool L1 6DS")
            .hearingStartDateTime(firstHearingDateTime)
            .build());

        List<HearingDaySchedule> secondHearingSchedules = new ArrayList<>();
        secondHearingSchedules.add(HearingDaySchedule.hearingDayScheduleWith()
            .hearingJudgeName("Judge Charles Davis")
            .hearingVenueName("Leeds Court")
            .hearingVenueAddress("Leeds Court Address")
            .hearingStartDateTime(secondHearingDateTime)
            .build());

        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith()
            .hmcStatus("LISTED")
            .hearingDaySchedule(firstHearingSchedules)
            .build());
        caseHearings.add(CaseHearing.caseHearingWith()
            .hmcStatus("LISTED")
            .hearingDaySchedule(secondHearingSchedules)
            .build());

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId",
                Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        // Should map the next scheduled LISTED hearing
        assertEquals("Judge Alice Brown", bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        assertEquals("Liverpool Court" + "\n" + "31 Whitechapel, Liverpool L1 6DS",
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
        assertEquals(
            getBundleDateTime(firstHearingDateTime),
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime()
        );
    }

    @Test
    void testMapHearingDetailsWithMultipleHearingDaySchedules() {
        LocalDateTime firstDayDateTime = futureHearingDateTime;
        LocalDateTime secondDayDateTime = futureHearingDateTime.plusDays(1);

        List<HearingDaySchedule> hearingDaySchedules = new ArrayList<>();
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith()
            .hearingJudgeName("Judge Emma Wilson")
            .hearingVenueName("London Central Court")
            .hearingVenueAddress("Central London Address")
            .hearingStartDateTime(firstDayDateTime)
            .build());
        hearingDaySchedules.add(HearingDaySchedule.hearingDayScheduleWith()
            .hearingJudgeName("Judge Francis Graham")
            .hearingVenueName("North London Court")
            .hearingVenueAddress("North London Address")
            .hearingStartDateTime(secondDayDateTime)
            .build());

        List<CaseHearing> caseHearings = new ArrayList<>();
        caseHearings.add(CaseHearing.caseHearingWith()
            .hmcStatus("LISTED")
            .hearingDaySchedule(hearingDaySchedules)
            .build());

        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .applicantName("ApplicantFirstNameAndLastName")
            .build();

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId",
                Hearings.hearingsWith().caseHearings(caseHearings).build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        // Should map the next scheduled day
        assertEquals("Judge Emma Wilson", bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingJudgeName());
        assertEquals("London Central Court" + "\n" + "Central London Address",
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingVenueAddress());
        assertEquals(
            getBundleDateTime(firstDayDateTime),
            bundleCreateRequest.getCaseDetails().getCaseData().getData().getHearingDetails().getHearingDateAndTime()
        );
    }

    @Test
    void testCaseNameHmctsInternalAddedByMapperForCaseIssuedBeforeReleaseDate() {
        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .caseNameHmctsInternal("Prefix - ApplicantFirstNameAndLastName")
            .issueDate(LocalDate.of(2023, 1, 1))
            .build();

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());
        when(featureToggleService.isCaseIssuedAfterReleaseDate(c100CaseData.getIssueDate())).thenReturn(false);

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId",
                Hearings.hearingsWith().caseHearings(new ArrayList<>()).build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        assertNull(bundleCreateRequest.getCaseDetails().getCaseData().getData().getCaseNameHmctsInternal());
    }

    @Test
    void testCaseNameHmctsInternalAddedByMapperForCaseIssuedAfterReleaseDate() {
        CaseData c100CaseData = CaseData.builder()
            .id(123456789123L)
            .caseNameHmctsInternal("Prefix - ApplicantFirstNameAndLastName")
            .issueDate(LocalDate.of(2026, 11, 1))
            .build();

        when(systemUserService.getSysUserToken()).thenReturn(AUTH_TOKEN);
        when(categoriesAndDocumentsHelper.getCategoriesAndDocuments(AUTH_TOKEN, c100CaseData))
            .thenReturn(new ArrayList<>());
        when(bundleCategoryConfig.getFolders()).thenReturn(new ArrayList<>());
        when(featureToggleService.isCaseIssuedAfterReleaseDate(c100CaseData.getIssueDate())).thenReturn(true);

        BundleCreateRequest bundleCreateRequest = bundleCreateRequestByCategoryMapper
            .mapCaseDataToBundleCreateRequest(c100CaseData, "eventId",
                                              Hearings.hearingsWith().caseHearings(new ArrayList<>()).build(), "sample.yaml");

        assertNotNull(bundleCreateRequest);
        assertEquals("Prefix - ApplicantFirstNameAndLastName",
                     bundleCreateRequest.getCaseDetails().getCaseData().getData().getCaseNameHmctsInternal());
    }

}
