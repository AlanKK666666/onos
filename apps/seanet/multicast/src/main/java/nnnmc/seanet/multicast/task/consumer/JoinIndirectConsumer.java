package nnnmc.seanet.multicast.task.consumer;


public class JoinIndirectConsumer extends ReselectNodeConsumer {

    @Override
    public Type getConsumerType() {
        return Type.JOIN_INDIRECT;
    }

}