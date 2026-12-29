package hospital;

/**
 * INTERFACE: any class that can produce a charge for the hospital bill
 * implements this contract (Doctor and Patient both do, in different ways).
 */
public interface Billable {

    double calculateCharge();

    /** Default method: a formatted amount used by the UI. */
    default String formattedCharge() {
        return String.format("Rs. %,.2f", calculateCharge());
    }
}
