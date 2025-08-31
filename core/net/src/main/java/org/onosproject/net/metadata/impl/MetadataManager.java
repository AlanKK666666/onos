package org.onosproject.net.metadata.impl;

import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.metadata.MetadataProvider;
import org.onosproject.net.metadata.MetadataProviderService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.impl.FlowRuleManagerNew;

import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.onosproject.net.provider.AbstractProviderRegistry;
import org.onosproject.net.metadata.MetadataProviderRegistry;
import org.onosproject.net.provider.AbstractProviderService;

import org.onosproject.net.metadata.MetadataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component(
        immediate = true,
        service = {
                MetadataService.class,
                MetadataProviderRegistry.class
        }
)
public class MetadataManager extends AbstractProviderRegistry<MetadataProvider,MetadataProviderService>
        implements MetadataService, MetadataProviderRegistry {

    private static final Logger log = LoggerFactory.getLogger(FlowRuleManagerNew.class);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Activate
    public void activate(ComponentContext context){

        log.info("MetadataManager started");
    }

    @Deactivate
    public void deactivate() {

        log.info("MetadataManager stoped");
    }


    @Override
    public void applyMetadata(DeviceId deviceId, int offset, byte[] metadata)
    {
        Device device = deviceService.getDevice(deviceId);
        if (device == null) {
            log.error("Can't find this device to send metadata message.");
            return;
        }
        MetadataProvider provider = getProvider(deviceId);
        if(provider != null){
            provider.applyMetadata(deviceId,offset,metadata);
        } else {
            log.error("Can't find multipart provider for provider id:{}.", device.providerId());
        }
    }

    @Override
    protected MetadataProviderService createProviderService(MetadataProvider provider) {
        return new InternalMetadataProviderService(provider);
    }

    private class InternalMetadataProviderService
     extends AbstractProviderService<MetadataProvider> implements MetadataProviderService{
        protected  InternalMetadataProviderService(MetadataProvider provider){
            super(provider);
        }
    }
}
