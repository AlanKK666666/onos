package nnnmc.seanet.multicast.task.consumer;

public interface CtlMsgTaskConsumer<T, U> {
    enum Type {
        RESEND,
        JOIN_DIRECT,
        JOIN_INDIRECT,
        JOIN_INDIRECT_SOURCE,
        SOURCE,
        LITTLE_NODE_REQUEST,
        GRAFT_FAILED;
    }

    boolean accept(T var1, U var2);
    boolean consumerValid();
    void invalidConsumer();
    boolean isTryMaxTimes();
    Type getConsumerType();

    void changeTryNum(int tryNum);
}
