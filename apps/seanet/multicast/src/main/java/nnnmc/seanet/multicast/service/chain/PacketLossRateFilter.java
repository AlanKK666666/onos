package nnnmc.seanet.multicast.service.chain;

import nnnmc.seanet.multicast.bean.DefaultNodeInfo;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 丢包率过滤器
 *
 * @author : heyishuai
 * @since : 2024/7/15 14:20
 */
public class PacketLossRateFilter implements NodeFilter<NodeFilterContext, NodeFilterContext> {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public NodeFilterContext filter(Chain<NodeFilterContext, NodeFilterContext> chain) {
        NodeFilterContext context = chain.param();
        DefaultNodeInfo filterInfo = context.getNodeInfo();
        if (!filterInfo.isLossRateValid()) {
            log.trace("not process");
            return chain.process(context);
        }

        Collection<DeviceNodeInfo> nodes = context.getNodes();
        List<DeviceNodeInfo> result = nodes.stream()
                .filter(node -> node.getPacketLossRate() <= filterInfo.getPacketLossRate())
                .collect(Collectors.toList());

        // 丢包率
        if (CollectionUtils.isEmpty(result)) {
            log.warn("cannot find {} {}, total nodes:{}", filterInfo.getProvince(), filterInfo.getPacketLossRate(), nodes);
        }
        context.setNodes(result);
        return chain.process(context);
    }
}
