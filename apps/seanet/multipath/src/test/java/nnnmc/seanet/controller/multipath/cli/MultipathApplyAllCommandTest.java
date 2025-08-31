package nnnmc.seanet.controller.multipath.cli;

import com.google.common.collect.Sets;
import nnnmc.seanet.controller.multipath.cache.MultipathCacheService;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import nnnmc.seanet.controller.multipath.service.MultipathFlowBuildService;
import nnnmc.seanet.controller.multipath.service.MultipathFlowRuleService;
import nnnmc.seanet.controller.multipath.service.MultipathRelayNodeService;
import nnnmc.seanet.controller.multipath.util.AppContextUtil;
import nnnmc.seanet.controller.multipath.util.TestHelper;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ConfigService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.intf.InterfaceService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@RunWith(EasyMockRunner.class)
public class MultipathApplyAllCommandTest {
    Ip6Address ip11 = Ip6Address.valueOf("2001:1001:200:beef::2");
    Ip6Address ip12 = Ip6Address.valueOf("2001:a001:200:beef::2");

    Ip6Address ip21 = Ip6Address.valueOf("2001:1002:200:beef::2");
    Ip6Address ip22 = Ip6Address.valueOf("2001:2002:200:beef::2");
    Ip6Address ip23 = Ip6Address.valueOf("2001:3002:200:beef::2");
    Ip6Address ip24 = Ip6Address.valueOf("2001:a002:200:beef::2");

    DeviceId device1 = DeviceId.deviceId("pof:00000000000003e9");
    DeviceId device2 = DeviceId.deviceId("pof:00000000000003ea");

    private TestHelper testHelper = new TestHelper();
    List<Integer> topoIdList = new ArrayList<>();
    List<Integer> topoWeight = new ArrayList<>(Arrays.asList(1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 4));
    Set<Ip6Address> relayNodeIpList = new HashSet<>();
    int relayTopo = 16;
    Map<Ip6Address, Integer> relayIpAndWeight = new ConcurrentHashMap<>();

    private static String appName = "multipathTest";
    private static final NodeId nodeId = NodeId.nodeId(appName);

    @Mock(type = MockType.NICE)
    private DeviceService deviceService;
    @Mock(type = MockType.NICE)
    private MastershipService mastershipService;
    @Mock(type = MockType.NICE)
    private MultipathCacheService cacheService;
    @Mock(type = MockType.NICE)
    private InterfaceService interfaceService;
    @Mock(type = MockType.NICE)
    private FlowRuleService flowRuleService;
    @Mock(type = MockType.NICE)
    private ApplicationAlarmService applicationAlarmService;
    @Mock(type = MockType.NICE)
    private MultipathDbService multipathDbService;
    @Mock(type = MockType.NICE)
    private MultipathRelayNodeService multipathRelayNodeService;
    @Mock(type = MockType.NICE)
    private MultipathFlowRuleService multipathFlowRuleService;
    @Mock(type = MockType.NICE)
    private ConfigService configService;

    private void initMock() {
        EasyMock.expect(deviceService.getAvailableDevices()).andAnswer(() -> {
            return testHelper.getDevices();
        }).anyTimes();

        EasyMock.expect(mastershipService.getMasterFor(EasyMock.anyObject())).andAnswer(() -> {
            return nodeId;
        }).anyTimes();

        // EasyMock.expect(cacheService.getFlowEntryCache(EasyMock.anyObject())).andAnswer(() -> {
        //     MultipathFlowBuildService buildService = new MultipathFlowBuildService(AppContextUtil.getAppId(), interfaceService);
        //     FlowRule iblock = buildService.buildMultipathIblock(device2, topoIdList);
        //     List<FlowRule> flowEntry = buildService.buildMultipathFlowRule(device2, topoIdList, topoWeight, iblock.id().value());
        //     return flowEntry;
        // }).anyTimes();

        EasyMock.expect(applicationAlarmService.sendAlarm(EasyMock.anyObject())).andReturn(true).anyTimes();

        // EasyMock.expect(multipathDbService.getDeviceTopoIds(EasyMock.anyObject())).andAnswer(() -> {
        //     return Sets.newHashSet(2, 3);
        // }).anyTimes();

        // EasyMock.expect(multipathDbService.getDeviceWeight(EasyMock.anyObject())).andAnswer(() -> {
        //     return topoWeight;
        // }).anyTimes();

        EasyMock.expect(multipathRelayNodeService.getRelayNodeIpList(EasyMock.anyObject(), EasyMock.anyObject())).andAnswer(() -> {
            return relayNodeIpList;
        }).anyTimes();

        multipathFlowRuleService.applyFlowRuleForDevice(EasyMock.anyObject(), EasyMock.anyObject());

        flowRuleService.removeFlowRules(EasyMock.anyObject());
        cacheService.clearFlowEntryCache(EasyMock.anyObject());
        flowRuleService.applyFlowRules(EasyMock.anyObject());

        EasyMock.verify();
        EasyMock.replay(deviceService, mastershipService, cacheService, interfaceService, flowRuleService,
                applicationAlarmService, multipathDbService, multipathRelayNodeService, configService);
    }

    @Before
    public void setup() {
        topoIdList.add(2);
        topoIdList.add(3);
        topoIdList.add(relayTopo);

        relayNodeIpList.add(ip21);
        relayNodeIpList.add(ip22);
        relayNodeIpList.add(ip23);
        relayNodeIpList.add(ip24);

        relayIpAndWeight.put(ip21, 1);
        relayIpAndWeight.put(ip22, 1);
        relayIpAndWeight.put(ip23, 1);
        relayIpAndWeight.put(ip24, 1);

        testHelper.addDevice(ip11, device1);
        testHelper.addDevice(ip12, device1);

        testHelper.addDevice(ip21, device2);
        testHelper.addDevice(ip22, device2);
        testHelper.addDevice(ip23, device2);
        testHelper.addDevice(ip24, device2);

        AppContextUtil.setAppId(new DefaultApplicationId(100, appName), nodeId);
    }

    @Test
    public void testDoExecute() {
        initMock();

        try {
            // multipathApplyAllCommand.doExecute();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
