package nnnmc.seanet.controller;

import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.util.ExternalResourceReleasable;

public class PipelineFactory implements ChannelPipelineFactory, ExternalResourceReleasable {

    public PipelineFactory() {
        super();
    }

    @Override
    public ChannelPipeline getPipeline() throws Exception {
        ChannelHandler handler = new ChannelHandler();

        ChannelPipeline pipeline = Channels.pipeline();

        pipeline.addLast("ofmessagedecoder", new OFMessageDecoder());
        pipeline.addLast("ofmessageencoder", new OFMessageEncoder());

        pipeline.addLast("handler", handler);
        return pipeline;
    }

    @Override
    public void releaseExternalResources() {

    }
}
