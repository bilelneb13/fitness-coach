package app.fitnesscoach.coach;

public enum ProposalStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    /** A newer week's check-in replaced it before anyone decided. */
    EXPIRED
}
