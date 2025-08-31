package nnnmc.seanet.multicast.service.impl;

import nnnmc.seanet.multicast.bean.*;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.constant.SelectNodeStrategy;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.processor.MulticastCtlMsgProcessor;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.task.CtlMsgTaskFactory;
import nnnmc.seanet.multicast.task.consumer.ReselectNodeConsumer;
import nnnmc.seanet.multicast.tool.TestHelper;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.lang3.tuple.Pair;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.task.TaskExecuteService;

import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class MulticastServiceImplTest {
    // @TestSubject
    MulticastServiceImpl multicastService = MulticastServiceImpl.getInstance();

    @Mock(type = MockType.NICE)
    private DeviceService deviceService;

    @Mock(type = MockType.NICE)
    private InterfaceService interfaceService;

    @Mock(type = MockType.NICE)
    private PacketService packetService;

    @Mock(type = MockType.NICE)
    private IDatabase database;

    @Mock(type = MockType.NICE)
    private SeaepService seaepService;

    @Mock(type = MockType.NICE)
    private TaskExecuteService taskExecuteService;

    @Mock(type = MockType.NICE)
    private ApplicationAlarmService applicationAlarmService;

    @Mock(type = MockType.NICE)
    private FlowRuleService flowRuleService;

    @Mock(type = MockType.NICE)
    FlowTableIndexService flowTableIndexService;

    @Mock(type = MockType.NICE)
    PortStatisticsService portStatisticsService;

    private MulticastCacheDaoImpl multicastDao;
    private TestHelper testHelper = new TestHelper();

    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address littleNodeIp2 = Ip6Address.valueOf("240e:e9:b804:4::11:21");
    Ip6Address littleNodeIp3 = Ip6Address.valueOf("240e:e9:b804:4::11:22");
    Ip6Address littleNodeIp4 = Ip6Address.valueOf("240e:e9:b804:4::11:23");
    Ip6Address littleNodeIp5 = Ip6Address.valueOf("240e:e9:b804:4::11:24");
    Ip6Address littleNodeIp6 = Ip6Address.valueOf("240e:e9:b804:4::11:25");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
    DeviceId littleNodeDevice2 = DeviceId.deviceId("pof:0000000000000021");
    DeviceId littleNodeDevice3 = DeviceId.deviceId("pof:0000000000000022");
    DeviceId littleNodeDevice4 = DeviceId.deviceId("pof:0000000000000023");
    DeviceId littleNodeDevice5 = DeviceId.deviceId("pof:0000000000000024");
    DeviceId littleNodeDevice6 = DeviceId.deviceId("pof:0000000000000025");
    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");
    SeaId littleNodeSeaId = AppConfig.getLittleProviderSeaId();
    byte[] url = {1, 2, 3, 4, 5, 6, 7, 8, 9};


    @Before
    public void setUp() {
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.COST_PERFORMANCE.ordinal());
        AppConfig.parseSourcePeIp(sourceDevice.toString());
        AppConfig.setCheckSeqNum(true);

        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.addLittleNode(littleNodeIp, littleNodeDevice);
        testHelper.addSourceNode(sourceIp, sourceDevice);

        // MulticastCacheDaoImpl.init(database, taskExecuteService);
        multicastDao = MulticastCacheDaoImpl.getInstance();
        MulticastServiceImpl.init(deviceService, interfaceService, packetService, flowRuleService, flowTableIndexService,
                multicastDao, seaepService, taskExecuteService, applicationAlarmService, portStatisticsService);
        multicastService = MulticastServiceImpl.getInstance();

        for (MulticastCtlMsgProcessor processor : MulticastCtlMsgProcessorFactory.getAllProcessor()) {
            processor.setMulticastService(MulticastServiceImpl.getInstance());
        }

        testHelper.initDeviceLoad(AppConfig.LoadLevel.DIRECT);
    }

    @Test
    public void test_selectnode() {

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(edgeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.IDLE)
                .addDownStream(MulticastDownStream.valueOf(MulticastNode.valueOf(AppConfig.getCltManagerPort())));
        seaIdInfo.setSourcePeIp(sourceIp);
        {
            testHelper.initSeaIdInfo(seaIdInfo);
            testHelper.initSeaIdInfo(null);
            testHelper.addSeaIdIp(seaId, sourceIp);
            testHelper.addSeaIdIp(seaId, littleNodeIp);
            testHelper.addSeaIdIp(seaId, littleNodeIp3);
            testHelper.addSeaIdIp(seaId, littleNodeIp5);
            testHelper.addLittleNode(littleNodeIp2, littleNodeDevice2);
            testHelper.addLittleNode(littleNodeIp3, littleNodeDevice3);
            testHelper.addLittleNode(littleNodeIp4, littleNodeDevice4);
            testHelper.addLittleNode(littleNodeIp5, littleNodeDevice5);
            testHelper.addLittleNode(littleNodeIp6, littleNodeDevice6);
            testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
            testHelper.initDeviceLoad(littleNodeDevice2, AppConfig.LoadLevel.DIRECT);
            testHelper.initDeviceLoad(littleNodeDevice3, AppConfig.LoadLevel.INDIRECT);
            testHelper.initDeviceLoad(littleNodeDevice4, AppConfig.LoadLevel.INDIRECT);
            testHelper.initDeviceLoad(littleNodeDevice5, AppConfig.LoadLevel.REJECT);
            testHelper.initDeviceLoad(littleNodeDevice6, AppConfig.LoadLevel.INDIRECT);

            EasyMock.expect(deviceService.getDevice(EasyMock.anyObject())).andAnswer(() -> {
                DeviceId deviceId = EasyMock.getCurrentArgument(0);
                return testHelper.getDevice(deviceId);
            }).anyTimes();
            EasyMock.expect(seaepService.getIpsFromCache(edgeDevice, littleNodeSeaId)).andReturn(testHelper.getLittleNodeIps()).anyTimes();
            EasyMock.expect(seaepService.getIpsFromCache(edgeDevice, seaId)).andReturn(testHelper.getAllIps(seaId)).anyTimes();

            EasyMock.expect(interfaceService.getInterfacesByIp(EasyMock.anyObject())).andAnswer(() -> {
                Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
                return testHelper.getInterfaces(ipOrDeviceId);
            }).anyTimes();
            EasyMock.expect(interfaceService.getInterfacesByDeviceId(EasyMock.anyObject())).andAnswer(() -> {
                Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
                return testHelper.getInterfaces(ipOrDeviceId);
            }).anyTimes();
            EasyMock.expect(database.query(EasyMock.anyString(), EasyMock.anyObject())).andReturn(null);

            EasyMock.verify();
            EasyMock.replay(deviceService, seaepService, interfaceService, packetService, database);
        }

        //strategy 1,direct
        {
            AppConfig.parseSelectNodeStrategies("1:1");
            ReselectNodeConsumer consumer = CtlMsgTaskFactory.getReselectNodeConsumer(SelectNodeStrategy.getSelectNodeStrategy(1));
            Pair<DeviceNodeInfo, DeviceNodeInfo> selectedPE = multicastService.selectNode(seaIdInfo, consumer);

            assertNotNull(selectedPE);
            assertEquals(selectedPE.getLeft().getIp6Address(), littleNodeIp);
            assertEquals(selectedPE.getRight().getIp6Address(), littleNodeIp);
            assertEquals(consumer.getMsgType(), MulticastCtlMsgType.JOIN_DIRECT);
            TestHelper.clearConsumer();
        }
        //strategy 2,indirect
        {
            AppConfig.parseSelectNodeStrategies("2:1");
            ReselectNodeConsumer consumer = CtlMsgTaskFactory.getReselectNodeConsumer(SelectNodeStrategy.getSelectNodeStrategy(2));
            Pair<DeviceNodeInfo, DeviceNodeInfo> selectedPE = multicastService.selectNode(seaIdInfo, consumer);
            assertNotNull(selectedPE);
            assertTrue(selectedPE.getLeft().getIp6Address().equals(littleNodeIp2) || selectedPE.getLeft().getIp6Address().equals(littleNodeIp4)
                    || selectedPE.getLeft().getIp6Address().equals(littleNodeIp6));
            assertTrue(selectedPE.getRight().getIp6Address().equals(littleNodeIp) || selectedPE.getRight().getIp6Address().equals(littleNodeIp3));
            assertEquals(consumer.getMsgType(), MulticastCtlMsgType.JOIN_INDIRECT);
            TestHelper.clearConsumer();
        }
        //strategy 3,indirect source
        {
            AppConfig.parseSelectNodeStrategies("3:1");
            ReselectNodeConsumer consumer = CtlMsgTaskFactory.getReselectNodeConsumer(SelectNodeStrategy.getSelectNodeStrategy(3));
            Pair<DeviceNodeInfo, DeviceNodeInfo> selectedPE = multicastService.selectNode(seaIdInfo, consumer);
            assertNotNull(selectedPE);
            assertTrue(selectedPE.getLeft().getIp6Address().equals(littleNodeIp2)
                    || selectedPE.getLeft().getIp6Address().equals(littleNodeIp4)
                    || selectedPE.getLeft().getIp6Address().equals(littleNodeIp6));
            assertEquals(selectedPE.getRight().getIp6Address(), sourceIp);
            assertEquals(consumer.getMsgType(), MulticastCtlMsgType.JOIN_INDIRECT);
            TestHelper.clearConsumer();
        }
        // strategy 4,source
        {
            AppConfig.parseSelectNodeStrategies("4:1");
            ReselectNodeConsumer consumer = CtlMsgTaskFactory.getReselectNodeConsumer(SelectNodeStrategy.getSelectNodeStrategy(4));
            Pair<DeviceNodeInfo, DeviceNodeInfo> selectedPE = multicastService.selectNode(seaIdInfo, consumer);
            assertNotNull(selectedPE);
            assertEquals(selectedPE.getLeft().getIp6Address(), sourceIp);
            assertEquals(selectedPE.getRight().getIp6Address(), sourceIp);
            assertEquals(consumer.getMsgType(), MulticastCtlMsgType.JOIN_DIRECT);

            TestHelper.clearConsumer();
        }
    }

    @Test
    public void test_selectNodeByLoadlevel(){
        testHelper.initSeaIdInfo(null);
        testHelper.addSeaIdIp(seaId, sourceIp);
        testHelper.addSeaIdIp(seaId, littleNodeIp);
        testHelper.addSeaIdIp(seaId, littleNodeIp3);
        testHelper.addSeaIdIp(seaId, littleNodeIp5);
        testHelper.addLittleNode(littleNodeIp2, littleNodeDevice2);
        testHelper.addLittleNode(littleNodeIp3, littleNodeDevice3);
        testHelper.addLittleNode(littleNodeIp4, littleNodeDevice4);
        testHelper.addLittleNode(littleNodeIp5, littleNodeDevice5);
        testHelper.addLittleNode(littleNodeIp6, littleNodeDevice6);
        testHelper.initDeviceLoad(littleNodeDevice,AppConfig.LoadLevel.DIRECT);
        testHelper.initDeviceLoad(littleNodeDevice2,AppConfig.LoadLevel.DIRECT);
        testHelper.initDeviceLoad(littleNodeDevice3,AppConfig.LoadLevel.INDIRECT);
        testHelper.initDeviceLoad(littleNodeDevice4,AppConfig.LoadLevel.INDIRECT);
        testHelper.initDeviceLoad(littleNodeDevice5,AppConfig.LoadLevel.REJECT);
        testHelper.initDeviceLoad(littleNodeDevice6,AppConfig.LoadLevel.INDIRECT);

        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject())).andAnswer(() -> {
            DeviceId deviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getDevice(deviceId);
        }).anyTimes();
        EasyMock.expect(seaepService.getIpsFromCache(edgeDevice, littleNodeSeaId)).andReturn(testHelper.getLittleNodeIps()).anyTimes();
        EasyMock.expect(seaepService.getIpsFromCache(edgeDevice, seaId)).andReturn(testHelper.getAllIps(seaId)).anyTimes();

        EasyMock.expect(interfaceService.getInterfacesByIp(EasyMock.anyObject())).andAnswer(() -> {
            Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getInterfaces(ipOrDeviceId);
        }).anyTimes();
        EasyMock.expect(interfaceService.getInterfacesByDeviceId(EasyMock.anyObject())).andAnswer(() -> {
            Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getInterfaces(ipOrDeviceId);
        }).anyTimes();
        EasyMock.expect(database.query(EasyMock.anyString(), EasyMock.anyObject())).andReturn(null);

        EasyMock.verify();
        EasyMock.replay(deviceService, seaepService, interfaceService, packetService, database);

        /**
         * 根据运营商、seaId和负载类型选择负载最轻的节点
         * 不支持查找没有流且没有小节点的大节点
         * 有流，小节点：Direct-返回剩余带宽<50%的最轻小节点，Indirect—返回剩余带宽<70%的最轻小节点
         * 有流，非小节点：Direct-不用对比带宽，Indirect—不支持
         * 无流，小节点：Direct-不支持，Indirect—返回剩余带宽<70%的最轻小节点
         * 无流，非小节点：Direct-不支持，Indirect—不支持
         **/

        // //direct,stream,little
        // Optional<DeviceNodeInfo> result = multicastService.selectNodeByLoadlevel(edgeDevice, AppConfig.LoadLevel.DIRECT, Device.ISPType.CHINA_TELECOM, seaId, true, true, Collections.emptySet());
        // assertTrue(result.isPresent());
        // assertTrue(result.get().getDeviceId().equals(littleNodeDevice));
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.DIRECT,Device.ISPType.CHINA_TELECOM,seaId,true,true, Set.of(littleNodeDevice));
        // assertTrue(result.isEmpty());
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.DIRECT,Device.ISPType.CHINA_TELECOM,seaId,true,true, Set.of(littleNodeDevice2));
        // assertTrue(result.isPresent());
        // assertTrue(result.get().getDeviceId().equals(littleNodeDevice));
        //
        // //direct,stream,no little
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.DIRECT,Device.ISPType.CHINA_TELECOM,seaId,true,false, Collections.emptySet());
        // assertTrue(result.isPresent());
        // assertTrue(result.get().getDeviceId().equals(sourceDevice));
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.DIRECT,Device.ISPType.CHINA_TELECOM,seaId,true,false, Set.of(littleNodeDevice));
        // assertTrue(result.isPresent());
        //
        // //direct,no stream,little
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.DIRECT,Device.ISPType.CHINA_TELECOM,seaId,false,true, Collections.emptySet());
        // assertTrue(result.isEmpty());
        //
        // //direct,no stream,no little
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.DIRECT,Device.ISPType.CHINA_TELECOM,seaId,false,false, Collections.emptySet());
        // assertTrue(result.isEmpty());
        //
        // //indirect,stream,little
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.INDIRECT,Device.ISPType.CHINA_TELECOM,seaId,true,true, Collections.emptySet());
        // assertTrue(result.isPresent());
        // assertTrue(result.get().getDeviceId().equals(littleNodeDevice)||result.get().getDeviceId().equals(littleNodeDevice3));
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.INDIRECT,Device.ISPType.CHINA_TELECOM,seaId,true,true, Set.of(littleNodeDevice,littleNodeDevice3));
        // assertTrue(result.isEmpty());
        //
        // //indirect,stream,no little
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.INDIRECT,Device.ISPType.CHINA_TELECOM,seaId,true,false, Collections.emptySet());
        // assertTrue(result.isEmpty());
        //
        // //indirect,no stream,little
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.INDIRECT,Device.ISPType.CHINA_TELECOM,seaId,false,true, Collections.emptySet());
        // assertTrue(result.isPresent());
        // assertTrue(result.get().getDeviceId().equals(littleNodeDevice2)||result.get().getDeviceId().equals(littleNodeDevice4)||result.get().getDeviceId().equals(littleNodeDevice6));
        //
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.INDIRECT,Device.ISPType.CHINA_TELECOM,seaId,false,true, Set.of(littleNodeDevice6));
        // assertTrue(result.isPresent());
        // assertTrue(result.get().getDeviceId().equals(littleNodeDevice2)||result.get().getDeviceId().equals(littleNodeDevice4));
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.INDIRECT,Device.ISPType.CHINA_TELECOM,seaId,false,true, Set.of(littleNodeDevice4,littleNodeDevice6));
        // assertTrue(result.isPresent());
        // assertTrue(result.get().getDeviceId().equals(littleNodeDevice2));
        //
        // //indirect,no stream,no little
        // result = multicastService.selectNodeByLoadlevel(edgeDevice,AppConfig.LoadLevel.INDIRECT,Device.ISPType.CHINA_TELECOM,seaId,false,false, Collections.emptySet());
        // assertTrue(result.isEmpty());
    }

    @Test
    public void test_ctlMsgSEQ(){
        //初始值
        int compareValue = 0;
        MsgUtil.resetSeq();
        int seqNum = MsgUtil.getLastSeq();
        assertEquals(seqNum, compareValue);
        compareValue++;

        int maxSEQ = CommonUtil.getMaxUnsignedValueForBytes(3);
        assertEquals(16777215, maxSEQ);

        maxSEQ = CommonUtil.getMaxUnsignedValueForBytes(CustomInfoType.SEQ.getDataLen());
        assertEquals(65535, maxSEQ);

        //增加
        for(;compareValue<=maxSEQ;compareValue++) {
            seqNum = MsgUtil.getNewSeq();
            assertEquals(seqNum, compareValue);

            byte[] seqNumByte = CommonUtil.unsignedShortToBytes(seqNum);
            assertEquals(seqNum, CommonUtil.toUnsignedShort(seqNumByte));
        }

        //回环
        compareValue = 1;
        seqNum = MsgUtil.getNewSeq();
        assertEquals(seqNum, compareValue);
        AppConfig.setCheckSeqNum(false);

    }
}