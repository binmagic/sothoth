package sothoth.ocean.db.pagefile;

import sothoth.ocean.util.ObjectPool;

public final class PagePool extends ObjectPool<Page>
{
    public static final int GLOBAL_PAGE_POOL_CAPACITY = 1024 * 10;
    public static final int LOCAL_PAGE_POOL_CAPACITY = 128;

    private static final PagePool INS = new PagePool();

    private PagePool()
    {
        super(GLOBAL_PAGE_POOL_CAPACITY, LOCAL_PAGE_POOL_CAPACITY);
    }

    public static Page get()
    {
        return INS.allocate();
    }

    public static void put(Page page)
    {
        INS.recycle(page);
    }

    @Override
    protected Page createObject()
    {
        return new Page();
    }

    @Override
    protected void initObject(Page obj)
    {
        obj.reset();
    }
}
