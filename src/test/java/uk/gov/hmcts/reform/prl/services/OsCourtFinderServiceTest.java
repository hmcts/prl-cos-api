package uk.gov.hmcts.reform.prl.services;

import ch.qos.logback.classic.Logger;
import javassist.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import uk.gov.hmcts.reform.prl.clients.os.OsCourtFinderApi;
import uk.gov.hmcts.reform.prl.controllers.testingsupport.TestLogAppender;
import uk.gov.hmcts.reform.prl.exception.OsCourtLookupException;
import uk.gov.hmcts.reform.prl.models.LocalAuthorityCourt;
import uk.gov.hmcts.reform.prl.models.court.CourtOnboardingResponse;
import uk.gov.hmcts.reform.prl.models.court.CourtVenue;
import uk.gov.hmcts.reform.prl.models.ordnancesurvey.Dpa;
import uk.gov.hmcts.reform.prl.models.ordnancesurvey.OsPlacesResponse;
import uk.gov.hmcts.reform.prl.models.ordnancesurvey.Result;
import uk.gov.hmcts.reform.prl.utils.csv.CsvReader;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OsCourtFinderServiceTest {
    @Mock
    private SystemUserService systemUserService;
    @Mock
    private OsCourtFinderApi osCourtFinderApi;
    @Mock
    private LocalAuthorityCourtDataLoader localAuthorityCourtDataLoader;
    @Mock
    private LocationRefDataService locationRefDataService;
    @InjectMocks
    private OsCourtFinderService osCourtFinderService;

    @ParameterizedTest
    @ValueSource(strings = {"SA1 2FA", "sa1 2fa"})
    void resolvesCourtUsingOsAndRefDataWhenNoPostcodeOverrideMatches(String postcode) throws Exception {
        LocalAuthorityCourt mapping = LocalAuthorityCourt.builder().localCustodianCode("123")
            .specificPostCodes(List.of("SW16")).epimmsId("234946").build();
        when(localAuthorityCourtDataLoader.getLocalAuthorityCourtList()).thenReturn(List.of(mapping));
        when(osCourtFinderApi.findCouncilByPostcode(postcode)).thenReturn(osResponse("123", "Swansea"));
        CourtVenue venue = CourtVenue.builder().courtEpimmsId("234946")
            .siteName("Swansea Civil Justice Centre").courtName("Swansea Civil And Family Justice Centre").build();
        when(systemUserService.getSysUserToken()).thenReturn("system-token");
        when(locationRefDataService.getCourtDetailsFromEpimmsId("234946", "system-token"))
            .thenReturn(Optional.of(venue));

        CourtVenue actual = osCourtFinderService.getC100NearestFamilyCourt(postcode);

        assertSame(venue, actual);
        assertEquals("Swansea Civil Justice Centre", actual.getCourtDisplayName());
        assertEquals("234946", actual.getCourtEpimmsId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"N11 1JD", "n11 1jd", "n11 1Jd", "n111jd", "  n11 1jd  "})
    void specificPostcodeMappingDoesNotCallOs(String postcode) throws Exception {
        when(localAuthorityCourtDataLoader.getLocalAuthorityCourtList()).thenReturn(List.of(
            LocalAuthorityCourt.map(Map.of("Specific PostCodes", " n11 ; ; ", "epimms", "123456"))));
        CourtVenue venue = CourtVenue.builder().courtEpimmsId("123456")
            .siteName("Family Court").courtName("Formal Family Court").build();
        when(systemUserService.getSysUserToken()).thenReturn("system-token");
        when(locationRefDataService.getCourtDetailsFromEpimmsId("123456", "system-token"))
            .thenReturn(Optional.of(venue));

        assertSame(venue, osCourtFinderService.getC100NearestFamilyCourt(postcode));
        verifyNoInteractions(osCourtFinderApi);
        assertEquals("Family Court", venue.getCourtDisplayName());
    }

    @ParameterizedTest
    @CsvSource({
        "sw16 6eg, 356855",
        "n4 1ee, 356855",
        "e7 9qf, 898213",
        "e4 7en, 356855",
        "po9 1pp, 460592",
        "po10 7aw, 460592"
    })
    void resolvesPostcodeOverridesFromBundledCsvWithoutCallingOs(String postcode, String epimmsId) throws Exception {
        OsCourtFinderService service = new OsCourtFinderService(
            systemUserService, osCourtFinderApi, new LocalAuthorityCourtDataLoader(new CsvReader()), locationRefDataService);
        CourtVenue venue = CourtVenue.builder().courtEpimmsId(epimmsId).build();
        when(systemUserService.getSysUserToken()).thenReturn("system-token");
        when(locationRefDataService.getCourtDetailsFromEpimmsId(epimmsId, "system-token"))
            .thenReturn(Optional.of(venue));

        assertSame(venue, service.getC100NearestFamilyCourt(postcode));
        verifyNoInteractions(osCourtFinderApi);
    }

    @Test
    void returnsNullWhenNoLocalAuthorityMatches() throws Exception {
        when(localAuthorityCourtDataLoader.getLocalAuthorityCourtList()).thenReturn(List.of());
        when(osCourtFinderApi.findCouncilByPostcode("SA1 2FA")).thenReturn(osResponse("123", "Swansea"));

        assertNull(osCourtFinderService.getC100NearestFamilyCourt("SA1 2FA"));
        verifyNoInteractions(locationRefDataService, systemUserService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"G206HQ", "G20 6HQ"})
    void routesRecognisedPostcodeWithoutBundledCsvMappingToLegacy(String postcode) throws Exception {
        OsCourtFinderService service = new OsCourtFinderService(
            systemUserService, osCourtFinderApi, new LocalAuthorityCourtDataLoader(new CsvReader()), locationRefDataService);
        CourtFinderService courtFinder = new CourtFinderService(service, locationRefDataService, systemUserService);
        when(osCourtFinderApi.findCouncilByPostcode(postcode)).thenReturn(osResponse("9067", "GLASGOW CITY"));

        CourtOnboardingResponse response = courtFinder.getC100CourtOnboardingStatus(postcode);

        assertFalse(response.isOnboarded());
        assertNull(response.getEpimmsId());
        assertNull(response.getCourtName());
        verify(osCourtFinderApi).findCouncilByPostcode(postcode);
        verifyNoInteractions(locationRefDataService, systemUserService);
    }

    @Test
    void rejectsUnknownPostcodeInsteadOfRoutingToLegacy() throws Exception {
        OsCourtFinderService service = new OsCourtFinderService(
            systemUserService, osCourtFinderApi, new LocalAuthorityCourtDataLoader(new CsvReader()), locationRefDataService);
        CourtFinderService courtFinder = new CourtFinderService(service, locationRefDataService, systemUserService);
        when(osCourtFinderApi.findCouncilByPostcode("ZZ1 1ZZ"))
            .thenReturn(OsPlacesResponse.builder().results(List.of()).build());

        assertThrows(NotFoundException.class, () -> courtFinder.getC100CourtOnboardingStatus("ZZ1 1ZZ"));
        verifyNoInteractions(locationRefDataService, systemUserService);
    }

    @Test
    void returnsNullWhenVenueIsMissing() throws Exception {
        when(localAuthorityCourtDataLoader.getLocalAuthorityCourtList()).thenReturn(List.of(
            LocalAuthorityCourt.builder().specificPostCodes(List.of("N11")).epimmsId("123456").build()));
        when(systemUserService.getSysUserToken()).thenReturn("system-token");
        when(locationRefDataService.getCourtDetailsFromEpimmsId("123456", "system-token"))
            .thenReturn(Optional.empty());

        assertNull(osCourtFinderService.getC100NearestFamilyCourt("N11 1JD"));
    }

    @Test
    void rejectsMissingPostcode() {
        assertThrows(IllegalArgumentException.class, () -> osCourtFinderService.getC100NearestFamilyCourt(null));
        assertThrows(IllegalArgumentException.class, () -> osCourtFinderService.getC100NearestFamilyCourt(""));
        verifyNoInteractions(osCourtFinderApi, locationRefDataService);
    }

    @Test
    void skipsResultsWithoutCustodianDescription() throws NotFoundException {
        when(osCourtFinderApi.findCouncilByPostcode("SA1 2FA")).thenReturn(OsPlacesResponse.builder()
            .results(List.of(Result.builder().dpa(Dpa.builder().localCustodianCode("wrong").build()).build(),
                             osResponse("123", "Swansea").getResults().getFirst())).build());
        assertEquals("123", osCourtFinderService.getLocalCustodianCodeByPostCode("SA1 2FA"));
    }

    @Test
    void propagatesOsFailureWithOriginalCauseWithoutLookingUpRefData() throws Exception {
        RuntimeException failure = new RuntimeException("unavailable");
        when(localAuthorityCourtDataLoader.getLocalAuthorityCourtList()).thenReturn(List.of());
        when(osCourtFinderApi.findCouncilByPostcode("SA1 2FA")).thenThrow(failure);

        OsCourtLookupException exception = assertThrows(OsCourtLookupException.class,
            () -> new CourtFinderService(osCourtFinderService, locationRefDataService, systemUserService)
                .getC100CourtOnboardingStatus("SA1 2FA"));

        assertSame(failure, exception.getCause());
        verifyNoInteractions(locationRefDataService, systemUserService);
    }

    @Test
    void returnsNullWhenOsResponseIsEmpty() throws Exception {
        when(osCourtFinderApi.findCouncilByPostcode("SA1 2FA")).thenReturn(OsPlacesResponse.builder().build());
        assertNull(osCourtFinderService.getLocalCustodianCodeByPostCode("SA1 2FA"));
    }

    @Test
    void propagatesOsFailureWithoutLoggingSensitiveDetails() throws NotFoundException {
        Logger logger = (Logger) LoggerFactory.getLogger(OsCourtFinderService.class);
        TestLogAppender appender = new TestLogAppender();
        appender.start();
        logger.addAppender(appender);
        String postcode = "EC2A2AB";
        IllegalStateException failure = new IllegalStateException("Lookup failed for " + postcode + "?key=test-api-key");
        when(osCourtFinderApi.findCouncilByPostcode(postcode)).thenThrow(failure);

        try {
            OsCourtLookupException exception = assertThrows(OsCourtLookupException.class,
                () -> osCourtFinderService.getLocalCustodianCodeByPostCode(postcode));

            assertSame(failure, exception.getCause());
            assertTrue(appender.getEvents().stream().anyMatch(event -> event.getFormattedMessage().equals(
                "Ordnance Survey local custodian lookup failed (exception type: IllegalStateException)")));
            assertTrue(appender.getEvents().stream().noneMatch(event -> event.getFormattedMessage().contains(postcode)
                || event.getFormattedMessage().contains("test-api-key")
                || event.getFormattedMessage().contains("Lookup failed for")));
            appender.getEvents().forEach(event -> assertNull(event.getThrowableProxy()));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void shouldReturnNullIfOsApiReturnNull() throws NotFoundException {
        when(osCourtFinderApi.findCouncilByPostcode("EC2A2AB")).thenReturn(null);

        assertNull(osCourtFinderService.getLocalCustodianCodeByPostCode("EC2A2AB"));
    }

    private OsPlacesResponse osResponse(String code, String description) {
        return OsPlacesResponse.builder().results(List.of(Result.builder().dpa(Dpa.builder()
            .localCustodianCode(code).localCustodianCodeDescription(description).build()).build())).build();
    }
}
