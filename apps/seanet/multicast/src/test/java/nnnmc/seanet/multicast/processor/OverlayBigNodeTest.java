package nnnmc.seanet.multicast.processor;

import com.fasterxml.jackson.databind.ObjectMapper;
import nnnmc.seanet.multicast.OsgiPropertyConstants;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.dao.impl.MulticastCacheDaoImpl;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.tool.TestHelper;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.easymock.TestSubject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.Ip6Address;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.db.IDatabase;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.statistic.PortStatisticsService;
import org.onosproject.task.TaskExecuteService;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(EasyMockRunner.class)
public class OverlayBigNodeTest {
    Ip6Address bigNode1 = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address bigNode2 = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:4");

    DeviceId node1Device = DeviceId.deviceId("pof:0000000000000001");
    DeviceId node2Device = DeviceId.deviceId("pof:0000000000000002");
    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000004");

    SeaId seaId = SeaId.valueOf("123409d02a2b58fc29243b865c661c42ea7dae8e");
    SeaId littleNodeSeaId = AppConfig.getLittleProviderSeaId();
    byte[] url = {1, 2, 3, 4, 5, 6, 7, 8, 9};
    byte defaultIsp = (byte) Device.ISPType.CHINA_TELECOM.ordinal();

    @TestSubject
    MulticastCtlMsgProcessor processor = new RequestMsgProcessor();

    @Mock(type = MockType.NICE)
    private DeviceService deviceService;

    @Mock(type = MockType.NICE)
    private InterfaceService interfaceService;

    @Mock(type = MockType.NICE)
    private PacketService packetService;

    @Mock(type = MockType.NICE)
    private IDatabase database;

    // @Mock(type = MockType.NICE)
    // private MulticastFlowEntry multicastFlowEntry;

    @Mock(type = MockType.NICE)
    private SeaepService seaepService;

    @Mock(type = MockType.NICE)
    private TaskExecuteService taskExecuteService;

    @Mock(type = MockType.STRICT)
    private ApplicationAlarmService applicationAlarmService;

    @Mock(type = MockType.NICE)
    private FlowRuleService flowRuleService;

    @Mock(type = MockType.NICE)
    FlowTableIndexService flowTableIndexService;

    @Mock(type = MockType.NICE)
    PortStatisticsService portStatisticsService;

    // @Mock(MockType.NICE)
    private MulticastService multicastService;// = MulticastServiceImpl.getInstance();

    private MulticastCacheDaoImpl multicastDao;
    private TestHelper testHelper = new TestHelper();

    Map<Ip6Address, DeviceId> deviceIdMap = new HashMap<>();
    ObjectMapper mapper = new ObjectMapper();

    @Before
    public void setUp() {
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.BASE_ROUTING.ordinal());
        AppConfig.parseSourcePeIp(sourceDevice.toString());
        AppConfig.setCheckSeqNum(false);

        testHelper.addEdgeNode(bigNode1, node1Device);
        testHelper.addEdgeNode(bigNode2, node2Device);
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
        TestHelper.clearConsumer();
    }

    @After
    public void finalized() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        testHelper.clearSeaIdIp(AppConfig.getLittleProviderSeaId());
    }


    @Test
    public void test_edge_process_request_when_state_null() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);

        initMock();

        System.out.println("====================边缘处理request==========================");

        MulticastNode downStream = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext joinCtx = getJoinCtx(MulticastCtlMsgType.REQUEST, downStream, bigNode1, bigNode1);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(node1Device, seaId);

        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.Querying, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream).getDownStreamState());

        //解析应答后继续处理request
        multicastService.updateMulticastState(node1Device, seaId, MulticastState.Queried, MulticastState.Querying);
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(node1Device, seaId);

        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(MulticastNode.valueOf(sourceIp), seaIdInfo.getUpStreamNode());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream).getDownStreamState());

        System.out.println("====================大节点2处理join 转发到源PE==========================");

        downStream = MulticastNode.valueOf(bigNode1);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream, bigNode2, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(node2Device, seaId);

        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(MulticastNode.valueOf(sourceIp), seaIdInfo.getUpStreamNode());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream).getDownStreamState());

        System.out.println("====================大节点2 在send-join时处理join 添加下游==========================");
        downStream = MulticastNode.valueOf(littleNodeIp);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream, bigNode2, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(node2Device, seaId);

        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(MulticastNode.valueOf(sourceIp), seaIdInfo.getUpStreamNode());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        downStream = MulticastNode.valueOf(bigNode1);
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream).getDownStreamState());

        System.out.println("====================源PE处理join 回graft-ok==========================");

        downStream = MulticastNode.valueOf(bigNode2);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream, sourceIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);

        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.IDLE, seaIdInfo.getMulticastState());
        assertEquals(seaIdInfo.getUpStreamNode(), MulticastNode.valueOf(AppConfig.getSourcePort()));
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, seaIdInfo.getDownStream(downStream).getDownStreamState());

        System.out.println("====================大节点2处理graft-ok 转发到node1==========================");

        downStream = MulticastNode.valueOf(bigNode1);
        MsgContext graftCtx = processGraftOkMsg(sourceIp, bigNode2, bigNode2);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(graftCtx.getMsg().getMsgType()).get();
        processor.process(graftCtx);

        seaIdInfo = multicastService.querySeaIdInfo(node2Device, seaId);

        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(MulticastNode.valueOf(sourceIp), seaIdInfo.getUpStreamNode());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, seaIdInfo.getDownStream(downStream).getDownStreamState());

        System.out.println("====================边缘处理graft-ok 修改上游ip==========================");

        downStream = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        graftCtx = processGraftOkMsg(bigNode2, bigNode1, bigNode1);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(graftCtx.getMsg().getMsgType()).get();

        processor.process(graftCtx);

        seaIdInfo = multicastService.querySeaIdInfo(node1Device, seaId);

        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        // 修改上游ip为node2
        assertEquals(MulticastNode.valueOf(bigNode2), seaIdInfo.getUpStreamNode());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.SUCCESSFUL, seaIdInfo.getDownStream(downStream).getDownStreamState());

        System.out.println("====================边缘处理剪枝==========================");

        processPruneMsg(downStream, bigNode1, bigNode1);
        seaIdInfo = multicastService.querySeaIdInfo(node1Device, seaId);

        assertNull(seaIdInfo);

        System.out.println("====================大节点2处理剪枝==========================");
        downStream = MulticastNode.valueOf(bigNode1);
        MsgContext context = processPruneMsg(downStream, bigNode2, bigNode2);
        seaIdInfo = multicastService.querySeaIdInfo(node2Device, seaId);

        assertNotNull(seaIdInfo);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());

        System.out.println("====================大节点2 在Success时处理join 添加下游==========================");

        downStream = MulticastNode.valueOf(bigNode1);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream, bigNode2, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(node2Device, seaId);

        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(MulticastNode.valueOf(sourceIp), seaIdInfo.getUpStreamNode());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, seaIdInfo.getDownStream(downStream).getDownStreamState());


        AppConfig.setScmpResendInterval(0);
        TaskKey taskKey = TaskKey.valueOf(MulticastCtlMsgType.PRUNE, node2Device, seaId,
                MulticastNode.valueOf(sourceIp), MsgUtil.getLastSeq());
        TestHelper.assertConsumer(taskKey, 0);


        System.out.println("====================源PE处理剪枝==========================");
        downStream = MulticastNode.valueOf(bigNode2);
        processPruneMsg(downStream, sourceIp, sourceIp);
        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);

        assertNull(seaIdInfo);

        testHelper.initSeaIdInfo(null);
        AppConfig.setScmpResendInterval(OsgiPropertyConstants.SCMP_RESEND_INTERVAL_DEFAULT);
    }

    private void initMock() {
        EasyMock.expect(deviceService.getDevice(EasyMock.anyObject())).andAnswer(() -> {
            DeviceId deviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getDevice(deviceId);
        }).anyTimes();
        EasyMock.expect(seaepService.getIpsFromCache(EasyMock.anyObject(), EasyMock.anyObject())).andAnswer(() -> {
            SeaId seaId = EasyMock.getCurrentArgument(1);
            return testHelper.getAllIps(seaId);
        }).anyTimes();

        EasyMock.expect(interfaceService.getInterfacesByIp(EasyMock.anyObject())).andAnswer(() -> {
            Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getInterfaces(ipOrDeviceId);
        }).anyTimes();
        EasyMock.expect(interfaceService.getInterfacesByDeviceId(EasyMock.anyObject())).andAnswer(() -> {
            Object ipOrDeviceId = EasyMock.getCurrentArgument(0);
            return testHelper.getInterfaces(ipOrDeviceId);
        }).anyTimes();
        EasyMock.expect(database.query(EasyMock.anyString(), EasyMock.anyObject())).andReturn(null);

        EasyMock.expect(applicationAlarmService.sendAlarm(EasyMock.anyObject())).andReturn(true).anyTimes();

        packetService.emit(EasyMock.anyObject());
        EasyMock.expectLastCall().andAnswer(() -> {
            OutboundPacket pkt = EasyMock.getCurrentArgument(0);
            ByteBuffer data = pkt.data();
            Ethernet eth = Ethernet.deserializer().deserialize(data.array(), 0, data.array().length);
            IPacket ip = eth.getPayload();
            IPacket idp = ip.getPayload();
            byte[] idpData = idp.serialize();
            MulticastCtlMsg msg = MulticastCtlMsg.deserializer().deserialize(idpData, 0, idpData.length);
            System.out.println("msg = " + msg.getMsgType().getMsgFlag());
            if (msg.getMsgType().isGraft()) {
                TestHelper.checkGraft(msg);
            }else if (msg.getMsgType().isJoin()) {
                TestHelper.checkJoin(msg);
            }
            return null;
        }).anyTimes();

        EasyMock.verify();
        EasyMock.replay(deviceService, seaepService, interfaceService, packetService, database, flowTableIndexService, applicationAlarmService);
    }

    private MsgContext processRequestMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.REQUEST, seaId, srcIp, dstIp, dstIp)
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.ISP, (byte) 1)
                .addCustomInfo(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets());


        MulticastNode receiveFrom = MulticastNode.valueOf(AppConfig.getCltManagerPort());
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext getJoinCtx(MulticastCtlMsgType joinType, MulticastNode receiveFrom, Ip6Address dstIp, Ip6Address extAddr) {
        byte joinFlag = (byte) CustomInfoType.JoinFlagType.DIRECT.ordinal();
        if (Objects.equals(joinType, MulticastCtlMsgType.JOIN_INDIRECT)) {
            joinFlag = (byte) CustomInfoType.JoinFlagType.INDIRECT.ordinal();
        }
        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(joinType, seaId, receiveFrom.getIpValue(), dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.URL, url))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.ISP, defaultIsp));

        if (Objects.equals(joinType, MulticastCtlMsgType.REQUEST)) {
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets()));
        } else {
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.DIRECT_FLAG, joinFlag));
        }
        return MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);
    }

    private MsgContext processAckMsg(MulticastCtlMsgType ackType, MulticastNode receiveFrom, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(ackType, seaId, receiveFrom.getIpValue(), dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));


        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftOkMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, dstIp.toOctets()));

        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftIndirectMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_INDIRECT, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.INDIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, dstIp.toOctets()));


        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftFailedMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG,
                        (byte) CustomInfoType.GraftFlagType.FAILED.ordinal()));


        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processPruneMsg(MulticastNode receiveFrom, Ip6Address dstIp, Ip6Address extAddr) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.PRUNE, seaId, receiveFrom.getIpValue(), dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));


        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }
}
