package uk.gov.hmcts.reform.prl.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.reform.ccd.client.model.GetCaseCallbackResponse;
import uk.gov.hmcts.reform.idam.client.models.UserDetails;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InjectedCaseDataResponseServiceTest {
    @InjectMocks
    InjectedCaseDataResponseService injectedCaseDataResponseService;
    @Mock
    FormattedTitleDisplayService formattedTitleDisplayService;
    @Mock
    UserService userService;

    public static final String AUTH_TOKEN = "Bearer TestAuthToken";

    @Test
    void shouldSetExtendedDetails() {
        String appCaseName = "appCaseName";
        String caseNameHmctsInternal = "caseNameHmctsInternal";
        String familymanCaseNumber = "familymanCaseNumber";
        Long id = 1234567890123456L;
        LocalDate issueDate = LocalDate.of(2026, 10, 31);
        CaseData caseData = CaseData.builder().applicantCaseName(appCaseName)
            .caseNameHmctsInternal(caseNameHmctsInternal)
            .familymanCaseNumber(familymanCaseNumber)
            .id(id)
            .issueDate(issueDate)
            .build();

        String expectedTitle = "some new title";
        when(formattedTitleDisplayService.getFormattedTitleDisplay(
            appCaseName,
            caseNameHmctsInternal,
            familymanCaseNumber,
            id,
            issueDate
        )).thenReturn(expectedTitle);
        when(userService.getUserDetails(any())).thenReturn(UserDetails.builder().roles(List.of("caseworker-privatelaw")).build());

        GetCaseCallbackResponse getCaseCallbackResponse = injectedCaseDataResponseService.getInjectedCallbackResponse(AUTH_TOKEN, caseData);
        assertThat(getCaseCallbackResponse.getMetadataFields().getFirst().getValue()).isEqualTo(
            expectedTitle);
    }

    @Test
    void shouldSetExtendedDetailsForSubmitted() {
        String appCaseName = "appCaseName";
        String caseNameHmctsInternal = "caseNameHmctsInternal";
        String familymanCaseNumber = "familymanCaseNumber";
        LocalDate dateSubmitted = LocalDate.of(2026, 11, 30);
        Long id = 1234567890123456L;
        CaseData caseData = CaseData.builder().applicantCaseName(appCaseName)
            .caseNameHmctsInternal(caseNameHmctsInternal)
            .familymanCaseNumber(familymanCaseNumber)
            .id(id)
            .dateSubmitted("2026-11-30")
            .build();

        String expectedTitle = "some new title";
        when(formattedTitleDisplayService.getFormattedTitleDisplay(
            appCaseName,
            caseNameHmctsInternal,
            familymanCaseNumber,
            id,
            dateSubmitted
        )).thenReturn(expectedTitle);
        when(userService.getUserDetails(any())).thenReturn(UserDetails.builder().roles(List.of("caseworker-privatelaw")).build());

        GetCaseCallbackResponse getCaseCallbackResponse = injectedCaseDataResponseService.getInjectedCallbackResponse(AUTH_TOKEN, caseData);
        assertThat(getCaseCallbackResponse.getMetadataFields().getFirst().getValue()).isEqualTo(
            expectedTitle);
    }

    @Test
    void shouldSetExtendedDetailsForNullDates() {
        String appCaseName = "appCaseName";
        String caseNameHmctsInternal = "caseNameHmctsInternal";
        String familymanCaseNumber = "familymanCaseNumber";
        Long id = 1234567890123456L;
        CaseData caseData = CaseData.builder().applicantCaseName(appCaseName)
            .caseNameHmctsInternal(caseNameHmctsInternal)
            .familymanCaseNumber(familymanCaseNumber)
            .id(id)
            .build();

        String expectedTitle = "some new title";
        when(formattedTitleDisplayService.getFormattedTitleDisplay(
            appCaseName,
            caseNameHmctsInternal,
            familymanCaseNumber,
            id,
            null
        )).thenReturn(expectedTitle);
        when(userService.getUserDetails(any())).thenReturn(UserDetails.builder().roles(List.of("caseworker-privatelaw")).build());

        GetCaseCallbackResponse getCaseCallbackResponse = injectedCaseDataResponseService.getInjectedCallbackResponse(AUTH_TOKEN, caseData);
        assertThat(getCaseCallbackResponse.getMetadataFields().getFirst().getValue()).isEqualTo(
            expectedTitle);
    }

    @Test
    void shouldSetExtendedDetailsForSolicitor() {
        String appCaseName = "appCaseName";
        String caseNameHmctsInternal = "caseNameHmctsInternal";
        String familymanCaseNumber = "familymanCaseNumber";
        Long id = 1234567890123456L;
        LocalDate issueDate = LocalDate.of(2026, 10, 31);
        CaseData caseData = CaseData.builder().applicantCaseName(appCaseName)
            .caseNameHmctsInternal(caseNameHmctsInternal)
            .familymanCaseNumber(familymanCaseNumber)
            .id(id)
            .issueDate(issueDate)
            .build();

        String expectedTitle = "some new title";
        when(formattedTitleDisplayService.getFormattedTitleDisplay(
            appCaseName,
            appCaseName,
            familymanCaseNumber,
            id,
            issueDate
        )).thenReturn(expectedTitle);
        when(userService.getUserDetails(any())).thenReturn(UserDetails.builder().roles(List.of("caseworker-privatelaw-solicitor")).build());

        GetCaseCallbackResponse getCaseCallbackResponse = injectedCaseDataResponseService.getInjectedCallbackResponse(AUTH_TOKEN, caseData);
        assertThat(getCaseCallbackResponse.getMetadataFields().getFirst().getValue()).isEqualTo(
            expectedTitle);
    }
}
