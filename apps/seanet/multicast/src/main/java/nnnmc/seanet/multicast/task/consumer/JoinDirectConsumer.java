package nnnmc.seanet.multicast.task.consumer;


public class JoinDirectConsumer  extends ReselectNodeConsumer {

    @Override
    public Type getConsumerType() {
        return Type.JOIN_DIRECT;
    }
}
