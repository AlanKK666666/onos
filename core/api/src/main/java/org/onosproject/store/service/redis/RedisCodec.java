package org.onosproject.store.service.redis;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import org.onosproject.store.service.Serializer;
import org.redisson.client.codec.BaseCodec;
import org.redisson.client.handler.State;
import org.redisson.client.protocol.Decoder;
import org.redisson.client.protocol.Encoder;

import java.io.IOException;

/**
 * codec for redis,using kryo
 *
 * @author puhaiyang
 */
public class RedisCodec extends BaseCodec {
    private final Serializer serializer;

    public RedisCodec(Serializer serializer) {
        this.serializer = serializer;
    }

    private final Decoder<Object> decoder = new Decoder<>() {
        @Override
        public Object decode(ByteBuf buf, State state) throws IOException {
            return serializer.decode(ByteBufUtil.getBytes(buf));
        }
    };

    private final Encoder encoder = new Encoder() {
        @Override
        @SuppressWarnings("IllegalCatch")
        public ByteBuf encode(Object in) throws IOException {
            return Unpooled.wrappedBuffer(serializer.encode(in));
        }
    };

    @Override
    public Decoder<Object> getValueDecoder() {
        return decoder;
    }

    @Override
    public Encoder getValueEncoder() {
        return encoder;
    }
}
