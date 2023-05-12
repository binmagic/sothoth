package sothoth.ocean.transaction;

public class TransactionNotAvailableException extends RuntimeException
{
    public TransactionNotAvailableException(String message)
    {
        super(message);
    }
}
