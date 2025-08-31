package nnnmc.seanet.controller.multipath.beans;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.controller.multipath.OsgiPropertyConstants;
import nnnmc.seanet.controller.multipath.seaep.SeaepLevel;
import org.easymock.EasyMockRunner;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import nnnmc.seanet.controller.multipath.seaep.SeaepInfo;
import org.onosproject.net.DeviceId;

import java.util.Map;
import java.util.Set;

@RunWith(EasyMockRunner.class)
public class AppConfigTest {

    @Test
    public void test_AppConfig() {
        AppConfig.setSeaepTimeoutInterval(2000);
        Assert.assertEquals(AppConfig.getCheckSeaepTimeoutInterval(), 2000);
        AppConfig.setSeaepTimeoutInterval(OsgiPropertyConstants.CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT);

        AppConfig.setSeaepTimeout(3000);
        Assert.assertEquals(AppConfig.getSeaepTimeout(), 3000);
        AppConfig.setSeaepTimeout(OsgiPropertyConstants.SEAEP_TIMEOUT_DEFAULT);

        AppConfig.setSeaepRetryTimes(4);
        Assert.assertEquals(AppConfig.getSeaepRetryTimes(), 4);
        AppConfig.setSeaepRetryTimes(OsgiPropertyConstants.SEAEP_RETRY_TIMES_DEFAULT);

        AppConfig.setQueryRelayNodeInterval(40000);
        Assert.assertEquals(AppConfig.getQueryRelayNodeInterval(), 40000);
        AppConfig.setQueryRelayNodeInterval(OsgiPropertyConstants.QUERY_RELAY_NODE_INTERVAL_DEFAULT);

        AppConfig.setSeaepFailedMsgRetryInterval(30001);
        Assert.assertEquals(AppConfig.getSeaepFailedMsgRetryInterval(), 30001);
        AppConfig.setSeaepFailedMsgRetryInterval(OsgiPropertyConstants.SEAEP_FAILEDMSG_RETRY_INTERVAL_DEFAULT);


        AppConfig.setDynamicSelectInterval(15001);
        Assert.assertEquals(AppConfig.getDynamicSelectInterval(), 15001);
        AppConfig.setDynamicSelectInterval(OsgiPropertyConstants.DYNAMIC_SELECT_INTERVAL_DEFAULT);

        AppConfig.setRttStandard(4);
        Assert.assertEquals(AppConfig.getRttStandard(), 4);
        AppConfig.setRttStandard(OsgiPropertyConstants.RTT_STANDARD_DEFAULT);

        AppConfig.setLossRateStandard(4);
        Assert.assertEquals(AppConfig.getLossRateStandard(), 4);
        AppConfig.setLossRateStandard(OsgiPropertyConstants.LOSS_RATE_STANDARD_DEFAULT);


        AppConfig.setDetectionInterval(30001);
        Assert.assertEquals(AppConfig.getDetectionInterval(), 30001);
        AppConfig.setDetectionInterval(OsgiPropertyConstants.DETECTION_INTERVAL_DEFAULT);

    }
    @Test
    public void test_SeaepInfo() {
        SeaepLevel level = SeaepLevel.ENHANCE_C1;
        IpAddress na = IpAddress.valueOf("240e:39a:e22:5551:39fd:e89f:a3fc:ed9f");
        int port = 10099;
        SeaepInfo seaepInfo = AppConfig.addSeaepInfo(level,na,port);
        Assert.assertEquals(na,seaepInfo.getIp());
        Assert.assertEquals(port,seaepInfo.getPort());
        Assert.assertTrue(AppConfig.getSeaepInfo(level).contains(seaepInfo));
        AppConfig.removeSeaepInfo(level);
        Assert.assertNull(AppConfig.getSeaepInfo(level));
    }
    @Test
    public void test_ParseCommonConfig() {
        String jsonString = "{\n" +
                "    \"common\": {\n" +
                "        \"seaepGlobalNa\": {\n" +
                "            \"240e:e9:b804:4::11:5\": \"pof:0000000000000001,pof:0000000000000002\"\n" +
                "        },\n" +
                "        \"seaepGlobalPort\": 10090,\n" +
                "        \"seaepLevel1Na\": {\n" +
                "            \"240e:e9:b804:4::11:5\": \"pof:0000000000000001,pof:0000000000000002\",\n" +
                "            \"192.168.1.1\": \"pof:0000000000000003,pof:0000000000000004\"\n" +
                "        },\n" +
                "        \"seaepLevel1Port\": 10061,\n" +
                "        \"seaepLevel2Na\": {\n" +
                "            \"240e:e9:b804:4::11:6\": \"pof:0000000000000001,pof:0000000000000002\",\n" +
                "            \"192.168.1.2\": \"pof:0000000000000003,pof:0000000000000004\"\n" +
                "        },\n" +
                "        \"seaepLevel2Port\": 10062,\n" +
                "        \"seaepLevel3Na\": {\n" +
                "            \"240e:e9:b804:4::11:7\": \"pof:0000000000000001,pof:0000000000000002\",\n" +
                "            \"192.168.1.2\": \"pof:0000000000000003,pof:0000000000000004\"\n" +
                "        },\n" +
                "        \"seaepLevel3Port\": 10063\n" +
                "    }\n" +
                "}";
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = null;
            try {
                jsonNode= objectMapper.readTree(jsonString);
            }catch (Exception e){
                System.out.println(e);
            }
            System.out.println(jsonNode);
            if (jsonNode.isObject()) {
                ObjectNode config = (ObjectNode) jsonNode;
                AppConfig.parseRemoteConfig(config);
                SeaepInfo globalSeaepInfo = new SeaepInfo(IpAddress.valueOf("240e:e9:b804:4::11:5"), 10090);
                Set<SeaepInfo> acglobalSeaepInfo = AppConfig.getSeaepInfo(SeaepLevel.GLOBAL);
                Assert.assertTrue(AppConfig.getSeaepInfo(SeaepLevel.GLOBAL).contains(globalSeaepInfo));

                SeaepInfo enhanceC1SeaepInfo = new SeaepInfo(IpAddress.valueOf("240e:e9:b804:4::11:5"), 10061);
                Assert.assertTrue(AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_C1).contains(enhanceC1SeaepInfo));

                SeaepInfo enhanceC2SeaepInfo = new SeaepInfo(IpAddress.valueOf("240e:e9:b804:4::11:6"), 10062);
                Assert.assertTrue(AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_C2).contains(enhanceC2SeaepInfo));


                SeaepInfo enhanceC3SeaepInfo = new SeaepInfo(IpAddress.valueOf("240e:e9:b804:4::11:7"), 10063);
                Assert.assertTrue(AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_LOCAL).contains(enhanceC3SeaepInfo));
                Map<SeaepLevel,Set<SeaepInfo>> t =  AppConfig.getSeaepLevel(DeviceId.deviceId("pof:0000000000000001"));
                Assert.assertTrue(AppConfig.getSeaepLevel(DeviceId.deviceId("pof:0000000000000001")).get(SeaepLevel.GLOBAL).contains(globalSeaepInfo));
                Assert.assertTrue(AppConfig.getSeaepLevel(DeviceId.deviceId("pof:0000000000000001")).get(SeaepLevel.ENHANCE_C1).contains(enhanceC1SeaepInfo));
                Assert.assertTrue(AppConfig.getSeaepLevel(DeviceId.deviceId("pof:0000000000000001")).get(SeaepLevel.ENHANCE_C2).contains(enhanceC2SeaepInfo));
                Assert.assertTrue(AppConfig.getSeaepLevel(DeviceId.deviceId("pof:0000000000000001")).get(SeaepLevel.ENHANCE_LOCAL).contains(enhanceC3SeaepInfo));
            }
    }

}
