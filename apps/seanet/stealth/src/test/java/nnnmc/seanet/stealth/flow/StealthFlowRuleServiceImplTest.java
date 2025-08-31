package nnnmc.seanet.stealth.flow;

import nnnmc.seanet.stealth.config.StealthConfigObject;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.IpAddress;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.intf.InterfaceService;


import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class StealthFlowRuleServiceImplTest {

    @Mock(type = MockType.NICE)
    FlowRuleService flowRuleService;
    @Mock(type = MockType.NICE)
    MastershipService mastershipService;
    @Mock(type = MockType.NICE)
    InterfaceService interfaceService;
    @Mock(type = MockType.NICE)
    DeviceService deviceService;

    int probNumerator = 200;
    int probDenominator = 255;
    int nextNodeNum = 100;
    DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
    int priority = 4000;


    @Before
    public void setUp() {



        EasyMock.verify();
        EasyMock.replay(flowRuleService);

    }


    @Test
    public void test_applyEntryTable20(){
        int probNumerator = 200;
        int probDenominator = 255;
        int nextNodeNum = 100;
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        ApplicationId appId = new DefaultApplicationId(1, "stealth");
        NodeId local = new NodeId("stealth");
        StealthFlowRuleServiceImpl stealthFlowRuleService = new StealthFlowRuleServiceImpl(
                flowRuleService,
                appId,
                local,
                mastershipService,
                interfaceService,
                deviceService
        );
        StealthConfigObject stealthConfigObject = new StealthConfigObject(
                "59acc53a05802a08ff27bad92f830efc0aaca5ca",
                10, 10, 10
        );
        stealthFlowRuleService.applyEntryTable20(deviceId,stealthConfigObject);

    }


    @Test
    public void test_applyEntryTable25(){
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        ApplicationId appId = new DefaultApplicationId(1, "stealth");
        NodeId local = new NodeId("stealth");
        StealthFlowRuleServiceImpl stealthFlowRuleService = new StealthFlowRuleServiceImpl(
                flowRuleService,
                appId,
                local,
                mastershipService,
                interfaceService,
                deviceService
        );
        StealthConfigObject stealthConfigObject = new StealthConfigObject(
                "59acc53a05802a08ff27bad92f830efc0aaca5ca",
                10, 10, 10
        );
        stealthFlowRuleService.applyEntryTable25(deviceId,stealthConfigObject);

    }

    @Test
    public void test_applyEntryTable30(){
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        ApplicationId appId = new DefaultApplicationId(1, "stealth");
        NodeId local = new NodeId("stealth");
        StealthFlowRuleServiceImpl stealthFlowRuleService = new StealthFlowRuleServiceImpl(
                flowRuleService,
                appId,
                local,
                mastershipService,
                interfaceService,
                deviceService
        );
        StealthConfigObject stealthConfigObject = new StealthConfigObject(
                "59acc53a05802a08ff27bad92f830efc0aaca5ca",
                10, 10, 10
        );
        stealthFlowRuleService.applyEntryTable30(deviceId,stealthConfigObject);
    }

    @Test
    public void test_configUpdate(){
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        ApplicationId appId = new DefaultApplicationId(1, "stealth");
        NodeId local = new NodeId("stealth");
        StealthFlowRuleServiceImpl stealthFlowRuleService = new StealthFlowRuleServiceImpl(
                flowRuleService,
                appId,
                local,
                mastershipService,
                interfaceService,
                deviceService
        );
        StealthConfigObject stealthConfigObject = new StealthConfigObject(
                "59acc53a05802a08ff27bad92f830efc0aaca5ca",
                10, 10, 10
        );
        stealthFlowRuleService.configUpdate(stealthConfigObject,true);
    }

    @Test
    public void test_nextNodeSetUpdate(){
        DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
        ApplicationId appId = new DefaultApplicationId(1, "stealth");
        NodeId local = new NodeId("stealth");
        StealthFlowRuleServiceImpl stealthFlowRuleService = new StealthFlowRuleServiceImpl(
                flowRuleService,
                appId,
                local,
                mastershipService,
                interfaceService,
                deviceService
        );
        StealthConfigObject stealthConfigObject = new StealthConfigObject(
                "59acc53a05802a08ff27bad92f830efc0aaca5ca",
                10, 10, 10
        );
        stealthFlowRuleService.nextNodeSetUpdate(stealthConfigObject);
    }





}
