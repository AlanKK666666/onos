package nnnmc.seanet.multicast.dao.impl;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import nnnmc.seanet.multicast.bean.DeviceSeaId;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastState;
import org.junit.Test;
import org.onlab.packet.Ip6Address;
import org.onlab.util.KryoNamespace;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.store.serializers.KryoNamespaces;
import org.onosproject.store.service.Serializer;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.BaseCodec;
import org.redisson.client.handler.State;
import org.redisson.client.protocol.Decoder;
import org.redisson.client.protocol.Encoder;
import org.redisson.config.Config;

import java.io.IOException;
import java.util.Date;

public class MulticastRedisDaoTest {
    // final Map<DeviceSeaId, MulticastSeaIdInfo> deviceSeaIdInfoMap = new ConcurrentHashMap<>();

    // @Test
    public void testRedisCluster(){
        Config config = new Config();
        config.useClusterServers()
                .addNodeAddress("redis://192.168.140.9:7001")
                .addNodeAddress("redis://192.168.140.9:7002")
                .addNodeAddress("redis://192.168.140.9:7003")
                .addNodeAddress("redis://192.168.140.9:7004")
                .addNodeAddress("redis://192.168.140.9:7005")
                .addNodeAddress("redis://192.168.140.9:7006");
        RedissonClient redissonClient = Redisson.create(config);
        String memberInfosKey = "multicast-seaId-infos";

        MulticastCacheDaoImpl seaIdInfoCache = MulticastCacheDaoImpl.getInstance();
        KryoNamespace.Builder serializer = KryoNamespace.newBuilder().register(KryoNamespaces.API)
                .register(Date.class)
                .register(SeaId.class)
                .register(SeaId.SeaIdLength.class)
                .register(MulticastSeaIdInfo.class)
                .register(DeviceSeaId.class)
                .register(MulticastState.class)
                .register(MulticastConstant.TargetType.class)
                .register(MulticastNode.class)
                .register(MulticastDownStream.class)
                .register(MulticastDownStream.Type.class)
                .register(MulticastState.DownStreamState.class)
                .register(MulticastConstant.StreamType.class);
        seaIdInfoCache.deviceSeaIdInfoMap = redissonClient.getMap(memberInfosKey, new RedisCodec(Serializer.using(serializer.build())));

        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000006");
        SeaId seaId = SeaId.valueOf("947e30937dc946c5ea39be8ee385ae3a34931459");
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(deviceId, seaId);
        seaIdInfo.setIsp(Device.ISPType.CHINA_TELECOM);
        seaIdInfo.addDownStream(MulticastDownStream.valueOf(Ip6Address.valueOf("240e:1234::123"), MulticastState.DownStreamState.SEND_GRAFT_OK));
        seaIdInfo.addDownStream(MulticastDownStream.valueOf(Ip6Address.valueOf("240e:1234::666"), MulticastState.DownStreamState.IDLE));


        seaIdInfoCache.addSeaIdInfo(seaIdInfo);

        seaIdInfoCache.updateMulticastState(deviceId, seaId, MulticastState.SUCCESSFUL, null);
        seaIdInfoCache.updateDownStream(deviceId, seaId, MulticastDownStream.valueOf(Ip6Address.valueOf("240e:1234::123"), MulticastState.DownStreamState.SUCCESSFUL));
    }
    private class RedisCodec extends BaseCodec {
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
}
