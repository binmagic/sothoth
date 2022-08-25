package sothoth.ocean;

import sothoth.common.Octets;

public interface TimerCallBack
{
    boolean onTimer(long id, Octets data);
}
