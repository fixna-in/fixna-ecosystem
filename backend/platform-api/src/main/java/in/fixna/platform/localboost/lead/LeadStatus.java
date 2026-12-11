package in.fixna.platform.localboost.lead;

/** Lead pipeline stages (BR funnel: NEW â†’ CONTACTED â†’ QUALIFIED â†’ CONVERTED / LOST). */
public enum LeadStatus {
    NEW,
    CONTACTED,
    QUALIFIED,
    CONVERTED,
    LOST;

    /** Terminal stages close the lead; funnel integrity forbids leaving them. */
    public boolean isTerminal() {
        return this == CONVERTED || this == LOST;
    }
}
