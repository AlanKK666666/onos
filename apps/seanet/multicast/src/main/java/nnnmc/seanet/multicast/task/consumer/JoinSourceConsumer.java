package nnnmc.seanet.multicast.task.consumer;


public class JoinSourceConsumer extends ReselectNodeConsumer {

    @Override
    public Type getConsumerType() {
        return Type.SOURCE;
    }
    
}
