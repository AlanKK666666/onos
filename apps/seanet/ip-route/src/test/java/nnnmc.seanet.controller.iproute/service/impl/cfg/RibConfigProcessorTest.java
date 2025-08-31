package nnnmc.seanet.controller.iproute.service.impl.cfg;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.service.RibService;
import org.easymock.EasyMockRunner;
import org.easymock.IAnswer;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.expectLastCall;
import static org.easymock.EasyMock.replay;

/**
 * @author puhaiyang
 * @since 2024/2/5 21:46
 * RibConfigProcessorTest
 */
@RunWith(EasyMockRunner.class)
public class RibConfigProcessorTest {
    private Logger logger;
    @Mock(type = MockType.NICE)
    private RibService ribService;
    private String cfgJsonStr = "";

    private JsonNode jsonNode;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(RibConfigProcessorTest.class);
        cfgJsonStr = "{\"common\":{\"seaepGlobalNa\":\"240e:e9:b804:4::11:5\",\"seaepGlobalPort\":10090,\"seaepLevel1Na\":\"2400:dd01:1037:2022:1:108::2\",\"seaepLevel1Port\":10061,\"seaepLevel2Na\":\"2400:dd01:1037:2022:2:103::2\",\"seaepLevel2Port\":10062,\"seaepLevel3Na\":\"2400:dd01:1037:3:192:167:3:9\",\"seaepLevel3Port\":10063},\"ipRoute\":{\"deviceInfos\":[{\"deviceId\":\"pof:0000000000000001\",\"downBandwidth\":50000,\"ispType\":2,\"nodeType\":1,\"upBandwidth\":50000}],\"interfaces\":[{\"downBandwidth\":50000,\"ip\":\"2001:a002:200:beef::2/64\",\"ispType\":2,\"mac\":\"A4:23:05:00:22:01\",\"name\":\"veth-0\",\"port\":\"pof:000000000000000a/1\",\"upBandwidth\":50000,\"vlan\":201}],\"ribRoutes\":[{\"deviceId\":\"pof:000000000000000a\",\"nextHop\":\"2001:1001:200:beef::1\",\"prefix\":\"2001:1001:200:beef::/64\"}]}}";
        ObjectMapper objectMapper = new ObjectMapper();
        jsonNode = objectMapper.readTree(cfgJsonStr);
    }

    /**
     * 原配置不存在，本次新增配置全部为新增的情况
     */
    @Test
    public void handleConfigNodeAllAddTest() {
        ribService.clear();
        expectLastCall().andStubAnswer(() -> {
            logger.info("clear");
            return null;
        });
        replay(ribService);

        RibConfigProcessor ribConfigProcessor = new RibConfigProcessor(ribService);
        ribConfigProcessor.handleConfigNode(jsonNode.get("ipRoute").get("ribRoutes"), true);
    }


    /**
     * 本次新增配置全部为空
     */
    @Test
    public void handleConfigNodeEmptyTest() throws Exception {
        ribService.clear();
        expectLastCall().andStubAnswer(() -> {
            logger.info("clear");
            return null;
        });
        replay(ribService);

        cfgJsonStr = "{\"common\":{\"seaepGlobalNa\":\"240e:e9:b804:4::11:5\",\"seaepGlobalPort\":10090,\"seaepLevel1Na\":\"2400:dd01:1037:2022:1:108::2\",\"seaepLevel1Port\":10061,\"seaepLevel2Na\":\"2400:dd01:1037:2022:2:103::2\",\"seaepLevel2Port\":10062,\"seaepLevel3Na\":\"2400:dd01:1037:3:192:167:3:9\",\"seaepLevel3Port\":10063},\"ipRoute\":{}}";
        ObjectMapper objectMapper = new ObjectMapper();
        jsonNode = objectMapper.readTree(cfgJsonStr);

        RibConfigProcessor ribConfigProcessor = new RibConfigProcessor(ribService);
        ribConfigProcessor.handleConfigNode(jsonNode.get("ipRoute").get("ribRoutes"), true);
    }

    /**
     * 原配置文件有2条配置，新配置文件只有1条配置
     */
    @Test
    public void handleConfigNodeRemoveOldTest() {
        expect(ribService.list(null)).andAnswer(new IAnswer<Set<RibEntry>>() {
            @Override
            public Set<RibEntry> answer() throws Throwable {
                Set<RibEntry> ribEntrySet = new HashSet<>();
                DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
                IpPrefix ipPrefix1 = IpPrefix.valueOf("2001:1001:200:beef::/64");
                IpAddress ipAddress1 = IpAddress.valueOf("2001:1001:200:beef::1");

                IpPrefix ipPrefix2 = IpPrefix.valueOf("2001:1001:200::/64");
                IpAddress ipAddress2 = IpAddress.valueOf("2001:1001:200:beef::2");

                ribEntrySet.add(new RibEntry(deviceId, ipPrefix1, ipAddress1));
                ribEntrySet.add(new RibEntry(deviceId, ipPrefix2, ipAddress2));

                return ribEntrySet;
            }
        });

        expect(ribService.find(anyObject())).andReturn(Optional.empty()).anyTimes();
        replay(ribService);

        RibConfigProcessor ribConfigProcessor = new RibConfigProcessor(ribService);
        //删除原有的2条，新增1条
        ribConfigProcessor.handleConfigNode(jsonNode.get("ipRoute").get("ribRoutes"), true);
        logger.info("needFlush=false");
        //删除原有的2条，新增1条
        ribConfigProcessor.handleConfigNode(jsonNode.get("ipRoute").get("ribRoutes"), false);
    }
}
