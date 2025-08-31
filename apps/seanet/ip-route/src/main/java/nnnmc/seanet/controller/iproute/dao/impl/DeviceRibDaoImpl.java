package nnnmc.seanet.controller.iproute.dao.impl;

import com.google.common.collect.Lists;
import nnnmc.seanet.common.util.CommonUtil;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.bean.StoreType;
import nnnmc.seanet.controller.iproute.dao.DeviceRibDao;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.IpAddress;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.onosproject.store.service.mongo.DocumentEventListener;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author puhaiyang
 * @since 2023/11/14 17:34
 * DeviceRibDAO
 */
@Component(immediate = true)
public class DeviceRibDaoImpl implements DeviceRibDao {
    private final Logger log = LoggerFactory.getLogger(getClass());

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected IDatabase iDatabase;

    /**
     * collectionName,tableName
     */
    private final String collectionName = "rib_table";

    @Activate
    public void activate() {
        log.info("DeviceRibDao activate start");
        iDatabase.createIndex(collectionName, Lists.newArrayList("deviceId", "prefix", "sourceCode"), true);
        log.info("DeviceRibDao activate end");
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        log.info("DeviceRibDao deactivated");
    }

    /**
     * 获取网关总数(distinct)
     *
     * @param deviceId deviceId
     * @return total
     */
    @Override
    public long getGatewayTotal(DeviceId deviceId) {
        return getRibList(deviceId).stream().map(RibEntry::nextHop).filter(Objects::nonNull).collect(Collectors.toSet()).size();
    }

    /**
     * getGatewayList
     *
     * @param deviceId id
     * @return gateway ip list
     */
    @Override
    public Set<IpAddress> getGatewayList(DeviceId deviceId) {
        Map<String, Object> filter = new HashMap<>();
        filter.put("deviceId", deviceId.toString());
        List<Map<String, Object>> resultList = iDatabase.query(collectionName, filter);
        Set<IpAddress> ipAddressList = new HashSet<>();
        for (Map<String, Object> stringObjectMap : resultList) {
            String nextHopStr = CommonUtil.getStringValue(stringObjectMap.get("nextHop"));
            if (StringUtils.isNotBlank(nextHopStr)) {
                try {
                    ipAddressList.add(IpAddress.valueOf(nextHopStr));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        return ipAddressList;
    }


    @Override
    public Set<IpAddress> getGatewayListByPage(DeviceId deviceId, int start, int end) {
        //TODO support pagination
        List<RibEntry> ribList = getRibList(deviceId);
        return ribList.stream().map(RibEntry::nextHop).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    @Override
    public List<RibEntry> getRibList(DeviceId deviceId) {
        Map<String, Object> filter = new HashMap<>(16);
        if (deviceId != null) {
            filter.put("deviceId", deviceId.toString());
        }
        return RibEntry.listOf(iDatabase.query(collectionName, filter));
    }


    @Override
    public List<RibEntry> getRibListByDeviceAndNextHop(DeviceId deviceId, IpAddress nextHop) {
        Map<String, Object> filter = new HashMap<>(16);
        filter.put("deviceId", deviceId.toString());
        filter.put("nextHop", nextHop.toString());
        return RibEntry.listOf(iDatabase.query(collectionName, filter));
    }


    @Override
    public StoreType add(RibEntry entry) {
        List<Map<String, Object>> list = iDatabase.query(collectionName, entry.toRibIdentitiyMap());
        if (CollectionUtils.isNotEmpty(list)) {
            //already exist,do delete
            delete(entry);
            //insert
            insert(entry);
            return StoreType.UPDATED;
        } else {
            //insert
            insert(entry);
            return StoreType.INSERT;
        }
    }

    @Override
    public void insert(RibEntry entry) {
        iDatabase.insert(collectionName, entry.toMap());
        log.info("insert ribEntry={}", entry);
    }


    @Override
    public void delete(RibEntry entry) {
        iDatabase.delete(collectionName, entry.toRibIdentitiyMap());
        log.info("delete ribEntry={}", entry);
    }

    @Override
    public RibEntry find(RibEntry entry) {
        List<Map<String, Object>> list = iDatabase.query(collectionName, entry.toMap());
        if (CollectionUtils.isNotEmpty(list)) {
            List<RibEntry> ribEntryList = RibEntry.listOf(list);
            if (ribEntryList.size() == 1) {
                return ribEntryList.get(0);
            } else if (ribEntryList.size() > 1) {
                log.error("find more than 1 ribEntry,use first entry,list={}", ribEntryList.toArray());
                return ribEntryList.get(0);
            } else {
                log.error("ribEntry is empty");
            }
        }
        return null;
    }

    @Override
    public void addListener(DocumentEventListener listener) {
        iDatabase.addListener(collectionName, listener);
    }

    @Override
    public void removeListener(DocumentEventListener listener) {
        iDatabase.removeListener(collectionName, listener);
    }
}
