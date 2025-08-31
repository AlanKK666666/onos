package org.onosproject.net.flow.impl;

import com.google.common.collect.Sets;
import com.mongodb.internal.Iterables;
import org.easymock.EasyMock;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.easymock.TestSubject;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.DefaultApplicationId;
import org.onosproject.net.DefaultDevice;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.Criterion;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.flow.instructions.Instructions;
import org.onosproject.net.provider.ProviderId;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * <pre>
 *  新增接口的单元测试
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/11/27
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class FlowRuleManagerTest {

    private static final ProviderId PID = new ProviderId("of", "foo");
    @TestSubject
    FlowRuleManager manager = new FlowRuleManager();

    @Mock(type = MockType.NICE)
    private FlowRuleStore store;

    @Mock(type = MockType.NICE)
    private DeviceService deviceService;


    private ApplicationId appId = new TestApplicationId(1, "FlowRuleManagerNewTest");
    private static DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");
    private Iterable<FlowEntry> flowRules;

    @Before
    public void setup() {
        FlowRule flowRule = flowRule(1, 1);
        DefaultFlowEntry entry = new DefaultFlowEntry(flowRule);
        flowRules = Iterables.concat(entry);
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
                .andReturn(new DefaultDevice(PID, deviceId, Device.Type.SWITCH, "", "", "","", null));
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
                org.onosproject.net.flow.criteria.Criterion.Type type) {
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

