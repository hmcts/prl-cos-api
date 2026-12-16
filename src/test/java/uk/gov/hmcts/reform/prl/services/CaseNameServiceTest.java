package uk.gov.hmcts.reform.prl.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.prl.models.Element;
import uk.gov.hmcts.reform.prl.models.complextypes.PartyDetails;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.COURT_ID_FIELD;

@ExtendWith(MockitoExtension.class)
class CaseNameServiceTest {
    private static final LocalDate ISSUED_DATE_BEFORE = LocalDate.of(2026, 9, 1);
    private static final LocalDate ISSUED_DATE_AFTER = LocalDate.of(2026, 12, 1);

    @InjectMocks
    CaseNameService caseNameService;

    @Mock
    FeatureToggleService featureToggleService;
    @Mock
    CourtPrefixDataLoader courtPrefixDataLoader;
    @Mock
    ObjectMapper objectMapper;

    @Mock
    CaseData caseData;
    @Mock
    PartyDetails applicant;
    @Mock
    PartyDetails respondent;

    Map<String, Object> updatedCaseData = new HashMap<>();

    @Test
    void shouldGetFinalCaseNameC100() {
        assertEquals("app1LN V respLN", caseNameService.getCaseNameForCA("app1LN", "respLN"));
    }

    @Test
    void shouldGetFinalCaseNameFL01() {
        assertEquals("app1FN app1LN & respFN respLN",
                     caseNameService.getCaseNameForDA("app1FN", "app1LN", "respFN", "respLN"));
    }

    @Test
    void shouldSetFinalCaseNameC100() {
        when(applicant.getLastName()).thenReturn("AppLN");
        when(respondent.getLastName()).thenReturn("RespLN");

        List<Element<PartyDetails>> applicantsList = List.of(Element.<PartyDetails>builder().value(applicant).build());
        List<Element<PartyDetails>> respondentsList = List.of(Element.<PartyDetails>builder().value(respondent).build());
        when(caseData.getApplicants()).thenReturn(applicantsList);
        when(caseData.getRespondents()).thenReturn(respondentsList);
        when(caseData.getCaseTypeOfApplication()).thenReturn("C100");

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertEquals("AppLN V RespLN", updatedCaseData.get("applicantCaseName"));
        assertEquals("AppLN V RespLN", updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldSetFinalCaseNameFL401() {
        when(applicant.getFirstName()).thenReturn("AppFN");
        when(applicant.getLastName()).thenReturn("AppLN");
        when(respondent.getFirstName()).thenReturn("RespFN");
        when(respondent.getLastName()).thenReturn("RespLN");

        when(caseData.getApplicantsFL401()).thenReturn(applicant);
        when(caseData.getRespondentsFL401()).thenReturn(respondent);
        when(caseData.getCaseTypeOfApplication()).thenReturn("FL401");

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertEquals("AppFN AppLN & RespFN RespLN", updatedCaseData.get("applicantCaseName"));
        assertEquals("AppFN AppLN & RespFN RespLN", updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldUpdateFinalCaseNameC100AWithoutCaseIssued() {
        updatedCaseData.put("applicantCaseName", "CaseNameBefore");
        when(applicant.getLastName()).thenReturn("AppLN");
        when(respondent.getLastName()).thenReturn("RespLN");

        List<Element<PartyDetails>> applicantsList = List.of(Element.<PartyDetails>builder().value(applicant).build());
        List<Element<PartyDetails>> respondentsList = List.of(Element.<PartyDetails>builder().value(respondent).build());
        when(caseData.getApplicants()).thenReturn(applicantsList);
        when(caseData.getRespondents()).thenReturn(respondentsList);
        when(caseData.getCaseTypeOfApplication()).thenReturn("C100");
        when(featureToggleService.isCaseDateOnOrAfterReleaseDate(any())).thenReturn(false);

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertEquals("AppLN V RespLN", updatedCaseData.get("applicantCaseName"));
        assertEquals("AppLN V RespLN", updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldUpdateFinalCaseNameC100ABefore() {
        updatedCaseData.put("applicantCaseName", "CaseNameBefore");
        when(applicant.getLastName()).thenReturn("AppLN");
        when(respondent.getLastName()).thenReturn("RespLN");

        List<Element<PartyDetails>> applicantsList = List.of(Element.<PartyDetails>builder().value(applicant).build());
        List<Element<PartyDetails>> respondentsList = List.of(Element.<PartyDetails>builder().value(respondent).build());
        when(caseData.getApplicants()).thenReturn(applicantsList);
        when(caseData.getRespondents()).thenReturn(respondentsList);
        when(caseData.getCaseTypeOfApplication()).thenReturn("C100");
        when(caseData.getIssueDate()).thenReturn(ISSUED_DATE_BEFORE);
        when(featureToggleService.isCaseDateOnOrAfterReleaseDate(any())).thenReturn(false);

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertEquals("AppLN V RespLN", updatedCaseData.get("applicantCaseName"));
        assertEquals("AppLN V RespLN", updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldUpdateFinalCaseNameC100After() {
        updatedCaseData.put("applicantCaseName", "CaseNameBefore");
        updatedCaseData.put(COURT_ID_FIELD, "234946");
        when(applicant.getLastName()).thenReturn("AppLN");
        when(respondent.getLastName()).thenReturn("RespLN");

        List<Element<PartyDetails>> applicantsList = List.of(Element.<PartyDetails>builder().value(applicant).build());
        List<Element<PartyDetails>> respondentsList = List.of(Element.<PartyDetails>builder().value(respondent).build());
        when(caseData.getApplicants()).thenReturn(applicantsList);
        when(caseData.getRespondents()).thenReturn(respondentsList);
        when(caseData.getCaseTypeOfApplication()).thenReturn("C100");
        when(caseData.getIssueDate()).thenReturn(ISSUED_DATE_AFTER);
        when(courtPrefixDataLoader.getPrefixForGivenEpimmsId(any())).thenReturn("WV");
        when(featureToggleService.isCaseDateOnOrAfterReleaseDate(any())).thenReturn(true);

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertEquals("AppLN V RespLN", updatedCaseData.get("applicantCaseName"));
        assertEquals("WV26P12 - AppLN V RespLN", updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldSetInternalCaseNameWithNewPrefixWhenExistingPrefixDoesNotExist() {
        updatedCaseData.put("applicantCaseName", "CaseNameBefore");
        updatedCaseData.put("caseNameHmctsInternal", "CaseNameBefore");
        updatedCaseData.put(COURT_ID_FIELD, "234946");
        when(applicant.getLastName()).thenReturn("AppLN");
        when(respondent.getLastName()).thenReturn("RespLN");

        List<Element<PartyDetails>> applicantsList = List.of(Element.<PartyDetails>builder().value(applicant).build());
        List<Element<PartyDetails>> respondentsList = List.of(Element.<PartyDetails>builder().value(respondent).build());
        when(caseData.getApplicants()).thenReturn(applicantsList);
        when(caseData.getRespondents()).thenReturn(respondentsList);
        when(caseData.getCaseTypeOfApplication()).thenReturn("C100");
        when(caseData.getIssueDate()).thenReturn(ISSUED_DATE_AFTER);
        when(courtPrefixDataLoader.getPrefixForGivenEpimmsId(any())).thenReturn("WV");
        when(featureToggleService.isCaseDateOnOrAfterReleaseDate(any())).thenReturn(true);

        when(objectMapper.convertValue("234946", String.class))
            .thenReturn("234946");
        when(objectMapper.convertValue("CaseNameBefore", String.class))
            .thenReturn("CaseNameBefore");

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertEquals("AppLN V RespLN", updatedCaseData.get("applicantCaseName"));
        assertEquals("WV26P12 - AppLN V RespLN", updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldSetInternalCaseNameWithExistingPrefixWhenExistingPrefixExists() {
        updatedCaseData.put("applicantCaseName", "CaseNameBefore");
        updatedCaseData.put("caseNameHmctsInternal", "BK26P12 - CaseNameBefore");
        updatedCaseData.put(COURT_ID_FIELD, "234946");
        when(applicant.getFirstName()).thenReturn("AppFN");
        when(applicant.getLastName()).thenReturn("AppLN");
        when(respondent.getFirstName()).thenReturn("RespFN");
        when(respondent.getLastName()).thenReturn("RespLN");

        when(objectMapper.convertValue("234946", String.class))
            .thenReturn("234946");
        when(objectMapper.convertValue("BK26P12 - CaseNameBefore", String.class))
            .thenReturn("BK26P12 - CaseNameBefore");

        when(caseData.getApplicantsFL401()).thenReturn(applicant);
        when(caseData.getRespondentsFL401()).thenReturn(respondent);
        when(caseData.getCaseTypeOfApplication()).thenReturn("FL401");
        when(caseData.getIssueDate()).thenReturn(ISSUED_DATE_AFTER);
        when(featureToggleService.isCaseDateOnOrAfterReleaseDate(any())).thenReturn(true);

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertEquals("AppFN AppLN & RespFN RespLN", updatedCaseData.get("applicantCaseName"));
        assertEquals("BK26P12 - AppFN AppLN & RespFN RespLN", updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldUpdateFinalCaseNameFL401Before() {
        updatedCaseData.put("applicantCaseName", "CaseNameBefore");
        when(applicant.getFirstName()).thenReturn("AppFN");
        when(applicant.getLastName()).thenReturn("AppLN");
        when(respondent.getFirstName()).thenReturn("RespFN");
        when(respondent.getLastName()).thenReturn("RespLN");

        when(caseData.getApplicantsFL401()).thenReturn(applicant);
        when(caseData.getRespondentsFL401()).thenReturn(respondent);
        when(caseData.getCaseTypeOfApplication()).thenReturn("FL401");
        when(caseData.getIssueDate()).thenReturn(ISSUED_DATE_BEFORE);
        when(featureToggleService.isCaseDateOnOrAfterReleaseDate(any())).thenReturn(false);

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertEquals("AppFN AppLN & RespFN RespLN", updatedCaseData.get("applicantCaseName"));
        assertEquals("AppFN AppLN & RespFN RespLN", updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldUpdateFinalCaseNameFL401After() {
        updatedCaseData.put("applicantCaseName", "CaseNameBefore");
        updatedCaseData.put(COURT_ID_FIELD, "234946");
        when(applicant.getFirstName()).thenReturn("AppFN");
        when(applicant.getLastName()).thenReturn("AppLN");
        when(respondent.getFirstName()).thenReturn("RespFN");
        when(respondent.getLastName()).thenReturn("RespLN");

        when(caseData.getApplicantsFL401()).thenReturn(applicant);
        when(caseData.getRespondentsFL401()).thenReturn(respondent);
        when(caseData.getCaseTypeOfApplication()).thenReturn("FL401");
        when(courtPrefixDataLoader.getPrefixForGivenEpimmsId(any())).thenReturn("WV");
        when(caseData.getIssueDate()).thenReturn(ISSUED_DATE_AFTER);
        when(featureToggleService.isCaseDateOnOrAfterReleaseDate(any())).thenReturn(true);

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertEquals("AppFN AppLN & RespFN RespLN", updatedCaseData.get("applicantCaseName"));
        assertEquals("WV26F12 - AppFN AppLN & RespFN RespLN", updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldNotSetFinalCaseNameC100WhenApplicantsEmpty() {
        List<Element<PartyDetails>> applicantsList = new ArrayList<>();
        when(caseData.getApplicants()).thenReturn(applicantsList);
        when(caseData.getCaseTypeOfApplication()).thenReturn("C100");

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertNull(updatedCaseData.get("applicantCaseName"));
        assertNull(updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldNotSetFinalCaseNameC100WhenRespondentsEmpty() {
        List<Element<PartyDetails>> applicantsList = List.of(Element.<PartyDetails>builder().value(applicant).build());
        List<Element<PartyDetails>> respondentsList = new ArrayList<>();
        when(caseData.getApplicants()).thenReturn(applicantsList);
        when(caseData.getRespondents()).thenReturn(respondentsList);
        when(caseData.getCaseTypeOfApplication()).thenReturn("C100");

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertNull(updatedCaseData.get("applicantCaseName"));
        assertNull(updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldNotSetFinalCaseNameFL401WhenApplicantNull() {
        when(caseData.getCaseTypeOfApplication()).thenReturn("FL401");

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertNull(updatedCaseData.get("applicantCaseName"));
        assertNull(updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldNotSetFinalCaseNameFL401WhenRespondentNull() {
        when(caseData.getCaseTypeOfApplication()).thenReturn("FL401");
        when(caseData.getApplicantsFL401()).thenReturn(applicant);

        caseNameService.setFinalCaseName(updatedCaseData, caseData);

        assertNull(updatedCaseData.get("applicantCaseName"));
        assertNull(updatedCaseData.get("caseNameHmctsInternal"));
    }

    @Test
    void shouldNotSetFinalCaseNameForInvalidCaseType() {
        when(caseData.getId()).thenReturn(1234L);
        when(caseData.getCaseTypeOfApplication()).thenReturn("INVALID");

        Exception exception = assertThrows(RuntimeException.class, () ->
            caseNameService.setFinalCaseName(updatedCaseData, caseData));

        assertEquals("Invalid caseTypeOfApplication found for case 1234", exception.getMessage());
    }
}
