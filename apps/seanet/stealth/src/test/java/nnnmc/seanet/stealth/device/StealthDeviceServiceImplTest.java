package nnnmc.seanet.stealth.device;

import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.api.StealthFlowRuleService;
import org.easymock.EasyMockRunner;
import org.easymock.Mock;
import org.easymock.MockType;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.onosproject.net.DeviceId;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class StealthDeviceServiceImplTest {
    @Mock(type = MockType.NICE)
    StealthConfigService stealthConfigService;
    @Mock(type = MockType.NICE)
    StealthFlowRuleService stealthFlowRuleService;


    DeviceId deviceId = DeviceId.deviceId("pof:0000000000000001");

    @Test
    public void test_deviceOnline(){
        StealthDeviceServiceImpl stealthDeviceService = new StealthDeviceServiceImpl(
                stealthConfigService,
                stealthFlowRuleService
        );
        stealthDeviceService.deviceOnline(deviceId);
    }

    @Test
    public void test_deviceOffline(){
        StealthDeviceServiceImpl stealthDeviceService = new StealthDeviceServiceImpl(
                stealthConfigService,
                stealthFlowRuleService
        );
        stealthDeviceService.deviceOffline(deviceId);
    }
}
