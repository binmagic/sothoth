package ocean;

import common.Octets;

public interface TimerCallBack
{
    boolean onTimer(long id, Octets data);
}
