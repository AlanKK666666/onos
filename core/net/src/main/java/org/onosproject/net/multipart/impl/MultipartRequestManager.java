package org.onosproject.net.multipart.impl;

import org.onosproject.cluster.ClusterService;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.Device;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.multipart.MultipartProviderRegistry;
import org.onosproject.net.multipart.MultipartReqInfo;
import org.onosproject.net.multipart.MultipartRequestService;
import org.onosproject.net.multipart.MultipartProvider;
import org.onosproject.net.multipart.MultipartProviderService;
import org.onosproject.net.provider.AbstractProviderRegistry;
import org.onosproject.net.provider.AbstractProviderService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * support for multipartRequest
 */
@Component(immediate = true, service = { MultipartRequestService.class, MultipartProviderRegistry.class})
public class MultipartRequestManager
        extends AbstractProviderRegistry<MultipartProvider, MultipartProviderService>
        implements MultipartRequestService, MultipartProviderRegistry {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private ApplicationId appId;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceService deviceService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Activate
    public void activate(ComponentContext context) {
        appId = coreService.getAppId(CoreService.CORE_APP_NAME);

        log.debug("multipart core activate.");
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        log.info("deactivate.");
    }

    @Override
    public int sendMultipartReq(MultipartReqInfo reqInfo) {
        checkNotNull(reqInfo, "requestInfo cannot be null");
        return localSend(reqInfo);
    }

    public int localSend(MultipartReqInfo reqInfo) {
        Device device = deviceService.getDevice(reqInfo.sendThrough());
        if (device == null) {
            log.error("Can't find this device to send multipart message.");
            return -1;
        }
        MultipartProvider provider = getProvider(device.providerId());
        if (provider != null) {
            return provider.sendMultipartReq(reqInfo);
        }
        log.error("Can't find multipart provider for provider id:{}.", device.providerId());
        return -1;
    }

    @Override
    protected MultipartProviderService createProviderService(MultipartProvider provider) {
        return new InternalMultipartProviderService(provider);
    }

    private class InternalMultipartProviderService extends AbstractProviderService<MultipartProvider> implements MultipartProviderService {

        protected InternalMultipartProviderService(MultipartProvider provider) {
            super(provider);
        }

    }
}
