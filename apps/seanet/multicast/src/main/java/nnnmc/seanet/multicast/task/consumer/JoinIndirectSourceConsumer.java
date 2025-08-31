package nnnmc.seanet.multicast.task.consumer;


public class JoinIndirectSourceConsumer extends ReselectNodeConsumer {

    @Override
    public CtlMsgTaskConsumer.Type getConsumerType() {
        return Type.JOIN_INDIRECT_SOURCE;
    }
    
}
