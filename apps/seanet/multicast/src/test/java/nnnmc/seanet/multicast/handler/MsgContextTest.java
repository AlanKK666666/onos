package nnnmc.seanet.multicast.handler;

import junit.framework.TestCase;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.DeviceId;

import static org.junit.Assert.assertTrue;

@RunWith(EasyMockRunner.class)
public class MsgContextTest {
    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");

    @Test
    public void test_MsgContext() {
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, sourceIp, edgeIp, edgeIp)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.TREE_LEVEL, (byte) 2)
                .addCustomInfo(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal());

        MulticastNode receiveFrom = MulticastNode.valueOf(sourceIp);
        MsgContext context = MsgContext.createContext(edgeDevice, receiveFrom, msg);
        MsgContext reverseContext = context.reverseContext();
        assertTrue(reverseContext.sendTo().equals(receiveFrom));
        assertTrue(reverseContext.receiveFrom().equals(receiveFrom));
        assertTrue(reverseContext.getMsg().getExtAddress().equals(sourceIp));
        assertTrue(reverseContext.getMsg().getDstIp().equals(sourceIp));
        assertTrue(reverseContext.getMsg().getSrcIp().equals(edgeIp));

        MulticastNode littleNode = MulticastNode.valueOf(littleNodeIp);
        reverseContext.setMsgNextHop(littleNode);
        assertTrue(reverseContext.sendTo().equals(littleNode));

    }
}