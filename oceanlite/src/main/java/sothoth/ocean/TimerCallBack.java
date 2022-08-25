package sothoth.ocean;

import meta.common.io.Octets;

public interface TimerCallBack
{
    boolean onTimer(long id, Octets data);
}
