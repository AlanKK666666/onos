package nnnmc.seanet.multicast.bean;

import junit.framework.TestCase;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastState;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.PortNumber;

import java.util.Optional;

import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

@RunWith(EasyMockRunner.class)
public class MulticastDownStreamTest {
    @Test
    public void test_DownloadNode() {
        Ip6Address ip6Address = Ip6Address.valueOf("2005::1");
        MulticastDownStream downStreamIP = MulticastDownStream.valueOf(ip6Address, MulticastState.DownStreamState.IDLE);
        MulticastDownStream downStreamIP2 = MulticastDownStream.valueOf(MulticastNode.valueOf(ip6Address), MulticastState.DownStreamState.IDLE);
        assertTrue(downStreamIP.equals(downStreamIP2));

        MulticastDownStream downStreamPort = MulticastDownStream.valueOf(20, MulticastState.DownStreamState.SEND_GRAFT_OK);
        assertTrue(downStreamPort.isPort());
        assertNotEquals(downStreamPort.hashCode(),0);

        MulticastNode multicastNodePort = MulticastNode.getMulticastNode(PortNumber.portNumber(AppConfig.getCltManagerPort()),null);
        multicastNodePort.setTargetType(MulticastConstant.TargetType.PORT);
        assertTrue(multicastNodePort.isPort());
        multicastNodePort.setValue("300");
        assertTrue(multicastNodePort.getValue().equals("300"));

        Optional<MulticastNode> multicastNodeIp = MulticastNode.valueOf("","");
        assertTrue(multicastNodeIp.isEmpty());
        multicastNodeIp = MulticastNode.valueOf("IP","2005::1");
        assertTrue(multicastNodeIp.isPresent());
        assertTrue(multicastNodeIp.get().getValue().equals("2005::1"));

        }
}