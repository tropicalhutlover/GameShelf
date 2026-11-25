public class SystemException extends RuntimeException {
    private final boolean fatal;

    public SystemException(String message) {
        super(message);
        this.fatal = false;
    }

    public SystemException(String message, boolean fatal) {
        super(message);
        this.fatal = fatal;
    }

    public boolean isFatal() {
        return fatal;
    }
}