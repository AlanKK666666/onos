package org.onosproject.net.netconf.rpc;

/**
 * <pre>
 *  netconf 操作枚举，包含协议中的基本操作，以及基于seanet能力扩展的操作
 * <pre/>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 **/
public enum Operation {

    GET("get", Namespace.BASE, Capability.BASE),
    GET_CONFIG("get-config", Namespace.BASE, Capability.BASE),
    EDIT_CONFIG("edit-config", Namespace.BASE, Capability.BASE),
    SYNC_STATUS("sync-status", Capability.SEANET.toString(), Capability.SEANET),
    CLOSE_SESSION("close-session", Namespace.BASE, Capability.BASE),
    KILL_SESSION("kill-session", Namespace.BASE, Capability.BASE),
    CREATE_SUBSCRIPTION("create-subscription", Namespace.NOTIFICATION, Capability.NOTIFICATION)
    ;

    /**
     * 操作名称
     */
    private String name;
    /**
     * 该操作所属的命名空间
     */
    private String namesapce;
    /**
     * 该操作所属的能力集
     */
    private Capability capability;

    private Operation(String name, String namesapce, Capability capability) {
        this.name = name;
        this.namesapce = namesapce;
        this.capability = capability;
    }

    /**
     * 根据名词获取操作
     *
     * @param name  netconf rpc的操作名词
     * @return  返回对应的操作，如果不存在则抛出 {@link IllegalArgumentException}
     */
    public static Operation getOperation(String name) {
        for (Operation op : values()) {
            if (op.name.equalsIgnoreCase(name)) {
                return op;
            }
        }
        throw new IllegalArgumentException("unsupport operation:" + name);
    }

    public String getName() {
        return name;
    }

    public String getNamesapce() {
        return namesapce;
    }

    public Capability getCapability() {
        return capability;
    }
}
