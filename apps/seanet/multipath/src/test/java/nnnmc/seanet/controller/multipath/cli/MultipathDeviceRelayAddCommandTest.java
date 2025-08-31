package nnnmc.seanet.controller.multipath.cli;


import nnnmc.seanet.controller.multipath.cache.MultipathCacheService;
import nnnmc.seanet.controller.multipath.dao.MultipathDbService;
import nnnmc.seanet.controller.multipath.seaep.SeaepService;
import nnnmc.seanet.controller.multipath.service.MultipathFlowRuleService;
import nnnmc.seanet.controller.multipath.service.MultipathNetStatsCollectingService;
import nnnmc.seanet.controller.multipath.service.MultipathRelayNodeService;
import nnnmc.seanet.controller.multipath.service.MultipathService;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.cfg.ConfigService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.task.TaskExecuteService;


import java.lang.reflect.Field;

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
public class MultipathDeviceRelayAddCommandTest {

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
    @Mock(type = MockType.NICE)
    private SeaepService seaepService;
    @Mock(type = MockType.NICE)
    private TaskExecuteService taskExecuteService;
    @Mock(type = MockType.NICE)
    MultipathNetStatsCollectingService netStatsCollectingService;


    private void initMock() {
//        EasyMock.expect(deviceService.getAvailableDevices()).andAnswer(() -> {
//            return testHelper.getDevices();
//        }).anyTimes();
//
//        EasyMock.expect(mastershipService.getMasterFor(EasyMock.anyObject())).andAnswer(() -> {
//            return nodeId;
//        }).anyTimes();

        // EasyMock.expect(cacheService.getFlowEntryCache(EasyMock.anyObject())).andAnswer(() -> {
        //     MultipathFlowBuildService buildService = new MultipathFlowBuildService(AppContextUtil.getAppId(), interfaceService);
        //     FlowRule iblock = buildService.buildMultipathIblock(device2, topoIdList);
        //     List<FlowRule> flowEntry = buildService.buildMultipathFlowRule(device2, topoIdList, topoWeight, iblock.id().value());
        //     return flowEntry;
        // }).anyTimes();

//        EasyMock.expect(applicationAlarmService.sendAlarm(EasyMock.anyObject())).andReturn(true).anyTimes();

         EasyMock.expect(multipathDbService.getRelayDeviceSeaIdInfo(EasyMock.anyObject())).andAnswer(() -> {
             return "d6fcbe8495089d7525882f7a84b12e80e1ab8c46";
         }).anyTimes();

        // EasyMock.expect(multipathDbService.getDeviceWeight(EasyMock.anyObject())).andAnswer(() -> {
        //     return topoWeight;
        // }).anyTimes();
//
//        EasyMock.expect(multipathRelayNodeService.getRelayNodeIpList(EasyMock.anyObject(), EasyMock.anyObject())).andAnswer(() -> {
//            return relayNodeIpList;
//        }).anyTimes();

        multipathFlowRuleService.applyFlowRuleForDevice(EasyMock.anyObject(), EasyMock.anyObject());

        flowRuleService.removeFlowRules(EasyMock.anyObject());
        cacheService.clearFlowEntryCache(EasyMock.anyObject());
        flowRuleService.applyFlowRules(EasyMock.anyObject());

        EasyMock.verify();
        EasyMock.replay(deviceService, mastershipService, cacheService, interfaceService, flowRuleService,
                applicationAlarmService, multipathDbService, multipathRelayNodeService, configService);
    }


    @Test
    public void test_addCommand(){
        initMock();
        MultipathService.init(
                multipathDbService,
                multipathFlowRuleService,
                seaepService,
                taskExecuteService,
                interfaceService,
                netStatsCollectingService
        );
        MultipathDeviceRelayAddCommand multipathDeviceRelayAddCommand = new MultipathDeviceRelayAddCommand();
        try {
            Class<?> commandClass = MultipathDeviceRelayAddCommand.class;
            Field field = commandClass.getDeclaredField("deviceId");
            field.setAccessible(true);
            field.set(multipathDeviceRelayAddCommand, "pof:0000000000000001");

            Field seaIdField = commandClass.getDeclaredField("SEAID");
            seaIdField.setAccessible(true);
            seaIdField.set(multipathDeviceRelayAddCommand, "d6fcbe8495089d7525882f7a84b12e80e1ab8c46");
        }catch (Exception e){
            System.out.println("set field fail:"+e);
        }

        try {
            multipathDeviceRelayAddCommand.doExecute();
        }catch (Exception e){
            System.out.println("doExecute fail:"+e);
            Assert.fail();
        }

    }
}
