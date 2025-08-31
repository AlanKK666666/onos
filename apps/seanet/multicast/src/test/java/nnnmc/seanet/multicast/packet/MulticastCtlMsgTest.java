package nnnmc.seanet.multicast.packet;

import com.google.common.base.Stopwatch;
import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.seaep.SeaepLevel;
import nnnmc.seanet.multicast.utils.CommonUtil;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.Ip6Address;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;

import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class MulticastCtlMsgTest {
    Ip6Address ip = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address ip2 = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address ip3 = Ip6Address.valueOf("240e:e9:b804:4::11:3");
    SeaId littleNodeSeaId = AppConfig.getLittleProviderSeaId();


    public static void main(String[] args) {
        MulticastCtlMsgTest test = new MulticastCtlMsgTest();
        test.build_msg_test_success();
    }

    @Test
    public void build_msg_test_success() {
        System.out.println("seaId.getSeaId() = " + littleNodeSeaId);
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.REQUEST, littleNodeSeaId, ip, ip2, ip3);

        msg.addCustomInfo(CustomInfoType.PORT, (byte) 1)
                .addCustomInfo(CustomInfoType.SOURCE_PE_IP, ip.toOctets())
                .addCustomInfo(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal());

        assertNull(msg.getSrcSeaId());
        assertTrue(msg.checkCustomInfo(CustomInfoType.SOURCE_PE_IP));
        assertFalse(msg.checkCustomInfo(CustomInfoType.GRAFT_FLAG));

        CustomInfoType[] infoTypes = new CustomInfoType[]{CustomInfoType.SOURCE_PE_IP, CustomInfoType.DIRECT_FLAG};
        assertTrue(msg.checkCustomInfo(infoTypes));

        byte[] idpData = msg.serialize();
        System.out.println("idpData.length = " + idpData.length);
        System.out.println("idpData = " + Arrays.toString(idpData));

        try {
            MulticastCtlMsg ctlMsg = MulticastCtlMsg.deserializer().deserialize(idpData, 0, idpData.length);
            System.out.println("ctlMsg.getMsgType() = " + ctlMsg.getMsgType());
            byte[] data1 = ctlMsg.serialize();
            System.out.println("data.length = " + data1.length);
            System.out.println("data =    " + Arrays.toString(data1));
        } catch (DeserializationException e) {
            System.out.println(e);
            throw new RuntimeException(e);
        }

        Collection<CustomInfo> customInfos = msg.getCustomInfos();
        assertEquals(3, customInfos.size());
        CustomInfo addCustomInfo = CustomInfo.valueOf(CustomInfoType.TREE_LEVEL,(byte) 1);
        customInfos.add(addCustomInfo);
        msg.setCustomInfos(new HashSet<>(customInfos));
        customInfos = msg.getCustomInfos();
        assertEquals(4, customInfos.size());
        msg.removeCustomInfo(addCustomInfo);
        customInfos = msg.getCustomInfos();
        assertEquals(3, customInfos.size());
    }

    @Test
    public void reverseMsg() {
        SeaId seaId = SeaId.valueOf("e5a509d02a2b58fc29243b865c661c42ea7dae8e");
        MulticastCtlMsg oriMsg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, ip, ip2, ip3)
                .addCustomInfo(CustomInfoType.SOURCE_PE_IP, ip.toOctets())
                .addCustomInfo(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal())
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal());

        MulticastCtlMsg newMsg = oriMsg.reverseMsg();
        assertTrue(newMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_DIRECT));
        assertTrue(newMsg.getSrcIp().equals(ip2));
        assertTrue(newMsg.getDstIp().equals(ip));
        assertTrue(newMsg.getExtAddress().equals(ip));

        newMsg = newMsg.reverseMsg(MulticastCtlMsgType.JOIN_INDIRECT);
        assertTrue(newMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
        assertTrue(newMsg.getSrcIp().equals(ip));
        assertTrue(newMsg.getDstIp().equals(ip2));
        assertTrue(newMsg.getExtAddress().equals(ip2));

        newMsg = newMsg.reverseMsg(MulticastCtlMsgType.JOIN_INDIRECT,ip3);
        assertTrue(newMsg.getMsgType().equals(MulticastCtlMsgType.JOIN_INDIRECT));
        assertTrue(newMsg.getSrcIp().equals(ip2));
        assertTrue(newMsg.getDstIp().equals(ip));
        assertTrue(newMsg.getExtAddress().equals(ip3));

    }

    @Test
    public void testGetIdpHeader() {
        SeaId seaId = SeaId.valueOf("e5a509d02a2b58fc29243b865c661c42ea7dae8e");
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, ip, ip2, ip3)
                .addCustomInfo(CustomInfoType.SOURCE_PE_IP, ip.toOctets())
                .addCustomInfo(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal())
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal());
        IdpHeader idpHeader = msg.getIdpHeader();
        assertTrue(idpHeader.getDstSeaId().equals(seaId));
        assertTrue(idpHeader.getExtAddress().equals(ip3));
    }

    @Test
    public void test_serialize() {
        String dataStr = "00002c40" +
                "20064400" +
                "0102030405060708090a00000000000000000105" +
                // "0011223344556677889900112233445566778899" +
                // "00000000" +
                "20010000000000000000000010050066" +
                "01010000" +
                "0000001020010003000000000000000000000001" +
                "0002001065666768694344454647486162636465" +
                "0006000101";
        byte[] data = CommonUtil.toByteArray(dataStr);
        int num = 5;
        Stopwatch stopwatch = Stopwatch.createStarted();
        for (int i = 0; i < num; i++) {
            try {
                MulticastCtlMsg msg = MulticastCtlMsg.deserializer().deserialize(data, 0, data.length);
                System.out.println("================" + msg.getMsgType());
            } catch (DeserializationException e) {
                throw new RuntimeException(e);
            }
        }
        stopwatch.stop();
        System.out.println("runtime = " + stopwatch.elapsed().toMillis() + " ms");
    }

    @Test
    public void test_clone_benchmark() {
        String dataStr = "00002c40" +
                "20064400" +
                "0102030405060708090a00000000000000000105" +
                // "0011223344556677889900112233445566778899" +
                // "00000000" +
                "20010000000000000000000010050066" +
                "01010000" +
                "0000001020010003000000000000000000000001" +
                "0002001065666768694344454647486162636465" +
                "0006000101";
        byte[] data = CommonUtil.toByteArray(dataStr);

        MulticastCtlMsg msg = null;
        try {
            msg = MulticastCtlMsg.deserializer().deserialize(data, 0, data.length);
        } catch (DeserializationException e) {
            throw new RuntimeException(e);
        }
        int num = 10000 * 1000;
        Stopwatch stopwatch = Stopwatch.createStarted();
        for (int i = 0; i < num; i++) {
            MulticastCtlMsg cloneMsg = msg.clone();
            MulticastCtlMsgType msgType = cloneMsg.getMsgType();
        }
        System.out.println("runtime = " + stopwatch.elapsed().toMillis() + " ms");
    }

    @Test
    public void test_clone() {
        String dataStr = "00002c40" +
                "20064400" +
                "0102030405060708090a00000000000000000105" +
                // "0011223344556677889900112233445566778899" +
                // "00000000" +
                "20010000000000000000000010050066" +
                "01010000" +
                "0000001020010003000000000000000000000001" +
                "0002001065666768694344454647486162636465" +
                "0006000101";
        byte[] data = CommonUtil.toByteArray(dataStr);

        MulticastCtlMsg oriMsg = null;
        try {
            oriMsg = MulticastCtlMsg.deserializer().deserialize(data, 0, data.length);
        } catch (DeserializationException e) {
            throw new RuntimeException(e);
        }
        MulticastCtlMsg cloneMsg = oriMsg.clone();
        MulticastCtlMsgType msgType = cloneMsg.getMsgType();

        assertEquals(oriMsg, cloneMsg);
    }

    @Test
    public void test_remove_customInfo_success() {
        SeaId seaId = SeaId.valueOf("e5a509d02a2b58fc29243b865c661c42ea7dae8e");
        MulticastCtlMsg oriMsg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.JOIN_DIRECT, seaId, ip, ip2, ip3)
                .addCustomInfo(CustomInfoType.SOURCE_PE_IP, ip.toOctets())
                .addCustomInfo(CustomInfoType.DIRECT_FLAG, (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal())
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal());

        oriMsg.removeCustomInfo(CustomInfoType.DIRECT_FLAG);
        oriMsg.removeCustomInfo(CustomInfoType.UPDATE_INFO);
    }
}