package nnnmc.seanet.multicast.bean;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.SelectNodeStrategy;
import nnnmc.seanet.multicast.seaep.SeaepInfo;
import nnnmc.seanet.multicast.seaep.SeaepLevel;
import nnnmc.seanet.multicast.service.impl.MulticastFlowServiceImpl;
import nnnmc.seanet.multicast.task.consumer.CtlMsgTaskConsumer;
import nnnmc.seanet.multicast.tool.BeanTools;
import nnnmc.seanet.multicast.utils.ShaUtil;
import org.easymock.EasyMockRunner;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.net.DeviceId;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static nnnmc.seanet.multicast.OsgiPropertyConstants.*;
import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class AppConfigTest {
    @Test
    public void test_AppConfig(){
        //LoadLevel Direct
        assertEquals(AppConfig.LoadLevel.DIRECT.getSendJoinType().isPresent(), true);
        assertEquals(AppConfig.LoadLevel.DIRECT.getSendJoinType().get(), MulticastCtlMsgType.JOIN_DIRECT);

        // little providerseaid
        AppConfig.parseLittleProviderSeaId("testlittleproviderseaid");
        assertEquals(AppConfig.getLittleProviderSeaId().equals(SeaId.valueOf(ShaUtil.getSha1Bytes("testlittleproviderseaid"))), true);
        AppConfig.parseLittleProviderSeaId(LITTLE_NODE_PROVIDER_NAME);

        // load range
        AppConfig.parseIndirectRange("0.2,0.8");
        assertEquals(AppConfig.getLoadLevel(0.4f), AppConfig.LoadLevel.INDIRECT);
        assertEquals(AppConfig.getLoadLevel(0.1f), AppConfig.LoadLevel.DIRECT);
        assertEquals(AppConfig.getLoadLevel(0.8f), AppConfig.LoadLevel.REJECT);

        // scmp
        AppConfig.setScmpResendTimes(4);
        assertEquals(AppConfig.getScmpResendTimes(), 4);
        AppConfig.setScmpResendTimes(SCMP_RESEND_TIMES_DEFAULT);

        AppConfig.setScmpResendInterval(4000);
        assertEquals(AppConfig.getScmpResendInterval(), 4000);
        AppConfig.setScmpResendInterval(SCMP_RESEND_INTERVAL_DEFAULT);

        //ReselectNode Interval
        AppConfig.setReselectNodeInterval(100);
        assertEquals(AppConfig.getReselectNodeInterval(),100);
        AppConfig.setReselectNodeInterval(RESELECT_NODE_INTERVAL_DEFAULT);

        //ReselectNode Interval
        AppConfig.setSeaepTimeoutInterval(200);
        assertEquals(AppConfig.getCheckSeaepTimeoutInterval(),200);
        AppConfig.setSeaepTimeoutInterval(CHECK_SEAEP_TIMEOUT_INTERVAL_DEFAULT);

        //seaep Timeout
        AppConfig.setSeaepTimeout(300);
        assertEquals(AppConfig.getSeaepTimeout(),300);
        AppConfig.setSeaepTimeoutInterval(SEAEP_TIMEOUT_DEFAULT);

        //seaep retry times
        AppConfig.setSeaepRetryTimes(3);
        assertEquals(AppConfig.getSeaepRetryTimes(),3);
        AppConfig.setSeaepRetryTimes(SEAEP_RETRY_TIMES_DEFAULT);

        //HEARTBEAT
        AppConfig.setHeartbeatInterval(2000);
        assertEquals(AppConfig.getHeartbeatInterval(),2000);
        AppConfig.setHeartbeatInterval(HEARTBEAT_INTERVAL);

        AppConfig.setHeartbeatTimeout(80000);
        assertEquals(AppConfig.getHeartbeatTimeout(),80000);
        AppConfig.setHeartbeatTimeout(HEARTBEAT_TIMEOUT);

        //set port
        AppConfig.setQueryLittleNodeInterval(5000);
        assertEquals(AppConfig.getQueryLittleNodeInterval(),5000);
        AppConfig.setQueryLittleNodeInterval(QUERY_LITTLE_NODE_INTERVAL);

        AppConfig.setSrvManagerPort(1001);
        assertEquals(AppConfig.getSourcePort(),1001);
        AppConfig.setSrvManagerPort(SRC_MANAGER_PORT);

        AppConfig.setCltManagerPort(1002);
        assertEquals(AppConfig.getCltManagerPort(),1002);
        AppConfig.setCltManagerPort(CLT_MANAGER_PORT);

        AppConfig.setLittleNodePort(1003);
        assertEquals(AppConfig.getLittleSHMPort(),1003);
        AppConfig.setLittleNodePort(LITTLE_NODE_PORT);

        //mongodb
        AppConfig.setMongodbBulkSubmitSize(90000);
        assertEquals(AppConfig.getMongodbBulkSubmitSize(),90000);
        AppConfig.setMongodbBulkSubmitSize(MONGODB_BULK_SUBMIT_SIZE);

        AppConfig.setMongodbBulkSubmitInterval(30000);
        assertEquals(AppConfig.getMongodbBulkSubmitInterval(),30000);
        AppConfig.setMongodbBulkSubmitInterval(MONGODB_BULK_SUBMIT_INTERVAL);

        //isshm
        assertEquals(AppConfig.isShm(AppConfig.getSourcePort()),true);
        assertEquals(AppConfig.isShm(8000),false);

        //get routing
        AppConfig.parseRoutingPolicy(ROUTING_POLICY_DEFAULT);
        assertTrue(AppConfig.getRoutingPolicy().isCostPerfPolicy());

        //ctlmsgtask
        assertEquals(AppConfig.getCtlMsgTaskInterval(), Math.min(AppConfig.getScmpResendInterval(), AppConfig.getReselectNodeInterval()));

        // sourcepe
        DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000004");
        AppConfig.parseSourcePeIp("pof:0000000000000004,pof:0000000000000005");
        assertTrue(AppConfig.isSourcePe(sourceDevice));

        // get packetouttabale
        assertEquals(AppConfig.getPacketOutTable(), MulticastFlowServiceImpl.TABLE_53);

        AppConfig.parseSelectNodeStrategies(SELECTNODES_STRATEGY_DEFAULT);
        // get retrytimes
        assertEquals(AppConfig.getRetryTimes(CtlMsgTaskConsumer.Type.JOIN_INDIRECT), AppConfig.getMaxTryNum(SelectNodeStrategy.INDIRECT));
        assertEquals(AppConfig.getRetryTimes(CtlMsgTaskConsumer.Type.JOIN_DIRECT), AppConfig.getMaxTryNum(SelectNodeStrategy.DIRECT));
        assertEquals(AppConfig.getRetryTimes(CtlMsgTaskConsumer.Type.RESEND), AppConfig.getScmpResendTimes());
    }

    @Test
    public void test_parse_config(){
        String jsonString = "{\n" +
                "    \"common\": {\n" +
                "        \"seaepLevel1Na\": {\n" +
                "            \"192.168.150.101\": \"pof:0000000000000001,pof:0000000000000002\",\n" +
                "            \"192.168.150.102\": \"pof:0000000000000003\"\n" +
                "        },\n" +
                "        \"seaepLevel1Port\": 10061,\n" +
                "        \"seaepLevel2Na\": \"\",\n" +
                "        \"seaepLevel2Port\": 10062,\n" +
                "        \"seaepLevel3Na\": \"pof:0000000000000001\",\n" +
                "        \"seaepGlobalNa\": {\n" +
                "            \"192.168.150.104\": \"pof:0000000000000003\"\n" +
                "        },\n" +
                "        \"seaepGlobalPort\": 10090\n" +
                "    },\n" +
                "    \"multicast\": {\n" +
                "        \"sourcePe\": \"pof:0000000000000003\"\n" +
                "    }\n" +
                "}";

        try {
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(jsonString);

            if (jsonNode.isObject()) {
                ObjectNode config = (ObjectNode) jsonNode;
                AppConfig.parseRemoteConfig(config);
                Map<SeaepLevel, Set<SeaepInfo>> seaepLevelSetMap = AppConfig.getSeaepInfoMap();
                assertNotNull(seaepLevelSetMap);
                assertEquals(2, seaepLevelSetMap.size());
                assertNotNull(seaepLevelSetMap.get(SeaepLevel.GLOBAL));
                assertNotNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_C1));
                assertNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_C2));
                assertNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_LOCAL));
                assertEquals(1, seaepLevelSetMap.get(SeaepLevel.GLOBAL).size());
                assertEquals(2, seaepLevelSetMap.get(SeaepLevel.ENHANCE_C1).size());
                SeaepInfo seaepInfo = seaepLevelSetMap.get(SeaepLevel.GLOBAL).iterator().next();
                assertTrue(seaepInfo.getIp().toString().equals("192.168.150.104"));
                assertEquals(10090, seaepInfo.getPort());

                for (SeaepInfo seaepInfoTemp : seaepLevelSetMap.get(SeaepLevel.ENHANCE_C1)){
                    assertTrue(seaepInfoTemp.getIp().toString().equals("192.168.150.101")||seaepInfoTemp.getIp().toString().equals("192.168.150.102"));
                    assertEquals(10061, seaepInfoTemp.getPort());
                }

                //check device
                seaepLevelSetMap = AppConfig.getSeaepLevel(DeviceId.deviceId("pof:0000000000000001"));
                assertNotNull(seaepLevelSetMap);
                assertEquals(1, seaepLevelSetMap.size());
                assertNotNull(AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000001"), SeaepLevel.ENHANCE_C1));
                seaepInfo = AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000001"), SeaepLevel.ENHANCE_C1).iterator().next();
                assertTrue(seaepInfo.getIp().toString().equals("192.168.150.101"));
                assertEquals(10061, seaepInfo.getPort());

                seaepLevelSetMap = AppConfig.getSeaepLevel(DeviceId.deviceId("pof:0000000000000002"));
                assertNotNull(seaepLevelSetMap);
                assertEquals(1, seaepLevelSetMap.size());
                assertNotNull(AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000002"), SeaepLevel.ENHANCE_C1));
                seaepInfo = AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000002"), SeaepLevel.ENHANCE_C1).iterator().next();
                assertTrue(seaepInfo.getIp().toString().equals("192.168.150.101"));
                assertEquals(10061, seaepInfo.getPort());

                seaepLevelSetMap = AppConfig.getSeaepLevel(DeviceId.deviceId("pof:0000000000000003"));
                assertNotNull(seaepLevelSetMap);
                assertEquals(2, seaepLevelSetMap.size());

                assertNotNull(AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.GLOBAL));
                seaepInfo = AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.GLOBAL).iterator().next();
                assertTrue(seaepInfo.getIp().toString().equals("192.168.150.104"));
                assertEquals(10090, seaepInfo.getPort());
                assertNotNull(AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.ENHANCE_C1));
                seaepInfo = AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.ENHANCE_C1).iterator().next();
                assertTrue(seaepInfo.getIp().toString().equals("192.168.150.102"));
                assertEquals(10061, seaepInfo.getPort());
                assertNull(AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.ENHANCE_C2));
                assertNull(AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.ENHANCE_LOCAL));

            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        jsonString = "{\n" +
                "    \"common\": {\n" +
                "        \"seaepLevel1Na\": {\n" +
                "            \"2002::2\": \"pof:0000000000000003\"\n" +
                "        },\n" +
                "        \"seaepLevel1Port\": 10061,\n" +
                "        \"seaepLevel2Na\": \"\",\n" +
                "        \"seaepLevel2Port\": 10062,\n" +
                "        \"seaepLevel3Na\": \"pof:0000000000000001\"\n" +
                "    },\n" +
                "    \"multicast\": {\n" +
                "        \"sourcePe\": \"pof:0000000000000003\"\n" +
                "    }\n" +
                "}";

        try {
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(jsonString);

            if (jsonNode.isObject()) {
                ObjectNode config = (ObjectNode) jsonNode;
                AppConfig.parseRemoteConfig(config);
                Map<SeaepLevel, Set<SeaepInfo>> seaepLevelSetMap = AppConfig.getSeaepInfoMap();
                assertNotNull(seaepLevelSetMap);
                assertEquals(1, seaepLevelSetMap.size());
                assertNull(seaepLevelSetMap.get(SeaepLevel.GLOBAL));
                assertNotNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_C1));
                assertNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_C2));
                assertNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_LOCAL));
                assertEquals(1, seaepLevelSetMap.get(SeaepLevel.ENHANCE_C1).size());
                SeaepInfo seaepInfo = seaepLevelSetMap.get(SeaepLevel.ENHANCE_C1).iterator().next();
                assertTrue(seaepInfo.getIp().toString().equals("2002::2"));
                assertEquals(10061, seaepInfo.getPort());

                seaepLevelSetMap = AppConfig.getSeaepLevel(DeviceId.deviceId("pof:0000000000000003"));
                assertNotNull(seaepLevelSetMap);
                assertEquals(1, seaepLevelSetMap.size());

                assertNull(AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.GLOBAL));
                assertNotNull(AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.ENHANCE_C1));
                seaepInfo = AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.ENHANCE_C1).iterator().next();
                assertTrue(seaepInfo.getIp().toString().equals("2002::2"));
                assertEquals(10061, seaepInfo.getPort());
                assertNull(AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.ENHANCE_C2));
                assertNull(AppConfig.getSeaepInfo(DeviceId.deviceId("pof:0000000000000003"), SeaepLevel.ENHANCE_LOCAL));

            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        BeanTools.setValue(AppConfig.class, "deviceSeaepInfoMap", new ConcurrentHashMap());
        BeanTools.setValue(AppConfig.class, "SEAEP_INFO_MAP", new ConcurrentHashMap());
        BeanTools.setValue(AppConfig.class, "sourcePeSet", new HashSet());
    }

    @Test
    public void test_selectnodestrategy_config() {
        AppConfig.parseSelectNodeStrategies(SELECTNODES_STRATEGY_DEFAULT);

        LinkedList<SelectNodeStrategy> selectNodeStrategies = AppConfig.getSelectNodeStrategies();
        assertEquals(selectNodeStrategies.size(), 3);
        SelectNodeStrategy selectNodeStrategy = selectNodeStrategies.get(0);
        assertEquals(selectNodeStrategy, SelectNodeStrategy.DIRECT);
        assertEquals(AppConfig.getMaxTryNum(selectNodeStrategy), 2);
        selectNodeStrategy = selectNodeStrategies.get(1);
        assertEquals(selectNodeStrategy, SelectNodeStrategy.INDIRECT);
        assertEquals(AppConfig.getMaxTryNum(selectNodeStrategy), 2);
        selectNodeStrategy = selectNodeStrategies.get(2);
        assertEquals(selectNodeStrategy, SelectNodeStrategy.INDIRECT_TO_SOURCE);
        assertEquals(AppConfig.getMaxTryNum(selectNodeStrategy), 2);

        // error
        AppConfig.parseSelectNodeStrategies("");
        selectNodeStrategies = AppConfig.getSelectNodeStrategies();
        assertEquals(selectNodeStrategies.size(), 3);

        // one
        AppConfig.parseSelectNodeStrategies("3:1");
        selectNodeStrategies = AppConfig.getSelectNodeStrategies();
        assertEquals(selectNodeStrategies.size(), 1);
        selectNodeStrategy = selectNodeStrategies.get(0);
        assertEquals(selectNodeStrategy, SelectNodeStrategy.INDIRECT_TO_SOURCE);
        assertEquals(AppConfig.getMaxTryNum(selectNodeStrategy), 1);

        // one,error
        AppConfig.parseSelectNodeStrategies("3:1,100:1");
        selectNodeStrategies = AppConfig.getSelectNodeStrategies();
        assertEquals(selectNodeStrategies.size(), 1);
        selectNodeStrategy = selectNodeStrategies.get(0);
        assertEquals(selectNodeStrategy, SelectNodeStrategy.INDIRECT_TO_SOURCE);
        assertEquals(AppConfig.getMaxTryNum(selectNodeStrategy), 1);

        //trynum==0
        AppConfig.parseSelectNodeStrategies("1:0,2:1");
        selectNodeStrategies = AppConfig.getSelectNodeStrategies();
        assertEquals(selectNodeStrategies.size(), 1);
        selectNodeStrategy = selectNodeStrategies.get(0);
        assertEquals(selectNodeStrategy, SelectNodeStrategy.INDIRECT);
        assertEquals(AppConfig.getMaxTryNum(selectNodeStrategy), 1);

        //trynum<0,err max trynum
        AppConfig.parseSelectNodeStrategies("1:-1,2:2147483647,3:2147483648");
        selectNodeStrategies = AppConfig.getSelectNodeStrategies();
        assertEquals(selectNodeStrategies.size(), 1);
        selectNodeStrategy = selectNodeStrategies.get(0);
        assertEquals(selectNodeStrategy, SelectNodeStrategy.INDIRECT);
        assertEquals(AppConfig.getMaxTryNum(selectNodeStrategy), 2147483647);

        // repeat
        AppConfig.parseSelectNodeStrategies("3:1,4:2,3:3");
        selectNodeStrategies = AppConfig.getSelectNodeStrategies();
        assertEquals(selectNodeStrategies.size(), 2);
        selectNodeStrategy = selectNodeStrategies.get(0);
        assertEquals(selectNodeStrategy, SelectNodeStrategy.INDIRECT_TO_SOURCE);
        assertEquals(AppConfig.getMaxTryNum(selectNodeStrategy), 3);
        selectNodeStrategy = selectNodeStrategies.get(1);
        assertEquals(selectNodeStrategy, SelectNodeStrategy.SOURCE);
        assertEquals(AppConfig.getMaxTryNum(selectNodeStrategy), 2);
    }

    @Test
    public void test_compare_load_level() {
        assertTrue(AppConfig.LoadLevel.DIRECT.isLighterThan(AppConfig.LoadLevel.DIRECT));
        assertTrue(AppConfig.LoadLevel.DIRECT.isLighterThan(AppConfig.LoadLevel.INDIRECT));
        assertTrue(AppConfig.LoadLevel.DIRECT.isLighterThan(AppConfig.LoadLevel.REJECT));

        assertFalse(AppConfig.LoadLevel.INDIRECT.isLighterThan(AppConfig.LoadLevel.DIRECT));
        assertTrue(AppConfig.LoadLevel.INDIRECT.isLighterThan(AppConfig.LoadLevel.INDIRECT));
        assertTrue(AppConfig.LoadLevel.INDIRECT.isLighterThan(AppConfig.LoadLevel.REJECT));

        assertFalse(AppConfig.LoadLevel.REJECT.isLighterThan(AppConfig.LoadLevel.DIRECT));
        assertFalse(AppConfig.LoadLevel.REJECT.isLighterThan(AppConfig.LoadLevel.INDIRECT));
        assertTrue(AppConfig.LoadLevel.REJECT.isLighterThan(AppConfig.LoadLevel.REJECT));
    }
}