package nnnmc.seanet.controller.iproute.service.impl;

import com.fasterxml.jackson.databind.node.ObjectNode;
import nnnmc.seanet.controller.iproute.service.RibService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.cfg.ConfigListener;
import org.onosproject.cfg.ConfigService;
import org.onosproject.net.device.DeviceInfoService;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.intf.InterfaceAdminService;
import org.onosproject.net.intf.InterfaceOperationService;
import org.onosproject.net.intf.InterfaceService;
import org.osgi.service.component.ComponentContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.easymock.EasyMock.anyObject;
import static org.easymock.EasyMock.anyString;
import static org.easymock.EasyMock.createMock;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.expectLastCall;
import static org.easymock.EasyMock.replay;

/**
 * @author puhaiyang
 * @since 2024/3/11 20:16
 */
@RunWith(EasyMockRunner.class)
public class AppConfigServiceTest {
    private Logger logger;
    @Mock
    private ConfigService configService;

    @Mock
    private RibService ribService;

    @Mock
    private InterfaceAdminService intfAdminService;

    @Mock
    private InterfaceService intfService;

    @Mock
    private InterfaceOperationService intfOperService;

    @Mock
    private DeviceInfoService deviceInfoService;

    @Mock
    private DeviceService deviceService;

    @Mock
    private ComponentContext componentContext;

    private AppConfigServiceImpl appConfigService;

    @Before
    public void setUp() throws Exception {
        logger = LoggerFactory.getLogger(AppConfigServiceTest.class);
        appConfigService = new AppConfigServiceImpl();
        appConfigService.configService = configService;
        appConfigService.ribService = ribService;
        appConfigService.intfAdminService = intfAdminService;
        appConfigService.intfService = intfService;
        appConfigService.intfOperService = intfOperService;
        appConfigService.deviceInfoService = deviceInfoService;
        appConfigService.deviceService = deviceService;
    }

    @Test
    public void testActivate() {
        replayAll();
        appConfigService.activate(componentContext);
    }

    @Test
    public void testDeactivate() {
        configService.removeConfigListener(anyString(), anyObject(ConfigListener.class));
        expectLastCall().once();
        replayAll();

        appConfigService.deactivate(componentContext);
    }


    @Test
    public void testInit() {
        ObjectNode configNode = createMock(ObjectNode.class);
        expect(configService.getConfig(anyString())).andReturn(configNode).once();

        configService.addConfigListener(anyString(), anyObject(ConfigListener.class));
        expectLastCall().once();
        replayAll();

        appConfigService.init();
    }
    private void replayAll() {
        replay(configService, ribService, intfAdminService, intfService, intfOperService, deviceInfoService, deviceService, componentContext);
    }

}
