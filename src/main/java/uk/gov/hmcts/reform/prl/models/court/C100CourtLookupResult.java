package uk.gov.hmcts.reform.prl.models.court;

/** Distinguishes a recognised local authority without a CSV mapping from an unsuccessful court lookup. */
public record C100CourtLookupResult(CourtVenue court, boolean unmappedLocalAuthority) {
}
