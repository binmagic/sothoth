package sothoth.common;

public final class OctetsOverflowException extends RuntimeException
{
    private static final long serialVersionUID = 488938946871454229L;

    public OctetsOverflowException()
    {
        super();
    }

    public OctetsOverflowException(String message)
    {
        super(message);
    }
}
