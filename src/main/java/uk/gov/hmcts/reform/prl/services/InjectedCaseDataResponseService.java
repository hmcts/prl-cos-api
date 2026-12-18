package uk.gov.hmcts.reform.prl.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.ccd.client.model.GetCaseCallbackResponse;
import uk.gov.hmcts.reform.ccd.client.model.metadatafields.CaseViewField;
import uk.gov.hmcts.reform.ccd.client.model.metadatafields.definition.FieldTypeDefinition;
import uk.gov.hmcts.reform.prl.enums.Roles;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;


@Slf4j
@Service
@RequiredArgsConstructor
public class InjectedCaseDataResponseService {
    private final FormattedTitleDisplayService formattedTitleDisplayService;
    private final UserService userService;
    public static final String INJECTED_FIELD_ID_CASE_DETAILS_TITLE = "injectedCaseDetailsTitle";
    public static final String FIELD_TYPE_TEXT = "Text";
    public static final String FIELD_TYPE_TEXT_ID = "Text";
    private static final String SUBMITTED_DATE_FORMAT = "yyyy-MM-dd";


    public GetCaseCallbackResponse getInjectedCallbackResponse(String authorisation, CaseData caseData) {
        String extendedCaseDetails = getInjectedCaseDetailsTitle(authorisation, caseData);

        CaseViewField caseViewField = getNewCaseField(INJECTED_FIELD_ID_CASE_DETAILS_TITLE, extendedCaseDetails);
        List<CaseViewField> caseViewFields = new ArrayList<>();
        caseViewFields.add(caseViewField);
        GetCaseCallbackResponse getCaseCallbackResponse = new GetCaseCallbackResponse();
        getCaseCallbackResponse.setMetadataFields(caseViewFields);

        return getCaseCallbackResponse;
    }

    private CaseViewField getNewCaseField(String fieldId, String fieldValue) {
        FieldTypeDefinition fieldTypeDefinition = new FieldTypeDefinition();
        CaseViewField caseViewField = new CaseViewField();
        caseViewField.setId(fieldId);
        caseViewField.setFormattedValue(fieldValue);
        caseViewField.setValue(fieldValue);
        caseViewField.setMetadata(true);
        fieldTypeDefinition.setId(FIELD_TYPE_TEXT_ID);
        fieldTypeDefinition.setType(FIELD_TYPE_TEXT);
        caseViewField.setFieldTypeDefinition(fieldTypeDefinition);

        return caseViewField;
    }

    private String getInjectedCaseDetailsTitle(String authorisation, CaseData caseData) {
        String caseName = isSolicitor(authorisation)
            ? caseData.getApplicantCaseName()
            : caseData.getCaseNameHmctsInternal();
        String injectedCaseDetailsTitle = formattedTitleDisplayService.getFormattedTitleDisplay(
            caseData.getApplicantCaseName(),
            caseName,
            caseData.getFamilymanCaseNumber(),
            caseData.getId(),
            getRelevantSwitchingDate(caseData.getIssueDate(), caseData.getDateSubmitted())

        );
        log.info("injectedCaseDetailsTitle:{}", injectedCaseDetailsTitle);
        return injectedCaseDetailsTitle;
    }

    private LocalDate getRelevantSwitchingDate(LocalDate issueDate, String dateSubmitted) {
        if (issueDate != null) {
            return  issueDate;
        }
        if (dateSubmitted == null) {
            return  null;
        }
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern(SUBMITTED_DATE_FORMAT);
        return LocalDate.from(dateFormatter.parse(dateSubmitted));
    }

    private boolean isSolicitor(String authorisation) {
        List<String> roles = userService.getUserDetails(authorisation).getRoles();
        return roles.contains(Roles.SOLICITOR.getValue());
    }
}
