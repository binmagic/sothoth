package sothoth.common;

/**
 * 看起来好像是一种数据转换的接口，专门转换Octets数据，从一种格式转换成另一种格式
 * 奇怪的是唯一的实现类并没有提供任何转换，只是抛出了违例。方法也没有被调用过
 */
public interface Marshal
{
    Octets marshal(Octets oc);

    Octets unmarshal(Octets oc);

    default void reset()
    {
        throw new UnsupportedOperationException("method reset() should be implemented in sub class!");
    }
}
