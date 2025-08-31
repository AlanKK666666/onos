package org.onosproject.pof.metadata.impl;

import org.onosproject.net.metadata.MetadataProvider;
import org.onosproject.floodlightpof.protocol.OFType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.provider.AbstractProvider;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.pof.controller.Dpid;
import org.onosproject.pof.controller.PofController;
import org.onosproject.pof.controller.PofSwitch;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.onosproject.floodlightpof.protocol.OFGlbMetadataMod;
import org.onosproject.net.metadata.MetadataProviderService;
import org.onosproject.net.metadata.MetadataProviderRegistry;

import java.util.concurrent.Executors;

import static org.onlab.util.Tools.groupedThreads;
import static org.slf4j.LoggerFactory.getLogger;


@Component(immediate = true)
public class PofMetadataProvider extends AbstractProvider implements MetadataProvider {
    private final Logger log = getLogger(getClass());
    private MetadataProviderService providerService;


    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PofController controller;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MetadataProviderRegistry providerRegistry;
    /**
     * Creates a provider with the supplied identifier.
     *
     * @param id provider id
     */

    public PofMetadataProvider() {
        super(new ProviderId("pof", "org.onosproject.provider.pof"));
    }

    @Activate
    public void activate(ComponentContext context) {
        providerService = providerRegistry.register(this);
        log.info("PofMetadataProvider regist now,{}",providerService.provider().id().toString());
        log.info("Started");
    }

    @Deactivate
    public void deactivate() {
        providerRegistry.unregister(this);
        providerService = null;
        log.info("Stopped");
    }

    @Override
    public void applyMetadata(DeviceId deviceId, int offset, byte[] metadata) {
        Dpid dpid = Dpid.dpid(deviceId.uri());
        PofSwitch sw = controller.getSwitch(dpid);
        if (sw == null) {
            log.warn("Device {} isn't available?", deviceId);
            return;
        }
        OFGlbMetadataMod msg = (OFGlbMetadataMod) sw.factory().getOFMessage(OFType.GLB_METADATA_MOD);
        msg.setOffset((short)offset);
        msg.setGlbMetadata(metadata);
        msg.setMetadataLength((short)metadata.length);
        sw.sendMsg(msg);
    }
}
