package nnnmc.seanet.stealth.device;

import nnnmc.seanet.stealth.api.StealthDeviceService;
import nnnmc.seanet.stealth.api.StealthConfigService;
import nnnmc.seanet.stealth.api.StealthFlowRuleService;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class StealthDeviceServiceImpl implements StealthDeviceService {
    private final Logger log = LoggerFactory.getLogger(getClass());

    private final StealthConfigService stealthConfigService;
    private final StealthFlowRuleService stealthFlowRuleService;

    public StealthDeviceServiceImpl(StealthConfigService stealthConfigService,StealthFlowRuleService stealthFlowRuleService){
        this.stealthConfigService = stealthConfigService;
        this.stealthFlowRuleService = stealthFlowRuleService;
    }

    @Override
    public void deviceOffline(DeviceId deviceId) {
        log.info("receive device:{} offline.",deviceId);
        stealthFlowRuleService.offlineDevice(deviceId);
    }

    @Override
    public void deviceOnline(DeviceId deviceId) {

        log.info("receive device:{} online.",deviceId);
        String seaId =  stealthConfigService.getSeaIdByDeviceId(deviceId);
        if (seaId !=null && ! "".equals(seaId)){
            // 设备上线尝试下发所有表项
            stealthFlowRuleService.applyEntryTable20(deviceId,stealthConfigService.getStealthConfigBySeaId(seaId));
            stealthFlowRuleService.applyEntryTable25(deviceId,stealthConfigService.getStealthConfigBySeaId(seaId));
            stealthFlowRuleService.applyEntryTable30(deviceId,stealthConfigService.getStealthConfigBySeaId(seaId));
        }else {
            log.warn("device:{} online but seaId:{} is null", deviceId, seaId);
        }

    }
}
