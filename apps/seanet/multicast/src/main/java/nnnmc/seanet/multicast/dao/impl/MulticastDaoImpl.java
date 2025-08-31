package nnnmc.seanet.multicast.dao.impl;

import com.google.common.collect.Maps;
import com.mongodb.bulk.BulkWriteResult;
import com.mongodb.client.model.DeleteOneModel;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.InsertOneModel;
import com.mongodb.client.model.UpdateOneModel;
import com.mongodb.client.model.Updates;
import com.mongodb.client.model.WriteModel;
import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.constant.MulticastTable;
import nnnmc.seanet.multicast.dao.MulticastDao;
import nnnmc.seanet.multicast.utils.BeanUtil;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.time.StopWatch;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.onlab.packet.Ip6Address;
import org.onosproject.db.IDatabase;
import org.onosproject.db.IKeyValueStore;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;


/**
 * 持久化层，提供数据的增删查改功能
 */
public class MulticastDaoImpl implements MulticastDao {
    private final Logger log = LoggerFactory.getLogger(getClass());

    protected IDatabase database;

    private final MulticastCacheDaoImpl seaIdInfoCache = MulticastCacheDaoImpl.getInstance();

    private final ConcurrentLinkedQueue<WriteModel<Document>> writeModels = new ConcurrentLinkedQueue<>();
    private final AtomicInteger writeModelSize = new AtomicInteger();

    private MulticastDaoImpl() {
    }

    private static class SingleTonHolder {
        private static final MulticastDaoImpl INSTANCE = new MulticastDaoImpl();
    }

    public static MulticastDao init(IDatabase database, IKeyValueStore keyValueStore) {
        MulticastDaoImpl.SingleTonHolder.INSTANCE.database = database;

        MulticastCacheDaoImpl.init(database, keyValueStore);

        return getInstance();
    }

    public static MulticastDaoImpl getInstance() {
        return MulticastDaoImpl.SingleTonHolder.INSTANCE;
    }

    private static Map<String, Object> getDeviceSeaIdFilter(DeviceId deviceId, SeaId seaId) {
        Map<String, Object> filter = new HashMap<>();
        if (Objects.nonNull(deviceId)) {
            filter.put(MulticastTable.SeaIdInfoField.DEVICE_ID, deviceId.toString());
        }
        if (Objects.nonNull(seaId)) {
            filter.put(MulticastTable.SeaIdInfoField.SEA_ID, seaId.toString());
        }
        return filter;
    }

    @Override
    public void initDatabase() {
        String[] indexFields = {MulticastTable.SeaIdInfoField.SEA_ID, MulticastTable.SeaIdInfoField.DEVICE_ID};
        database.createIndex(MulticastTable.MULTICAST_SEAID_INFO, List.of(indexFields), true);
    }

    public boolean dataWriteFinish() {
        log.info("remain {} operations to write", writeModelSize.get());
        return CollectionUtils.isEmpty(writeModels);
    }

    private void addOperation(DeviceId deviceId, WriteModel<Document> operationModel) {
        writeModels.add(operationModel);
        writeModelSize.incrementAndGet();
    }

    @Override
    public void asyncRunBulkWrite() {
        AtomicInteger batchSize = new AtomicInteger(Math.min(AppConfig.getMongodbBulkSubmitSize(), writeModelSize.get()));
        if (batchSize.get() < 0) {
            log.warn("get batchSize:{}", batchSize);
            return;
        } else {
            log.trace("get batchSize:{}", batchSize);
        }
        if (batchSize.get() <= 0) {
            return;
        }
        writeModelSize.accumulateAndGet(batchSize.get(), (currentNum, data) -> {
            if (currentNum < data) {
                log.warn("current writeModelSize:{}, batchSize:{}", currentNum, batchSize);
                batchSize.set(currentNum);
                return 0;
            }
            return currentNum - data;
        });
        if (batchSize.get() <= 0) {
            return;
        }
        log.debug("get batchSize:{}", batchSize);
        asyncRunBulkWrite(batchSize, writeModels);
    }

    private void asyncRunBulkWrite(AtomicInteger batchSize, Queue<WriteModel<Document>> operations) {
        if (batchSize.get() <= 0 || CollectionUtils.isEmpty(operations)) {
            return;
        }
        List<WriteModel<Document>> batchList;
        // synchronized (operations) {
        if (CollectionUtils.isEmpty(operations)) {
            return;
        }
        int batchNum = batchSize.get();
        batchList = new ArrayList<>(batchNum);
        for (int i = 0; i < batchNum; i++) {
            //将删除的值放到list中批量操作
            WriteModel<Document> writeModel = operations.poll();
            if (Objects.isNull(writeModel)) {
                log.warn("get writeModel null, batchSize:{}, i:{}", batchSize, i);
                continue;
            }
            batchList.add(writeModel);
        }
        if (CollectionUtils.isEmpty(batchList)) {
            log.info("current dont have operation to write");
            return;
        }
        try {
            StopWatch stopWatch = new StopWatch();
            log.debug("start to write:{}", batchNum);
            stopWatch.start();
            BulkWriteResult result = database.bulkWrite(MulticastTable.MULTICAST_SEAID_INFO, batchList);
            stopWatch.stop();
            log.debug("{} operations spent:{}ms", batchNum, stopWatch.getTime());
            logResult(result);
        } catch (Exception e) {
            log.error("runBulkWrite err.batchList:{} err:{}", batchList, e.toString());
        }
    }

    private void logResult(BulkWriteResult result) {
        if (Objects.isNull(result)) {
            log.warn("bulkWrite return null");
            return;
        }
        int insertedCount = result.getInsertedCount();
        int deletedCount = result.getDeletedCount();
        int modifiedCount = result.getModifiedCount();
        log.info("insertedCount: {}, deletedCount:{}, modifiedCount:{}", insertedCount, deletedCount, modifiedCount);
    }

    private void insert(MulticastSeaIdInfo seaIdInfo) {
        if (!MsgUtil.checkSeaIdValid(seaIdInfo)) {
            log.warn("seaId invalid");
            return;
        }
        InsertOneModel<Document> insertModel = new InsertOneModel<>(new Document(seaIdInfo.toDBMap()));
        addOperation(seaIdInfo.getDeviceId(), insertModel);
    }

    private void delete(DeviceId deviceId, Map<String, Object> filter) {
        if (MapUtils.isEmpty(filter)) {
            log.warn("filter invalid");
            return;
        }
        DeleteOneModel<Document> deleteModel = new DeleteOneModel<>(newEqFilter(filter));
        addOperation(deviceId, deleteModel);
    }

    private void update(DeviceId deviceId, Map<String, Object> filter, Map<String, Object> update) {
        if (MapUtils.isEmpty(update)) {
            log.warn("update map is empty");
            return;
        }
        List<Bson> updates = update.entrySet().parallelStream()
                .map(entry -> Updates.set(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());

        update(deviceId, newEqFilter(filter), Updates.combine(updates));
    }

    private void update(DeviceId deviceId, Bson filter, Bson update) {
        if (Objects.isNull(filter) || Objects.isNull(update)) {
            log.warn("update param invalid");
            return;
        }
        UpdateOneModel<Document> updateModel = new UpdateOneModel<>(filter, update);

        addOperation(deviceId, updateModel);
    }

    @Override
    public void loadAllSeaIdInfoFromDb() {
        clearSeaIdInfoCache();
        List<MulticastSeaIdInfo> seaIdInfos = queryAllSeaIdInfoByDb();

        seaIdInfos.forEach(seaIdInfoCache::addSeaIdInfo);
    }

    @Override
    public void loadAllSeaIdInfoFromDb(DeviceId deviceId) {
        List<MulticastSeaIdInfo> seaIdInfos = queryAllSeaIdInfoByDb(deviceId);
        seaIdInfos.forEach(seaIdInfoCache::addSeaIdInfo);
    }

    @Override
    public void clearSeaIdInfoCache() {
        seaIdInfoCache.clearAllSeaIdInfo();
    }

    @Override
    public Collection<MulticastSeaIdInfo> queryAllSeaIdInfo() {
        return seaIdInfoCache.queryAllSeaIdInfo();
    }

    @Override
    public Collection<MulticastSeaIdInfo> queryAllSeaIdInfo(DeviceId deviceId) {
        return seaIdInfoCache.queryAllSeaIdInfo()
                .stream().filter(Objects::nonNull)
                .filter(seaIdInfo -> seaIdInfo.getDeviceId().equals(deviceId))
                .collect(Collectors.toList());
    }

    @Override
    public MulticastSeaIdInfo querySeaIdInfo(DeviceId deviceId, SeaId seaId) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId)) {
            log.warn("param invalid");
            return null;
        }
        return seaIdInfoCache.querySeaIdInfo(deviceId, seaId);
    }

    private List<MulticastSeaIdInfo> queryAllSeaIdInfoByDb() {
        return queryAllSeaIdInfoByDb(null);
    }

    private List<MulticastSeaIdInfo> queryAllSeaIdInfoByDb(DeviceId deviceId) {
        Map<String, Object> filter = getDeviceSeaIdFilter(deviceId, null);
        List<Map<String, Object>> ret = database.query(MulticastTable.MULTICAST_SEAID_INFO, filter);

        if (CollectionUtils.isEmpty(ret)) {
            log.info("dont exist any seaIdInfo in DB for device:{}", deviceId);
            return Collections.emptyList();
        }
        log.info("{} query {} seaIdInfo in DB", deviceId, ret.size());
        return ret.stream()
                .filter(MapUtils::isNotEmpty)
                .map(seaIdMap -> BeanUtil.mapToSeaIdInfo(seaIdMap).orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public boolean updateMulticastState(DeviceId deviceId, SeaId seaId, MulticastState newState, MulticastState originState) {
        if (Objects.equals(originState, newState)) {
            return false;
        }
        boolean result = seaIdInfoCache.updateMulticastState(deviceId, seaId, newState, originState);
        if (result) {
            Map<String, Object> filter = getDeviceSeaIdFilter(deviceId, seaId);
            Map<String, Object> update = new HashMap<>();
            update.put(MulticastTable.SeaIdInfoField.MULTICAST_STATE, newState.toString());

            update(deviceId, filter, update);
        }
        return result;
    }

    @Override
    public boolean updateTreeLevel(DeviceId deviceId, SeaId seaId, int treeLevel) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId)) {
            log.warn("param invalid");
            return false;
        }
        boolean result = seaIdInfoCache.updateTreeLevel(deviceId, seaId, treeLevel);
        if (result) {
            Map<String, Object> filter = getDeviceSeaIdFilter(deviceId, seaId);
            Map<String, Object> update = new HashMap<>();
            update.put(MulticastTable.SeaIdInfoField.TREE_LEVEL, treeLevel);

            update(deviceId, filter, update);
        }
        return result;
    }

    @Override
    public boolean addSeaIdInfo(MulticastSeaIdInfo seaIdInfo) {
        if (!MsgUtil.checkSeaIdValid(seaIdInfo)) {
            log.warn("seaId invalid");
            return false;
        }
        boolean result = seaIdInfoCache.addSeaIdInfo(seaIdInfo);
        if (result) {
            // result = database.insert(MulticastTable.MULTICAST_SEAID_INFO, seaIdInfo.toDBMap());
            insert(seaIdInfo);
        } else {
            log.info("exist this seaIdInfo, update");
            MulticastSeaIdInfo oldInfo = seaIdInfoCache.querySeaIdInfo(seaIdInfo.getDeviceId(), seaIdInfo.getSeaId());
            if (Objects.nonNull(oldInfo)) {
                seaIdInfo.addDownStream(oldInfo.getDownStreamInfos().values());
            }
            updateSeaIdInfo(seaIdInfo);
        }
        return result;
    }

    @Override
    public boolean updateSeaIdInfo(MulticastSeaIdInfo newSeaIdInfo) {
        if (!MsgUtil.checkSeaIdValid(newSeaIdInfo)) {
            log.warn("seaId invalid");
            return false;
        }
        boolean result = seaIdInfoCache.updateSeaIdInfo(newSeaIdInfo);
        if (result) {
            Map<String, Object> filter = getDeviceSeaIdFilter(newSeaIdInfo.getDeviceId(), newSeaIdInfo.getSeaId());

            update(newSeaIdInfo.getDeviceId(), filter, newSeaIdInfo.toDBMap());
        }
        return result;
    }

    @Override
    public boolean removeSeaIdInfo(DeviceId deviceId, SeaId seaId) {
        boolean result = seaIdInfoCache.removeSeaIdInfo(deviceId, seaId);
        Map<String, Object> filter = getDeviceSeaIdFilter(deviceId, seaId);

        if (result) {
            delete(deviceId, filter);
        }
        return result;
    }

    @Override
    public void removeSeaIdInfoCache(DeviceId deviceId) {
        seaIdInfoCache.removeSeaIdInfoCache(deviceId);
    }

    @Override
    public boolean updateUpStream(DeviceId deviceId, SeaId seaId, MulticastNode upStream) {
        boolean result = seaIdInfoCache.updateUpStream(deviceId, seaId, upStream);
        if (result) {
            Map<String, Object> filter = getDeviceSeaIdFilter(deviceId, seaId);
            Map<String, Object> update = BeanUtil.upStreamToMap(upStream);

            update(deviceId, filter, update);
        }
        return result;
    }

    @Override
    public boolean addDownStream(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream) {
        boolean result = seaIdInfoCache.addDownStream(deviceId, seaId, downStream);
        if (result) {
            Map<String, Object> filter = getDeviceSeaIdFilter(deviceId, seaId);

            Bson eqFilter = newEqFilter(filter);

            Map<String, Object> downStreamToMap = BeanUtil.downStreamToMap(downStream);
            Bson update = Updates.addToSet(MulticastTable.SeaIdInfoField.DOWN_STREAM_INFOS, downStreamToMap);

            update(deviceId, eqFilter, update);
        }
        return result;
    }

    private Bson newEqFilter(Map<String, Object> map) {
        if (Objects.isNull(map)) {
            map = Maps.newHashMap();
        }
        List<Bson> filters = new ArrayList<>();
        //filter not be null
        map.forEach((k, v) -> filters.add(Filters.eq(k, v)));
        return Updates.combine(filters);
    }

    @Override
    public boolean removeDownStream(DeviceId deviceId, SeaId seaId, MulticastNode downStreamNode) {
        boolean result = seaIdInfoCache.removeDownStream(deviceId, seaId, downStreamNode);
        if (result) {
            Map<String, Object> deviceSeaId = getDeviceSeaIdFilter(deviceId, seaId);
            Bson seaIdFilter = newEqFilter(deviceSeaId);

            Map<String, Object> downStreamMap = BeanUtil.downStreamValueToMap(downStreamNode);
            Bson update = Updates.pull(MulticastTable.SeaIdInfoField.DOWN_STREAM_INFOS, downStreamMap);

            update(deviceId, seaIdFilter, update);
        }
        return result;
    }

    @Override
    public boolean updateDownStream(DeviceId deviceId, SeaId seaId, MulticastDownStream downStream) {
        if (Objects.isNull(deviceId) || Objects.isNull(seaId) || Objects.isNull(downStream)
                || Objects.isNull(downStream.getDownStreamNode())) {
            log.warn("param invalid");
            return false;
        }
        MulticastSeaIdInfo seaIdInfo = querySeaIdInfo(deviceId, seaId);
        if (Objects.isNull(seaIdInfo)) {
            log.warn("dont exist seaIdInfo:{} {}", deviceId, seaId);
            return false;
        }
        MulticastDownStream oldDownStream = seaIdInfo.getDownStream(downStream.getDownStreamNode());
        if (Objects.isNull(oldDownStream)) {
            log.warn("{} {} dont exist current downStream:{}", deviceId, seaId, downStream.getDownStreamNode());
            return false;
        }
        Ip6Address oldLocalIp = oldDownStream.getLocalIp();
        MulticastState.DownStreamState oldState = oldDownStream.getDownStreamState();

        boolean result = seaIdInfoCache.updateDownStream(deviceId, seaId, downStream);
        if (!result) {
            return false;
        }
        Map<String, Object> deviceSeaId = getDeviceSeaIdFilter(deviceId, seaId);
        Bson seaIdFilter = newEqFilter(deviceSeaId);

        MulticastNode downStreamNode = downStream.getDownStreamNode();
        Map<String, Object> downStreamMap = BeanUtil.downStreamValueToMap(downStreamNode);
        Bson downStreamFilter = newEqFilter(downStreamMap);

        Bson filters = Filters.and(seaIdFilter,
                Filters.elemMatch(MulticastTable.SeaIdInfoField.DOWN_STREAM_INFOS, downStreamFilter));

        Bson stateUpdate = null;
        Bson ipUpdate = null;
        Bson update;
        MulticastState.DownStreamState newState = downStream.getDownStreamState();
        if (!Objects.equals(newState, oldState)) {
            stateUpdate = Updates.set((MulticastTable.SeaIdInfoField.DOWN_STREAM_INFOS + ".$." +
                    MulticastTable.SeaIdInfoField.DOWN_STREAM_STATE), newState.toString());
        }
        Ip6Address newLocalIp = downStream.getLocalIp();
        if (Objects.nonNull(newLocalIp) && !newLocalIp.isZero() && !Objects.equals(newLocalIp, oldLocalIp)) {
            log.info("update localIp from {} to {}", oldLocalIp, newLocalIp);
            ipUpdate = Updates.set((MulticastTable.SeaIdInfoField.DOWN_STREAM_INFOS + ".$." +
                    MulticastTable.SeaIdInfoField.LOCAL_IP), newLocalIp.toString());
        }

        if (Objects.isNull(stateUpdate)) {
            update = ipUpdate;
        } else if (Objects.isNull(ipUpdate)) {
            update = stateUpdate;
        } else {
            update = Updates.combine(stateUpdate, ipUpdate);
        }
        if (Objects.isNull(update)) {
            log.warn("not update in db for {}", downStream);
            return false;
        }
        update(deviceId, filters, update);
        return result;
    }

    @Override
    public boolean updateDownStreamTimeout(DeviceId deviceId, SeaId seaId, MulticastNode downStreamNode) {
        boolean result = seaIdInfoCache.updateDownStreamTimeout(deviceId, seaId, downStreamNode);
        return result;
    }

    @Override
    public boolean updateHeartbeatSendTime(DeviceId deviceId, SeaId seaId) {
        return seaIdInfoCache.updateHeartbeatSendTime(deviceId, seaId);
    }

    @Override
    public void saveConfig(String key, String value) {
        seaIdInfoCache.saveConfig(key, value);
    }

    @Override
    public void loadConfig() {
        seaIdInfoCache.loadConfig();
    }
}
