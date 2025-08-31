package nnnmc.seanet.controller.iif;

import nnnmc.seanet.controller.initA.TableBuilder.*;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

/**
 * 构造 IIF 的推进序列，并维护 per-device 的游标（仅负责构建与取下一条 FlowRule）。
 */
final class IifSequenceFactory {
    interface RuleSupplier extends BiFunction<DeviceId, ApplicationId, FlowRule> {}

    private final IifProfile profile;
    private final Map<DeviceId, Deque<TableBuilder>> perDevice = new ConcurrentHashMap<>();

    IifSequenceFactory(IifProfile profile) {
        this.profile = profile;
    }

    FlowRule next(DeviceId deviceId, ApplicationId appId) {
        Deque<TableBuilder> q = perDevice.computeIfAbsent(deviceId, d -> build(profile));
        if (q.isEmpty()) return null;
        TableBuilder tb = q.peekFirst();
        FlowRule rule = tb.nextRule(deviceId, appId);
        if (rule == null) {
            q.pollFirst(); // 当前 builder 耗尽，推进到下一个
            return next(deviceId, appId);
        }
        return rule;
    }

    private static Deque<TableBuilder> build(IifProfile profile) {
        Deque<TableBuilder> q = new ArrayDeque<>();
        switch (profile) {
            case FULL:
                // 1) 入口与分发
                q.add(new LocalIPTableBuilder());
                q.add(new DispatchTableBuilder());
                // 2) IPv4/IPv6 主干
                q.add(new IPv4TableBuilder());
                q.add(new IPv6HostTableBuilder());
                q.add(new IPv6LPMTableBuilder());
                q.add(new IPv6NeighTableBuilder());
                q.add(new IPv4NeighTableBuilder());
                q.add(new IPv4HostTableBuilder());
                q.add(new IPv4LPMTableBuilder());
                // 3) NAT 与扩展
                q.add(new NATv4TableBuilder());
                q.add(new NATv6TableBuilder());
                q.add(new ExtAddrTableBuilder());
                q.add(new SeaIdTableBuilder());
                q.add(new MLPSeaIdTableBuilder());
                q.add(new SRCv6TableBuilder());
                // 4) 高可靠/光纤/ALG/OFIB 等
                q.add(new HighRelIngTableBuilder());
                q.add(new HighRelEgTableBuilder());
                q.add(new Ofib1TableBuilder());
                q.add(new Ofib2TableBuilder());
                q.add(new Ofib3TableBuilder());
                q.add(new ALG1TableBuilder());
                q.add(new ALG2TableBuilder());
                // 5) 其他
                q.add(new IpChangeTableBuilder());
                q.add(new IntTableBuilder());
                // 6) 收尾
                q.add(new LocalEthTableBuilder());
                break;
        }
        return q;
    }
}
