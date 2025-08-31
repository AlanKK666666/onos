package nnnmc.seanet.multicast.service.impl;

import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.tool.BeanTools;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.easymock.TestSubject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowTableIndexService;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

@RunWith(EasyMockRunner.class)
public class MulticastFlowServiceImplTest {

    @Mock(type = MockType.NICE)
    MulticastService multicastService;

    @Mock(type = MockType.NICE)
    FlowTableIndexService flowTableIndexService;
    @Mock(type = MockType.NICE)
    FlowRuleService flowRuleService;

    @TestSubject
    MulticastFlowServiceImpl flowEntry = new MulticastFlowServiceImpl(flowRuleService, flowTableIndexService);

    private final DeviceId edgeDevice = DeviceId.deviceId("pof:0000000000000001");
    private final Ip6Address ip6Address = Ip6Address.valueOf("2005::1");
    private static final int initIndex = 1;

    private static final Map<DeviceId, AtomicInteger> indexMap = new ConcurrentHashMap<>();
    private final AtomicInteger index = new AtomicInteger(initIndex);

    private final Map<Ip6Address, Device.ISPType> ispMap = new ConcurrentHashMap<>();

    @Before
    public void beforeTest() {
        initMock();
    }

    @Test
    public void test_build_flowMetadata_when_sourcePe_success() {
        // initMock();

        boolean isLittleNode = false;
        Map<MulticastNode, MulticastDownStream> downStreamHashMap = new HashMap<>();

        MulticastDownStream downStreamIP = MulticastDownStream.valueOf(ip6Address, MulticastState.DownStreamState.IDLE);
        MulticastDownStream downStreamIP2 = MulticastDownStream.valueOf(Ip6Address.valueOf("2005::2"), MulticastState.DownStreamState.IDLE);

        downStreamHashMap.put(downStreamIP.getDownStreamNode(), downStreamIP);
        downStreamHashMap.put(downStreamIP2.getDownStreamNode(), downStreamIP2);

        Object flowMetadata = BeanTools.invokeMethod(flowEntry, method -> {
            return "buildFlowMetadata".equals(method.getName()) && method.getParameterCount() == 3;
        }, edgeDevice, isLittleNode, downStreamHashMap);

        int dupNum = downStreamHashMap.size();

        assertFlowMetadata(flowMetadata, dupNum);
    }

    @Test
    public void test_build_flowMetadata_when_edge_success() {
        // initMock();

        boolean isLittleNode = false;
        Map<MulticastNode, MulticastDownStream> downStreamHashMap = new HashMap<>();

        MulticastDownStream downStreamIP = MulticastDownStream.valueOf(ip6Address, MulticastState.DownStreamState.IDLE);
        MulticastDownStream downStreamIP2 = MulticastDownStream.valueOf(Ip6Address.valueOf("2005::2"), MulticastState.DownStreamState.IDLE);
        MulticastDownStream downStream3 = MulticastDownStream.valueOf(MulticastNode.valueOf(AppConfig.getCltManagerPort()), MulticastState.DownStreamState.IDLE);

        downStreamHashMap.put(downStreamIP.getDownStreamNode(), downStreamIP);
        downStreamHashMap.put(downStreamIP2.getDownStreamNode(), downStreamIP2);
        downStreamHashMap.put(downStream3.getDownStreamNode(), downStream3);

        Object flowMetadata = BeanTools.invokeMethod(flowEntry, method -> {
            return "buildFlowMetadata".equals(method.getName()) && method.getParameterCount() == 3;
        }, edgeDevice, isLittleNode, downStreamHashMap);

        int dupNum = downStreamHashMap.size();

        assertFlowMetadata(flowMetadata, dupNum);
    }

    @Test
    public void test_build_flowMetadata_when_edge_dont_have_downstream_success() {
        // initMock();

        boolean isLittleNode = false;
        Map<MulticastNode, MulticastDownStream> downStreamHashMap = new HashMap<>();

        Object flowMetadata = BeanTools.invokeMethod(flowEntry, method -> {
            return "buildFlowMetadata".equals(method.getName()) && method.getParameterCount() == 3;
        }, edgeDevice, isLittleNode, downStreamHashMap);

        int dupNum = downStreamHashMap.size();

        assertFlowMetadata(flowMetadata, dupNum);
    }

    @Test
    public void test_build_flowMetadata_when_littleNode_dont_have_downstream_success() {
        // initMock();

        boolean isLittleNode = true;
        Map<MulticastNode, MulticastDownStream> downStreamHashMap = new HashMap<>();

        Object flowMetadata = BeanTools.invokeMethod(flowEntry, method -> {
            return "buildFlowMetadata".equals(method.getName()) && method.getParameterCount() == 3;
        }, edgeDevice, isLittleNode, downStreamHashMap);

        int dupNum = downStreamHashMap.size();

        assertFlowMetadata(flowMetadata, dupNum);
    }

    @Test
    public void test_build_flowMetadata_when_littleNode_have_gateway_downstream_success() {
        // initMock();

        boolean isLittleNode = true;
        Map<MulticastNode, MulticastDownStream> downStreamHashMap = new HashMap<>();

        MulticastDownStream downStreamIP = MulticastDownStream.valueOf(ip6Address, MulticastState.DownStreamState.IDLE);
        MulticastDownStream downStreamIP2 = MulticastDownStream.valueOf(Ip6Address.valueOf("2005::2"), MulticastState.DownStreamState.IDLE);
        MulticastDownStream downStream3 = MulticastDownStream.valueOf(MulticastNode.valueOf(AppConfig.getCltManagerPort()), MulticastState.DownStreamState.IDLE);

        downStreamHashMap.put(downStreamIP.getDownStreamNode(), downStreamIP);
        downStreamHashMap.put(downStreamIP2.getDownStreamNode(), downStreamIP2);
        downStreamHashMap.put(downStream3.getDownStreamNode(), downStream3);

        Object flowMetadata = BeanTools.invokeMethod(flowEntry, method -> {
            return "buildFlowMetadata".equals(method.getName()) && method.getParameterCount() == 3;
        }, edgeDevice, isLittleNode, downStreamHashMap);

        int dupNum = downStreamHashMap.size();

        assertFlowMetadata(flowMetadata, dupNum);
    }

    @Test
    public void test_build_flowMetadata_when_littleNode_not_have_gateway_downstream_success() {
        // initMock();

        boolean isLittleNode = true;
        Map<MulticastNode, MulticastDownStream> downStreamHashMap = new HashMap<>();

        MulticastDownStream downStreamIP = MulticastDownStream.valueOf(ip6Address, MulticastState.DownStreamState.IDLE);
        MulticastDownStream downStreamIP2 = MulticastDownStream.valueOf(Ip6Address.valueOf("2005::2"), MulticastState.DownStreamState.IDLE);

        downStreamHashMap.put(downStreamIP.getDownStreamNode(), downStreamIP);
        downStreamHashMap.put(downStreamIP2.getDownStreamNode(), downStreamIP2);

        Object flowMetadata = BeanTools.invokeMethod(flowEntry, method -> {
            return "buildFlowMetadata".equals(method.getName()) && method.getParameterCount() == 3;
        }, edgeDevice, isLittleNode, downStreamHashMap);

        int dupNum = downStreamHashMap.size() + 1;

        assertFlowMetadata(flowMetadata, dupNum);
    }

    private static void assertFlowMetadata(Object flowMetadata, int dupNum) {
        assertNotNull(flowMetadata);
        assertTrue(flowMetadata instanceof byte[]);
        byte[] bytes = ((byte[]) flowMetadata);
        int jupNum = MulticastConstant.MULTICAST_MAX_DOWNSTREAM_NUM + 1 - dupNum;
        System.out.printf("downstreamNum:%s, jupNum:%s, bytes:%s \r\n", dupNum, jupNum, Arrays.toString(bytes));

        assertEquals(MulticastFlowServiceImpl.FLOWMETADATA_TABLE25_LEN, bytes.length);
        assertEquals(bytes[MulticastFlowServiceImpl.FLOWMETADATA_ACTION_OFFSET], CommonConstants.SEAID_TABLE_MULTICAST_INS_OFFSET);
        assertEquals(jupNum, bytes[MulticastFlowServiceImpl.FLOWMETADATA_NUM_OFFSET]);

        for (int i = bytes.length - 1; i > MulticastFlowServiceImpl.FLOWMETADATA_INDEX_OFFSET; i -= MulticastFlowServiceImpl.FLOWMETADATA_INDEX_BYTES) {
            short index = (short) ((bytes[i - 1] << 8) | (bytes[i] & 0xFF));
            int offset = MulticastFlowServiceImpl.FLOWMETADATA_TABLE25_LEN - (jupNum - 1) * MulticastFlowServiceImpl.FLOWMETADATA_INDEX_BYTES;
            if (i <= offset) {
                assertTrue(index >= initIndex);
            } else {
                assertEquals(0, index);
            }
        }
    }

    private void initMock() {
        BeanTools.setValue(flowEntry, "multicastService", multicastService);

        EasyMock.expect(multicastService.getIsp(EasyMock.anyObject())).andAnswer(() -> {
            Ip6Address ip = EasyMock.getCurrentArgument(0);

            Random random = new Random();
            int nextInt = random.nextInt(3) + 1;
            System.out.println("nextInt = " + nextInt);

            return ispMap.computeIfAbsent(ip, (key) -> Device.ISPType.typeOf(nextInt));
        }).anyTimes();

        EasyMock.expect(multicastService.getIsp(EasyMock.anyObject(), EasyMock.anyObject(), EasyMock.anyBoolean())).andAnswer(() -> {
            Ip6Address ip = EasyMock.getCurrentArgument(1);

            Random random = new Random();
            int nextInt = random.nextInt(3) + 1;
            System.out.println("nextInt = " + nextInt);

            return ispMap.computeIfAbsent(ip, (key) -> Device.ISPType.typeOf(nextInt));
        }).anyTimes();

        EasyMock.expect(multicastService.getLocalIp(EasyMock.anyObject())).andAnswer(() -> {
            return Ip6Address.valueOf("2005::0");
        }).anyTimes();
        EasyMock.expect(multicastService.isDeviceReady(EasyMock.anyObject()))
                .andAnswer(() -> true)
                .anyTimes();

        EasyMock.expect(flowTableIndexService.getNextAvaliableIndex(EasyMock.anyObject(), EasyMock.anyInt()))
                .andAnswer(() -> {
                    return (long) index.getAndIncrement();
                })
                .anyTimes();

        EasyMock.expect(flowTableIndexService.getNextAvaliableIndex(EasyMock.anyObject(), EasyMock.anyInt(), EasyMock.anyInt(), EasyMock.anyInt()))
                .andAnswer(() -> (long) index.getAndIncrement())
                .anyTimes();

        EasyMock.verify();
        EasyMock.replay(flowTableIndexService, multicastService);
    }
}