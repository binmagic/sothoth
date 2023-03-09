package sothoth.test.ocean.codec;

import org.bson.BsonReader;
import org.bson.BsonType;
import org.bson.BsonWriter;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;
import org.bson.codecs.configuration.CodecRegistry;
import sothoth.test.ocean.bean.AccountData;
import sothoth.test.ocean.bean.TestBean;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class AccountDataCodec implements Codec<AccountData>
{
    private final Codec<Integer> integerCodec;
    private final Codec<Long> longCodec;
    private final Codec<String> stringCodec;
    private final Codec<TestBean> testBeanCodec;

    public AccountDataCodec(CodecRegistry registry)
    {
        this.integerCodec = registry.get(Integer.class);
        this.longCodec = registry.get(Long.class);
        this.stringCodec = registry.get(String.class);
        this.testBeanCodec = registry.get(TestBean.class);
    }

    @Override
    public AccountData decode(BsonReader reader, DecoderContext decoderContext)
    {
        AccountData accountData = new AccountData();
        //todo 合并dev后报错，先注释掉保证编译不报错
//        reader.readStartDocument();
//        while (reader.readBsonType() != BsonType.END_OF_DOCUMENT)
//        {
//            String fieldName = reader.readName();
//            if (fieldName.equals("roleId"))
//            {
//                accountData.setRoleId(longCodec.decode(reader, decoderContext));
//            }
//            else if (fieldName.equals("createTime"))
//            {
//                accountData.setCreateTime(integerCodec.decode(reader, decoderContext));
//            }
//            else if (fieldName.equals("testBeanMap"))
//            {
//                reader.readStartDocument();
//                HashMap<String, TestBean> testBeanMap = new HashMap<>();
//                while (reader.readBsonType() != BsonType.END_OF_DOCUMENT)
//                {
//                    String key = reader.readName();
//                    TestBean testBean = testBeanCodec.decode(reader, decoderContext);
//                    testBeanMap.put(key, testBean);
//                }
//                accountData.setTestBeanMap(testBeanMap);
//                reader.readEndDocument();
//            }
//            else if (fieldName.equals("friendList"))
//            {
//                reader.readStartArray();
//                ArrayList<String> friendList = new ArrayList<>();
//                while (reader.readBsonType() != BsonType.END_OF_DOCUMENT)
//                {
//                    friendList.add(stringCodec.decode(reader, decoderContext));
//                }
//                accountData.setFriendList(friendList);
//                reader.readEndArray();
//            }
//            else if (fieldName.equals("_id"))
//            {
//                accountData.set_id(stringCodec.decode(reader, decoderContext));
//            }
//        }
//        reader.readEndDocument();
        return accountData;
    }

    @Override
    public void encode(BsonWriter writer, AccountData value, EncoderContext encoderContext)
    {
//        writer.writeStartDocument();
//        writer.writeName("roleId");
//        longCodec.encode(writer, value.getRoleId(), encoderContext);
//
//        writer.writeName("createTime");
//        integerCodec.encode(writer, value.getCreateTime(), encoderContext);
//
//        writer.writeStartDocument("testBeanMap");
//        for (Map.Entry<String, TestBean> entry : value.getTestBeanMap().entrySet())
//        {
//            writer.writeName(entry.getKey());
//            testBeanCodec.encode(writer, entry.getValue(), encoderContext);
//        }
//        writer.writeEndDocument();
//
//        writer.writeStartArray("friendList");
//        for (String friend : value.getFriendList())
//        {
//            stringCodec.encode(writer, friend, encoderContext);
//        }
//        writer.writeEndArray();
//
//        writer.writeName("_id");
//        stringCodec.encode(writer, value.get_id(), encoderContext);
//        writer.writeEndDocument();
    }

    @Override
    public Class<AccountData> getEncoderClass()
    {
        return AccountData.class;
    }
}
