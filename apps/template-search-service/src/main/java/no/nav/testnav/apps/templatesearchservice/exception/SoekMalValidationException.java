package no.nav.testnav.apps.templatesearchservice.exception;

public class SoekMalValidationException extends RuntimeException {

    public SoekMalValidationException(String message) {
        super(message);
    }

    public SoekMalValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
