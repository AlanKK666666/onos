package nnnmc.seanet.controller.iproute.service.impl.cfg;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.net.device.DeviceInfoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;

import static org.easymock.EasyMock.expectLastCall;
import static org.easymock.EasyMock.replay;

/**
 * @author puhaiyang
 * @since 2024/2/5 21:46
 * DeviceInfoConfigProcessorTest
 */
@RunWith(EasyMockRunner.class)
public class DeviceInfoConfigProcessorTest {
    private Logger logger;
    @Mock(type = MockType.NICE)
    private DeviceInfoService deviceInfoService;
    private String cfgJsonStr = "";

    private JsonNode jsonNode;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(DeviceInfoConfigProcessorTest.class);
        cfgJsonStr = "{\"common\":{\"seaepGlobalNa\":\"240e:e9:b804:4::11:5\",\"seaepGlobalPort\":10090,\"seaepLevel1Na\":\"2400:dd01:1037:2022:1:108::2\",\"seaepLevel1Port\":10061,\"seaepLevel2Na\":\"2400:dd01:1037:2022:2:103::2\",\"seaepLevel2Port\":10062,\"seaepLevel3Na\":\"2400:dd01:1037:3:192:167:3:9\",\"seaepLevel3Port\":10063},\"ipRoute\":{\"deviceInfos\":[{\"deviceId\":\"pof:0000000000000001\",\"downBandwidth\":50000,\"ispType\":2,\"nodeType\":1,\"upBandwidth\":50000}],\"interfaces\":[{\"downBandwidth\":50000,\"ip\":\"2001:a002:200:beef::2/64\",\"ispType\":2,\"mac\":\"A4:23:05:00:22:01\",\"name\":\"veth-0\",\"port\":\"pof:000000000000000a/1\",\"upBandwidth\":50000,\"vlan\":201}],\"ribRoutes\":[{\"deviceId\":\"pof:000000000000000a\",\"nextHop\":\"2001:1001:200:beef::1\",\"prefix\":\"2001:1001:200:beef::/64\"}]}}";
        ObjectMapper objectMapper = new ObjectMapper();
        jsonNode = objectMapper.readTree(cfgJsonStr);
    }

    @Test
    public void handleConfigNodeTest() {
        DeviceInfoConfigProcessor deviceInfoConfigProcessor = new DeviceInfoConfigProcessor(deviceInfoService);
        EasyMock.expect(deviceInfoService.getDeviceInfos()).andAnswer(ConcurrentHashMap::new).anyTimes();
        EasyMock.replay(deviceInfoService);
        deviceInfoConfigProcessor.handleConfigNode(jsonNode.get("ipRoute").get("deviceInfos"), true);
    }

}
