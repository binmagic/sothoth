package sothoth.ocean.db.mongodb;

import org.bson.BsonReader;
import org.bson.BsonType;
import org.bson.BsonWriter;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;
import org.bson.codecs.configuration.CodecConfigurationException;
import org.bson.codecs.pojo.PropertyCodecProvider;
import org.bson.codecs.pojo.PropertyCodecRegistry;
import org.bson.codecs.pojo.TypeWithTypeParameters;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Map类的编解码提供者，只处理主键是整数的Map，主键是String的Map不处理
 */
final class MapPropertyCodecProvider implements PropertyCodecProvider
{
    MapPropertyCodecProvider()
    {
    }

    @Override
    public <T> Codec<T> get(TypeWithTypeParameters<T> type, PropertyCodecRegistry registry)
    {
        Class<T> tClass = type.getType();
        List<? extends TypeWithTypeParameters<?>> typeParameters = type.getTypeParameters();
        if (Map.class.isAssignableFrom(tClass) && typeParameters.size() == 2)
        {
            Class<?> keyType = typeParameters.get(0).getType();
            Codec<?> codec = registry.get(typeParameters.get(1));
            if (keyType.equals(Integer.class))
            {
                return new IntegerMapCodec(tClass, codec);
            }
            if (keyType.equals(Long.class))
            {
                return new LongMapCodec(tClass, codec);
            }
            if (keyType.equals(Byte.class))
            {
                return new ByteMapCodec(tClass, codec);
            }
            if (keyType.equals(Short.class))
            {
                return new ShortMapCodec(tClass, codec);
            }
        }
        return null;
    }

    /**
     * 主键是Integer的Map编解码器
     */
    private static class IntegerMapCodec<T> implements Codec<Map<Integer, T>>
    {
        private final Class<Map<Integer, T>> encoderClass;
        private final Codec<T> codec;

        IntegerMapCodec(Class<Map<Integer, T>> encoderClass, Codec<T> codec)
        {
            this.encoderClass = encoderClass;
            this.codec = codec;
        }

        @Override
        public void encode(BsonWriter writer, Map<Integer, T> map, EncoderContext encoderContext)
        {
            writer.writeStartDocument();

            for (Map.Entry<Integer, T> entry : map.entrySet())
            {
                writer.writeName(Integer.toString(entry.getKey()));
                if (entry.getValue() == null)
                {
                    writer.writeNull();
                }
                else
                {
                    this.codec.encode(writer, entry.getValue(), encoderContext);
                }
            }

            writer.writeEndDocument();
        }

        @Override
        public Map<Integer, T> decode(BsonReader reader, DecoderContext context)
        {
            reader.readStartDocument();
            Map<Integer, T> map = this.getInstance();

            while (reader.readBsonType() != BsonType.END_OF_DOCUMENT)
            {
                if (reader.getCurrentBsonType() == BsonType.NULL)
                {
                    map.put(Integer.parseInt(reader.readName()), null);
                    reader.readNull();
                }
                else
                {
                    map.put(Integer.parseInt(reader.readName()), this.codec.decode(reader, context));
                }
            }

            reader.readEndDocument();
            return map;
        }

        @Override
        public Class<Map<Integer, T>> getEncoderClass()
        {
            return this.encoderClass;
        }

        private Map<Integer, T> getInstance()
        {
            if (this.encoderClass.isInterface())
            {
                return new HashMap<>();
            }
            else
            {
                try
                {
                    return this.encoderClass.getDeclaredConstructor().newInstance();
                }
                catch (Exception e)
                {
                    throw new CodecConfigurationException(e.getMessage(), e);
                }
            }
        }
    }

    /**
     * 主键是Long的Map编解码器
     */
    private static class LongMapCodec<T> implements Codec<Map<Long, T>>
    {
        private final Class<Map<Long, T>> encoderClass;
        private final Codec<T> codec;

        LongMapCodec(Class<Map<Long, T>> encoderClass, Codec<T> codec)
        {
            this.encoderClass = encoderClass;
            this.codec = codec;
        }

        @Override
        public void encode(BsonWriter writer, Map<Long, T> map, EncoderContext encoderContext)
        {
            writer.writeStartDocument();

            for (Map.Entry<Long, T> entry : map.entrySet())
            {
                writer.writeName(Long.toString(entry.getKey()));
                if (entry.getValue() == null)
                {
                    writer.writeNull();
                }
                else
                {
                    this.codec.encode(writer, entry.getValue(), encoderContext);
                }
            }

            writer.writeEndDocument();
        }

        @Override
        public Map<Long, T> decode(BsonReader reader, DecoderContext context)
        {
            reader.readStartDocument();
            Map<Long, T> map = this.getInstance();

            while (reader.readBsonType() != BsonType.END_OF_DOCUMENT)
            {
                if (reader.getCurrentBsonType() == BsonType.NULL)
                {
                    map.put(Long.parseLong(reader.readName()), null);
                    reader.readNull();
                }
                else
                {
                    map.put(Long.parseLong(reader.readName()), this.codec.decode(reader, context));
                }
            }

            reader.readEndDocument();
            return map;
        }

        @Override
        public Class<Map<Long, T>> getEncoderClass()
        {
            return this.encoderClass;
        }

        private Map<Long, T> getInstance()
        {
            if (this.encoderClass.isInterface())
            {
                return new HashMap<>();
            }
            else
            {
                try
                {
                    return this.encoderClass.getDeclaredConstructor().newInstance();
                }
                catch (Exception e)
                {
                    throw new CodecConfigurationException(e.getMessage(), e);
                }
            }
        }
    }

    /**
     * 主键是Byte的Map编解码器
     */
    private static class ByteMapCodec<T> implements Codec<Map<Byte, T>>
    {
        private final Class<Map<Byte, T>> encoderClass;
        private final Codec<T> codec;

        ByteMapCodec(Class<Map<Byte, T>> encoderClass, Codec<T> codec)
        {
            this.encoderClass = encoderClass;
            this.codec = codec;
        }

        @Override
        public void encode(BsonWriter writer, Map<Byte, T> map, EncoderContext encoderContext)
        {
            writer.writeStartDocument();

            for (Map.Entry<Byte, T> entry : map.entrySet())
            {
                writer.writeName(Byte.toString(entry.getKey()));
                if (entry.getValue() == null)
                {
                    writer.writeNull();
                }
                else
                {
                    this.codec.encode(writer, entry.getValue(), encoderContext);
                }
            }

            writer.writeEndDocument();
        }

        @Override
        public Map<Byte, T> decode(BsonReader reader, DecoderContext context)
        {
            reader.readStartDocument();
            Map<Byte, T> map = this.getInstance();

            while (reader.readBsonType() != BsonType.END_OF_DOCUMENT)
            {
                if (reader.getCurrentBsonType() == BsonType.NULL)
                {
                    map.put(Byte.parseByte(reader.readName()), null);
                    reader.readNull();
                }
                else
                {
                    map.put(Byte.parseByte(reader.readName()), this.codec.decode(reader, context));
                }
            }

            reader.readEndDocument();
            return map;
        }

        @Override
        public Class<Map<Byte, T>> getEncoderClass()
        {
            return this.encoderClass;
        }

        private Map<Byte, T> getInstance()
        {
            if (this.encoderClass.isInterface())
            {
                return new HashMap<>();
            }
            else
            {
                try
                {
                    return this.encoderClass.getDeclaredConstructor().newInstance();
                }
                catch (Exception e)
                {
                    throw new CodecConfigurationException(e.getMessage(), e);
                }
            }
        }
    }

    /**
     * 主键是Short的Map编解码器
     */
    private static class ShortMapCodec<T> implements Codec<Map<Short, T>>
    {
        private final Class<Map<Short, T>> encoderClass;
        private final Codec<T> codec;

        ShortMapCodec(Class<Map<Short, T>> encoderClass, Codec<T> codec)
        {
            this.encoderClass = encoderClass;
            this.codec = codec;
        }

        @Override
        public void encode(BsonWriter writer, Map<Short, T> map, EncoderContext encoderContext)
        {
            writer.writeStartDocument();

            for (Map.Entry<Short, T> entry : map.entrySet())
            {
                writer.writeName(Short.toString(entry.getKey()));
                if (entry.getValue() == null)
                {
                    writer.writeNull();
                }
                else
                {
                    this.codec.encode(writer, entry.getValue(), encoderContext);
                }
            }

            writer.writeEndDocument();
        }

        @Override
        public Map<Short, T> decode(BsonReader reader, DecoderContext context)
        {
            reader.readStartDocument();
            Map<Short, T> map = this.getInstance();

            while (reader.readBsonType() != BsonType.END_OF_DOCUMENT)
            {
                if (reader.getCurrentBsonType() == BsonType.NULL)
                {
                    map.put(Short.parseShort(reader.readName()), null);
                    reader.readNull();
                }
                else
                {
                    map.put(Short.parseShort(reader.readName()), this.codec.decode(reader, context));
                }
            }

            reader.readEndDocument();
            return map;
        }

        @Override
        public Class<Map<Short, T>> getEncoderClass()
        {
            return this.encoderClass;
        }

        private Map<Short, T> getInstance()
        {
            if (this.encoderClass.isInterface())
            {
                return new HashMap<>();
            }
            else
            {
                try
                {
                    return this.encoderClass.getDeclaredConstructor().newInstance();
                }
                catch (Exception e)
                {
                    throw new CodecConfigurationException(e.getMessage(), e);
                }
            }
        }
    }
}
