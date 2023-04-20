package sothoth.ocean.db.mongodb;

import org.bson.BsonReader;
import org.bson.BsonType;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.StringCodec;

import static org.bson.BsonType.INT32;
import static org.bson.BsonType.INT64;
import static org.bson.BsonType.STRING;

/**
 * 可以把数据库里的整数转换成字符串。
 * <br>
 * 如果ocean bean里某个字段原来是整数（int or long），后来改成了string，在默认情况下，从Mongodb里读取旧数据时会报错。添加了这个编解码器以后就可以正常读取了。
 */
public class NumberStringCodec extends StringCodec
{
    @Override
    public String decode(BsonReader reader, DecoderContext decoderContext)
    {
        final BsonType bsonType = reader.getCurrentBsonType();
        if (getRepresentation() == STRING && (bsonType == INT32 || bsonType == INT64))
        {
            return bsonType == BsonType.INT32 ? Integer.toString(reader.readInt32()) : Long.toString(reader.readInt64());
        }
        return super.decode(reader, decoderContext).intern();
    }
}
