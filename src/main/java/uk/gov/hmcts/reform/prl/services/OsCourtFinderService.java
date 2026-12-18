package uk.gov.hmcts.reform.prl.services;

import javassist.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.prl.clients.os.OsCourtFinderApi;
import uk.gov.hmcts.reform.prl.exception.OsCourtLookupException;
import uk.gov.hmcts.reform.prl.models.LocalAuthorityCourt;
import uk.gov.hmcts.reform.prl.models.court.C100CourtLookupResult;
import uk.gov.hmcts.reform.prl.models.court.CourtVenue;
import uk.gov.hmcts.reform.prl.models.ordnancesurvey.Dpa;
import uk.gov.hmcts.reform.prl.models.ordnancesurvey.OsPlacesResponse;
import uk.gov.hmcts.reform.prl.models.ordnancesurvey.Result;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import static org.springframework.util.CollectionUtils.isEmpty;

@Service
@Slf4j
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
public class OsCourtFinderService {

    private final SystemUserService systemUserService;
    private final OsCourtFinderApi osCourtFinderApi;
    private final LocalAuthorityCourtDataLoader localAuthorityCourtDataLoader;
    private final LocationRefDataService locationRefDataService;

    public CourtVenue getC100NearestFamilyCourt(String postcode) throws NotFoundException {
        return lookupC100Court(postcode).court();
    }

    public C100CourtLookupResult lookupC100Court(String postcode) throws NotFoundException {
        if (StringUtils.isEmpty(postcode)) {
            throw new IllegalArgumentException("postcode is null or empty");
        }
        log.info("C100 court allocation started");
        String normalisedPostcode = postcode.strip().toUpperCase(Locale.ROOT);
        List<LocalAuthorityCourt> localAuthorityCourtList = localAuthorityCourtDataLoader.getLocalAuthorityCourtList();
        // first check if the postcode is from specific post codes otherwise use os api to get local custodian code
        Optional<LocalAuthorityCourt> selectedLocalAuthorityCourt = localAuthorityCourtList.stream()
            .filter(court -> CollectionUtils.isNotEmpty(court.getSpecificPostCodes()))
            .filter(court -> court.getSpecificPostCodes().stream().anyMatch(normalisedPostcode::startsWith))
            .findFirst();

        boolean postcodeOverride = selectedLocalAuthorityCourt.isPresent();
        if (postcodeOverride) {
            log.info("C100 court allocation matched postcode override");
        }
        if (selectedLocalAuthorityCourt.isEmpty()) {
            String localCustodianCode = getLocalCustodianCodeByPostCode(postcode);
            if (localCustodianCode == null) {
                return new C100CourtLookupResult(null, false);
            }
            selectedLocalAuthorityCourt = localAuthorityCourtList.stream()
                .filter(court -> court.getLocalCustodianCode().equals(localCustodianCode))
                .findFirst();
            if (selectedLocalAuthorityCourt.isEmpty()) {
                log.warn("C100 court allocation found no local-authority mapping: localCustodianCode={}", localCustodianCode);
                return new C100CourtLookupResult(null, true);
            }
        }
        LocalAuthorityCourt mapping = selectedLocalAuthorityCourt.get();
        log.info("C100 court allocation mapping selected: source={}, localCustodianCode={}, "
                     + "localAuthority={}, configuredCourtName={}, epimmsId={}",
                 postcodeOverride ? "postcode override" : "OS local authority", mapping.getLocalCustodianCode(),
                 mapping.getLocalAuthority(), mapping.getRefDataCourtName(), mapping.getEpimmsId());
        Optional<CourtVenue> courtVenue = locationRefDataService.getCourtDetailsFromEpimmsId(
            mapping.getEpimmsId(),
            systemUserService.getSysUserToken()
        );
        if (courtVenue.isPresent()) {
            log.info("Found C100 court venue with EPIMMS ID {}", courtVenue.get().getCourtEpimmsId());
            return new C100CourtLookupResult(courtVenue.get(), false);
        }
        log.warn("C100 court allocation found no RefData family court venue: epimmsId={}", mapping.getEpimmsId());

        return new C100CourtLookupResult(null, false);
    }

    public String getLocalCustodianCodeByPostCode(String postCode) throws NotFoundException {
        OsPlacesResponse osPlacesResponse;
        log.info("OS postcode lookup started");
        try {
            osPlacesResponse = osCourtFinderApi.findCouncilByPostcode(postCode);
        } catch (Exception e) {
            log.info("Ordnance Survey local custodian lookup failed (exception type: {})", e.getClass().getSimpleName());
            throw new OsCourtLookupException(e);
        }
        if (osPlacesResponse != null && !isEmpty(osPlacesResponse.getResults())) {
            List<String> localAuthorities = osPlacesResponse.getResults().stream()
                .map(Result::getDpa)
                .filter(Objects::nonNull)
                .map(dpa -> String.format("localCustodianCode=%s, localAuthority=%s",
                                         dpa.getLocalCustodianCode(), dpa.getLocalCustodianCodeDescription()))
                .distinct()
                .toList();
            log.info("OS postcode lookup response: resultCount={}, localAuthorities={}",
                     osPlacesResponse.getResults().size(), localAuthorities);
            List<Result> filteredResultList = osPlacesResponse.getResults().stream()
                .filter(result -> StringUtils.isNotEmpty(result.getDpa().getLocalCustodianCodeDescription()))
                .toList();
            if (CollectionUtils.isNotEmpty(filteredResultList)) {
                Dpa selectedAddress = filteredResultList.getFirst().getDpa();
                log.info("OS local authority selected: localCustodianCode={}, localAuthority={}",
                         selectedAddress.getLocalCustodianCode(), selectedAddress.getLocalCustodianCodeDescription());
                return selectedAddress.getLocalCustodianCode();
            }
        }
        log.warn("OS postcode lookup found no usable local authority");
        return null;
    }

}
