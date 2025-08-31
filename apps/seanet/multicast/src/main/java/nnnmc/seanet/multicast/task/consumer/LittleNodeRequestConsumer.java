package nnnmc.seanet.multicast.task.consumer;


public class LittleNodeRequestConsumer extends ReselectNodeConsumer {

    @Override
    public Type getConsumerType() {
        return Type.LITTLE_NODE_REQUEST;
    }

}
