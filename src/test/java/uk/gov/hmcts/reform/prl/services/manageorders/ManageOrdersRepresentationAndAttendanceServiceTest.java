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

import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.DID_RESPONDENT_ATTEND;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.TERMS_OF_ORDER_EXPLAINED_BY_COURT;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.TERMS_OF_ORDER_EXPLAINED_BY_COURT_DEFAULT_TEXT;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.WAS_RESPONDENT_REPRESENTED;

public class ManageOrdersRepresentationAndAttendanceServiceTest {

    private ManageOrdersRepresentationAndAttendanceService manageOrdersRepresentationAndAttendanceService;

    @BeforeEach
    void setUp() {
        manageOrdersRepresentationAndAttendanceService = new ManageOrdersRepresentationAndAttendanceService();
    }

    @Test
    void testPopulateCaseDataForRepresentationAndAttendanceAllNull() {
        CaseData caseData = CaseData.builder()
            .manageOrders(ManageOrders.builder().build())
            .createSelectOrderOptions(CreateSelectOrderOptionsEnum.nonMolestation)
            .caseTypeOfApplication("FL401")
            .build();

        DraftOrder selectedOrder = DraftOrder.builder()
            .orderType(CreateSelectOrderOptionsEnum.nonMolestation)
            .termsOfOrderExplainedByCourt("The court explained the terms of the order to the respondent.")
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(
            caseData,
            caseDataMap,
            selectedOrder
        );
        Assertions.assertNull(caseDataMap.get(DID_RESPONDENT_ATTEND));
        Assertions.assertNull(caseDataMap.get(WAS_RESPONDENT_REPRESENTED));
        Assertions.assertEquals(null, caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT));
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
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get(DID_RESPONDENT_ATTEND));
        Assertions.assertEquals(YesOrNo.No, caseDataMap.get(WAS_RESPONDENT_REPRESENTED));
        Assertions.assertEquals("The court explained the terms of the order to the respondent.", caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT));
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
            .termsOfOrderExplainedByCourt(TERMS_OF_ORDER_EXPLAINED_BY_COURT_DEFAULT_TEXT)
            .build();

        Map<String, Object> caseDataMap = new HashMap<>();
        manageOrdersRepresentationAndAttendanceService.populateCaseDataForRepresentationAndAttendance(
            caseData, caseDataMap,
              selectedOrder
        );
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get(DID_RESPONDENT_ATTEND));
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get(WAS_RESPONDENT_REPRESENTED));
        Assertions.assertNull(caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT));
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
        Assertions.assertNull(caseDataMap.get(DID_RESPONDENT_ATTEND));
        Assertions.assertNull(caseDataMap.get(WAS_RESPONDENT_REPRESENTED));
        Assertions.assertNull(caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT));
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
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get(DID_RESPONDENT_ATTEND));
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get(WAS_RESPONDENT_REPRESENTED));
        Assertions.assertEquals(TERMS_OF_ORDER_EXPLAINED_BY_COURT_DEFAULT_TEXT, caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT));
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
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get(DID_RESPONDENT_ATTEND));
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get(WAS_RESPONDENT_REPRESENTED));
        Assertions.assertEquals(TERMS_OF_ORDER_EXPLAINED_BY_COURT_DEFAULT_TEXT, caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT));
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
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get(DID_RESPONDENT_ATTEND));
        Assertions.assertEquals(YesOrNo.Yes, caseDataMap.get(WAS_RESPONDENT_REPRESENTED));
        Assertions.assertEquals(TERMS_OF_ORDER_EXPLAINED_BY_COURT_DEFAULT_TEXT, caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT));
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
        manageOrdersRepresentationAndAttendanceService.prePopulateTermsOfOrderExplainedByCourtWithDefaultText(caseData, caseDataMap);
        Assertions.assertEquals(
            TERMS_OF_ORDER_EXPLAINED_BY_COURT_DEFAULT_TEXT,
            caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT)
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
        manageOrdersRepresentationAndAttendanceService.prePopulateTermsOfOrderExplainedByCourtWithDefaultText(caseData, caseDataMap);
        Assertions.assertNull(caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT));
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
        manageOrdersRepresentationAndAttendanceService.prePopulateTermsOfOrderExplainedByCourtWithDefaultText(caseData, caseDataMap);
        Assertions.assertNull(caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT));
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
        manageOrdersRepresentationAndAttendanceService.prePopulateTermsOfOrderExplainedByCourtWithDefaultText(caseData, caseDataMap);
        Assertions.assertNull(caseDataMap.get(TERMS_OF_ORDER_EXPLAINED_BY_COURT));
    }
}
