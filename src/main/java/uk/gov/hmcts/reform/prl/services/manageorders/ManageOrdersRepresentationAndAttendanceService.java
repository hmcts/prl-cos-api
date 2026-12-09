package uk.gov.hmcts.reform.prl.services.manageorders;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.prl.models.DraftOrder;
import uk.gov.hmcts.reform.prl.models.OtherDraftOrderDetails;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;

import java.util.Map;

import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.TERMS_OF_ORDER_EXPLAINED_BY_COURT;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.TERMS_OF_ORDER_EXPLAINED_BY_COURT_DEFAULT_TEXT;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.DID_RESPONDENT_ATTEND;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.FL401_CASE_TYPE;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.WAS_RESPONDENT_REPRESENTED;
import static uk.gov.hmcts.reform.prl.enums.manageorders.AmendOrderCheckEnum.judgeOrLegalAdvisorCheck;
import static uk.gov.hmcts.reform.prl.enums.manageorders.AmendOrderCheckEnum.managerCheck;

@Service
@RequiredArgsConstructor
public class ManageOrdersRepresentationAndAttendanceService {

    private boolean didRespondentAttendWithoutRepresentation(DraftOrder selectedOrder) {
        return selectedOrder.getDidRespondentAttend().getDisplayedValue().equals("Yes")
            && selectedOrder.getWasRespondentRepresented().getDisplayedValue().equals("No");
    }

    private boolean shouldPrePopulateTermsOfOrderExplainedByCourtForEditingOrder(CaseData caseData, DraftOrder selectedOrder) {
        if (!didRespondentAttendWithoutRepresentation(selectedOrder) && isCourtTermsOfOrderTextBoxEmpty(selectedOrder)) {
            OtherDraftOrderDetails otherDetails = selectedOrder.getOtherDetails();
            if (otherDetails != null && otherDetails.getReviewRequiredBy() != null
                && (otherDetails.getReviewRequiredBy().getDisplayedValue().equalsIgnoreCase(managerCheck.getDisplayedValue())
                || otherDetails.getReviewRequiredBy().getDisplayedValue().equalsIgnoreCase(judgeOrLegalAdvisorCheck.getDisplayedValue()))) {
                return true;
            } else {
                return caseData.getDoYouWantToEditTheOrder() != null && caseData.getDoYouWantToEditTheOrder().getDisplayedValue().equalsIgnoreCase(
                    "Yes");
            }
        }
        return false;
    }

    private boolean isCourtTermsOfOrderTextBoxEmpty(DraftOrder selectedOrder) {
        return selectedOrder.getTermsOfOrderExplainedByCourt() == null
            || selectedOrder.getTermsOfOrderExplainedByCourt().isEmpty();
    }

    public void populateCaseDataForRepresentationAndAttendance(CaseData caseData, Map<String, Object> caseDataMap, DraftOrder selectedOrder) {
        if (selectedOrder.getOrderType() != null && selectedOrder.getOrderType().getDisplayedValue() != null
            && selectedOrder.getOrderType().getDisplayedValue().equalsIgnoreCase("Non-molestation order (FL404A)")) {
            caseDataMap.put(DID_RESPONDENT_ATTEND, selectedOrder.getDidRespondentAttend());
            caseDataMap.put(WAS_RESPONDENT_REPRESENTED, selectedOrder.getWasRespondentRepresented());
            if (shouldPrePopulateTermsOfOrderExplainedByCourtForEditingOrder(caseData, selectedOrder)) {
                caseDataMap.put(TERMS_OF_ORDER_EXPLAINED_BY_COURT, TERMS_OF_ORDER_EXPLAINED_BY_COURT_DEFAULT_TEXT);
            }
            if (didRespondentAttendWithoutRepresentation(selectedOrder)) {
                caseDataMap.put(TERMS_OF_ORDER_EXPLAINED_BY_COURT, selectedOrder.getTermsOfOrderExplainedByCourt());
            }
        }
    }

    public void prePopulateTermsOfOrderExplainedByCourtWithDefaultText(CaseData caseData, Map<String, Object> caseDataUpdated) {

        if (caseData.getManageOrders() != null && caseData.getCaseTypeOfApplication().equalsIgnoreCase(FL401_CASE_TYPE)
            && caseData.getCreateSelectOrderOptions() != null
            && caseData.getCreateSelectOrderOptions().getDisplayedValue().equalsIgnoreCase("Non-molestation order (FL404A)")) {
            caseDataUpdated.put(TERMS_OF_ORDER_EXPLAINED_BY_COURT, TERMS_OF_ORDER_EXPLAINED_BY_COURT_DEFAULT_TEXT);
        }
    }

}
