package nnnmc.seanet.multicast.service.chain;

import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 节点过滤链具体实现类
 *
 * @author : heyishuai
 * @since : 2024/7/15 16:09
 */
public class NodeFilterChain implements Chain<NodeFilterContext, NodeFilterContext> {
    private static final Logger log = LoggerFactory.getLogger(NodeFilterChain.class);
    protected static final List<NodeFilter<NodeFilterContext, NodeFilterContext>> FILTERS = new ArrayList<>();
    protected static final Map<NodeFilter.TerminalType, NodeFilter<NodeFilterContext, NodeFilterContext>> TERMINAL_FILTERS = new HashMap<>();

    private int index = 0;

    private NodeFilterContext context;

    static {
        FILTERS.add(new NecessaryFilter());

        TERMINAL_FILTERS.put(NodeFilter.TerminalType.WRR, new WeightedRoundRobinFilter());
        TERMINAL_FILTERS.put(NodeFilter.TerminalType.RANDOM, new RandomFilter());
    }

    private NodeFilterChain() {
    }

    public static NodeFilterChain valueOf(NodeFilterContext context) {
        NodeFilterChain chain = new NodeFilterChain();
        chain.context = context;
        return chain;
    }

    @Override
    public NodeFilterContext param() {
        return context;
    }

    @Override
    public NodeFilterContext process(NodeFilterContext context) {
        if (isFilterFinish(context)) {
            return terminalFilterProcess(context);
        }
        NodeFilter<NodeFilterContext, NodeFilterContext> filter = FILTERS.get(index);
        index++;
        return filter.filter(this);
    }

    private boolean isFilterFinish(NodeFilterContext context) {
        if (CollectionUtils.isEmpty(context.getNodes())) {
            return true;
        }
        return context.isBlock() || index >= FILTERS.size();
    }

    private NodeFilterContext terminalFilterProcess(NodeFilterContext context) {
        if (CollectionUtils.isEmpty(context.getNodes())) {
            return context;
        }
        NodeFilter<NodeFilterContext, NodeFilterContext> filter = TERMINAL_FILTERS.get(context.getTerminalType());
        if (Objects.nonNull(filter)) {
            return filter.filter(this);
        }
        context.setNodes(Collections.emptyList());
        return context;
    }
}
