package nnnmc.seanet.controller.iproute.bean;

/**
 * @author puhaiyang
 * @since 2024/1/12 22:13
 * PingTask
 */
public enum PofPortState {
    /**
     * 1:no physical link present
     */
    LINK_DOWN(1 << 0),
    /**
     * 2:port is blocked
     */
    BLOCKED(1 << 1),
    /**
     * 4:live for fast failover group
     */
    LIVE(1 << 2);

    /**
     * state
     */
    private final int state;

    PofPortState(int state) {
        this.state = state;
    }

    public int getState() {
        return state;
    }

    public String stateStr() {
        return String.valueOf(state);
    }
}
