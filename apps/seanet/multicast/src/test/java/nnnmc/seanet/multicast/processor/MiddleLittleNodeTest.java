package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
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
import nnnmc.seanet.multicast.task.MulticastCtlTaskEle;
import nnnmc.seanet.multicast.task.TaskKey;
import nnnmc.seanet.multicast.tool.TestHelper;
import nnnmc.seanet.multicast.utils.CommonUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.easymock.TestSubject;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.contrib.java.lang.system.SystemOutRule;
import org.junit.runner.RunWith;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv6;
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
import java.util.*;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class MiddleLittleNodeTest {
    Ip6Address edgeIp = Ip6Address.valueOf("240e:e9:b804:4::11:1");
    Ip6Address littleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:2");
    Ip6Address sourceIp = Ip6Address.valueOf("240e:e9:b804:4::11:3");
    Ip6Address middleNodeIp = Ip6Address.valueOf("240e:e9:b804:4::11:4");

    DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    DeviceId littleNodeDevice = DeviceId.deviceId("pof:0000000000000002");
    DeviceId sourceDevice = DeviceId.deviceId("pof:0000000000000003");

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

    @Mock(type = MockType.NICE)
    private ApplicationAlarmService applicationAlarmService;

    @Mock(type = MockType.NICE)
    private FlowRuleService flowRuleService;

    @Mock(type = MockType.NICE)
    FlowTableIndexService flowTableIndexService;

    @Mock(type = MockType.NICE)
    PortStatisticsService portStatisticsService;

    @Rule
    public final SystemOutRule log = new SystemOutRule().enableLog();

    // @Mock(MockType.NICE)
    private MulticastService multicastService;// = MulticastServiceImpl.getInstance();

    private MulticastCacheDaoImpl multicastDao;
    private TestHelper testHelper = new TestHelper();

    Map<Ip6Address, DeviceId> deviceIdMap = new HashMap<>();

    @Before
    public void setUp() {
        AppConfig.parseRoutingPolicy(AppConfig.RoutingPolicy.BASE_ROUTING.ordinal());
        AppConfig.parseSourcePeIp(sourceDevice.toString());

        testHelper.addEdgeNode(edgeIp, edgeDevice);
        testHelper.addLittleNode(littleNodeIp, littleNodeDevice);
        testHelper.addLittleNode(middleNodeIp, littleNodeDevice);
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
        AppConfig.setCheckSeqNum(true);
    }

    @After
    public void finalized() {
        testHelper.initSeaIdInfo(null);
    }

    @Test
    public void test_middle_join_when_state_null() {
        testHelper.initSeaIdInfo(null);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        System.out.println("====================嫁接join-direct Load为Direct 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        MulticastNode downStream2 = MulticastNode.valueOf(sourceIp);
        MsgContext joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();

        log.clearLog();
        processor.process(joinCtx);

        MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        System.out.println("====================嫁接join-direct Load为Indirect 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        log.clearLog();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        System.out.println("====================嫁接join-direct Load为Reject 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        log.clearLog();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        System.out.println("====================嫁接join-indirect Load为Direct 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        downStream2 = MulticastNode.valueOf(sourceIp);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        System.out.println("====================嫁接join-indirect Load为Indirect 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        System.out.println("====================嫁接join-indirect Load为Reject 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        System.out.println("====================过路join-direct Load为Direct 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));

        //检查序列号和taskkey
        Optional<CustomInfo> seqNumOpt = joinCtx.getMsg().getCustomInfo(CustomInfoType.SEQ);
        int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
        int lastSeqNum = seqNum;
        assertNotEquals(-1, seqNum);
        Map<TaskKey, MulticastCtlTaskEle> taskKeyMulticastCtlTaskEleMap = multicastService.getAllCtlMsgTask();
        assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
        TaskKey taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
        MulticastCtlTaskEle taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
        assertEquals(seqNum, taskKey.getSeqNum());
        assertEquals(seqNum, seaIdInfo.getDownStream(downStream2).getSeqNum());

        System.out.println("====================过路join-direct Load为Direct 不同seqnum 已有下游 更新下游seqnum==========================");

        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        seqNumOpt = joinCtx.getMsg().getCustomInfo(CustomInfoType.SEQ);
        seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
        taskKeyMulticastCtlTaskEleMap = multicastService.getAllCtlMsgTask();
        assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
        taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
        taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
        //task key的SEQ不变
        assertEquals(lastSeqNum, taskKey.getSeqNum());
        //下游SEQ更新
        assertEquals(seqNum, seaIdInfo.getDownStream(downStream2).getSeqNum());
        lastSeqNum = seqNum;

        System.out.println("\r\n=======================不处理 已存在下游 =======================");
        // 下游IDLE状态
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream2, seaIdInfo.getDownStream(downStream2).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream2).getDownStreamState());

        System.out.println("\r\n=======================处理剪枝 还剩一个下游=======================");

        MsgContext pruneMsg = processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        seqNumOpt = pruneMsg.getMsg().getCustomInfo(CustomInfoType.SEQ);
        seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
        assertNotEquals(-1, seqNum);
        assertNotEquals(lastSeqNum, seqNum);
        taskKeyMulticastCtlTaskEleMap = multicastService.getAllCtlMsgTask();
        assertEquals(1, taskKeyMulticastCtlTaskEleMap.size());
        taskKey = taskKeyMulticastCtlTaskEleMap.keySet().iterator().next();
        taskEle = taskKeyMulticastCtlTaskEleMap.values().iterator().next();
        assertEquals(seqNum, taskKey.getSeqNum());
        lastSeqNum = seqNum;

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        System.out.println("\r\n=======================处理 过路join-direct Load为INDIRECT  新下游 增加下游 =======================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream2, seaIdInfo.getDownStream(downStream2).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream2).getDownStreamState());
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================不处理 过路join-direct Load为Reject  新下游 REJECT=======================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        System.out.println("====================过路join-indirect Load为Direct 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================处理 过路join-indirect Load为INDIRECT  新下游 增加下游 =======================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================不处理 过路join-indirect Load为Reject  新下游 REJECT=======================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        testHelper.initSeaIdInfo(null);
        TestHelper.clearConsumer();
    }

    @Test
    public void test_middle_join_when_state_send_join() {
        MulticastNode downStream = MulticastNode.valueOf(edgeIp);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SEND_JOIN)
                .setUrl(url)
                .addDownStream(MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.IDLE));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        System.out.println("====================嫁接join-direct Load为Direct 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        MulticastNode downStream2 = MulticastNode.valueOf(sourceIp);
        MsgContext joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));

        System.out.println("\r\n=======================不处理 已存在下游 =======================");
        // 下游IDLE状态
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream2, seaIdInfo.getDownStream(downStream2).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream).getDownStreamState());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream2).getDownStreamState());

        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================处理剪枝 还剩一个下游=======================");

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertNull(seaIdInfo.getDownStream(downStream2));
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream).getDownStreamState());

        System.out.println("====================嫁接join-direct Load为Indirect 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());

        System.out.println("====================嫁接join-direct Load为Reject 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());

        System.out.println("====================嫁接join-indirect Load为Direct 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        downStream2 = MulticastNode.valueOf(sourceIp);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("====================嫁接join-indirect Load为Indirect 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        System.out.println("====================嫁接join-indirect Load为Reject 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        processPruneMsg(downStream2, littleNodeIp, littleNodeIp);

        System.out.println("====================过路join-direct Load为Direct 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================处理 过路join-indirect Load为INDIRECT  新下游 增加下游 =======================");

        // 处理 过路join-indirect loadLevel在DIRECT和INDIRECT都一样
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream2, seaIdInfo.getDownStream(downStream2).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream2).getDownStreamState());
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================不处理 过路join-direct Load为Reject  新下游 REJECT=======================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertNull(seaIdInfo.getDownStream(downStream2));


        System.out.println("====================过路join-indirect Load为Direct 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));

        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================处理 过路join-indirect Load为INDIRECT  新下游 增加下游 =======================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================不处理 过路join-indirect Load为Reject  新下游 REJECT=======================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertNull(seaIdInfo.getDownStream(downStream2));
        System.out.println("\r\n======================其他节点的prune 不处理========================");

        // prune 不处理
        processPruneMsg(MulticastNode.valueOf(littleNodeIp), middleNodeIp, middleNodeIp);
        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());


        System.out.println("\r\n=======================处理剪枝=======================");

        processPruneMsg(downStream, middleNodeIp, middleNodeIp);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        testHelper.initSeaIdInfo(null);
    }

    @Test
    public void test_middle_join_when_state_success2() {
        System.out.println("====================测试状态<SUCCESS,*>==========================");
        MulticastNode downStream = MulticastNode.valueOf(edgeIp);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SUCCESSFUL)
                .setUrl(url)
                .addDownStream(MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.SUCCESSFUL));
        seaIdInfo.setSeqNum(MsgUtil.getNewSeq());
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        System.out.println("\r\n======================graft-failed 处理，删除，发送failed========================");

        processGraftFailedMsg(sourceIp,middleNodeIp,middleNodeIp,MsgUtil.getLastSeq());
        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);
        System.out.println("\r\n=======================处理剪枝=======================");

        processPruneMsg(downStream, middleNodeIp, middleNodeIp);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        testHelper.initSeaIdInfo(null);

    }

        @Test
    public void test_middle_join_when_state_success() {
        System.out.println("====================测试状态<SUCCESS,*>==========================");
        MulticastNode downStream = MulticastNode.valueOf(edgeIp);

        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(littleNodeDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.SUCCESSFUL)
                .setUrl(url)
                .addDownStream(MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.SUCCESSFUL));
        seaIdInfo.setSeqNum(100);
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        System.out.println("====================嫁接join-direct Load为Direct 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        MulticastNode downStream2 = MulticastNode.valueOf(sourceIp);
        MsgContext joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));

        System.out.println("\r\n=======================不处理 已存在下游 =======================");
        // 下游IDLE状态
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream2, seaIdInfo.getDownStream(downStream2).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.SUCCESSFUL, seaIdInfo.getDownStream(downStream).getDownStreamState());
        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, seaIdInfo.getDownStream(downStream2).getDownStreamState());

        //无SEQ，不处理
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp, -1);
        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        //正确SEQ,但不正确下游
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================处理剪枝 还剩一个下游=======================");

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream, seaIdInfo.getDownStream(downStream).getDownStreamNode());
        assertNull(seaIdInfo.getDownStream(downStream2));
        assertEquals(MulticastState.DownStreamState.SUCCESSFUL, seaIdInfo.getDownStream(downStream).getDownStreamState());

        System.out.println("====================嫁接join-direct Load为Indirect 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());

        System.out.println("====================嫁接join-direct Load为Reject 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());

        System.out.println("====================嫁接join-indirect Load为Direct 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        downStream2 = MulticastNode.valueOf(sourceIp);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("====================嫁接join-indirect Load为Indirect 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        System.out.println("====================嫁接join-indirect Load为Reject 新下游 不处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, middleNodeIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());


        System.out.println("====================过路join-direct Load为Direct 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================处理 过路join-indirect Load为INDIRECT  新下游 增加下游 =======================");

        // 处理 过路join-indirect loadLevel在DIRECT和INDIRECT都一样
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertEquals(downStream2, seaIdInfo.getDownStream(downStream2).getDownStreamNode());
        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, seaIdInfo.getDownStream(downStream2).getDownStreamState());
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================不处理 过路join-direct Load为Reject  新下游 REJECT=======================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_DIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertNull(seaIdInfo.getDownStream(downStream2));


        System.out.println("====================过路join-indirect Load为Direct 新下游 处理==========================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.DIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================处理 过路join-indirect Load为INDIRECT  新下游 增加下游 =======================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);
        assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        assertNotNull(seaIdInfo.getDownStream(downStream2));
        processPruneMsg(MulticastNode.valueOf(sourceIp), littleNodeIp, littleNodeIp);

        System.out.println("\r\n=======================不处理 过路join-indirect Load为Reject  新下游 REJECT=======================");
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.REJECT);
        joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream2, middleNodeIp, sourceIp);
        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertNull(seaIdInfo.getDownStream(downStream2));

        Optional<CustomInfo> seqNumOpt = joinCtx.getMsg().getCustomInfo(CustomInfoType.SEQ);
        int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
        assertNotEquals(-1, seqNum);

        System.out.println("\r\n======================其他节点的prune 不处理========================");

        // prune 不处理
        processPruneMsg(MulticastNode.valueOf(littleNodeIp), middleNodeIp, middleNodeIp, seqNum);
        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());

        System.out.println("\r\n======================graft-ok 不处理========================");
        processGraftOkMsg(sourceIp,middleNodeIp,middleNodeIp);
        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());

        System.out.println("\r\n======================graft-failed 无SEQ、错误SEQ 不处理========================");
        processGraftFailedMsg(sourceIp,middleNodeIp,middleNodeIp);
        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());

        //错误SEQ
        processGraftFailedMsg(sourceIp,middleNodeIp,middleNodeIp);
        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());

        System.out.println("\r\n=======================处理剪枝=======================");

        processPruneMsg(downStream, middleNodeIp, middleNodeIp);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNull(seaIdInfo);

        testHelper.initSeaIdInfo(null);
    }


    @Test
    public void test_middle_process_timer() {
        MulticastSeaIdInfo seaIdInfo = null;
        testHelper.initSeaIdInfo(null);
        initMock();

        System.out.println("\r\n=======================处理join=======================");

        MulticastNode downStream = MulticastNode.valueOf(edgeIp);
        testHelper.initDeviceLoad(littleNodeDevice, AppConfig.LoadLevel.INDIRECT);
        MsgContext joinCtx = getJoinCtx(MulticastCtlMsgType.JOIN_INDIRECT, downStream, middleNodeIp, sourceIp);
        MulticastNode upStream = MulticastNode.valueOf(sourceIp);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(joinCtx.getMsg().getMsgType()).get();
        processor.process(joinCtx);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(upStream, seaIdInfo.getUpStreamNode());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertEquals(MulticastState.DownStreamState.IDLE, seaIdInfo.getDownStream(downStream).getDownStreamState());

        Optional<CustomInfo> seqNumOpt = joinCtx.getMsg().getCustomInfo(CustomInfoType.SEQ);
        int seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
        int lastSeqNum = -1;
        assertNotEquals(lastSeqNum, seqNum);
        lastSeqNum = seqNum;

        TestHelper.assertConsumer(seaIdInfo, MulticastCtlMsgType.JOIN_INDIRECT, upStream, 2, seqNum);

        System.out.println("\r\n=======================测试resend=======================");

        MulticastCtlMsg graftFailedMsg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, upStream.getIpValue(),
                        middleNodeIp, middleNodeIp)
                .addCustomInfo(CustomInfoType.JOIN_SRC_IP, middleNodeIp.toOctets());
        graftFailedMsg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ,CommonUtil.unsignedShortToBytes(seqNum)));
        MsgContext context = MsgContext.createContext(testHelper.getDevice(middleNodeIp), upStream, graftFailedMsg);
        multicastService.consumeWhenNotGraftOk(context);

        seqNumOpt = graftFailedMsg.getCustomInfo(CustomInfoType.SEQ);
        seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
        assertEquals(lastSeqNum, seqNum);
        TestHelper.assertConsumer(seaIdInfo, MulticastCtlMsgType.JOIN_INDIRECT, upStream, 2, seqNum);

        System.out.println("\r\n=======================处理join-ack=======================");
        processAckMsg(MulticastCtlMsgType.JOIN_ACK, upStream, middleNodeIp, middleNodeIp, seqNum);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SEND_JOIN, seaIdInfo.getMulticastState());

        System.out.println("\r\n=======================处理graft-ok=======================");
        MsgContext graftOkMsg = processGraftOkMsg(upStream.getIpValue(), middleNodeIp, middleNodeIp, seqNum);

        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertNotNull(seaIdInfo);

        assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        assertEquals(url, seaIdInfo.getUrl());
        assertEquals(upStream, seaIdInfo.getUpStreamNode());
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertEquals(2, seaIdInfo.getTreeLevel());
        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, seaIdInfo.getDownStream(downStream).getDownStreamState());
        assertEquals(seqNum, seaIdInfo.getSeqNum());

        seqNumOpt = graftOkMsg.getMsg().getCustomInfo(CustomInfoType.SEQ);
        seqNum = seqNumOpt.isEmpty()? -1: CommonUtil.toUnsignedShort(seqNumOpt.get().getValue());
        TestHelper.assertConsumer(seaIdInfo, MulticastCtlMsgType.GRAFT_OK, downStream, 2, seqNum);

        System.out.println("\r\n======================graft-ack 无SEQ或错误，不处理========================");
        //graft-ack，错误SEQ
        processAckMsg(MulticastCtlMsgType.GRAFT_ACK, downStream, middleNodeIp, middleNodeIp, 1110);
        //graft-ack，无SEQ
        processAckMsg(MulticastCtlMsgType.GRAFT_ACK, downStream, middleNodeIp, middleNodeIp);
        assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, seaIdInfo.getDownStream(downStream).getDownStreamState());

        System.out.println("\r\n======================graft-ack 正确，切换下游状态========================");
        processAckMsg(MulticastCtlMsgType.GRAFT_ACK, downStream, middleNodeIp, middleNodeIp, seqNum);
        assertEquals(MulticastState.DownStreamState.SUCCESSFUL, seaIdInfo.getDownStream(downStream).getDownStreamState());

        System.out.println("\r\n======================successful下 graft-ok SEQ与最后SEQ不一致，不处理========================");
        processGraftOkMsg(sourceIp,middleNodeIp,middleNodeIp, 1111);
        seaIdInfo = multicastService.querySeaIdInfo(littleNodeDevice, seaId);
        assertEquals(1, seaIdInfo.getDownStreamInfos().size());
        assertEquals(seqNum, seaIdInfo.getSeqNum());


        testHelper.initSeaIdInfo(null);
        TestHelper.clearConsumer();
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

        packetService.emit(EasyMock.anyObject());
        EasyMock.expectLastCall().andAnswer(() -> {
            OutboundPacket pkt = EasyMock.getCurrentArgument(0);
            ByteBuffer data = pkt.data();
            Ethernet eth = Ethernet.deserializer().deserialize(data.array(), 0, data.array().length);
            IPacket ip = eth.getPayload();
            IPacket idp = ip.getPayload();
            byte[] idpData = idp.serialize();
            MulticastCtlMsg msg = MulticastCtlMsg.deserializer().deserialize(idpData, 0, idpData.length);
            Ip6Address dstIP = Ip6Address.valueOf(((IPv6)ip).getDestinationAddress());

            System.out.println("msg type= " + msg.getMsgType().getMsgFlag() + ";msg extaddr:" + msg.getExtAddress().toString() + ";dstip:" + Ip6Address.valueOf(((IPv6) ip).getDestinationAddress()).toString());
            if (msg.getMsgType().isGraft()) {
                TestHelper.checkGraft(msg,dstIP.equals(edgeIp));
            } else if (msg.getMsgType().isJoin()) {
                TestHelper.checkJoin(msg);
            } else if (msg.getMsgType().isPrune()) {
                TestHelper.checkSEQ(msg);
            } else if (msg.getMsgType().isAckMsg()&&(!dstIP.equals(edgeIp)||!msg.getMsgType().equals(MulticastCtlMsgType.JOIN_ACK))) {
                TestHelper.checkSEQ(msg);
            }
            return null;
        }).anyTimes();

        EasyMock.expect(applicationAlarmService.sendAlarm(EasyMock.anyObject())).andReturn(true);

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
                .addCustomInfo(CustomInfoType.CLUSTER_FLAG, (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal())
                .addCustomInfo(CustomInfoType.URL, url)
                .addCustomInfo(CustomInfoType.ISP, defaultIsp);

        if (Objects.equals(joinType, MulticastCtlMsgType.REQUEST)) {
            msg.addCustomInfo(CustomInfoType.SOURCE_PE_IP, sourceIp.toOctets());
        } else {
            msg.addCustomInfo(CustomInfoType.DIRECT_FLAG, joinFlag);
            msg.addCustomInfo(CustomInfoType.SEQ, MsgUtil.getNewSeqBytes());
        }
        return MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);
    }

    private MsgContext processAckMsg(MulticastCtlMsgType ackType, MulticastNode receiveFrom, Ip6Address dstIp, Ip6Address extAddr, int... seqNum) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(ackType, seaId, receiveFrom.getIpValue(), dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));

        if(seqNum.length>0){
            msg.removeCustomInfo(CustomInfoType.SEQ);
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(Arrays.stream(seqNum).findFirst().getAsInt())));
        }
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftOkMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr, int... seqNum) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_OK, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.OK.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, dstIp.toOctets()));

        if(seqNum.length>0){
            msg.removeCustomInfo(CustomInfoType.SEQ);
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(Arrays.stream(seqNum).findFirst().getAsInt())));
        }

        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftIndirectMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr, int... seqNum) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_INDIRECT, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL, (byte) 2))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG, (byte) CustomInfoType.GraftFlagType.INDIRECT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP, dstIp.toOctets()));

        if(seqNum.length>0){
            msg.removeCustomInfo(CustomInfoType.SEQ);
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(Arrays.stream(seqNum).findFirst().getAsInt())));
        }
        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processGraftFailedMsg(Ip6Address srcIp, Ip6Address dstIp, Ip6Address extAddr, int... seqNum) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.GRAFT_FAILED, seaId, srcIp, dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.GRAFT_FLAG,
                        (byte) CustomInfoType.GraftFlagType.FAILED.ordinal()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.JOIN_SRC_IP,dstIp.toOctets()))
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.TREE_LEVEL,(byte) 2));
        if(seqNum.length>0){
            msg.removeCustomInfo(CustomInfoType.SEQ);
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(Arrays.stream(seqNum).findFirst().getAsInt())));
        }

        MulticastNode receiveFrom = MulticastNode.valueOf(srcIp);
        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    private MsgContext processPruneMsg(MulticastNode receiveFrom, Ip6Address dstIp, Ip6Address extAddr, int... seqNum ) {

        MulticastCtlMsg msg = MulticastCtlMsg.buildMsg(MulticastCtlMsgType.PRUNE, seaId, receiveFrom.getIpValue(), dstIp, extAddr)
                .addCustomInfo(CustomInfo.valueOf(CustomInfoType.CLUSTER_FLAG,
                        (byte) CustomInfoType.ClusterFlagType.CLUSTER_OUT.ordinal()));
        if(seqNum.length>0){
            int seqNum0 = Arrays.stream(seqNum).findFirst().getAsInt();
            if(seqNum0!=-1) {
                msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, CommonUtil.unsignedShortToBytes(seqNum0)));
            }
        }
        else {
            msg.addCustomInfo(CustomInfo.valueOf(CustomInfoType.SEQ, MsgUtil.getNewSeqBytes()));
        }

        MsgContext context = MsgContext.createContext(testHelper.getDevice(dstIp), receiveFrom, msg);

        processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType()).get();
        processor.process(context);
        return context;
    }

    @Test
    public void temp() {
        AppConfig.setCheckSeqNum(false);
        MulticastNode downStream = MulticastNode.valueOf(Ip6Address.valueOf("2400:dd01:1037:2023:1:6:0:3"));
        seaId = SeaId.valueOf("c9ee71ae33a3601baf7180295d8cd92b356116d4");
        byte[] url = new byte[] {104, 116, 116, 112, 58, 47, 47, 112, 117, 108, 108, 46, 116, 101, 115, 116, 46, 116, 114, 112, 99, 100, 110, 46, 110, 101, 116, 47, 108, 105, 118, 101, 47, 98, 115, 116, 101, 115, 116, 51, 46, 102, 108, 118, 35, 85, 115, 101, 114, 45, 65, 103, 101, 110, 116, 58, 99, 117, 114, 108, 47, 55, 46, 50, 57, 46, 48, 35, 65, 99, 99, 101, 112, 116, 58, 42, 47, 42, 35, 88, 45, 76, 105, 118, 101, 45, 85, 112, 115, 116, 114, 101, 97, 109, 45, 65, 100, 100, 114, 101, 115, 115, 58, 49, 56, 51, 46, 49, 51, 49, 46, 49, 56, 49, 46, 55, 51, 44, 56, 48, 35, 72, 111, 115, 116, 58, 112, 117, 108, 108, 46, 116, 101, 115, 116, 46, 116, 114, 112, 99, 100, 110, 46, 110, 101, 116, 58, 56, 48, 35, 88, 45, 76, 105, 118, 101, 45, 85, 112, 115, 116, 114, 101, 97, 109, 45, 78, 111, 100, 101, 58, 100, 120, 45, 108, 116, 45, 121, 100, 45, 106, 105, 97, 110, 103, 115, 117, 45, 116, 97, 105, 122, 104, 111, 117, 45, 52};
        MulticastSeaIdInfo seaIdInfo = new MulticastSeaIdInfo(sourceDevice, seaId);
        seaIdInfo.setMulticastState(MulticastState.IDLE)
                 .setUrl(url)
                 .setIsp(Device.ISPType.CHINA_TELECOM)
                .addDownStream(MulticastDownStream.valueOf(downStream, MulticastState.DownStreamState.SEND_GRAFT_OK));
        testHelper.initSeaIdInfo(seaIdInfo);
        testHelper.clearSeaIdIp(seaId);
        initMock();

        processAckMsg(MulticastCtlMsgType.GRAFT_ACK, downStream, sourceIp, sourceIp);

        seaIdInfo = multicastService.querySeaIdInfo(sourceDevice, seaId);
        assertNotNull(seaIdInfo);

        // assertEquals(MulticastState.SUCCESSFUL, seaIdInfo.getMulticastState());
        // assertEquals(url, seaIdInfo.getUrl());
        // assertEquals(upStream, seaIdInfo.getUpStreamNode());
        // assertEquals(2, seaIdInfo.getDownStreamInfos().size());
        // assertEquals(MulticastState.DownStreamState.SEND_GRAFT_OK, seaIdInfo.getDownStream(downStream3).getDownStreamState());
        // TestHelper.assertConsumer(seaIdInfo, MulticastCtlMsgType.GRAFT_OK, downStream3, 3);
    }
}
