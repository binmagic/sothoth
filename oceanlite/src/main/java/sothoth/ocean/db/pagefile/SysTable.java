package sothoth.ocean.db.pagefile;

import meta.common.io.Octets;
import sothoth.ocean.base.Conf;
import sothoth.ocean.base.PageFileConfig;
import sothoth.ocean.base.Utils;

import java.io.File;
import java.io.IOException;

final class SysTable
{
    public static final String SYS_TABLE_NAME = "_sys_";

    public static final short META_TYPE_REGION = 0;
    public static final short META_TYPE_LOGID = 1;

    private final HashFile hf;
    private final int region;
    private long logId;

    private final Octets tmpKey = new Octets();
    private final Octets tmpValue = new Octets();

    SysTable(int region, PageFileConfig conf) throws IOException
    {
        this.region = region;
        if (region < 0 || region >= 4096)
        {
            throw new RuntimeException("wrong id " + region);
        }

        String path = Utils.normalizeDir(conf.getDataDir()) + SYS_TABLE_NAME + ".odata";
        boolean newFile = !new File(path).exists();
        hf = new HashFile(path);
        if (newFile)
        {
            create(conf);
        }

        int fileRgn = readRegion();
        if (fileRgn != region)
        {
            throw new RuntimeException("region not match, region in file is " + fileRgn);
        }

        logId = readLogId();
    }

    public String getName()
    {
        return SYS_TABLE_NAME;
    }

    public HashFile getHashFile()
    {
        return hf;
    }

    public int getRegion()
    {
        return region;
    }

    public long getLogId()
    {
        return logId;
    }

    public void setLogId(long id) throws IOException
    {
        tmpKey.clear();
        tmpValue.clear();
        tmpKey.push(META_TYPE_LOGID);
        tmpValue.push(id);
        hf.put(tmpKey, tmpValue);
        this.logId = id;
    }

    private void create(PageFileConfig conf) throws IOException
    {
        tmpKey.clear();
        tmpValue.clear();
        tmpKey.push(META_TYPE_REGION);
        tmpValue.push(region);
        hf.put(tmpKey, tmpValue);

        setLogId(0L);

        hf.flush();
    }

    private int readRegion() throws IOException
    {
        tmpKey.clear();
        tmpKey.push(META_TYPE_REGION);
        return hf.find(tmpKey).popInt();
    }

    private long readLogId() throws IOException
    {
        tmpKey.clear();
        tmpKey.push(META_TYPE_LOGID);
        Octets value = hf.find(tmpKey);
        return value == null ? 0 : value.popLong();
    }
}
