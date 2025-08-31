package nnnmc.seanet.controller.iproute.service.impl.cfg;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableSet;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DefaultDevice;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceAdminService;
import org.onosproject.net.intf.InterfaceOperationService;
import org.onosproject.net.intf.InterfaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2024/2/5 21:46
 * InterfaceConfigProcessorTest
 */
@RunWith(EasyMockRunner.class)
public class InterfaceConfigProcessorTest {
    private Logger logger;

    @Mock(type = MockType.NICE)
    private InterfaceService intfService;
    @Mock(type = MockType.NICE)
    private InterfaceAdminService intfAdminService;
    @Mock(type = MockType.NICE)
    private InterfaceOperationService intfOperService;
    @Mock(type = MockType.NICE)
    private DeviceService deviceService;
    private String cfgJsonStr = "";

    private JsonNode jsonNode;


    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(InterfaceConfigProcessorTest.class);
        cfgJsonStr = "{\"common\":{\"seaepGlobalNa\":\"240e:e9:b804:4::11:5\",\"seaepGlobalPort\":10090,\"seaepLevel1Na\":\"2400:dd01:1037:2022:1:108::2\",\"seaepLevel1Port\":10061,\"seaepLevel2Na\":\"2400:dd01:1037:2022:2:103::2\",\"seaepLevel2Port\":10062,\"seaepLevel3Na\":\"2400:dd01:1037:3:192:167:3:9\",\"seaepLevel3Port\":10063},\"ipRoute\":{\"deviceInfos\":[{\"deviceId\":\"pof:0000000000000001\",\"downBandwidth\":50000,\"ispType\":2,\"nodeType\":1,\"upBandwidth\":50000}],\"interfaces\":[{\"downBandwidth\":50000,\"ip\":\"2001:a002:200:beef::2/64\",\"ispType\":2,\"mac\":\"A4:23:05:00:22:01\",\"name\":\"veth-0\",\"port\":\"pof:000000000000000a/1\",\"upBandwidth\":50000,\"vlan\":201}],\"ribRoutes\":[{\"deviceId\":\"pof:000000000000000a\",\"nextHop\":\"2001:1001:200:beef::1\",\"prefix\":\"2001:1001:200:beef::/64\"}]}}";
        ObjectMapper objectMapper = new ObjectMapper();
        jsonNode = objectMapper.readTree(cfgJsonStr);
    }

    @Test
    public void handleConfigNodeTest() {
        EasyMock.expect(intfService.getInterfaces()).andAnswer(HashSet::new).anyTimes();
        EasyMock.replay(intfService);
        IntfConfigProcessor intfConfigProcessor = new IntfConfigProcessor(intfService, intfAdminService, intfOperService, deviceService);
        intfConfigProcessor.handleConfigNode(jsonNode.get("ipRoute").get("interfaces"), true);
    }

    @Test
    public void handleConfigNodeTest2() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        interfaceIpAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("2001:a002:200:beef::2"), IpPrefix.valueOf("2001:a002:200:beef::/64")));
        Interface intf = new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, true);

        EasyMock.expect(intfService.getInterfaces()).andAnswer(() -> ImmutableSet.of(intf)).anyTimes();
        EasyMock.replay(intfService);
        IntfConfigProcessor intfConfigProcessor = new IntfConfigProcessor(intfService, intfAdminService, intfOperService, deviceService);
        intfConfigProcessor.handleConfigNode(jsonNode.get("ipRoute").get("interfaces"), false);
    }

    /**
     * 未配置小节点intf
     */
    @Test
    public void handleConfigNodeTest3() {
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000000a");
        List<InterfaceIpAddress> interfaceIpAddresses = new ArrayList<>();
        interfaceIpAddresses.add(new InterfaceIpAddress(IpAddress.valueOf("2001:a002:200:beef::2"), IpPrefix.valueOf("2001:a002:200:beef::/64")));
        Interface intf = new Interface("veth-0", new ConnectPoint(deviceId, PortNumber.portNumber(1)),
                interfaceIpAddresses, MacAddress.valueOf("A4:23:05:00:22:01"), VlanId.vlanId((short) 201),
                50000, 50000, 2, false);
        EasyMock.expect(deviceService.getDevice(deviceId)).andAnswer(
                () -> {
                    DefaultDevice device = new DefaultDevice(null, deviceId, Device.Type.SWITCH, "",
                            "", "", "", null);
                    device.setNodeType(Device.NodeType.LITTLE_NODE);
                    return device;
                }
        ).anyTimes();
        EasyMock.expect(intfService.getInterfaces()).andAnswer(() -> ImmutableSet.of(intf)).anyTimes();
        EasyMock.replay(intfService, deviceService);
        IntfConfigProcessor intfConfigProcessor = new IntfConfigProcessor(intfService, intfAdminService, intfOperService, deviceService);
        intfConfigProcessor.handleConfigNode(jsonNode.get("ipRoute").get("interfaces"), true);
    }

    @Test
    public void mapTest() {
        Map<String, String> map = new HashMap<>(16);
        map.put("aaa", "111");
        map.put("bbb", "222");
        map.put("ccc", "333");

        Set<String> mapKeySet = map.keySet();
        mapKeySet.remove("bbb");

        map.values().forEach(v -> {
            logger.info(v);
        });
    }

}
