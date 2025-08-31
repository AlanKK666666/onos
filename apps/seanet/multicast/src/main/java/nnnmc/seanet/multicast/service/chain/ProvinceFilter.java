package nnnmc.seanet.multicast.service.chain;

import nnnmc.seanet.multicast.bean.DefaultNodeInfo;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 省份过滤器
 *
 * @author : heyishuai
 * @since : 2024/7/15 14:37
 */
public class ProvinceFilter implements NodeFilter<NodeFilterContext, NodeFilterContext> {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public NodeFilterContext filter(Chain<NodeFilterContext, NodeFilterContext> chain) {
        NodeFilterContext context = chain.param();
        DefaultNodeInfo filterInfo = context.getNodeInfo();
        if (!filterInfo.isProvinceValid()) {
            log.trace("not process");
            return chain.process(context);
        }

        Collection<DeviceNodeInfo> nodes = context.getNodes();
        List<DeviceNodeInfo> result = nodes.stream()
                .filter(node -> Objects.equals(node.getProvince(), filterInfo.getProvince()))
                .collect(Collectors.toList());
        if (CollectionUtils.isNotEmpty(result)) {
            // 找到同省份的节点，不再继续过滤丢包率
            log.trace("find nodes {} for {}", result, filterInfo.getProvince());
            context.setNodes(result);
            context.block();
        } else {
            log.debug("cannot find province {}, total nodes:{}", filterInfo.getProvince(), nodes);
        }
        return chain.process(context);
    }
}
