package uk.gov.hmcts.reform.prl.services.manageorders;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.gov.hmcts.reform.prl.enums.YesOrNo;
import uk.gov.hmcts.reform.prl.enums.manageorders.AmendOrderCheckEnum;
import uk.gov.hmcts.reform.prl.enums.manageorders.CreateSelectOrderOptionsEnum;
import uk.gov.hmcts.reform.prl.models.DraftOrder;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;
import uk.gov.hmcts.reform.prl.models.dto.ccd.ManageOrders;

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
        CaseData caseData = CaseData.builder()
            .manageOrders(ManageOrders.builder().build())
            .createSelectOrderOptions(CreateSelectOrderOptionsEnum.nonMolestation)
            .caseTypeOfApplication("FL401")
            .build();

        DraftOrder selectedOrder = DraftOrder.builder()
            .orderType(CreateSelectOrderOptionsEnum.nonMolestation)
            .didRespondentAttend(YesOrNo.Yes)
            .wasRespondentRepresented(YesOrNo.No)
            .termsOfOrderExplainedByCourt("The court explained the terms of the order to the respondent.")
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(
            caseData,
            caseDataMap,
            selectedOrder
        );
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("didRespondentAttend"));
        Assertions.assertEquals(YesOrNo.No, caseDataMap.get("wasRespondentRepresented"));
        Assertions.assertEquals("The court explained the terms of the order to the respondent.", caseDataMap.get("termsOfOrderExplainedByCourt"));
    }

    @Test
    void testPopulateCaseDataForRepresentationAndAttendanceCourtDidNotExplainTermsOfOrder() {
        CaseData caseData = CaseData.builder()
            .manageOrders(ManageOrders.builder().build())
            .createSelectOrderOptions(CreateSelectOrderOptionsEnum.nonMolestation)
            .caseTypeOfApplication("FL401")
            .build();

        DraftOrder selectedOrder = DraftOrder.builder()
            .orderType(CreateSelectOrderOptionsEnum.nonMolestation)
            .didRespondentAttend(YesOrNo.Yes)
            .wasRespondentRepresented(YesOrNo.Yes)
            .termsOfOrderExplainedByCourt(DID_COURT_EXPLAIN_TERMS_OF_ORDER_DEFAULT_TEXT)
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(
            caseData, caseDataMap,
              selectedOrder
        );
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("didRespondentAttend"));
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("wasRespondentRepresented"));
        Assertions.assertNull(caseDataMap.get("didCourtExplainTermsOfOrder"));
    }

    @Test
    void testPopulateCaseDataForRepresentationAndAttendanceCourtNoFieldsSetForNonFL404ACase() {
        CaseData caseData = CaseData.builder()
            .manageOrders(ManageOrders.builder().build())
            .createSelectOrderOptions(CreateSelectOrderOptionsEnum.nonMolestation)
            .caseTypeOfApplication("FL401")
            .build();

        DraftOrder selectedOrder = DraftOrder.builder()
            .orderType(CreateSelectOrderOptionsEnum.childArrangementsSpecificProhibitedOrder)
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(
            caseData, caseDataMap,
              selectedOrder
        );
        Assertions.assertNull(caseDataMap.get("didRespondentAttend"));
        Assertions.assertNull(caseDataMap.get("wasRespondentRepresented"));
        Assertions.assertNull(caseDataMap.get("didCourtExplainTermsOfOrder"));
    }

    @Test
    void testPopulateCaseDataForRepresentationAndAttendanceCourtResetForEditOrderManagerCheck() {
        CaseData caseData = CaseData.builder()
            .manageOrders(ManageOrders.builder().build())
            .createSelectOrderOptions(CreateSelectOrderOptionsEnum.nonMolestation)
            .caseTypeOfApplication("FL401")
            .build();

        DraftOrder selectedOrder = DraftOrder.builder()
            .orderType(CreateSelectOrderOptionsEnum.nonMolestation)
            .didRespondentAttend(YesOrNo.Yes)
            .wasRespondentRepresented(YesOrNo.Yes)
            .otherDetails(
                uk.gov.hmcts.reform.prl.models.OtherDraftOrderDetails.builder()
                    .reviewRequiredBy(uk.gov.hmcts.reform.prl.enums.manageorders.AmendOrderCheckEnum.managerCheck)
                    .build()
            )
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(
            caseData, caseDataMap,
            selectedOrder
        );
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("didRespondentAttend"));
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("wasRespondentRepresented"));
        Assertions.assertEquals(DID_COURT_EXPLAIN_TERMS_OF_ORDER_DEFAULT_TEXT, caseDataMap.get("didCourtExplainTermsOfOrder"));
    }

    @Test
    void testPopulateCaseDataForRepresentationAndAttendanceCourtResetForEditOrderLaCheck() {
        CaseData caseData = CaseData.builder()
            .manageOrders(ManageOrders.builder().build())
            .createSelectOrderOptions(CreateSelectOrderOptionsEnum.nonMolestation)
            .caseTypeOfApplication("FL401")
            .build();

        DraftOrder selectedOrder = DraftOrder.builder()
            .orderType(CreateSelectOrderOptionsEnum.nonMolestation)
            .didRespondentAttend(YesOrNo.Yes)
            .wasRespondentRepresented(YesOrNo.Yes)
            .otherDetails(
                uk.gov.hmcts.reform.prl.models.OtherDraftOrderDetails.builder()
                    .reviewRequiredBy(AmendOrderCheckEnum.judgeOrLegalAdvisorCheck)
                    .build()
            )
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(
            caseData, caseDataMap,
            selectedOrder
        );
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("didRespondentAttend"));
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("wasRespondentRepresented"));
        Assertions.assertEquals(DID_COURT_EXPLAIN_TERMS_OF_ORDER_DEFAULT_TEXT, caseDataMap.get("didCourtExplainTermsOfOrder"));
    }

    @Test
    void testPopulateCaseDataForRepresentationAndAttendanceCourtResetForEditAndServeOrderAdminCheck() {
        CaseData caseData = CaseData.builder()
            .manageOrders(ManageOrders.builder().build())
            .createSelectOrderOptions(CreateSelectOrderOptionsEnum.nonMolestation)
            .caseTypeOfApplication("FL401")
            .doYouWantToEditTheOrder(YesOrNo.Yes)
            .build();

        DraftOrder selectedOrder = DraftOrder.builder()
            .orderType(CreateSelectOrderOptionsEnum.nonMolestation)
            .didRespondentAttend(YesOrNo.Yes)
            .wasRespondentRepresented(YesOrNo.Yes)
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(
            caseData, caseDataMap,
            selectedOrder
        );
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("didRespondentAttend"));
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get("wasRespondentRepresented"));
        Assertions.assertEquals(DID_COURT_EXPLAIN_TERMS_OF_ORDER_DEFAULT_TEXT, caseDataMap.get("didCourtExplainTermsOfOrder"));
    }

    @Test
    void testPrePopulateCaseDataForRepresentationAndAttendanceCourt() {

        CaseData caseData =
            CaseData.builder()
                .manageOrders(ManageOrders.builder().build())
                .createSelectOrderOptions(CreateSelectOrderOptionsEnum.nonMolestation)
                .caseTypeOfApplication("FL401")
                .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.prePopulateDidCourtExplainTermsOfOrderWithDefaultText(caseData, caseDataMap);
        Assertions.assertEquals(
            DID_COURT_EXPLAIN_TERMS_OF_ORDER_DEFAULT_TEXT,
            caseDataMap.get("didCourtExplainTermsOfOrder")
        );
    }

    @Test
    void testPrePopulateCaseDataForRepresentationAndAttendanceCourtNullForC100() {

        CaseData caseData =
            CaseData.builder()
                .manageOrders(ManageOrders.builder().build())
                .createSelectOrderOptions(CreateSelectOrderOptionsEnum.nonMolestation)
                .caseTypeOfApplication("C100")
                .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.prePopulateDidCourtExplainTermsOfOrderWithDefaultText(caseData, caseDataMap);
        Assertions.assertNull(caseDataMap.get("didCourtExplainTermsOfOrder"));
    }

    @Test
    void testPrePopulateCaseDataForRepresentationAndAttendanceCourtNullForOccupationOrder() {

        CaseData caseData =
            CaseData.builder()
                .manageOrders(ManageOrders.builder().build())
                .createSelectOrderOptions(CreateSelectOrderOptionsEnum.occupation)
                .caseTypeOfApplication("FL401")
                .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.prePopulateDidCourtExplainTermsOfOrderWithDefaultText(caseData, caseDataMap);
        Assertions.assertNull(caseDataMap.get("didCourtExplainTermsOfOrder"));
    }

    @Test
    void testPrePopulateCaseDataForRepresentationAndAttendanceCourtNullForNullCreateSelectOrderOptions() {

        CaseData caseData =
            CaseData.builder()
                .manageOrders(ManageOrders.builder().build())
                .createSelectOrderOptions(null)
                .caseTypeOfApplication("FL401")
                .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.prePopulateDidCourtExplainTermsOfOrderWithDefaultText(caseData, caseDataMap);
        Assertions.assertNull(caseDataMap.get("didCourtExplainTermsOfOrder"));
    }
}
