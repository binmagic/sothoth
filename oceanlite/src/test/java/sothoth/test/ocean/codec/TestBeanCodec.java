package sothoth.test.ocean.codec;

import org.bson.BsonReader;
import org.bson.BsonType;
import org.bson.BsonWriter;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;
import org.bson.codecs.configuration.CodecRegistry;
import sothoth.test.ocean.bean.TestBean;

public class TestBeanCodec implements Codec<TestBean>
{
    private final Codec<Integer> integerCodec;
    private final Codec<String> stringCodec;

    public TestBeanCodec(CodecRegistry registry)
    {
        this.integerCodec = registry.get(Integer.class);
        this.stringCodec = registry.get(String.class);
    }

    @Override
    public TestBean decode(BsonReader reader, DecoderContext decoderContext)
    {
        TestBean testBean = new TestBean();
        //todo 合并dev后报错，先注释掉保证编译不报错
//        reader.readStartDocument();
//        while (reader.readBsonType() != BsonType.END_OF_DOCUMENT)
//        {
//            String fieldName = reader.readName();
//            if(fieldName.equals("version"))
//            {
//                testBean.setVersion(integerCodec.decode(reader, decoderContext));
//            }
//            else if (fieldName.equals("userId"))
//            {
//                testBean.setUserId(integerCodec.decode(reader, decoderContext));
//            }
//            else if (fieldName.equals("sessionKey"))
//            {
//                testBean.setSessionKey(stringCodec.decode(reader, decoderContext));
//            }
//            else if (fieldName.equals("_id"))
//            {
//                testBean.set_id(stringCodec.decode(reader, decoderContext));
//            }
//        }
//        reader.readEndDocument();
        return testBean;
    }

    @Override
    public void encode(BsonWriter writer, TestBean value, EncoderContext encoderContext)
    {
//        writer.writeStartDocument();
//        writer.writeName("version");
//        integerCodec.encode(writer, value.getVersion(), encoderContext);
//
//        writer.writeName("userId");
//        integerCodec.encode(writer, value.getUserId(), encoderContext);
//
//        writer.writeName("sessionKey");
//        stringCodec.encode(writer, value.getSessionKey(), encoderContext);
//
//        writer.writeName("_id");
//        stringCodec.encode(writer, value.get_id(), encoderContext);
//        writer.writeEndDocument();
    }

    @Override
    public Class<TestBean> getEncoderClass()
    {
        return TestBean.class;
    }
}
