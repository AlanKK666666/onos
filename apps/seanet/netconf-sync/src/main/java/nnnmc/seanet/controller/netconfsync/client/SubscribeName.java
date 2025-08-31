package nnnmc.seanet.controller.netconfsync.client;

import org.onosproject.net.netconf.rpc.Namespace;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <pre>
 *  netconf 订阅常量信息
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 3.0.0.0
 **/
public enum SubscribeName {

    /**
     * 订阅pof设备信息的订阅名称
     */
    POF_DEVICE("pof-device", Namespace.POF_DEVICE),
    /**
     * 小节点带宽信息的订阅名称
     */
    LN_BANDWIDTH("ln-bandwidth", Namespace.LN_BADNWIDTH),
    /**
     * 集束IP的订阅名称
     */
    CLUSTER_IP("cluster-ip", Namespace.CLUSTER_IP);

    /**
     * 订阅名称
     */
    private String subscribeName;

    /**
     * 订阅的命名空间
     */
    private String namespace;

    /**
     * constructor
     *
     * @param name          subscribe name
     * @param namespace     subscribe namespace
     */
    SubscribeName(String name, String namespace) {
        this.subscribeName = name;
        this.namespace = namespace;
    }

    public String getSubscribeName() {
        return subscribeName;
    }

    public String getNamespace() {
        return namespace;
    }

    /**
     * 根据订阅的key获取订阅名称枚举
     *
     * @param key   订阅key
     * @return      订阅名称
     */
    public static SubscribeName getSubscribe(String key) {
        for (SubscribeName name : values()) {
            if (name.getSubscribeName().equalsIgnoreCase(key)) {
                return name;
            }
        }
        throw new IllegalArgumentException("unsupport key for subscribe name=" + key);
    }

    /**
     * 获取默认的需要订阅的名称
     *
     * @return  默认订阅的名称列表
     */
    public static List<SubscribeName> getDefaultSubscribeNames() {
        return Arrays.stream(values()).collect(Collectors.toList());
    }
}
