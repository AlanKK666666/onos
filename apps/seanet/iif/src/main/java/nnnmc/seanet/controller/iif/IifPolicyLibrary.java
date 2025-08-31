package nnnmc.seanet.controller.iif;

import nnnmc.seanet.controller.initA.TableBuilder.*;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BiFunction;

/**
 * IIF 策略库：用固定优先级顺序兜底；
 * 通过子类访问 TableBuilder 的受保护状态，构造单条 FlowRule。
 */
public class IifPolicyLibrary {
    public interface RuleSupplier extends BiFunction<DeviceId, ApplicationId, FlowRule> {}

    private static RuleSupplier oneFrom(TableBuilder builder) {
        return builder::nextRule;
    }

    // 一个设备一条按需序列（演示：Dispatch -> IPv4 -> IPv6Host -> IPv6LPM -> IPv6Neigh -> LocalEth）
    public Deque<RuleSupplier> sequence() {
        Deque<RuleSupplier> q = new ArrayDeque<>();
        q.add(oneFrom(new DispatchTableBuilder()));
        q.add(oneFrom(new IPv4TableBuilder()));
        q.add(oneFrom(new IPv6HostTableBuilder()));
        q.add(oneFrom(new IPv6LPMTableBuilder()));
        q.add(oneFrom(new IPv6NeighTableBuilder()));
        q.add(oneFrom(new LocalEthTableBuilder()));
        return q;
    }
}
