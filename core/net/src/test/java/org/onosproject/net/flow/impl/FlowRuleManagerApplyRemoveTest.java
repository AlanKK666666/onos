package org.onosproject.net.flow.impl;

import com.google.common.collect.Sets;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.easymock.TestSubject;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onlab.osgi.ComponentContextAdapter;
import org.onlab.packet.Ip6Address;
import org.onlab.util.Tools;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.ClusterServiceAdapter;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.core.IdGenerator;
import org.onosproject.mastership.MastershipService;
import org.onosproject.mastership.MastershipServiceAdapter;
import org.onosproject.net.DefaultDevice;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.device.DeviceServiceAdapter;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleProviderService;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.Criterion;
import org.onosproject.net.flow.criteria.PiCriterion;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.flow.instructions.Instructions;
import org.onosproject.net.pi.model.PiActionId;
import org.onosproject.net.pi.model.PiActionParamId;
import org.onosproject.net.pi.model.PiMatchFieldId;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.store.cluster.messaging.ClusterCommunicationService;
import org.onosproject.store.cluster.messaging.ClusterCommunicationServiceAdapter;
import org.onosproject.store.flow.impl.DefaultDeviceFlowTableService;
import org.onosproject.store.flow.impl.MongodbFlowRuleDatabaseService;
import org.onosproject.store.flow.impl.MongodbFlowRuleStore;
import org.onosproject.store.flow.impl.ReplicaInfoManager;
import org.onosproject.store.service.AsyncConsistentMap;
import org.onosproject.store.service.AsyncConsistentMapAdapter;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.Set;

/**
 * 流表下发/删除单元测试
 */
@RunWith(EasyMockRunner.class)
public class FlowRuleManagerApplyRemoveTest {

    private static final ProviderId PID = new ProviderId("of", "foo");
    @TestSubject
    FlowRuleManager manager = new FlowRuleManager();

    @Mock(type = MockType.NICE)
    private FlowRuleStore store;

    //    @Mock(type = MockType.NICE)
//    private DeviceService deviceService;
    private MongoClient mongoClient;
    private MongodbFlowRuleDatabaseService mongodbFlowRuleDatabaseService;
    private FlowRuleManager flowRuleManager;
    private MongodbFlowRuleStore mongodbFlowRuleStore;
    private MastershipService mastershipService;

    private ApplicationId appId = new TestApplicationId(1, "FlowRuleManagerNewTest");
    private static DeviceId deviceId = DeviceId.deviceId("pof:0000000000000002");
    private Iterable<FlowEntry> flowRules;

    private IdGenerator idGenerator;

    private FlowRuleDriverProvider flowRuleDriverProvider;
    private DeviceService deviceService;
    private ClusterService clusterService;
    private ClusterCommunicationService clusterCommunicationService;
    private DeviceFlowTableService deviceFlowTableService;
    private ReplicaInfoManager replicaInfoManager;
    private AsyncConsistentMap<DeviceId, Long> mastershipTermLifecycles;


    private NodeId mockNodeId = new NodeId("test666");


    private static final ComponentContextAdapter CTX_FOR_TEST =
            new ComponentContextAdapter() {
                @Override
                public Dictionary getProperties() {
                    Hashtable<String, String> props = new Hashtable<>();
                    props.put("statsCount", "1");
                    return props;
                }
            };

    private class MyMastershipServiceAdapter extends MastershipServiceAdapter {
        @Override
        public NodeId getMasterFor(DeviceId deviceId) {
            return mockNodeId;
        }
    }

    private class MyDeviceServiceAdapter extends DeviceServiceAdapter {

    }


    @Before
    public void setup() throws Exception {
        String uri = "mongodb://root:seanet666!@192.168.140.211:27017/?replicaSet=seanetReplset";
        mongoClient = MongoClients.create(uri);
        //new mastershipTermLifecycles
        mastershipTermLifecycles = new AsyncConsistentMapAdapter<>();
        //new replicaInfoManager
        replicaInfoManager = new ReplicaInfoManager();
        //new deviceFlowTableService
        deviceFlowTableService = new DefaultDeviceFlowTableService();
        //new clusterCommunicationService
        clusterCommunicationService = new ClusterCommunicationServiceAdapter();
        //new clusterService
        clusterService = new ClusterServiceAdapter();
        //new mastershipService
        mastershipService = new MyMastershipServiceAdapter();
        //new deviceService
        deviceService = new DeviceServiceAdapter();

        //new mongodbFlowRuleDatabaseService
        mongodbFlowRuleDatabaseService = new MongodbFlowRuleDatabaseService();
        setFiled(mongodbFlowRuleDatabaseService, "mongoDatabase", mongoClient.getDatabase("crud_test_db"));

        //new mongodbFlowRuleStore
        mongodbFlowRuleStore = new MongodbFlowRuleStore();
        setFiled(mongodbFlowRuleStore, "flowRuleDatabaseService", mongodbFlowRuleDatabaseService);
        setFiled(mongodbFlowRuleStore, "local", mockNodeId);
        setFiled(mongodbFlowRuleStore, "mastershipService", mastershipService);
        setFiled(mongodbFlowRuleStore, "clusterService", clusterService);
        setFiled(mongodbFlowRuleStore, "clusterCommunicator", clusterCommunicationService);
        setFiled(mongodbFlowRuleStore, "deviceFlowTableService", deviceFlowTableService);
        setFiled(mongodbFlowRuleStore, "replicaInfoManager", replicaInfoManager);
        setFiled(mongodbFlowRuleStore, "mastershipTermLifecycles", mastershipTermLifecycles);

        //new flowRuleManager
        flowRuleManager = new FlowRuleManager();
        //set store
        flowRuleManager.store = mongodbFlowRuleStore;
        //set flowRuleDriverProvider
        setFiled(flowRuleManager, "driverProvider", new FlowRuleDriverProviderAdapter());
        //set idGenerator
        setFiled(flowRuleManager, "idGenerator", new IdGeneratorAdapter());


        //init threadPool
        flowRuleManager.modified(CTX_FOR_TEST);
    }


    private class IdGeneratorAdapter implements IdGenerator {
        private int id = 0;

        @Override
        public long getNewId() {
            return id++;
        }
    }

    private class FlowRuleDriverProviderAdapter extends FlowRuleDriverProvider {
        @Override
        void init(FlowRuleProviderService providerService, DeviceService deviceService, MastershipService mastershipService, int pollFrequency) {

        }
    }

    private void setFiled(Object objService, String fieldName, Object filedObj) throws NoSuchFieldException, IllegalAccessException {
        //field set
        Class aClass = objService.getClass();
        Field mongoDatabaseField = aClass.getDeclaredField(fieldName);
        mongoDatabaseField.setAccessible(true);
        mongoDatabaseField.set(objService, filedObj);
    }

    @Test
    public void testApplyFlowRule() {
        //ADD
        for (int i = 1; i <= 1; i++) {
            FlowRule flowRule = genTestFlowRule(deviceId, i);
            flowRuleManager.applyFlowRules(flowRule);
        }
        Tools.delay(15_000);

    }


    private FlowRule genTestFlowRule(DeviceId deviceId, int tableId) {
        ApplicationId appId = new DefaultApplicationId(102, "test app");

        byte[] test = {(byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0xff, (byte) 0x24, (byte) 0x00, (byte) 0xdd,
                (byte) 0x01, (byte) 0x10, (byte) 0x37, (byte) 0x20, (byte) 0x22, (byte) 0x00, (byte) 0x01, (byte) 0x00,
                (byte) 0x41, (byte) 0x00, (byte) 0x00, (byte) 0x00, (byte) 0x02};

        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
                .matchExact(PiMatchFieldId.of("idp.dst_eid"), test);
        PiAction.Builder piTableActionBuilder = PiAction.builder().withId(PiActionId.of("SwitchIngress.next.hit_dst_seaid"))
                .withParameter(new PiActionParam(PiActionParamId.of("ipv6_addr"), Ip6Address.valueOf("2400:dd01:1037:2022:1:41::2").toOctets()));


        FlowRule.Builder flowRuleBuilder = DefaultFlowRule.builder();
        flowRuleBuilder.makePermanent();
        flowRuleBuilder.forDevice(deviceId);
        flowRuleBuilder.forTable(tableId);
        flowRuleBuilder.fromApp(appId);
        flowRuleBuilder.withPriority(tableId);
        flowRuleBuilder.withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build());
        flowRuleBuilder.withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build());


        return flowRuleBuilder.build();
    }

    private FlowRule flowRule(int tsval, int trval) {
        return flowRule(deviceId, tsval, trval);
    }

    private FlowRule flowRule(DeviceId did, int tsval, int trval) {
        TestSelector ts = new TestSelector(tsval);
        TestTreatment tr = new TestTreatment(trval);
        return DefaultFlowRule.builder()
                .forDevice(did)
                .forTable(0)
                .withCookie(1L)
                .withSelector(ts)
                .withTreatment(tr)
                .withPriority(10)
                .makePermanent()
                .build();
    }


    @Test
    public void testGetFlowEntryByCookie() {
        EasyMock.expect(store.getFlowEntries(deviceId))
                .andReturn(flowRules);
        EasyMock.replay(store);
        FlowEntry ret = manager.getFlowEntryByCookie(deviceId, 0, 1);
        Assert.assertNotNull(ret);
    }

    @Test
    public void testGetFlowEntryMetadata() {
        EasyMock.expect(store.getFlowEntries(deviceId))
                .andReturn(flowRules);
        EasyMock.replay(store);
        EasyMock.expect(deviceService.getDevice(deviceId))
                .andReturn(new DefaultDevice(PID, deviceId, Device.Type.SWITCH, "", "", "", "", null));
        byte[] ret = manager.getFlowEntryMetadata(deviceId, 0, 1);
        Assert.assertNotNull(ret);
    }


    // Test inner class
    private class TestSelector implements TrafficSelector {

        //for controlling hashcode uniqueness;
        private final int testval;

        public TestSelector(int val) {
            testval = val;
        }

        @Override
        public Set<Criterion> criteria() {
            return Collections.emptySet();
        }

        @Override
        public Criterion getCriterion(
                Criterion.Type type) {
            return null;
        }

        @Override
        public int hashCode() {
            return testval;
        }

        @Override
        public boolean equals(Object o) {
            if (o instanceof TestSelector) {
                return this.testval == ((TestSelector) o).testval;
            }
            return false;
        }

    }

    private class TestTreatment implements TrafficTreatment {

        //for controlling hashcode uniqueness;
        private final int testval;

        public TestTreatment(int val) {
            testval = val;
        }

        @Override
        public List<Instruction> deferred() {
            return null;
        }

        @Override
        public List<Instruction> immediate() {
            return null;
        }

        @Override
        public List<Instruction> allInstructions() {
            return null;
        }

        @Override
        public Instructions.TableTypeTransition tableTransition() {
            return null;
        }

        @Override
        public boolean clearedDeferred() {
            return false;
        }

        @Override
        public int hashCode() {
            return testval;
        }

        @Override
        public boolean equals(Object o) {
            if (o instanceof TestTreatment) {
                return this.testval == ((TestTreatment) o).testval;
            }
            return false;
        }

        @Override
        public Instructions.MetadataInstruction writeMetadata() {
            return null;
        }

        @Override
        public Instructions.StatTriggerInstruction statTrigger() {
            return null;
        }

        @Override
        public Instructions.MeterInstruction metered() {
            return null;
        }

        @Override
        public Set<Instructions.MeterInstruction> meters() {
            return Sets.newHashSet();
        }

    }

    public class TestApplicationId extends DefaultApplicationId {
        public TestApplicationId(int id, String name) {
            super(id, name);
        }
    }

}

