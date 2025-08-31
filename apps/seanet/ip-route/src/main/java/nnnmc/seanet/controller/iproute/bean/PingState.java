package nnnmc.seanet.controller.iproute.bean;

/**
 * @author puhaiyang
 * @since 2024/1/10 10:17
 * PingState
 */
public enum PingState {
    /**
     * INIT:0
     */
    INIT(0),
    /**
     * REQ_OUT:1
     */
    REQ_OUT(1),
    /**
     * REQ_PKT_IN:2
     */
    REQ_PKT_IN(2),
    /**
     * REPLY_OUT:3
     */
    REPLY_OUT(3),
    /**
     * REPLY_PKT_IN:4
     */
    REPLY_PKT_IN(4);

    /**
     * ping-state
     */
    private final int state;

    PingState(int state) {
        this.state = state;
    }

    public int getState() {
        return state;
    }

    public static PingState valueOf(int state) {
        PingState[] values = PingState.values();
        for (PingState item : values) {
            if (item.state == state) {
                return item;
            }
        }
        return null;
    }
}
