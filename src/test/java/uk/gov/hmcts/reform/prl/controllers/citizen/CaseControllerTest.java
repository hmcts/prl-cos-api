package uk.gov.hmcts.reform.prl.controllers.citizen;

import ch.qos.logback.classic.Logger;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import javassist.NotFoundException;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import org.slf4j.LoggerFactory;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.reform.ccd.client.CoreCaseDataApi;
import uk.gov.hmcts.reform.ccd.client.model.CaseDetails;
import uk.gov.hmcts.reform.idam.client.models.UserInfo;
import uk.gov.hmcts.reform.prl.config.launchdarkly.LaunchDarklyClient;
import uk.gov.hmcts.reform.prl.constants.PrlAppsConstants;
import uk.gov.hmcts.reform.prl.controllers.testingsupport.TestLogAppender;
import uk.gov.hmcts.reform.prl.enums.State;
import uk.gov.hmcts.reform.prl.exception.OsCourtLookupException;
import uk.gov.hmcts.reform.prl.mapper.citizen.confidentialdetails.ConfidentialDetailsMapper;
import uk.gov.hmcts.reform.prl.models.Address;
import uk.gov.hmcts.reform.prl.models.Element;
import uk.gov.hmcts.reform.prl.models.c100rebuild.C100RebuildData;
import uk.gov.hmcts.reform.prl.models.citizen.CaseDataWithHearingResponse;
import uk.gov.hmcts.reform.prl.models.complextypes.confidentiality.ApplicantConfidentialityDetails;
import uk.gov.hmcts.reform.prl.models.court.CourtOnboardingResponse;
import uk.gov.hmcts.reform.prl.models.court.CourtVenue;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CitizenCaseData;
import uk.gov.hmcts.reform.prl.models.dto.citizen.UiCitizenCaseData;
import uk.gov.hmcts.reform.prl.models.dto.hearings.Hearings;
import uk.gov.hmcts.reform.prl.services.AuthorisationService;
import uk.gov.hmcts.reform.prl.services.CourtFinderService;
import uk.gov.hmcts.reform.prl.services.citizen.CaseService;
import uk.gov.hmcts.reform.prl.services.citizen.CitizenCoreCaseDataService;
import uk.gov.hmcts.reform.prl.services.hearings.HearingService;
import uk.gov.hmcts.reform.prl.services.tab.alltabs.AllTabServiceImpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.hmcts.reform.prl.constants.PrlLaunchDarklyFlagConstants.TASK_LIST_V3_FLAG;

@RunWith(MockitoJUnitRunner.Silent.class)
public class CaseControllerTest {

    @InjectMocks
    private CaseController caseController;

    @Mock
    private CaseService caseService;

    @Mock
    private AuthorisationService authorisationService;

    @Mock
    private CoreCaseDataApi coreCaseDataApi;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    AuthTokenGenerator authTokenGenerator;

    @Mock
    ConfidentialDetailsMapper confidentialDetailsMapper;

    @Mock
    HearingService hearingService;

    @Mock
    AllTabServiceImpl allTabsService;

    @Mock
    CitizenCoreCaseDataService citizenCoreCaseDataService;

    @Mock
    private LaunchDarklyClient launchDarklyClient;

    @Mock
    private CourtFinderService courtFinderService;

    @Mock
    private UserInfo userInfo;

    private CaseData caseData;
    Address address;

    public static final String AUTH_TOKEN = "Bearer TestAuthToken";
    public static final String SERV_AUTH_TOKEN = "Bearer TestServToken";
    public static final String CITIZEN_ROLE = "citizen";
    public static final String CASEWORKER_ROLE = "caseworker";
    private static final String INVALID_ROLE = "Invalid Role on User";
    private static final String INVALID_CLIENT = "Invalid Client";
    private static final String TEST_CASE_ID = "1234567891234567";

    @Before
    public void setUp() {
        objectMapper.registerModule(new JavaTimeModule());
        when(authorisationService.isAuthorized(anyString(), anyString())).thenReturn(true);
    }

    @Test
    public void testGetCase() {

        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .createdDate(LocalDateTime.now().minusDays(10))
            .build();

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(authTokenGenerator.generate()).thenReturn(SERV_AUTH_TOKEN);

        Map<String, Object> stringObjectMap = caseData.toMap(new ObjectMapper().registerModule(new JavaTimeModule()));
        CaseDetails caseDetails = CaseDetails.builder().id(
            1234567891234567L).data(stringObjectMap).build();

        when(objectMapper.convertValue(stringObjectMap, CaseData.class)).thenReturn(caseData);
        when(caseService.getCase(AUTH_TOKEN, TEST_CASE_ID)).thenReturn(caseDetails);
        when(authTokenGenerator.generate()).thenReturn("servAuthToken");
        when(userInfo.getRoles()).thenReturn(List.of(CITIZEN_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));
        when(authorisationService.authoriseService(SERV_AUTH_TOKEN)).thenReturn(true);
        UiCitizenCaseData caseData1 = caseController.getCase(TEST_CASE_ID, AUTH_TOKEN, SERV_AUTH_TOKEN);
        assertEquals(caseData.getApplicantCaseName(), caseData1.getCaseData().getApplicantCaseName());

    }

    @Test
    public void testGetCaseInvalidUserRole() {
        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .createdDate(LocalDateTime.now().minusDays(10))
            .build();

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(authTokenGenerator.generate()).thenReturn(SERV_AUTH_TOKEN);
        when(userInfo.getRoles()).thenReturn(List.of(CASEWORKER_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));

        assertThrows(INVALID_ROLE, RuntimeException.class,
                     () -> caseController.getCase(TEST_CASE_ID, AUTH_TOKEN, SERV_AUTH_TOKEN));
    }

    @Test
    public void testGetCaseInvalidClient() {

        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .createdDate(LocalDateTime.now().minusDays(10))
            .build();

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(false);

        assertThrows(INVALID_CLIENT, RuntimeException.class,
                     () -> caseController.getCase(TEST_CASE_ID, AUTH_TOKEN, SERV_AUTH_TOKEN));
    }

    @Test
    public void testGetCaseWithHearing() {

        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .createdDate(LocalDateTime.now().minusDays(10))
            .build();
        String caseId = "1234567891234567";

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CITIZEN_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));

        when(caseService.getCaseWithHearing(AUTH_TOKEN, caseId, "test"))
            .thenReturn(CaseDataWithHearingResponse.builder().build());

        assertNotNull(caseController.retrieveCaseWithHearing(caseId, "test", AUTH_TOKEN, SERV_AUTH_TOKEN));
    }

    @Test
    public void testGetCaseWithHearingInvalidRole() {
        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .createdDate(LocalDateTime.now().minusDays(10))
            .build();

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CASEWORKER_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));


        assertThrows(INVALID_ROLE, RuntimeException.class,
                     () -> caseController.retrieveCaseWithHearing(TEST_CASE_ID, "test", AUTH_TOKEN, SERV_AUTH_TOKEN));
    }

    @Test
    public void testGetCaseWithHearingInvalidClient() {

        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .createdDate(LocalDateTime.now().minusDays(10))
            .build();

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(false);
        assertThrows(INVALID_CLIENT, RuntimeException.class,
                     () -> caseController.retrieveCaseWithHearing(TEST_CASE_ID, "test", AUTH_TOKEN, SERV_AUTH_TOKEN));
    }

    @Test
    public void testCitizenUpdateCase() throws JsonProcessingException {

        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .c100RebuildData(C100RebuildData.builder().c100RebuildApplicantDetails("").build())
            .build();

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(authTokenGenerator.generate()).thenReturn(SERV_AUTH_TOKEN);
        when(userInfo.getRoles()).thenReturn(List.of(CITIZEN_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));

        address = Address.builder()
            .addressLine1("AddressLine1")
            .postTown("Xyz town")
            .postCode("AB1 2YZ")
            .build();

        List<Element<ApplicantConfidentialityDetails>> expectedOutput = List
            .of(Element.<ApplicantConfidentialityDetails>builder()
                    .value(ApplicantConfidentialityDetails.builder()
                               .firstName("ABC 1")
                               .lastName("XYZ 2")
                               .email("abc1@xyz.com")
                               .phoneNumber("09876543211")
                               .address(address)
                               .build()).build());

        CaseData updatedCasedata = CaseData.builder()
            .applicantCaseName("test")
            .respondentConfidentialDetails(expectedOutput)
            .build();
        Map<String, Object> stringObjectMap = caseData.toMap(new ObjectMapper());
        CaseDetails caseDetails = CaseDetails.builder().id(
            1234567891234567L).data(stringObjectMap).build();


        String eventId = "e3ceb507-0137-43a9-8bd3-85dd23720648";
        when(objectMapper.convertValue(stringObjectMap, CaseData.class)).thenReturn(caseData);
        when(confidentialDetailsMapper.mapConfidentialData(caseData, true)).thenReturn(updatedCasedata);
        when(authTokenGenerator.generate()).thenReturn("TestToken");
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(caseService.updateCase(caseData, AUTH_TOKEN, TEST_CASE_ID, eventId
        )).thenReturn(caseDetails);
        CaseData caseData1 = caseController.updateCase(
            caseData,
            TEST_CASE_ID,
            eventId,
            AUTH_TOKEN,
            SERV_AUTH_TOKEN,
            "testAccessCode"
        );
        assertEquals(caseData.getApplicantCaseName(), caseData1.getApplicantCaseName());

    }

    @Test
    public void testUpdateCaseInvalidRole() {

        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .createdDate(LocalDateTime.now().minusDays(10))
            .build();

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CASEWORKER_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));

        assertThrows(INVALID_ROLE, RuntimeException.class,
                     () -> caseController.updateCase(caseData, TEST_CASE_ID,
                                                     "test", AUTH_TOKEN, SERV_AUTH_TOKEN, "test"));
    }

    @Test
    public void testUpdateCaseInvalidClient() {

        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .createdDate(LocalDateTime.now().minusDays(10))
            .build();

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(false);
        assertThrows(INVALID_CLIENT, RuntimeException.class,
                     () -> caseController.updateCase(caseData, TEST_CASE_ID,
                                                     "test", AUTH_TOKEN, SERV_AUTH_TOKEN, "test"));
    }

    @Test
    public void testCitizenRetrieveCases() {

        List<CaseData> caseDataList = new ArrayList<>();

        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .state(State.CASE_ISSUED)
            .build();

        caseDataList.add(CaseData.builder()
                             .id(1234567891234567L)
                             .applicantCaseName("test")
                             .state(State.CASE_ISSUED)
                             .build());

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CITIZEN_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));

        List<CaseDetails> caseDetails = new ArrayList<>();

        Map<String, Object> stringObjectMap = caseData.toMap(new ObjectMapper());
        caseDetails.add(CaseDetails.builder().id(
            1234567891234567L).data(stringObjectMap).build());

        String userId = "12345";
        String role = "test role";

        when(objectMapper.convertValue(stringObjectMap, CaseData.class)).thenReturn(caseData);
        when(caseService.retrieveCases(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(caseDataList);
        List<CaseData> caseDataList1 = caseController.retrieveCases(role, userId, AUTH_TOKEN, SERV_AUTH_TOKEN);
        assertNotNull(caseDataList1);

    }

    @Test
    public void testRetrieveCaseInvalidClient() {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(false);
        assertThrows(INVALID_CLIENT, RuntimeException.class,
                     () -> caseController.retrieveCases(TEST_CASE_ID, TEST_CASE_ID, AUTH_TOKEN, SERV_AUTH_TOKEN));
    }

    @Test
    public void testretrieveCitizenCases() {
        Logger logger = (Logger) LoggerFactory.getLogger(CaseController.class);
        TestLogAppender appender = new TestLogAppender();
        appender.start();
        logger.addAppender(appender);

        try {
            List<CaseData> caseDataList = new ArrayList<>();

            caseData = CaseData.builder()
                .id(1234567891234567L)
                .applicantCaseName("test")
                .state(State.CASE_ISSUED)
                .build();

            caseDataList.add(CaseData.builder()
                                 .id(1234567891234567L)
                                 .applicantCaseName("test")
                                 .state(State.CASE_ISSUED)
                                 .build());

            when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
            when(userInfo.getRoles()).thenReturn(List.of(CITIZEN_ROLE));
            when(userInfo.getUid()).thenReturn("12345");
            when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));
            when(authTokenGenerator.generate()).thenReturn(SERV_AUTH_TOKEN);

            List<CaseDetails> caseDetails = new ArrayList<>();

            Map<String, Object> stringObjectMap = caseData.toMap(new ObjectMapper());
            caseDetails.add(CaseDetails.builder().id(
                1234567891234567L).data(stringObjectMap).build());

            List<CitizenCaseData> citizenCaseDataList;

            when(objectMapper.convertValue(stringObjectMap, CaseData.class)).thenReturn(caseData);
            when(caseService.retrieveCases(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(caseDataList);
            citizenCaseDataList = caseController.retrieveCitizenCases(AUTH_TOKEN, SERV_AUTH_TOKEN);
            assertNotNull(citizenCaseDataList);
            assertEquals(1, citizenCaseDataList.size());
            Assert.assertTrue(appender.getEvents().stream().anyMatch(
                e -> e.getFormattedMessage().contains("Citizen Dashboard: retrieving cases for citizen user id: 12345")
            ));
            Assert.assertTrue(appender.getEvents().stream().anyMatch(
                e -> e.getFormattedMessage().contains(
                    "Citizen Dashboard: retrievedCasesCount=1 caseIdsAndStates=1234567891234567:CASE_ISSUED"
                )
            ));
        } finally {
            logger.detachAppender(appender);
        }
    }

    @Test
    public void testRetrieveCitizenCaseInvalidRole() {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CASEWORKER_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));

        assertThrows(INVALID_ROLE, RuntimeException.class,
                     () -> caseController.retrieveCitizenCases(AUTH_TOKEN, SERV_AUTH_TOKEN));
    }

    @Test
    public void testRetrieveCitizenCaseInvalidClient() {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(false);
        assertThrows(INVALID_CLIENT, RuntimeException.class,
                     () -> caseController.retrieveCitizenCases(AUTH_TOKEN, SERV_AUTH_TOKEN));
    }

    @Test
    public void shouldCreateCase() {
        //Given
        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .noOfDaysRemainingToSubmitCase(PrlAppsConstants.CASE_SUBMISSION_THRESHOLD)
            .build();
        Map<String, Object> stringObjectMap = caseData.toMap(new ObjectMapper());
        CaseDetails caseDetails = CaseDetails.builder().id(
            1234567891234567L).data(stringObjectMap).build();

        when(objectMapper.convertValue(caseDetails.getData(), CaseData.class)).thenReturn(caseData);
        when(caseService.createCase(caseData, AUTH_TOKEN)).thenReturn(caseDetails);
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CITIZEN_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));
        when(authTokenGenerator.generate()).thenReturn(SERV_AUTH_TOKEN);
        //When
        CaseData actualCaseData = caseController.createCase(AUTH_TOKEN, SERV_AUTH_TOKEN, caseData);

        //Then
        assertThat(actualCaseData).isEqualTo(caseData);
    }

    @Test
    public void testCreateCaseInvalidRole() {
        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .createdDate(LocalDateTime.now().minusDays(10))
            .build();

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CASEWORKER_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));

        assertThrows(INVALID_ROLE, RuntimeException.class,
                     () -> caseController.createCase(AUTH_TOKEN, SERV_AUTH_TOKEN, caseData));
    }

    @Test
    public void testCreateCaseInvalidClient() {

        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .createdDate(LocalDateTime.now().minusDays(10))
            .build();

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(false);
        assertThrows(INVALID_CLIENT, RuntimeException.class,
                     () -> caseController.createCase(AUTH_TOKEN, SERV_AUTH_TOKEN, caseData));
    }

    @Test
    public void testGetAllHearingsForCitizenCase() {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CITIZEN_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));
        when(citizenCoreCaseDataService.hasAccess(AUTH_TOKEN, TEST_CASE_ID)).thenReturn(true);

        Mockito.when(hearingService.getHearings(AUTH_TOKEN, TEST_CASE_ID)).thenReturn(
            Hearings.hearingsWith().build());

        Hearings hearingForCase = caseController.getAllHearingsForCitizenCase(
            AUTH_TOKEN, SERV_AUTH_TOKEN, TEST_CASE_ID);
        Assert.assertNotNull(hearingForCase);
    }

    @Test
    public void testGetAllHearingsForCaseInvalidRole() {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CASEWORKER_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));

        assertThrows(INVALID_ROLE, RuntimeException.class,
                     () -> caseController.getAllHearingsForCitizenCase(AUTH_TOKEN, SERV_AUTH_TOKEN, "test"));
    }

    @Test
    public void testGetAllHearingsForCaseInvalidClient() {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(false);
        assertThrows(INVALID_CLIENT, RuntimeException.class,
                     () -> caseController.getAllHearingsForCitizenCase(AUTH_TOKEN, SERV_AUTH_TOKEN, "test"));
    }

    @Test
    public void testGetAllHearingsForCaseInvalidAccess() {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CITIZEN_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));
        when(citizenCoreCaseDataService.hasAccess(AUTH_TOKEN, TEST_CASE_ID)).thenReturn(false);

        assertThrows(INVALID_CLIENT, RuntimeException.class,
                     () -> caseController.getAllHearingsForCitizenCase(AUTH_TOKEN, SERV_AUTH_TOKEN, TEST_CASE_ID));
    }

    @Test
    public void testFetchIdamAmRoles() {
        String emailId = "test@email.com";
        Map<String, String> amRoles = new HashMap<>();
        amRoles.put("amRoles","case-worker");
        Mockito.when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));
        Mockito.when(caseService.fetchIdamAmRoles(AUTH_TOKEN, emailId)).thenReturn(amRoles);

        Map<String, String> roles = caseController.fetchIdamAmRoles(
            AUTH_TOKEN, emailId);
        Assert.assertFalse(roles.isEmpty());
    }

    @Test
    public void testFetchIdamAmRolesFails() {

        String emailId = "test@email.com";
        Map<String, String> amRoles = new HashMap<>();
        amRoles.put("amRoles","case-worker");
        Mockito.when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.empty());
        Mockito.when(caseService.fetchIdamAmRoles(AUTH_TOKEN, emailId)).thenReturn(amRoles);


        assertThrows(INVALID_CLIENT, RuntimeException.class,
                    () -> caseController.fetchIdamAmRoles(AUTH_TOKEN, emailId));
    }

    @Test
    public void shouldCreateC100Case() {
        //Given
        caseData = CaseData.builder()
            .id(1234567891234567L)
            .applicantCaseName("test")
            .caseTypeOfApplication(PrlAppsConstants.C100_CASE_TYPE)
            .noOfDaysRemainingToSubmitCase(PrlAppsConstants.CASE_SUBMISSION_THRESHOLD)
            .build();
        Map<String, Object> stringObjectMap = caseData.toMap(new ObjectMapper());
        CaseDetails caseDetails = CaseDetails.builder().id(
            1234567891234567L).data(stringObjectMap).build();

        when(objectMapper.convertValue(caseDetails.getData(), CaseData.class)).thenReturn(caseData);
        when(caseService.createCase(caseData, AUTH_TOKEN)).thenReturn(caseDetails);
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(userInfo.getRoles()).thenReturn(List.of(CITIZEN_ROLE));
        when(authorisationService.authoriseUser(AUTH_TOKEN)).thenReturn(Optional.of(userInfo));
        when(authTokenGenerator.generate()).thenReturn(SERV_AUTH_TOKEN);
        when(launchDarklyClient.isFeatureEnabled(TASK_LIST_V3_FLAG)).thenReturn(true);
        //When
        CaseData actualCaseData = caseController.createCase(AUTH_TOKEN, SERV_AUTH_TOKEN, caseData);

        //Then
        assertThat(actualCaseData).isEqualTo(caseData);
    }

    @Test
    public void testFindCourtByPostCodeAndService() throws Exception {
        String postcode = "SA1 3TU";
        String courtName = "Aldershot Justice Centre";

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(authTokenGenerator.generate()).thenReturn(SERV_AUTH_TOKEN);
        when(courtFinderService.getC100NearestFamilyCourt(postcode)).thenReturn(CourtVenue.builder()
            .siteName(courtName).courtName("Formal Court Name").build());
        String actualCourtName = caseController.findCourtByPostCodeAndService(AUTH_TOKEN, SERV_AUTH_TOKEN, postcode);
        Assert.assertEquals(courtName, actualCourtName);
    }

    @Test
    public void testFindCourtByPostCodeAndServiceWhenSiteNameIsBlank() throws Exception {
        String postcode = "SA1 3TU";
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);

        for (String siteName : new String[]{null, "", " \t "}) {
            when(courtFinderService.getC100NearestFamilyCourt(postcode)).thenReturn(CourtVenue.builder()
                .siteName(siteName).courtName("Formal Court Name").build());

            assertEquals("No Court Fetched",
                         caseController.findCourtByPostCodeAndService(AUTH_TOKEN, SERV_AUTH_TOKEN, postcode));
        }
    }

    @Test
    public void testFindCourtByPostCodeAndServiceWhenNoCourtFetched() throws Exception {

        String postcode = "SA";

        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(authTokenGenerator.generate()).thenReturn(SERV_AUTH_TOKEN);
        when(courtFinderService.getC100NearestFamilyCourt(postcode)).thenReturn(null);
        String actualCourtName = caseController.findCourtByPostCodeAndService(AUTH_TOKEN, SERV_AUTH_TOKEN, postcode);
        Assert.assertEquals("No Court Fetched", actualCourtName);

    }

    @Test
    public void testFindCourtByPostCodeAndServiceWhenReturnNull() throws Exception {
        String postcode = "SA";
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(authTokenGenerator.generate()).thenReturn(SERV_AUTH_TOKEN);
        when(courtFinderService.getC100NearestFamilyCourt(postcode)).thenThrow(NotFoundException.class);
        String actualCourtName = caseController.findCourtByPostCodeAndService(AUTH_TOKEN, SERV_AUTH_TOKEN, postcode);
        Assert.assertNull(actualCourtName);
    }


    @Test
    public void testCourtOnboardingEndpointReturnsJsonIncludingOfflineStatus() throws Exception {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(courtFinderService.getC100CourtOnboardingStatus("SA1 2FA"))
            .thenReturn(CourtOnboardingResponse.builder().epimmsId("234946")
                .courtName("Swansea Civil Justice Centre").onboarded(false).build());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(caseController).build();

        mockMvc.perform(get("/search/{postcode}/onboarding", "SA1 2FA")
                            .header("Authorization", AUTH_TOKEN)
                            .header(PrlAppsConstants.SERVICE_AUTHORIZATION_HEADER, SERV_AUTH_TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.epimmsId").value("234946"))
            .andExpect(jsonPath("$.courtName").value("Swansea Civil Justice Centre"))
            .andExpect(jsonPath("$.onboarded").value(false));
    }

    @Test
    public void testCourtOnboardingEndpointReturnsLegacyStatusWhenLocalAuthorityIsUnmapped() throws Exception {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(courtFinderService.getC100CourtOnboardingStatus("G206HQ"))
            .thenReturn(CourtOnboardingResponse.builder().onboarded(false).build());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(caseController).build();

        mockMvc.perform(get("/search/{postcode}/onboarding", "G206HQ")
                            .header("Authorization", AUTH_TOKEN)
                            .header(PrlAppsConstants.SERVICE_AUTHORIZATION_HEADER, SERV_AUTH_TOKEN))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.epimmsId").doesNotExist())
            .andExpect(jsonPath("$.courtName").doesNotExist())
            .andExpect(jsonPath("$.onboarded").value(false));
    }

    @Test
    public void testCourtOnboardingEndpointReturnsNotFound() throws Exception {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(courtFinderService.getC100CourtOnboardingStatus("SA1 2FA"))
            .thenThrow(new NotFoundException("No court found for postcode"));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(caseController).build();

        mockMvc.perform(get("/search/{postcode}/onboarding", "SA1 2FA")
                            .header("Authorization", AUTH_TOKEN)
                            .header(PrlAppsConstants.SERVICE_AUTHORIZATION_HEADER, SERV_AUTH_TOKEN))
            .andExpect(status().isNotFound());
    }

    @Test
    public void testCourtOnboardingEndpointReturnsServiceUnavailableWhenOsFails() throws Exception {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(true);
        when(courtFinderService.getC100CourtOnboardingStatus("SA1 2FA"))
            .thenThrow(new OsCourtLookupException(new RuntimeException("OS unavailable")));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(caseController).build();

        mockMvc.perform(get("/search/{postcode}/onboarding", "SA1 2FA")
                            .header("Authorization", AUTH_TOKEN)
                            .header(PrlAppsConstants.SERVICE_AUTHORIZATION_HEADER, SERV_AUTH_TOKEN))
            .andExpect(status().isServiceUnavailable());
    }

    @Test
    public void testCourtOnboardingEndpointRejectsUnauthorisedClient() throws Exception {
        when(authorisationService.isAuthorized(AUTH_TOKEN, SERV_AUTH_TOKEN)).thenReturn(false);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(caseController).build();

        mockMvc.perform(get("/search/{postcode}/onboarding", "SA1 2FA")
                            .header("Authorization", AUTH_TOKEN)
                            .header(PrlAppsConstants.SERVICE_AUTHORIZATION_HEADER, SERV_AUTH_TOKEN))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(courtFinderService);
    }

}
