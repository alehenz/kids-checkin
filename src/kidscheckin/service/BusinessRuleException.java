package kidscheckin.service;

/** A rule was broken (not a technical failure). The message is shown to the volunteer. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
