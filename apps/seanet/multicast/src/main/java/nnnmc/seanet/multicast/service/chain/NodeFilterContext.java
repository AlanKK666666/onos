package nnnmc.seanet.multicast.service.chain;

import nnnmc.seanet.multicast.bean.DefaultNodeInfo;
import nnnmc.seanet.multicast.bean.DeviceNodeInfo;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 节点过滤上下文
 *
 * @author : heyishuai
 * @since : 2024/7/15 16:59
 */
public class NodeFilterContext {
    protected DefaultNodeInfo nodeInfo;
    protected List<DeviceNodeInfo> nodes;
    protected NodeFilter.TerminalType terminalType = NodeFilter.TerminalType.WRR;
    protected AtomicBoolean block = new AtomicBoolean(false);

    public NodeFilterContext(DefaultNodeInfo nodeInfo, List<DeviceNodeInfo> nodes) {
        this.nodeInfo = nodeInfo;
        this.nodes = nodes;
    }

    public NodeFilterContext(DefaultNodeInfo nodeInfo, List<DeviceNodeInfo> nodes, NodeFilter.TerminalType terminalType) {
        this.nodeInfo = nodeInfo;
        this.nodes = nodes;
        this.terminalType = terminalType;
    }

    public void setNodes(List<DeviceNodeInfo> nodes) {
        this.nodes = nodes;
    }

    public List<DeviceNodeInfo> getNodes() {
        return nodes;
    }

    public DefaultNodeInfo getNodeInfo() {
        return nodeInfo;
    }

    public NodeFilter.TerminalType getTerminalType() {
        return terminalType;
    }

    public boolean isBlock() {
        return block.get();
    }

    public void block() {
        block.set(true);
    }
}
