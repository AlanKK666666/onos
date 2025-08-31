package nnnmc.seanet.controller.multipath.cache;

import nnnmc.seanet.controller.multipath.service.MultipathFlowBuildService;
import nnnmc.seanet.controller.multipath.service.MultipathMetadataService;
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
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.DefaultControllerNode;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.CoreService;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.metadata.MetadataService;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RunWith(EasyMockRunner.class)
public class MultipathCacheServiceTest {
    Ip6Address ip11 = Ip6Address.valueOf("2001:1001:200:beef::2");
    Ip6Address ip12 = Ip6Address.valueOf("2001:a001:200:beef::2");

    Ip6Address ip21 = Ip6Address.valueOf("2001:1002:200:beef::2");
    Ip6Address ip22 = Ip6Address.valueOf("2001:2002:200:beef::2");
    Ip6Address ip23 = Ip6Address.valueOf("2001:3002:200:beef::2");
    Ip6Address ip24 = Ip6Address.valueOf("2001:a002:200:beef::2");

    DeviceId device1 = DeviceId.deviceId("pof:00000000000003e9");
    DeviceId device2 = DeviceId.deviceId("pof:00000000000003ea");

    List<Integer> topoIdList = new ArrayList<>();
    List<Integer> topoWeight = new ArrayList<>(Collections.nCopies(16, 4));
    List<Ip6Address> relayNodeIpList = new ArrayList<>();
    int relayTopo = 16;
    Map<Ip6Address, Integer> relayIpAndWeight = new ConcurrentHashMap<>();
    private static String appName = "multipath";
    private static final DefaultApplicationId APP_ID = new DefaultApplicationId((int) 1000, appName);
    private static final NodeId nodeId = NodeId.nodeId("a");

    @Mock(type = MockType.NICE)
    private ApplicationAlarmService alarmService;
    @Mock(type = MockType.NICE)
    private FlowRuleService flowRuleService;
    @Mock(type = MockType.NICE)
    private DeviceService deviceService;
    @Mock(type = MockType.NICE)
    private InterfaceService interfaceService;
    @Mock(type = MockType.NICE)
    private CoreService coreService;
    @Mock(type = MockType.NICE)
    private ClusterService clusterService;
    @Mock(type = MockType.NICE)
    private MultipathRelayNodeService multipathRelayNodeService;
    @Mock(type = MockType.NICE)
    private MultipathMetadataService multipathMetadataService;

    private TestHelper testHelper = new TestHelper();

    @Before
    public void beforeTest() {
        topoIdList.add(2);
        topoIdList.add(3);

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
    }

    private void initMock() {
        EasyMock.expect(alarmService.sendAlarm(EasyMock.anyObject())).andAnswer(() -> true).anyTimes();

        EasyMock.expect(deviceService.getAvailableDevices()).andAnswer(() -> {
            return testHelper.getDevices();
        }).anyTimes();

        EasyMock.expect(coreService.registerApplication(EasyMock.anyString())).andAnswer(() -> {
            return APP_ID;
        }).anyTimes();

        EasyMock.expect(clusterService.getLocalNode()).andAnswer(() -> {
            return new DefaultControllerNode(nodeId, IpAddress.valueOf(0));
        }).anyTimes();

        EasyMock.expect(interfaceService.getMatchingInterface(EasyMock.isA(Ip6Address.class))).andAnswer(() -> {
            List<InterfaceIpAddress> interfaceIpAddressList = new ArrayList<>();
            interfaceIpAddressList.add(InterfaceIpAddress.valueOf("2001:a002:200:beef::2"));
            MacAddress macAddress = MacAddress.ONOS;
            VlanId vlan = VlanId.ANY;
            return new Interface("aInterfaces", ConnectPoint.fromString("aInterfaces"), interfaceIpAddressList, macAddress, vlan);
        }).anyTimes();

        EasyMock.expect(interfaceService.getInterfacesByDeviceId(EasyMock.anyObject())).andAnswer(() -> {
            Set<Interface> interfaceSet = new HashSet<>();

            List<InterfaceIpAddress> interfaceIpAddressList = new ArrayList<>();
            interfaceIpAddressList.add(InterfaceIpAddress.valueOf("2001:a002:200:beef::2"));
            MacAddress macAddress = MacAddress.ONOS;
            VlanId vlan = VlanId.ANY;
            Interface anInterface = new Interface("aInterfaces", ConnectPoint.fromString("aInterfaces"), interfaceIpAddressList, macAddress, vlan);

            interfaceSet.add(anInterface);

            return interfaceSet;
        }).anyTimes();

        EasyMock.expect(flowRuleService.getFlowEntries(EasyMock.anyObject())).andAnswer(() -> {
//            MultipathFlowBuildService buildService = new MultipathFlowBuildService(AppContextUtil.getAppId(), interfaceService);
//            FlowRule iblock = buildService.buildMultipathIblock(device2, topoIdList);
//            List<FlowRule> flowEntry = buildService.buildMultipathFlowRule(device2, topoIdList, topoWeight, iblock.id().value());
//
//            FlowRule relayBlock = buildService.buildMultipathRelayBlock(device2, relayNodeIpList);
//            FlowRule relayFlowRule = buildService.buildMultipathRelayFlowRule(device2, relayIpAndWeight, relayBlock.id().value(), relayTopo);
//            flowEntry.add(relayFlowRule);
//
//            List<FlowEntry> flowEntries = flowEntry.stream()
//                    .map(flowRule -> (FlowEntry) flowRule)
//                    .collect(Collectors.toList());
            return new ArrayList<>();
        }).anyTimes();

        flowRuleService.applyFlowRules(EasyMock.anyObject());

        EasyMock.verify();
        EasyMock.replay(alarmService, flowRuleService, deviceService);
    }

    @Test
    public void testMultipathCacheService() {
        initMock();

        MultipathCacheService multipathCacheService = new MultipathCacheService(alarmService, flowRuleService, deviceService);

        MultipathFlowBuildService buildService = new MultipathFlowBuildService(interfaceService, multipathRelayNodeService, multipathMetadataService);

        List<FlowRule> flowEntryCache = multipathCacheService.getFlowEntryCache(device2);
        System.out.println("get flow entry from cache: " + flowEntryCache);

        multipathCacheService.clearFlowEntryCache(device2);

        multipathCacheService.cleanTimeoutCache();
        multipathCacheService.cleanTimeoutCacheByDevice(device2);
    }

}
