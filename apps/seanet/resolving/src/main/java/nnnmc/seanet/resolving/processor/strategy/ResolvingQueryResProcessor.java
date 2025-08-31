package nnnmc.seanet.resolving.processor.strategy;

import nnnmc.seanet.resolving.bean.ResolvingQueryRes;
import nnnmc.seanet.resolving.bean.ResolvingRes;
import nnnmc.seanet.resolving.dao.DeviceIpaddressDAO;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * @author puhaiyang
 * @since 2022/12/6 9:51
 * resolvingQueryResProcessor
 */
public class ResolvingQueryResProcessor implements ResProcessStrategy {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public void process(DeviceId deviceId, ResolvingRes resolvingRes) {
        ResolvingQueryRes resolvingQueryRes = (ResolvingQueryRes) resolvingRes;
        log.info("resolving query response,status={}",resolvingQueryRes.getStatus());
        if (resolvingQueryRes.getStatus() == 1) {
            //分批返回的结果
            boolean hasMore = resolvingQueryRes.getMore() == 1;
            int reqId = resolvingQueryRes.getRequestId();
            log.debug("debug reqId:{} more:{} num:{}", resolvingQueryRes.getRequestId(), resolvingQueryRes.getMore(), resolvingQueryRes.getNum());
            //本次返回的地址结果
            List<IpAddress> addressList = getAddressList(resolvingQueryRes);
            //考虑可能有分批数据，需要将数据先缓存起来
            List<IpAddress> queryResultIpList = DeviceIpaddressDAO.addTempDeviceAddressList(deviceId, reqId, addressList);
            if (!hasMore) {
                //无分批数据了，则直接进行替换
                DeviceIpaddressDAO.putNexthopList(deviceId, new ArrayList<>(queryResultIpList));
                //同时删除之前保存的缓存数据
                DeviceIpaddressDAO.clearTempDeviceAddressList(deviceId, reqId);
            }
        } else {
            log.error("[process fail] status:{} reqId:{} timestamp:{}", resolvingQueryRes.getStatus(), resolvingQueryRes.getRequestId(), resolvingQueryRes.getTimestamp());
        }
    }

    private List<IpAddress> getAddressList(ResolvingQueryRes resolvingQueryRes) {
        List<IpAddress> queryResultIpList = new ArrayList<>();
        resolvingQueryRes.getEidNaEntryList().forEach(eidNaEntry -> {
            try {
                //目前仅处理ipv6的地址
                queryResultIpList.add(IpAddress.valueOf(IpAddress.Version.INET6, eidNaEntry.getNa()));
            } catch (Exception e) {
                log.error("[process fail] err:{}", e.getMessage());
                throw new RuntimeException(e);
            }
        });
        return queryResultIpList;
    }
}
