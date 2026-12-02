package uk.gov.hmcts.reform.prl.services;


import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.ccd.client.model.CallbackRequest;
import uk.gov.hmcts.reform.prl.enums.State;
import uk.gov.hmcts.reform.prl.models.common.dynamic.DynamicList;
import uk.gov.hmcts.reform.prl.models.court.CourtVenue;
import uk.gov.hmcts.reform.prl.models.dto.ccd.CaseData;
import uk.gov.hmcts.reform.prl.services.tab.summary.CaseSummaryTabService;
import uk.gov.hmcts.reform.prl.utils.CaseUtils;
import uk.gov.hmcts.reform.prl.utils.EmailUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.COLON_SEPERATOR;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.COURT_ID_FIELD;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.COURT_LIST;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.COURT_NAME_FIELD;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.COURT_SEAL_FIELD;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.STATE_FIELD;
import static uk.gov.hmcts.reform.prl.constants.PrlAppsConstants.TRANSFERRED_COURT_FROM;
import static uk.gov.hmcts.reform.prl.utils.CommonUtils.isEmpty;

@Service
@Slf4j
@RequiredArgsConstructor
public class AmendCourtService {

    private final LocationRefDataService locationRefDataService;
    private final CourtSealFinderService courtSealFinderService;
    private final ObjectMapper objectMapper;
    private final CaseSummaryTabService caseSummaryTab;
    private final PrlCourtConfigService prlCourtConfigService;

    public Map<String, Object> handleAmendCourtSubmission(String authorisation, CallbackRequest callbackRequest,
                                                          Map<String, Object> caseDataUpdated) {
        CaseData caseData = CaseUtils.getCaseData(callbackRequest.getCaseDetails(), objectMapper);
        Long caseId = callbackRequest.getCaseDetails().getId();
        if (!CollectionUtils.isEmpty(caseData.getCantFindCourtCheck())) {
            caseDataUpdated.put(COURT_NAME_FIELD, caseData.getAnotherCourt());
            caseDataUpdated.put(STATE_FIELD, State.PROCEEDS_IN_HERITAGE_SYSTEM);
            log.info("Court update using manually entered details: caseId={}, eventId={}, courtName={}; RefData lookup skipped",
                     caseId, callbackRequest.getEventId(), caseData.getAnotherCourt());
        } else {

            String baseLocationId = caseData.getCourtList().getValue().getCode().split(COLON_SEPERATOR)[0];
            log.info("Court update RefData lookup: caseId={}, eventId={}, selectedEpimmsId={}",
                     caseId, callbackRequest.getEventId(), baseLocationId);
            Optional<CourtVenue> courtVenue = locationRefDataService.getCourtDetailsFromEpimmsId(
                baseLocationId,
                authorisation
            );
            if (courtVenue.isPresent()) {
                CourtVenue venue = courtVenue.get();
                log.info("Court update RefData venue: caseId={}, eventId={}, epimmsId={}, siteName={}, courtName={}, "
                             + "venueName={}, regionId={}",
                         caseId, callbackRequest.getEventId(), venue.getCourtEpimmsId(), venue.getSiteName(),
                         venue.getCourtName(), venue.getVenueName(), venue.getRegionId());
            } else {
                log.warn("Court update RefData venue not found: caseId={}, eventId={}, selectedEpimmsId={}",
                         caseId, callbackRequest.getEventId(), baseLocationId);
            }
            caseDataUpdated.putAll(CaseUtils.getCourtDetails(courtVenue, baseLocationId));
            caseDataUpdated.put(COURT_LIST, DynamicList.builder().value(caseData.getCourtList().getValue()).build());
            if (courtVenue.isPresent()) {
                String courtSeal = courtSealFinderService.getCourtSeal(courtVenue.get().getRegionId());
                caseDataUpdated.put(COURT_SEAL_FIELD, courtSeal);
                caseDataUpdated.keySet().removeAll(prlCourtConfigService.getAllCourtFields());
                caseDataUpdated.putAll(prlCourtConfigService.getDfjAreaFieldsByCourtId(baseLocationId));
            }
            caseDataUpdated.put(STATE_FIELD, caseData.getState());
        }
        caseDataUpdated.put(TRANSFERRED_COURT_FROM, caseData.getCourtName());
        caseDataUpdated.putAll(caseSummaryTab.updateTab(objectMapper.convertValue(caseDataUpdated, CaseData.class)));
        log.info("Court update prepared: caseId={}, eventId={}, courtId={}, courtName={}, state={}, transferredCourtFrom={}",
                 caseId, callbackRequest.getEventId(), caseDataUpdated.get(COURT_ID_FIELD),
                 caseDataUpdated.get(COURT_NAME_FIELD), caseDataUpdated.get(STATE_FIELD),
                 caseDataUpdated.get(TRANSFERRED_COURT_FROM));
        return caseDataUpdated;
    }

    public List<String> validateCourtFields(CallbackRequest callbackRequest) {
        CaseData caseData = CaseUtils.getCaseData(callbackRequest.getCaseDetails(), objectMapper);

        if (CollectionUtils.isNotEmpty(caseData.getCantFindCourtCheck()) && caseData.getCourtList() != null) {
            return List.of("Please select one of the options for court name.");
        } else if (CollectionUtils.isNotEmpty(caseData.getCantFindCourtCheck())) {
            List<String> errors = new ArrayList<>();
            if (isEmpty(caseData.getAnotherCourt())) {
                errors.add("Please enter court name.");
            }
            if (isEmpty(caseData.getCourtEmailAddress())) {
                errors.add("Please enter court email address.");
            }
            if (!EmailUtils.isValidEmailAddress(caseData.getCourtEmailAddress())) {
                errors.add("Please enter valid court email address.");
            }
            return errors;
        } else if (CollectionUtils.isEmpty(caseData.getCantFindCourtCheck())
            && caseData.getCourtList() == null) {
            return List.of("Please select court name from list.");
        }
        return Collections.emptyList();
    }
}

