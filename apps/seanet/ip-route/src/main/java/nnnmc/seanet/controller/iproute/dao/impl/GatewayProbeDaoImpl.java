package nnnmc.seanet.controller.iproute.dao.impl;

import com.google.common.collect.Lists;
import nnnmc.seanet.controller.iproute.bean.GatewayProbe;
import nnnmc.seanet.controller.iproute.dao.GatewayProbeDao;
import org.onlab.packet.IpAddress;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

/**
 * @author puhaiyang
 * @since 2023/12/01 10:00
 * GatewayProbeDaoImpl
 */
@Component(immediate = true)
public class GatewayProbeDaoImpl implements GatewayProbeDao {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IDatabase iDatabase;
    /**
     * collectionName,tableName
     */
    private final String collectionName = "gateway_probe_table";

    @Activate
    public void activate(ComponentContext context) {
        log.info("gatewayProbeDao activate");
        iDatabase.createIndex(collectionName, Lists.newArrayList("deviceId"));
    }

    @Override
    public GatewayProbe get(DeviceId deviceId, IpAddress ipAddress) {
        GatewayProbe gatewayProbe = new GatewayProbe(deviceId, ipAddress);
        List<Map<String, Object>> list = iDatabase.query(collectionName, gatewayProbe.toIdentitiyMap());
        Map<String, Object> map = list.stream().findFirst().orElse(null);
        return GatewayProbe.valueOf(map);
    }

    @Override
    public long update(GatewayProbe gatewayProbe) {
        //TODO batch update
        return iDatabase.update(collectionName, gatewayProbe.toIdentitiyMap(), gatewayProbe.toMap());
    }

    @Override
    public boolean add(GatewayProbe gatewayProbe) {
        return iDatabase.insert(collectionName, gatewayProbe.toMap());
    }

    @Override
    public long del(GatewayProbe gatewayProbe) {
        log.debug("del,gatewayProbe={}", gatewayProbe.toString());
        return iDatabase.delete(collectionName, gatewayProbe.toIdentitiyMap());
    }
}
