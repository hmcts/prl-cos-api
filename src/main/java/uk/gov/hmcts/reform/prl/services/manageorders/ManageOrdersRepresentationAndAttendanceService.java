package uk.gov.hmcts.reform.prl.services.manageorders;

import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.prl.models.DraftOrder;

import java.util.Map;

import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.*;

@Service
public class ManageOrdersRepresentationAndAttendanceService {

    private boolean shouldPopulateDidCourtExplainTermsOfOrder(DraftOrder selectedOrder) {
        return selectedOrder.getDidRespondentAttend().getDisplayedValue().equals("Yes")
            && selectedOrder.getWasRespondentRepresented().getDisplayedValue().equals("No");
    }

    public void populateCaseDataForRepresentationAndAttendance(Map<String, Object> caseDataMap, DraftOrder selectedOrder) {
        if (selectedOrder.getOrderType() != null && selectedOrder.getOrderType().getDisplayedValue() != null
            && selectedOrder.getOrderType().getDisplayedValue().equalsIgnoreCase("Non-molestation order (FL404A)")) {
            caseDataMap.put(DID_RESPONDENT_ATTEND, selectedOrder.getDidRespondentAttend());
            caseDataMap.put(WAS_RESPONDENT_REPRESENTED, selectedOrder.getWasRespondentRepresented());
            if (shouldPopulateDidCourtExplainTermsOfOrder(selectedOrder)) {
                caseDataMap.put(DID_COURT_EXPLAIN_TERMS_OF_ORDER, selectedOrder.getDidCourtExplainTermsOfOrder());
            }
        }
    }
}
