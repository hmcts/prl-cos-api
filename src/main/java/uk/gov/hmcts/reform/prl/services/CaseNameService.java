package uk.gov.hmcts.reform.prl.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import joptsimple.internal.Strings;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.prl.models.complextypes.PartyDetails;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;

import java.time.LocalDate;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.apache.commons.collections.CollectionUtils.isEmpty;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.APPLICANT_CASE_NAME;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.C100_CASE_TYPE;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.CASE_NAME_HMCTS_INTERNAL;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.COURT_ID_FIELD;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.FL401_CASE_TYPE;

@Service
@RequiredArgsConstructor
public class CaseNameService {
    public static final String CA_CASE_NAME_FORMAT = "%s V %s";
    public static final String DA_CASE_NAME_FORMAT = "%s %s & %s %s";
    public static final String PREFIX_CASE_TYPE_CA = "P";
    public static final String PREFIX_CASE_TYPE_DA = "F";

    private static final Pattern CASENAME_PREFIX_PATTERN = Pattern.compile("^([A-Z]{2}\\d{2}[A-Z]\\d{2})\\s-\\s.*");

    private final FeatureToggleService featureToggleService;
    private final CourtPrefixDataLoader courtPrefixDataLoader;
    private final ObjectMapper objectMapper;

    public String getCaseNameForCA(String applicantLastName, String respondentLastName) {
        return String.format(CA_CASE_NAME_FORMAT, applicantLastName, respondentLastName);
    }

    public String getCaseNameForDA(String applicantFirstName, String applicantLastName, String respondentFirstName, String respondentLastName) {
        return String.format(DA_CASE_NAME_FORMAT, applicantFirstName, applicantLastName, respondentFirstName, respondentLastName);
    }

    public void setFinalCaseName(Map<String, Object> updatedCaseData, CaseData caseData) {
        if (C100_CASE_TYPE.equals(caseData.getCaseTypeOfApplication())) {
            setCaseNameForCA(updatedCaseData, caseData);
        } else if (FL401_CASE_TYPE.equals(caseData.getCaseTypeOfApplication())) {
            setCaseNameForDA(updatedCaseData, caseData);
        } else {
            throw new RuntimeException("Invalid caseTypeOfApplication found for case " + caseData.getId());
        }
    }

    private void setCaseNameForCA(Map<String, Object> updatedCaseData, CaseData caseData) {
        if (!isEmpty(caseData.getApplicants()) && !isEmpty(caseData.getRespondents())) {
            PartyDetails applicant = caseData.getApplicants().stream().findFirst().orElseThrow().getValue();
            PartyDetails respondent = caseData.getRespondents().stream().findFirst().orElseThrow().getValue();
            String caseName = getCaseNameForCA(applicant.getLastName(), respondent.getLastName());
            updateCaseName(caseData.getIssueDate(), true, updatedCaseData, caseName);
        }
    }

    private void setCaseNameForDA(Map<String, Object> updatedCaseData, CaseData caseData) {
        PartyDetails applicant = caseData.getApplicantsFL401();
        PartyDetails respondent = caseData.getRespondentsFL401();
        if (applicant != null && respondent != null) {
            String caseName = getCaseNameForDA(applicant.getFirstName(), applicant.getLastName(),
                                            respondent.getFirstName(), respondent.getLastName());
            updateCaseName(caseData.getIssueDate(), false, updatedCaseData, caseName);
        }
    }

    private void updateCaseName(LocalDate issueDate, boolean isCAorDA, Map<String, Object> updatedCaseData, String caseName) {
        updatedCaseData.put(APPLICANT_CASE_NAME, caseName);
        String epimmsId = objectMapper.convertValue(updatedCaseData.get(COURT_ID_FIELD), String.class);

        String currentInternalCaseName =
            objectMapper.convertValue(updatedCaseData.getOrDefault(CASE_NAME_HMCTS_INTERNAL, StringUtils.EMPTY), String.class);

        String internalCaseName = getInternalCaseNameForIssueDate(epimmsId, caseName, currentInternalCaseName, issueDate, isCAorDA);
        updatedCaseData.put(CASE_NAME_HMCTS_INTERNAL, internalCaseName);
    }

    public String getInternalCaseNameForIssueDate(
        String epimmsId, String caseName, String currentInternalCaseName, LocalDate issueDate, boolean isCAorDA) {
        String internalCaseName = caseName;
        if (featureToggleService.isCaseDateOnOrAfterReleaseDate(issueDate)) {
            String prefix = extractPrefixFromCurrentInternalCaseName(currentInternalCaseName);

            if (StringUtils.isBlank(prefix)) {
                String courtLocation = courtPrefixDataLoader.getPrefixForGivenEpimmsId(epimmsId);
                String yearIssued = String.valueOf(issueDate.getYear()).substring(2);
                String caseType = isCAorDA ? PREFIX_CASE_TYPE_CA : PREFIX_CASE_TYPE_DA;
                String monthIssued = StringUtils.leftPad(String.valueOf(issueDate.getMonthValue()), 2).replaceAll(" ", "0");
                prefix =  courtLocation + yearIssued + caseType + monthIssued;
            }

            internalCaseName = prefix + " - " + internalCaseName;
        }
        return  internalCaseName;
    }

    private String extractPrefixFromCurrentInternalCaseName(String currentInternalCaseName) {
        String prefix = Strings.EMPTY;
        if (StringUtils.isNotBlank(currentInternalCaseName)) {
            Matcher prefixMatcher = CASENAME_PREFIX_PATTERN.matcher(currentInternalCaseName);
            prefix = prefixMatcher.matches() ? prefixMatcher.group(1) : Strings.EMPTY;
        }
        return prefix;
    }
}
