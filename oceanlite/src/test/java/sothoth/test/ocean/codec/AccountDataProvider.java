package sothoth.test.ocean.codec;

import org.bson.codecs.Codec;
import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistry;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.bean.TestBean;

public class AccountDataProvider implements CodecProvider
{
    public AccountDataProvider()
    {
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> Codec<T> get(Class<T> clazz, CodecRegistry registry)
    {
        if (clazz == AccountData.class)
        {
            return (Codec<T>)new AccountDataCodec(registry);
        }
        else if (clazz == TestBean.class)
        {
            return (Codec<T>)new TestBeanCodec(registry);
        }
        return null;
    }
}
