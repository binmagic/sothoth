package sothoth.common;

public final class OctetsUnderflowException extends RuntimeException
{
    private static final long serialVersionUID = -1775569353196928708L;

    public OctetsUnderflowException()
    {
        super();
    }

    public OctetsUnderflowException(String message)
    {
        super(message);
    }
}
