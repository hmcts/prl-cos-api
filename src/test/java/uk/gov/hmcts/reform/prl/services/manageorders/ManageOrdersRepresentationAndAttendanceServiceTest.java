package uk.gov.hmcts.reform.prl.services.manageorders;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.gov.hmcts.reform.prl.enums.YesOrNo;
import uk.gov.hmcts.reform.prl.enums.manageorders.CreateSelectOrderOptionsEnum;
import uk.gov.hmcts.reform.prl.models.DraftOrder;

import java.util.HashMap;
import java.util.Map;

import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.DID_COURT_EXPLAIN_TERMS_OF_ORDER_DEFAULT_TEXT;

public class ManageOrdersRepresentationAndAttendanceServiceTest {

    private ManageOrdersRepresentationAndAttendanceService manageOrdersRepresentationAndAttendanceService;

    @BeforeEach
    void setUp() {
        manageOrdersRepresentationAndAttendanceService = new ManageOrdersRepresentationAndAttendanceService();
    }

    @Test
    void testPopulateCaseDataForRepresentationAndAttendanceAllFieldsSet() {
        // Add your test logic here
        DraftOrder selectedOrder = DraftOrder.builder()
            .orderType(CreateSelectOrderOptionsEnum.nonMolestation)
            .didRespondentAttend(YesOrNo.Yes)
            .wasRespondentRepresented(YesOrNo.No)
            .didCourtExplainTermsOfOrder("The court explained the terms of the order to the respondent.")
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(caseDataMap, selectedOrder);
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("didRespondentAttend"));
        Assertions.assertEquals(YesOrNo.No, caseDataMap.get("wasRespondentRepresented"));
        Assertions.assertEquals("The court explained the terms of the order to the respondent.", caseDataMap.get("didCourtExplainTermsOfOrder"));
    }

    @Test
    void testPopulateCaseDataForRepresentationAndAttendanceCourtDidNotExplainTermsOfOrder() {
        // Add your test logic here
        DraftOrder selectedOrder = DraftOrder.builder()
            .orderType(CreateSelectOrderOptionsEnum.nonMolestation)
            .didRespondentAttend(YesOrNo.Yes)
            .wasRespondentRepresented(YesOrNo.Yes)
            .didCourtExplainTermsOfOrder(DID_COURT_EXPLAIN_TERMS_OF_ORDER_DEFAULT_TEXT)
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(caseDataMap, selectedOrder);
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("didRespondentAttend"));
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("wasRespondentRepresented"));
        Assertions.assertNull(caseDataMap.get("didCourtExplainTermsOfOrder"));
    }

    @Test
    void testPopulateCaseDataForRepresentationAndAttendanceCourtNoFieldsSetForNonFL404ACase() {
        // Add your test logic here
        DraftOrder selectedOrder = DraftOrder.builder()
            .orderType(CreateSelectOrderOptionsEnum.childArrangementsSpecificProhibitedOrder)
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(caseDataMap, selectedOrder);
        Assertions.assertNull(caseDataMap.get("didRespondentAttend"));
        Assertions.assertNull(caseDataMap.get("wasRespondentRepresented"));
        Assertions.assertNull(caseDataMap.get("didCourtExplainTermsOfOrder"));
    }
}
