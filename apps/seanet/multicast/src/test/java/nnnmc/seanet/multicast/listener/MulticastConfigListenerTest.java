package nnnmc.seanet.multicast.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.seaep.SeaepInfo;
import nnnmc.seanet.multicast.seaep.SeaepLevel;
import nnnmc.seanet.multicast.tool.BeanTools;
import org.junit.Test;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.net.DeviceId;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.*;

public class MulticastConfigListenerTest {

    protected final ObjectMapper objectMapper = new ObjectMapper();
    protected final ConfigListener configListener = new MulticastConfigListener();
    protected final ConfigListener commonConfigListener = new CommonConfigListener();

    @Test
    public void test_change_config_when_null() {
        BeanTools.setValue(AppConfig.class, "sourcePeSet", new HashSet<DeviceId>());


        Map<SeaepLevel, SeaepInfo> seaepInfoMap = BeanTools.getValue(AppConfig.class, "SEAEP_INFO_MAP", Map.class);
        if (Objects.nonNull(seaepInfoMap)) {
            seaepInfoMap.clear();
        }

        Set<SeaepInfo> globalSeaep = AppConfig.getSeaepInfo(SeaepLevel.GLOBAL);
        Set<SeaepInfo> level1Seaep = AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_C1);
        Set<SeaepInfo> level2Seaep = AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_C2);
        Set<SeaepInfo> level3Seaep = AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_LOCAL);

        boolean sourcePe = AppConfig.isSourcePe(DeviceId.deviceId(OsgiPropertyConstants.SOURCE_PE_DEFAULT));
        Set<DeviceId> sourcePeSet = BeanTools.getValue(AppConfig.class, "sourcePeSet", Set.class);

        assertEquals(0, sourcePeSet.size());
        assertFalse(sourcePe);
        assertEquals(0, seaepInfoMap.size());
        assertNull(globalSeaep);
        assertNull(level1Seaep);
        assertNull(level2Seaep);
        assertNull(level3Seaep);

        ObjectNode commonNode = objectMapper.createObjectNode();
        ObjectNode seaepLevelGlobalNaNode = objectMapper.createObjectNode();
        seaepLevelGlobalNaNode.put("2001:1234::10", "pof:0000000000000001");
        commonNode.set(CommonConstants.CONFIG_KEY_SEAEP_GLOBAL_NA, seaepLevelGlobalNaNode);
        commonNode.put(CommonConstants.CONFIG_KEY_SEAEP_GLOBAL_PORT, 10);
        ObjectNode seaepLevel1NaNode = objectMapper.createObjectNode();
        seaepLevel1NaNode.put("2001:1234::11", "pof:0000000000000001,pof:0000000000000002");
        seaepLevel1NaNode.put("2001:1234::111", "pof:0000000000000003");
        commonNode.set(CommonConstants.CONFIG_KEY_SEAEP_LEVEL1_NA, seaepLevel1NaNode);
        commonNode.put(CommonConstants.CONFIG_KEY_SEAEP_LEVEL1_PORT, 11);
        ObjectNode seaepLevel2NaNode = objectMapper.createObjectNode();
        seaepLevel2NaNode.put("2001:1234::12", "pof:0000000000000004");
        commonNode.set(CommonConstants.CONFIG_KEY_SEAEP_LEVEL2_NA, seaepLevel2NaNode);
        commonNode.put(CommonConstants.CONFIG_KEY_SEAEP_LEVEL2_PORT, 12);
        ObjectNode seaepLevel3NaNode = objectMapper.createObjectNode();
        seaepLevel3NaNode.put("2001:1234::13", "pof:0000000000000005");
        commonNode.set(CommonConstants.CONFIG_KEY_SEAEP_LEVEL3_NA, seaepLevel3NaNode);
        commonNode.put(CommonConstants.CONFIG_KEY_SEAEP_LEVEL3_PORT, 13);

        ObjectNode multicastNode = objectMapper.createObjectNode();
        multicastNode.put(OsgiPropertyConstants.sourcePE, OsgiPropertyConstants.SOURCE_PE_DEFAULT);

        ObjectNode objectNode = objectMapper.createObjectNode();
        objectNode.set(CommonConstants.CONFIG_KEY_COMMON, commonNode);
        objectNode.set(MulticastConstant.CONFIG_KEY_MULTICAST, multicastNode);

        configListener.onConfigChange(objectNode);
        commonConfigListener.onConfigChange(objectNode);

        globalSeaep = AppConfig.getSeaepInfo(SeaepLevel.GLOBAL);
        level1Seaep = AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_C1);
        level2Seaep = AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_C2);
        level3Seaep = AppConfig.getSeaepInfo(SeaepLevel.ENHANCE_LOCAL);
        seaepInfoMap = BeanTools.getValue(AppConfig.class, "SEAEP_INFO_MAP", Map.class);

        sourcePe = AppConfig.isSourcePe(DeviceId.deviceId(OsgiPropertyConstants.SOURCE_PE_DEFAULT));
        sourcePeSet = BeanTools.getValue(AppConfig.class, "sourcePeSet", Set.class);

        assertEquals(1, sourcePeSet.size());
        assertTrue(sourcePe);
        assertEquals(4, seaepInfoMap.size());
        assertNotNull(globalSeaep);
        assertEquals(1, globalSeaep.size());
        assertTrue(globalSeaep.iterator().next().getIp().toString().equals("2001:1234::10"));
        assertEquals(10, globalSeaep.iterator().next().getPort());
        assertNotNull(level1Seaep);
        assertEquals(2, level1Seaep.size());
        for (SeaepInfo seaepInfoTemp : level1Seaep){
            assertTrue(seaepInfoTemp.getIp().toString().equals("2001:1234::11")||seaepInfoTemp.getIp().toString().equals("2001:1234::111"));
            assertEquals(11, seaepInfoTemp.getPort());
        }
        assertNotNull(level2Seaep);
        assertEquals(1, level2Seaep.size());
        assertTrue(level2Seaep.iterator().next().getIp().toString().equals("2001:1234::12"));
        assertEquals(12, level2Seaep.iterator().next().getPort());
        assertNotNull(level3Seaep);
        assertEquals(1, level3Seaep.size());
        assertTrue(level3Seaep.iterator().next().getIp().toString().equals("2001:1234::13"));
        assertEquals(13, level3Seaep.iterator().next().getPort());

        Map<DeviceId, Map<SeaepLevel,Set<SeaepInfo>>> deviceSeaepInfoMap = BeanTools.getValue(AppConfig.class, "deviceSeaepInfoMap", Map.class);
        assertNotNull(deviceSeaepInfoMap);
        assertEquals(5, deviceSeaepInfoMap.size());
        Map<SeaepLevel,Set<SeaepInfo>> seaepLevelSetMap = deviceSeaepInfoMap.get(DeviceId.deviceId("pof:0000000000000001"));
        assertNotNull(seaepLevelSetMap);
        assertEquals(2, seaepLevelSetMap.size());
        assertNotNull(seaepLevelSetMap.get(SeaepLevel.GLOBAL));
        assertNotNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_C1));
        assertNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_C2));
        assertNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_LOCAL));

        seaepLevelSetMap = deviceSeaepInfoMap.get(DeviceId.deviceId("pof:0000000000000005"));
        assertNotNull(seaepLevelSetMap);
        assertEquals(1, seaepLevelSetMap.size());
        assertNull(seaepLevelSetMap.get(SeaepLevel.GLOBAL));
        assertNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_C1));
        assertNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_C2));
        assertNotNull(seaepLevelSetMap.get(SeaepLevel.ENHANCE_LOCAL));

        BeanTools.setValue(AppConfig.class, "deviceSeaepInfoMap", new ConcurrentHashMap());
        BeanTools.setValue(AppConfig.class, "SEAEP_INFO_MAP", new ConcurrentHashMap());
        BeanTools.setValue(AppConfig.class, "sourcePeSet", new HashSet());
    }
}