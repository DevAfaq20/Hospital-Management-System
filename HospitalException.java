package hospital;

/** Custom checked exception used for validation and business-rule errors. */
public class HospitalException extends Exception {

    public HospitalException(String message) {
        super(message);
    }
}
