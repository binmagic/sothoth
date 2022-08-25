package sothoth.ocean.db.pagefile;

final class Page
{
    public static final int PAGE_SIZE_SHIFT = 12;
    public static final int PAGE_SIZE = 1 << PAGE_SIZE_SHIFT;
    public static final int PAGE_SIZE_MASK = PAGE_SIZE - 1;

    public final byte[] data;

    Page()
    {
        data = new byte[PAGE_SIZE];
    }

    public void reset()
    {
        for (int i = 0; i < PAGE_SIZE; ++i)
        {
            data[i] = 0;
        }
    }
}
