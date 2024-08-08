package sothoth.ocean.db.mongodb;

import com.mongodb.MongoClientSettings;
import org.bson.BsonReader;
import org.bson.BsonWriter;
import org.bson.codecs.Codec;
import org.bson.codecs.Decoder;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.Encoder;
import org.bson.codecs.EncoderContext;
import org.bson.codecs.configuration.CodecRegistry;
import sothoth.ocean.base.Bean;
import sothoth.ocean.base.Field;
import sothoth.ocean.base.Utils;
import sothoth.ocean.tablemodel.MongodbTableWithDoubleKeys;

@SuppressWarnings({"unchecked", "rawtypes"})
public class KeyValueWrapperCodec implements Codec<KeyValueWrapper>
{

    static ThreadLocal<Class<?>> FIRST_KEY_CLASS = new ThreadLocal<>();
    static ThreadLocal<Class<?>> SECOND_KEY_CLASS = new ThreadLocal<>();
    static ThreadLocal<Class<?>> VALUE_CLASS = new ThreadLocal<>();

    private final MongodbClusterOceanDb oceanDb;

    public KeyValueWrapperCodec(MongodbClusterOceanDb oceanDb)
    {

        this.oceanDb = oceanDb;
    }

    @Override
    public void encode(BsonWriter writer, KeyValueWrapper wrapper, EncoderContext encoderContext)
    {
        writer.writeStartDocument();
        CodecRegistry defaultCodecRegistry = MongoClientSettings.getDefaultCodecRegistry();
        writer.writeString("_id", Utils.combineKeys(wrapper.k1, wrapper.k2));
        writer.writeName(MongodbTableWithDoubleKeys.getFirstKeyName());
        ((Encoder<Object>)defaultCodecRegistry.get(wrapper.k1.getClass())).encode(writer, wrapper.k1, encoderContext);
        writer.writeName(MongodbTableWithDoubleKeys.getSecondKeyName());
        ((Encoder<Object>)defaultCodecRegistry.get(wrapper.k2.getClass())).encode(writer, wrapper.k2, encoderContext);
        writer.writeName("value__");
        Codec<Object> codec = (Codec<Object>)oceanDb.getDatabase().getCodecRegistry().get(wrapper.value.getClass());
        codec.encode(writer, wrapper.value, encoderContext);

        writer.writeEndDocument();
    }

    @Override
    public Class<KeyValueWrapper> getEncoderClass()
    {
        return KeyValueWrapper.class;
    }

    @Override
    public KeyValueWrapper decode(BsonReader reader, DecoderContext decoderContext)
    {
        reader.readStartDocument();
        KeyValueWrapper wrapper = new KeyValueWrapper();
        wrapper.tableKey__ = reader.readString("_id");
        CodecRegistry codecRegistry = MongoClientSettings.getDefaultCodecRegistry();
        reader.readName();
        wrapper.k1 = ((Decoder<Object>)codecRegistry.get(FIRST_KEY_CLASS.get())).decode(reader, decoderContext);
        reader.readName();
        wrapper.k2 = ((Decoder<Object>)codecRegistry.get(SECOND_KEY_CLASS.get())).decode(reader, decoderContext);
        reader.readName();
        wrapper.value = ((Decoder<Object>)oceanDb.getDatabase().getCodecRegistry().get(VALUE_CLASS.get())).decode(reader, decoderContext);
        reader.readEndDocument();
        if (wrapper.value instanceof Bean)
        {
            ((Bean)wrapper.value).setField(new Field(wrapper, "value__"));
        }
        return wrapper;
    }

    public static void setParameterTypes(Class<?> firstKeyClass, Class<?> secondKeyClass, Class<?> valueClass)
    {
        FIRST_KEY_CLASS.set(firstKeyClass);
        SECOND_KEY_CLASS.set(secondKeyClass);
        VALUE_CLASS.set(valueClass);
    }

    public static void clearParameterTypes()
    {
        FIRST_KEY_CLASS.remove();
        SECOND_KEY_CLASS.remove();
        VALUE_CLASS.remove();
    }
}
