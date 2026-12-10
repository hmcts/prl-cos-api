package uk.gov.hmcts.reform.prl.services.hearings;

import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.Assert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.reform.ccd.client.CoreCaseDataApi;
import uk.gov.hmcts.reform.ccd.client.model.CaseDetails;
import uk.gov.hmcts.reform.prl.clients.HearingApiClient;
import uk.gov.hmcts.reform.prl.clients.HmcHearingApiClient;
import uk.gov.hmcts.reform.prl.enums.State;
import uk.gov.hmcts.reform.prl.exception.HearingException;
import uk.gov.hmcts.reform.prl.models.Element;
import uk.gov.hmcts.reform.prl.models.complextypes.PartyDetails;
import uk.gov.hmcts.reform.prl.models.dto.ccd.AutomatedHearingCaseData;
import uk.gov.hmcts.reform.prl.models.dto.ccd.AutomatedHearingResponse;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;
import uk.gov.hmcts.reform.prl.models.dto.ccd.HearingData;
import uk.gov.hmcts.reform.prl.models.dto.hearingmanagement.NextHearingDetails;
import uk.gov.hmcts.reform.prl.models.dto.hearings.CaseHearing;
import uk.gov.hmcts.reform.prl.models.dto.hearings.CaseLinkedData;
import uk.gov.hmcts.reform.prl.models.dto.hearings.CaseLinkedRequest;
import uk.gov.hmcts.reform.prl.models.dto.hearings.HearingDaySchedule;
import uk.gov.hmcts.reform.prl.models.dto.hearings.Hearings;
import uk.gov.hmcts.reform.prl.services.LocationRefDataService;
import uk.gov.hmcts.reform.prl.services.RefDataUserService;
import uk.gov.hmcts.reform.prl.services.SystemUserService;
import uk.gov.hmcts.reform.prl.services.cafcass.RefDataService;
import uk.gov.hmcts.reform.prl.utils.AutomatedHearingTransactionRequestMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HearingServiceTest {

    @Value("#{'${hearing_component.futureHearingStatus}'.split(',')}")
    private List<String> futureHearingStatusList;

    @Value("${refdata.category-id}")
    private String hearingTypeCategoryId;

    @InjectMocks
    HearingService hearingService;

    @Mock
    RefDataService refDataService;

    @Mock
    private HearingApiClient hearingApiClient;

    @Mock
    private HmcHearingApiClient hmcHearingApiClient;

    @Mock
    private LocationRefDataService locationRefDataService;

    @Mock
    private RefDataUserService refDataUserService;

    @Mock
    private SystemUserService systemUserService;

    @Mock
    private AuthTokenGenerator authTokenGenerator;

    private final String auth = "auth-token";

    private final String serviceAuthToken = "Bearer testServiceAuth";

    private final String caseReferenceNumber = "caseReferenceNumber";

    private  HearingDaySchedule hearingDaySchedule;

    private CaseHearing caseHearing;

    private Hearings hearings;

    Map<String, String> refDataCategoryValueMap = new HashMap<>();
    @Mock
    CoreCaseDataApi coreCaseDataApi;
    CaseData caseData;
    private UUID uuid = UUID.fromString("00000000-0000-0000-0000-000000000000");

    PartyDetails applicant;
    PartyDetails respondent;

    @BeforeEach
    void init() {
        ReflectionTestUtils.setField(
            hearingService, "futureHearingStatusList",  Arrays.asList(
                "HEARING_REQUESTED","AWAITING_LISTING","LISTED","UPDATE_REQUESTED","UPDATE_SUBMITTED","EXCEPTION",
                "CANCELLATION_REQUESTED","CANCELLATION_SUBMITTED","AWAITING_ACTUALS"));

        ReflectionTestUtils.setField(
            hearingService, "hearingTypeCategoryId", "HearingType");

        Element<PartyDetails> wrappedApplicants = Element.<PartyDetails>builder()
            .id(uuid)
            .value(applicant).build();

        List<Element<PartyDetails>> listOfApplicants = Collections.singletonList(wrappedApplicants);
        Element<PartyDetails> wrappedRespondents = Element.<PartyDetails>builder()
            .id(uuid)
            .value(respondent).build();
        List<Element<PartyDetails>> listOfRespondents = Collections.singletonList(wrappedRespondents);
        caseData = CaseData.builder()
            .id(12345L)
            .applicantCaseName("TestCaseName")
            .caseTypeOfApplication("C100")
            .state(State.PREPARE_FOR_HEARING_CONDUCT_HEARING)
            .applicants(listOfApplicants)
            .respondents(listOfRespondents)
            .build();

    }

    @Test
    @DisplayName("test case for HearingService getHearings success.")
    void getHearingsTestSuccess() {

        setUpHearingsMock();
        when(hmcHearingApiClient.getHearingDetails(
            any(),
            any(),
            any(),
            any(),
            any(),
            any()
        )).thenReturn(hearings);
        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        Hearings hearingsResp = hearingService.getHearings(auth, caseReferenceNumber);

        assertNotNull(hearingsResp.getCaseHearings().get(0).getNextHearingDate());
        assertEquals(true,hearingsResp.getCaseHearings().get(0).isUrgentFlag());
    }

    @Test
    @DisplayName("test case for HearingService getHearings no hearings returned.")
    void getHearingsTestNoHearingReturned() {

        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        when(hmcHearingApiClient.getHearingDetails(any(), any(), any(), any(), any(), any())).thenReturn(null);
        Hearings hearingsResp = hearingService.getHearings(auth, caseReferenceNumber);

        assertEquals(null, hearingsResp);

    }

    @Test
    @DisplayName("test case for HearingService getHearings exception.")
    void getHearingsTestException() {
        when(hmcHearingApiClient.getHearingDetails(
            Mockito.any(),
            Mockito.any(),
            Mockito.any(),
            Mockito.any(),
            Mockito.any(),
            Mockito.any()
        )).thenThrow(FeignException.errorStatus("getHearingDetails", Response.builder()
            .status(500)
            .reason("Internal Server Error")
            .request(Request.create(Request.HttpMethod.GET, "/hearings", Map.of(), null, null, null))
            .build()));

        assertThrows(
            HearingException.class, () -> {
                hearingService.getHearings(auth, caseReferenceNumber);
            }
        );

    }

    @Test
    @DisplayName("test case for HearingService getHearings exception.")
    void getHearingsTestExceptionForRefData() {

        setUpHearingsMock();

        when(hmcHearingApiClient.getHearingDetails(
            any(), any(), any(), any(), any(), any()
        )).thenReturn(hearings);

        refDataCategoryValueMap.put("ABA5-FFH", "Full/Final hearing");
        refDataCategoryValueMap.put("ABA5-CHR", "Celebration hearing");
        refDataCategoryValueMap.put("ABA5-2GA", "2nd Gatekeeping Appointment");
        refDataCategoryValueMap.put("ABA5-FHR", "First hearing");
        refDataCategoryValueMap.put("ABA5-FRF", "Financial remedy first appointment");
        refDataCategoryValueMap.put("ABA5-FRD", "Financial remedy directions");
        refDataCategoryValueMap.put("ABA5-FHR", "Financial remedy interim order");
        refDataCategoryValueMap.put("ABA5-FRI", "Issues Resolution Hearing");

        when(refDataService.getRefDataCategoryValueMap(
            any(),
            any(),
            any(),
            any()
        )).thenThrow(new RuntimeException());
        Hearings response =
            hearingService.getHearings(auth, caseReferenceNumber);

        Assert.assertEquals("", response.getCaseHearings().get(0).getHearingTypeValue());

    }


    @Test
    @DisplayName("test case for HearingService getNextHearingDate success.")
    void getNextHearingDateTestSuccess() {

        NextHearingDetails nextHearingDetails = NextHearingDetails.builder().hearingID("2030006118")
            .hearingDateTime(LocalDateTime.now().plusDays(5)).build();
        when(hearingApiClient.getNextHearingDate(
            any(),
            any(),
            any()
        )).thenReturn(nextHearingDetails);

        NextHearingDetails response =
            hearingService.getNextHearingDate(auth, caseReferenceNumber);

        Assert.assertEquals("2030006118", response.getHearingID());
    }

    @Test
    @DisplayName("test case for HearingService getNextHearingDate exception .")
    void getNextHearingDateTestException() {
        when(hearingApiClient.getNextHearingDate(
            any(),
            any(),
            any()
        )).thenThrow(new RuntimeException());
        NextHearingDetails response =
            hearingService.getNextHearingDate(auth, caseReferenceNumber);

        Assert.assertEquals(null, response);
    }


    @Test
    @DisplayName("test case for HearingService getNextHearingDate success.")
    void getCaseLinkedDataTestSuccess() {
        CaseLinkedRequest caseLinkedRequest = CaseLinkedRequest.caseLinkedRequestWith().build();

        List<CaseLinkedData> response =
            hearingService.getCaseLinkedData(auth,caseLinkedRequest);

        Assert.assertEquals(new ArrayList<>(), response);
    }

    @Test
    @DisplayName("test case for HearingService getNextHearingDate success.")
    void getCaseLinkedDataTestException() {
        CaseLinkedRequest caseLinkedRequest = CaseLinkedRequest.caseLinkedRequestWith().build();

        when(hearingApiClient.getCaseLinkedData(
            Mockito.any(),
            Mockito.any(),
            Mockito.any()
        )).thenThrow(FeignException.errorStatus("getHearingDetails", Response.builder()
            .status(500)
            .reason("Internal Server Error")
            .request(Request.create(Request.HttpMethod.POST, "/serviceLinkedCases", Map.of(), null, null, null))
            .build()));

        List<CaseLinkedData> response =
            hearingService.getCaseLinkedData(auth,caseLinkedRequest);

        Assert.assertEquals(null, response);
    }

    @Test
    @DisplayName("test case for HearingService getFutureHearings success.")
    void getFutureHearingsTestSuccess() {

        setUpHearingsMock();
        when(hearingApiClient.getFutureHearings(
            any(),
            any(),
            any()
        )).thenReturn(hearings);
        Hearings response =
            hearingService.getFutureHearings(auth, caseReferenceNumber);

        Assert.assertEquals("2030006118", response.getCaseHearings().get(0).getHearingID().toString());
    }

    @Test
    @DisplayName("test case for HearingService getFutureHearings exception .")
    void getFutureHearingsTestException() {
        when(hearingApiClient.getFutureHearings(
            any(),
            any(),
            any()
        )).thenThrow(new RuntimeException());

        Hearings response =
            hearingService.getFutureHearings(auth, caseReferenceNumber);

        Assert.assertEquals(null, response);
    }

    @Test
    @DisplayName("test case for HearingService getHearings for given list of case ids success.")
    void getHearingsByListOfCaseIdsTestSuccess() {

        setUpHearingsMock();
        when(hearingApiClient.getHearingsByListOfCaseIds(
            any(),
            any(),
            any()
        )).thenReturn(List.of(hearings));

        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        Map<String, String> caseIds = new HashMap<>();
        caseIds.put(caseReferenceNumber, null);
        List<Hearings> hearingsResp = hearingService.getHearingsByListOfCaseIds(auth, caseIds);

        assertNotNull(hearingsResp);
        assertFalse(hearingsResp.isEmpty());
    }

    @Test
    @DisplayName("test case for HearingService getHearings for given list of case ids success.")
    void getHearingsByListOfCaseIdsTestException() {

        when(hearingApiClient.getHearingsByListOfCaseIds(
            any(),
            any(),
            any()
        )).thenThrow(new RuntimeException());

        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        Map<String, String> caseIds = new HashMap<>();
        caseIds.put(caseReferenceNumber, null);
        List<Hearings> hearingsResp = hearingService.getHearingsByListOfCaseIds(auth, caseIds);

        Assert.assertTrue(hearingsResp.isEmpty());
    }

    @Test
    @DisplayName("test case for Automated Hearing Management.")
    void createAutomatedHearingManagementTestSuccess() {
        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        AutomatedHearingCaseData automatedHearingCaseData = AutomatedHearingTransactionRequestMapper
            .mappingAutomatedHearingTransactionRequest(caseData, HearingData.builder().build());
        when(hearingApiClient.createAutomatedHearing(Mockito.anyString(), Mockito.anyString(), Mockito.any()))
            .thenReturn(ResponseEntity.ok(AutomatedHearingResponse.builder().build()));
        AutomatedHearingResponse automatedHearingsResponse = hearingService.createAutomatedHearing(auth, automatedHearingCaseData);
        Assert.assertNotNull(automatedHearingsResponse);
    }

    @Test
    @DisplayName("test case for Automated Hearing Management.")
    void createAutomatedHearingManagementTestBadRequest() {
        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        AutomatedHearingCaseData automatedHearingCaseData = AutomatedHearingTransactionRequestMapper
            .mappingAutomatedHearingTransactionRequest(caseData, HearingData.builder().build());
        when(hearingApiClient.createAutomatedHearing(Mockito.anyString(), Mockito.anyString(), Mockito.any()))
            .thenThrow(new RuntimeException());
        assertThrows(
            HearingException.class, () -> {
                hearingService.createAutomatedHearing(auth, automatedHearingCaseData);
            }
        );
    }

    @Test
    @DisplayName("test case for Automated Hearing Management.")
    void createAutomatedHearingManagementTestException() {
        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        when(hearingApiClient.createAutomatedHearing(any(), any(), any())).thenThrow(new RuntimeException());
        AutomatedHearingCaseData automatedHearingCaseData = AutomatedHearingTransactionRequestMapper
            .mappingAutomatedHearingTransactionRequest(caseData, HearingData.builder().build());
        assertThrows(
            HearingException.class, () -> {
                hearingService.createAutomatedHearing(auth, automatedHearingCaseData);
            }
        );
    }

    @Test
    @DisplayName("test case for Automated Hearing Management with failure response.")
    void createAutomatedHearingManagementTestFailure() {
        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        AutomatedHearingCaseData automatedHearingCaseData = AutomatedHearingTransactionRequestMapper
            .mappingAutomatedHearingTransactionRequest(caseData, HearingData.builder().build());
        when(hearingApiClient.createAutomatedHearing(Mockito.anyString(), Mockito.anyString(), Mockito.any()))
            .thenReturn(ResponseEntity.internalServerError().build());
        AutomatedHearingResponse automatedHearingsResponse = hearingService.createAutomatedHearing(auth, automatedHearingCaseData);
        Assert.assertNull(automatedHearingsResponse);

    }

    @Test
    void shouldFilterCasesWithHearingsStartingOnDate() {
        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        List<CaseDetails> caseDetails = List.of(CaseDetails.builder().id(123L).build(),
                                                CaseDetails.builder().id(456L).build()
        );
        LocalDateTime hearingStartDate = LocalDateTime.now().plusDays(5);

        Hearings hearingsResponse123 = Hearings.hearingsWith()
            .caseRef("123")
            .caseHearings(List.of(CaseHearing.caseHearingWith()
                                      .hearingDaySchedule(List.of(HearingDaySchedule.hearingDayScheduleWith()
                                                              .hearingStartDateTime(LocalDateTime.now().plusDays(5))
                                                              .build()))
                                      .build()))
            .build();
        Hearings hearingsResponse456 = Hearings.hearingsWith()
            .caseRef("456")
            .caseHearings(List.of(CaseHearing.caseHearingWith()
                                      .hearingDaySchedule(List.of(HearingDaySchedule.hearingDayScheduleWith()
                                                              .hearingStartDateTime(LocalDateTime.now().plusDays(10))
                                                              .build()))
                                      .build()))
            .build();
        when(hearingApiClient.getHearingsForAllCaseIdsWithCourtVenue(
            any(),
            any(),
            any()
        )).thenReturn(List.of(hearingsResponse123, hearingsResponse456));

        List<CaseDetails> filteredCases = hearingService.filterCasesWithHearingsStartingOnDate(caseDetails, auth, hearingStartDate.toLocalDate());
        assertEquals(123L, filteredCases.getFirst().getId());
        assertEquals(1, filteredCases.size());
    }

    @Test
    void shouldReturnEmptyListWhenNoCasesGiven() {
        List<CaseDetails> filteredCases = hearingService.filterCasesWithHearingsStartingOnDate(null, auth, LocalDate.now().plusDays(5));
        assertEquals(List.of(), filteredCases);
    }

    @Test
    void shouldIgnoreEmptyHearings() {
        List<CaseDetails> cases = List.of(CaseDetails.builder().id(123L).build());
        Hearings hearingsResponse = Hearings.hearingsWith()
            .caseRef("123")
            .caseHearings(null)
            .build();
        when(hearingApiClient.getHearingsForAllCaseIdsWithCourtVenue(
            any(),
            any(),
            any()
        )).thenReturn(List.of(hearingsResponse));

        List<CaseDetails> filteredCaseIds = hearingService.filterCasesWithHearingsStartingOnDate(cases, auth, LocalDate.now().plusDays(5));
        assertEquals(List.of(), filteredCaseIds);
    }

    @Test
    void shouldIgnoreEmptyHearingSchedules() {
        List<CaseDetails> cases = List.of(CaseDetails.builder().id(123L).build());
        Hearings hearingsResponse = Hearings.hearingsWith()
            .caseRef("123")
            .caseHearings(List.of(CaseHearing.caseHearingWith()
                                      .hearingDaySchedule(null)
                                      .build()))
            .build();
        when(hearingApiClient.getHearingsForAllCaseIdsWithCourtVenue(
            any(),
            any(),
            any()
        )).thenReturn(List.of(hearingsResponse));

        List<CaseDetails> filteredCaseIds = hearingService.filterCasesWithHearingsStartingOnDate(cases, auth, LocalDate.now().plusDays(5));
        assertEquals(List.of(), filteredCaseIds);
    }

    private void setUpHearingsMock() {
        LocalDateTime hearingStartDate = LocalDateTime.now().plusDays(5);
        hearingDaySchedule =
            HearingDaySchedule.hearingDayScheduleWith()
                .hearingStartDateTime(hearingStartDate)
                .build();
        List<HearingDaySchedule> hearingDayScheduleList = new ArrayList<>();
        hearingDayScheduleList.add(hearingDaySchedule);

        caseHearing = CaseHearing.caseHearingWith().hmcStatus("LISTED")
            .hearingType("ABA5-FFH")
            .hearingDaySchedule(hearingDayScheduleList)
            .hearingID(2030006118L).build();

        hearings = Hearings.hearingsWith()
            .caseRef(caseReferenceNumber)
            .hmctsServiceCode("ABA5")
            .caseHearings(Collections.singletonList(caseHearing))
            .build();

    }

    @Test
    @DisplayName("getHearings enriches venue details from LocationRefDataService")
    void getHearingsEnrichesVenueDetails() {
        HearingDaySchedule schedule = HearingDaySchedule.hearingDayScheduleWith()
            .hearingStartDateTime(LocalDateTime.now().plusDays(1))
            .hearingVenueId("VENUE1")
            .build();
        CaseHearing ch = CaseHearing.caseHearingWith()
            .hmcStatus("LISTED")
            .hearingType("ABA5-FFH")
            .hearingID(1L)
            .hearingDaySchedule(new ArrayList<>(List.of(schedule)))
            .build();
        Hearings hmcResponse = Hearings.hearingsWith()
            .caseRef(caseReferenceNumber).hmctsServiceCode("ABA5")
            .caseHearings(new ArrayList<>(List.of(ch))).build();

        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        when(systemUserService.getSysUserToken()).thenReturn(auth);
        when(hmcHearingApiClient.getHearingDetails(any(), any(), any(), any(), any(), any())).thenReturn(hmcResponse);
        when(locationRefDataService.getCourtDetailsFromEpimmsId(eq("VENUE1"), any()))
            .thenReturn(java.util.Optional.of(uk.gov.hmcts.reform.prl.models.court.CourtVenue.builder()
                .courtEpimmsId("VENUE1").courtName("Test Court").courtAddress("1 Test St").postcode("A1 AAA").build()));

        Hearings result = hearingService.getHearings(auth, caseReferenceNumber);

        HearingDaySchedule enriched = result.getCaseHearings().getFirst().getHearingDaySchedule().getFirst();
        assertEquals("Test Court", enriched.getHearingVenueName());
        assertEquals("1 Test St, A1 AAA", enriched.getHearingVenueAddress());
        assertEquals("VENUE1", enriched.getHearingVenueLocationCode());
    }

    @Test
    @DisplayName("getHearings enriches judge name from RefDataUserService")
    void getHearingsEnrichesJudgeName() {
        HearingDaySchedule schedule = HearingDaySchedule.hearingDayScheduleWith()
            .hearingStartDateTime(LocalDateTime.now().plusDays(1))
            .hearingJudgeId("JUDGE1")
            .build();
        CaseHearing ch = CaseHearing.caseHearingWith()
            .hmcStatus("LISTED").hearingType("ABA5-FFH").hearingID(1L)
            .hearingDaySchedule(new ArrayList<>(List.of(schedule))).build();
        Hearings hmcResponse = Hearings.hearingsWith()
            .caseRef(caseReferenceNumber).hmctsServiceCode("ABA5")
            .caseHearings(new ArrayList<>(List.of(ch))).build();

        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        when(systemUserService.getSysUserToken()).thenReturn(auth);
        when(hmcHearingApiClient.getHearingDetails(any(), any(), any(), any(), any(), any())).thenReturn(hmcResponse);
        when(refDataUserService.getAllJudicialUserDetails(any()))
            .thenReturn(List.of(uk.gov.hmcts.reform.prl.models.dto.judicial.JudicialUsersApiResponse.builder()
                .personalCode("JUDGE1").fullName("Judge Test").build()));

        Hearings result = hearingService.getHearings(auth, caseReferenceNumber);

        assertEquals("Judge Test", result.getCaseHearings().get(0).getHearingDaySchedule().get(0).getHearingJudgeName());
    }

    @Test
    @DisplayName("getHearings tolerates venue lookup failure")
    void getHearingsSwallowsVenueLookupError() {
        HearingDaySchedule schedule = HearingDaySchedule.hearingDayScheduleWith()
            .hearingStartDateTime(LocalDateTime.now().plusDays(1))
            .hearingVenueId("VENUE1")
            .build();
        CaseHearing ch = CaseHearing.caseHearingWith()
            .hmcStatus("LISTED").hearingType("ABA5-FFH").hearingID(1L)
            .hearingDaySchedule(new ArrayList<>(List.of(schedule))).build();
        Hearings hmcResponse = Hearings.hearingsWith()
            .caseRef(caseReferenceNumber).hmctsServiceCode("ABA5")
            .caseHearings(new ArrayList<>(List.of(ch))).build();

        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        when(systemUserService.getSysUserToken()).thenReturn(auth);
        when(hmcHearingApiClient.getHearingDetails(any(), any(), any(), any(), any(), any())).thenReturn(hmcResponse);
        when(locationRefDataService.getCourtDetailsFromEpimmsId(any(), any()))
            .thenThrow(new RuntimeException("boom"));

        Hearings result = hearingService.getHearings(auth, caseReferenceNumber);

        assertNotNull(result);
        // venue name stays null because lookup failed but call did not blow up
        assertEquals(null, result.getCaseHearings().get(0).getHearingDaySchedule().get(0).getHearingVenueName());
    }

    @Test
    @DisplayName("getHearings tolerates judge lookup failure")
    void getHearingsSwallowsJudgeLookupError() {
        HearingDaySchedule schedule = HearingDaySchedule.hearingDayScheduleWith()
            .hearingStartDateTime(LocalDateTime.now().plusDays(1))
            .hearingJudgeId("JUDGE1")
            .build();
        CaseHearing ch = CaseHearing.caseHearingWith()
            .hmcStatus("LISTED").hearingType("ABA5-FFH").hearingID(1L)
            .hearingDaySchedule(new ArrayList<>(List.of(schedule))).build();
        Hearings hmcResponse = Hearings.hearingsWith()
            .caseRef(caseReferenceNumber).hmctsServiceCode("ABA5")
            .caseHearings(new ArrayList<>(List.of(ch))).build();

        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        when(systemUserService.getSysUserToken()).thenReturn(auth);
        when(hmcHearingApiClient.getHearingDetails(any(), any(), any(), any(), any(), any())).thenReturn(hmcResponse);
        when(refDataUserService.getAllJudicialUserDetails(any())).thenThrow(new RuntimeException("boom"));

        Hearings result = hearingService.getHearings(auth, caseReferenceNumber);

        assertNotNull(result);
        assertEquals(null, result.getCaseHearings().get(0).getHearingDaySchedule().get(0).getHearingJudgeName());
    }

    @Test
    @DisplayName("getHearings skips enrichment when venueId and judgeId are null")
    void getHearingsSkipsEnrichmentWhenIdsMissing() {
        HearingDaySchedule schedule = HearingDaySchedule.hearingDayScheduleWith()
            .hearingStartDateTime(LocalDateTime.now().plusDays(1))
            .build();
        CaseHearing ch = CaseHearing.caseHearingWith()
            .hmcStatus("LISTED").hearingType("ABA5-FFH").hearingID(1L)
            .hearingDaySchedule(new ArrayList<>(List.of(schedule))).build();
        Hearings hmcResponse = Hearings.hearingsWith()
            .caseRef(caseReferenceNumber).hmctsServiceCode("ABA5")
            .caseHearings(new ArrayList<>(List.of(ch))).build();

        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        when(systemUserService.getSysUserToken()).thenReturn(auth);
        when(hmcHearingApiClient.getHearingDetails(any(), any(), any(), any(), any(), any())).thenReturn(hmcResponse);

        Hearings result = hearingService.getHearings(auth, caseReferenceNumber);

        assertNotNull(result);
        Mockito.verifyNoInteractions(locationRefDataService);
        Mockito.verifyNoInteractions(refDataUserService);
    }

    @Test
    @DisplayName("getHearings skips enrichment for non-LISTED/AWAITING/COMPLETED hearings")
    void getHearingsSkipsEnrichmentForOtherStatuses() {
        HearingDaySchedule schedule = HearingDaySchedule.hearingDayScheduleWith()
            .hearingStartDateTime(LocalDateTime.now().plusDays(1))
            .hearingVenueId("VENUE1")
            .hearingJudgeId("JUDGE1")
            .build();
        CaseHearing ch = CaseHearing.caseHearingWith()
            .hmcStatus("CANCELLED").hearingType("ABA5-FFH").hearingID(1L)
            .hearingDaySchedule(new ArrayList<>(List.of(schedule))).build();
        Hearings hmcResponse = Hearings.hearingsWith()
            .caseRef(caseReferenceNumber).hmctsServiceCode("ABA5")
            .caseHearings(new ArrayList<>(List.of(ch))).build();

        when(authTokenGenerator.generate()).thenReturn(serviceAuthToken);
        when(systemUserService.getSysUserToken()).thenReturn(auth);
        when(hmcHearingApiClient.getHearingDetails(any(), any(), any(), any(), any(), any())).thenReturn(hmcResponse);

        hearingService.getHearings(auth, caseReferenceNumber);

        Mockito.verifyNoInteractions(locationRefDataService);
        Mockito.verifyNoInteractions(refDataUserService);
    }
}


