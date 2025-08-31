package nnnmc.seanet.multicast.constant;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.task.consumer.CtlMsgTaskConsumer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum SelectNodeStrategy {
    DIRECT(1, MulticastCtlMsgType.JOIN_DIRECT, EnumSet.of(NodeType.STREAM, NodeType.LITTLE_PE),
            EnumSet.of(NodeType.STREAM, NodeType.LITTLE_PE),
            AppConfig.LoadLevel.DIRECT, AppConfig.LoadLevel.DIRECT,
            CtlMsgTaskConsumer.Type.JOIN_DIRECT, true),

    INDIRECT(2, MulticastCtlMsgType.JOIN_INDIRECT, EnumSet.of(NodeType.NO_STREAM, NodeType.LITTLE_PE),
            EnumSet.of(NodeType.STREAM, NodeType.LITTLE_PE),
            AppConfig.LoadLevel.INDIRECT, AppConfig.LoadLevel.INDIRECT,
            CtlMsgTaskConsumer.Type.JOIN_INDIRECT, true),
    INDIRECT_TO_SOURCE(3, MulticastCtlMsgType.JOIN_INDIRECT, EnumSet.of(NodeType.NO_STREAM, NodeType.LITTLE_PE),
            EnumSet.of(NodeType.SOURCE_PE),
            AppConfig.LoadLevel.INDIRECT, AppConfig.LoadLevel.DIRECT,
            CtlMsgTaskConsumer.Type.JOIN_INDIRECT_SOURCE, true),
    SOURCE(4, MulticastCtlMsgType.JOIN_DIRECT, EnumSet.of(NodeType.SOURCE_PE),
            EnumSet.of(NodeType.SOURCE_PE),
            AppConfig.LoadLevel.DIRECT, AppConfig.LoadLevel.DIRECT,
            CtlMsgTaskConsumer.Type.SOURCE, false),

    LITTLE_NODE_REQUEST(Integer.MAX_VALUE, MulticastCtlMsgType.JOIN_INDIRECT, EnumSet.of(NodeType.STREAM, NodeType.LITTLE_PE),
            EnumSet.of(NodeType.STREAM, NodeType.LITTLE_PE),
            AppConfig.LoadLevel.INDIRECT, AppConfig.LoadLevel.INDIRECT,
            CtlMsgTaskConsumer.Type.LITTLE_NODE_REQUEST, true),

    UNDEFINE(Integer.MAX_VALUE, null, null, null, null, null, null, false);

    public enum NodeType {
        STREAM,// 有流
        NO_STREAM,// 无流节点
        SOURCE_PE,// 源节点
        LITTLE_PE;// 小节点
    }

    public enum SelectType {
        // 有流
        DST_NODE,
        // 无流节点
        EXT_NODE,
    }

    private static final Map<CtlMsgTaskConsumer.Type, SelectNodeStrategy> CONSUMER_STRATEGY_MAP = new ConcurrentHashMap<>();

    static {
        for (SelectNodeStrategy strategy : SelectNodeStrategy.values()) {
            if (strategy.getConsumerType() != null) {
                CONSUMER_STRATEGY_MAP.put(strategy.getConsumerType(), strategy);
            }
        }
    }

    private final int id;
    private final MulticastCtlMsgType ctlMsgType;
    private final EnumSet<NodeType> graftNodeType;
    private final AppConfig.LoadLevel graftNodeLoadLevel;
    private final EnumSet<NodeType> extAddrNodeType;
    private final AppConfig.LoadLevel extAddrNodeLoadLevel;
    private final CtlMsgTaskConsumer.Type consumerType;
    private final boolean needQuerySEAID;

    SelectNodeStrategy(int id, MulticastCtlMsgType ctlMsgType, EnumSet<NodeType> graftNodeType, EnumSet<NodeType> extAddrNodeType,
                       AppConfig.LoadLevel graftNodeLoadLevel, AppConfig.LoadLevel extAddrNodeLoadLevel,
                       CtlMsgTaskConsumer.Type consumerType, boolean needQuerySEAID) {
        this.id = id;
        this.ctlMsgType = ctlMsgType;
        this.graftNodeType = graftNodeType;
        this.extAddrNodeType = extAddrNodeType;
        this.graftNodeLoadLevel = graftNodeLoadLevel;
        this.extAddrNodeLoadLevel = extAddrNodeLoadLevel;
        this.consumerType = consumerType;
        this.needQuerySEAID = needQuerySEAID;
    }

    public static SelectNodeStrategy getSelectNodeStrategy(int id) {
        return Arrays.stream(SelectNodeStrategy.values())
                .filter(selectNodeStrategy -> id == selectNodeStrategy.id)
                .findAny().orElse(UNDEFINE);
    }

    public static SelectNodeStrategy getSelectNodeStrategy(CtlMsgTaskConsumer.Type consumerType) {
        return CONSUMER_STRATEGY_MAP.getOrDefault(consumerType, UNDEFINE);
    }

    public int getId() {
        return id;
    }

    public MulticastCtlMsgType getCtlMsgType() {
        return ctlMsgType;
    }

    public CtlMsgTaskConsumer.Type getConsumerType() {
        return consumerType;
    }

    public boolean getNeedQuerySEAID() {
        return needQuerySEAID;
    }

    public AppConfig.LoadLevel getLoadLevel(SelectType selectType) {
        if (Objects.equals(SelectType.DST_NODE, selectType)) {
            return graftNodeLoadLevel;
        }
        if (Objects.equals(SelectType.EXT_NODE, selectType)) {
            return extAddrNodeLoadLevel;
        }
        return AppConfig.LoadLevel.DIRECT;
    }

    public boolean isLastStrategy(LinkedList<SelectNodeStrategy> selectNodeStrategies) {
        SelectNodeStrategy lastStrategy = selectNodeStrategies.getLast();
        // 最后一个策略
        return this.id == lastStrategy.getId();
    }

    public boolean needStream() {
        return isDstNodeNeedStream() || isExtNodeNeedStream();
    }

    public boolean needStream(SelectType selectType) {
        if (Objects.equals(SelectType.DST_NODE, selectType)) {
            return isDstNodeNeedStream();
        }
        if (Objects.equals(SelectType.EXT_NODE, selectType)) {
            return isExtNodeNeedStream();
        }
        return needStream();
    }

    private boolean isDstNodeNeedStream() {
        return contains(graftNodeType, NodeType.STREAM);
    }

    private boolean isExtNodeNeedStream() {
        return contains(extAddrNodeType, NodeType.STREAM);
    }

    public boolean isLittleNode(SelectType selectType) {
        if (Objects.equals(SelectType.DST_NODE, selectType)) {
            return isDstLittleNode();
        }
        if (Objects.equals(SelectType.EXT_NODE, selectType)) {
            return isExtLittleNode();
        }
        return false;
    }

    private boolean isDstLittleNode() {
        return contains(graftNodeType, NodeType.LITTLE_PE);
    }

    private boolean isExtLittleNode() {
        return contains(extAddrNodeType, NodeType.LITTLE_PE);
    }

    public boolean isSource(SelectType selectType) {
        if (Objects.equals(SelectType.DST_NODE, selectType)) {
            return isDstNodeSource();
        }
        if (Objects.equals(SelectType.EXT_NODE, selectType)) {
            return isExtNodeSource();
        }
        return false;
    }

    public boolean isDstAndExtNodeEquals() {
        return Objects.equals(this, DIRECT) || Objects.equals(this, SOURCE) || Objects.equals(this, LITTLE_NODE_REQUEST);
    }

    private boolean isDstNodeSource() {
        return contains(graftNodeType, NodeType.SOURCE_PE);
    }

    private boolean isExtNodeSource() {
        return contains(extAddrNodeType, NodeType.SOURCE_PE);
    }

    private boolean contains(Set<NodeType> nodeTypes, NodeType expectType) {
        return nodeTypes.contains(expectType);
    }
}
