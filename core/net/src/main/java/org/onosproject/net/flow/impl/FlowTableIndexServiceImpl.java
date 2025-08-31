package org.onosproject.net.flow.impl;

import com.google.common.collect.Interner;
import com.google.common.collect.Interners;
import org.apache.commons.collections.CollectionUtils;
import org.onosproject.db.IDatabase;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.IndexTableId;
import org.roaringbitmap.RoaringBitmap;
import org.roaringbitmap.buffer.ImmutableRoaringBitmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * <pre>
 *  由{@link FlowRuleManager}实现{@link org.onosproject.net.flow.FlowTableIndexService} 接口
 *  本类仅负责详细的实现，负责分配和回收线性表的Index，由Flowuleanager调用该类中的方法，
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/11/13
 * @since SeaCentralCtl 1.4.0
 **/
public class FlowTableIndexServiceImpl{
    /**
     * 日志
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(FlowTableIndexServiceImpl.class);
    /**
     * index分配的起始值
     */
    private static final int BEGIN_INDEX = 0;
    /**
     * 数据库接口
     */
    private IDatabase databaseApi;

    /**
     * 锁集合
     */
    private final Interner<String> lockInterner = Interners.newWeakInterner();

    /**
     * 构造方法
     * @param database  数据库接口
     */
    public FlowTableIndexServiceImpl(IDatabase database) {
        this.databaseApi = database;
    }
    /**
     * 获取<code>number<code/>个可用的Index
     *
     * @param deviceId  设备ID
     * @param tableId   表ID
     * @param number    需要获取的Index个数
     * @return Index列表，如果没有则返回空列表
     * @throws IllegalArgumentException 如果number小于等于0，则抛出该异常
     */
    public List<Long> getAvaliableIndexs(DeviceId deviceId, int tableId, int number) {
        if (number <= 0) {
            throw new IllegalArgumentException("number can't less than 0");
        }
        List<Long> indexs = new ArrayList<>();
        // 先从数据库获取一下，看是否之前已经分配了
        byte[] data = queryIndexBitmap(deviceId, tableId);
        RoaringBitmap bitmap;
        if (Objects.nonNull(data)) {
            bitmap = new RoaringBitmap(new ImmutableRoaringBitmap(ByteBuffer.wrap(data)));
        } else {
            bitmap = new RoaringBitmap();
        }
        for (int i = 0; i < number; i++) {
            long avaliableIndex = bitmap.nextAbsentValue(BEGIN_INDEX);
            bitmap.add((int) avaliableIndex);
            indexs.add(avaliableIndex);
        }
        // bitmap序列化之后存储到数据库
        int size = bitmap.serializedSizeInBytes();
        ByteBuffer buffer = ByteBuffer.allocate(size);
        bitmap.serialize(buffer);
        // 更新
        if (Objects.nonNull(data)) {
            updateIndexBitmap(deviceId, tableId, buffer.array());
        } else {
            // 插入
            addIndexBitmap(deviceId, tableId, buffer.array());
        }
        LOGGER.info("allocate liner table index, allocated count={}, nextIndex={}", bitmap.getCardinality(),
                bitmap.nextAbsentValue(BEGIN_INDEX));
        return indexs;
    }
/**
     * 获取范围内<code>number<code/>个可用的Index
     *
     * @param deviceId  设备ID
     * @param tableId   表ID
     * @param number    需要获取的Index个数
     * @return Index列表，如果没有则返回空列表；不满number个时返回可分配的最大个数
     * @throws IllegalArgumentException 如果number小于等于0，则抛出该异常
     */
    public List<Long> getAvaliableIndexs(DeviceId deviceId, int tableId, int number, int minValue, int maxValue) {
        if (number <= 0) {
            throw new IllegalArgumentException("number can't less than 0");
        }
        List<Long> indexs = new ArrayList<>();
        // 先从数据库获取一下，看是否之前已经分配了
        byte[] data = queryIndexBitmap(deviceId, tableId);
        RoaringBitmap bitmap;
        if (Objects.nonNull(data)) {
            bitmap = new RoaringBitmap(new ImmutableRoaringBitmap(ByteBuffer.wrap(data)));
        } else {
            bitmap = new RoaringBitmap();
        }
        for (int i = 0; i < number; i++) {
            long avaliableIndex = bitmap.nextAbsentValue(minValue);
            if(avaliableIndex > maxValue){
                LOGGER.error("index pool full,returning all available indexs!");
                break;
            }
            bitmap.add((int) avaliableIndex);
            indexs.add(avaliableIndex);
        }
        // bitmap序列化之后存储到数据库
        int size = bitmap.serializedSizeInBytes();
        ByteBuffer buffer = ByteBuffer.allocate(size);
        bitmap.serialize(buffer);
        // 更新
        if (Objects.nonNull(data)) {
            updateIndexBitmap(deviceId, tableId, buffer.array());
        } else {
            // 插入
            addIndexBitmap(deviceId, tableId, buffer.array());
        }
        LOGGER.info("allocate liner table index, allocated count={}, nextIndex={}", bitmap.getCardinality(),
                bitmap.nextAbsentValue(BEGIN_INDEX));
        return indexs;
    }
    /**
     * 获取下一个可用的Index
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @return  可用的Index值
     */
    public long getNextAvaliableIndex(DeviceId deviceId, int tableId) {
        // 给deviceId和tableId加上锁，避免并发返回同一个index
        // FIXME 现集群模式下，需修改为分布式锁
        synchronized (getLockObject(deviceId, tableId)) {
            byte[] data = queryIndexBitmap(deviceId, tableId);
            RoaringBitmap bitmap;
            if (Objects.nonNull(data)) {
                bitmap = new RoaringBitmap(new ImmutableRoaringBitmap(ByteBuffer.wrap(data)));
            } else {
                bitmap = new RoaringBitmap();
            }
            // 分配
            long avaliableNextIndex = bitmap.nextAbsentValue(BEGIN_INDEX);
            bitmap.add((int) avaliableNextIndex);
            // bitmap序列化之后存储到数据库
            int size = bitmap.serializedSizeInBytes();
            ByteBuffer buffer = ByteBuffer.allocate(size);
            bitmap.serialize(buffer);
            if (Objects.nonNull(data)) {
                updateIndexBitmap(deviceId, tableId, buffer.array());
            } else {
                addIndexBitmap(deviceId, tableId, buffer.array());
            }
            return avaliableNextIndex;
        }
    }

    /**
     * 获取下一个可用的Index,指定范围
     * @param deviceId
     * @param tableId
     * @param fromValue
     * @return 范围内下一个可用index， 无时return -1
     */
    public long getNextAvaliableIndex(DeviceId deviceId, int tableId, int minValue, int maxValue) {
        // 给deviceId和tableId加上锁，避免并发返回同一个index
        // FIXME 现集群模式下，需修改为分布式锁
        synchronized (getLockObject(deviceId, tableId)) {
            byte[] data = queryIndexBitmap(deviceId, tableId);
            RoaringBitmap bitmap;
            if (Objects.nonNull(data)) {
                bitmap = new RoaringBitmap(new ImmutableRoaringBitmap(ByteBuffer.wrap(data)));
            } else {
                bitmap = new RoaringBitmap();
            }
            // 分配
            long avaliableNextIndex = bitmap.nextAbsentValue(minValue);
            if(avaliableNextIndex > maxValue){
                return -1;
            }
            bitmap.add((int) avaliableNextIndex);
            // bitmap序列化之后存储到数据库
            int size = bitmap.serializedSizeInBytes();
            ByteBuffer buffer = ByteBuffer.allocate(size);
            bitmap.serialize(buffer);
            if (Objects.nonNull(data)) {
                updateIndexBitmap(deviceId, tableId, buffer.array());
            } else {
                addIndexBitmap(deviceId, tableId, buffer.array());
            }
            return avaliableNextIndex;
        }
    }

    private Object getLockObject(DeviceId deviceId, int tableId) {
        // 使用软引用集合维护锁对象，高效利于gc
        return lockInterner.intern(deviceId.toString() + "_" + tableId);
    }

    /**
     * 处理表项被删除，回收Index
     *
     * @param entry 被删除的表项
     */
    public void handleFlowRuleRemoved(FlowEntry entry) {
        if (entry.table() instanceof IndexTableId) {
            IndexTableId tableId = (IndexTableId) entry.table();
            // FIXME 现集群模式下，需修改为分布式锁
            synchronized (getLockObject(entry.deviceId(), tableId.id())) {
                byte[] data = queryIndexBitmap(entry.deviceId(), tableId.id());
                if (Objects.nonNull(data)) {
                    LOGGER.info("flow table index handle flow removed, recycling index, deviceId={}, tableId={}, flowId={}",
                            entry.deviceId(), entry.table(), entry.id());
                    RoaringBitmap bitmap = new RoaringBitmap(new ImmutableRoaringBitmap(ByteBuffer.wrap(data)));
                    bitmap.remove((int) entry.id().value());
                    int size = bitmap.serializedSizeInBytes();
                    ByteBuffer buffer = ByteBuffer.allocate(size);
                    bitmap.serialize(buffer);
                    updateIndexBitmap(entry.deviceId(), tableId.id(), buffer.array());
                }
            }
        } else {
            LOGGER.warn("flow entry table id is not instanceof IndexTableId type, ignore.");
        }
    }

    /**
     * 设备离线后清除之前分配的所有Index
     *
     * @param deviceId  离线的设备ID
     */
    public void purgeDeviceTableIndex(DeviceId deviceId) {
        deleteIndexBitmap(deviceId);
    }

    /**
     * 根据设备ID删除分配Index的bitmap
     *
     * @param deviceId  设备ID
     */
    private void deleteIndexBitmap(DeviceId deviceId) {
        Map<String,Object> filter = new HashMap<>();
        filter.put(IndexTableInfo.TABLE_FIELD_DEVICEID, deviceId.toString());
        long ret = databaseApi.delete(IndexTableInfo.TABLE_NAME, filter);
        if (ret > 1) {
            LOGGER.error("delete flow table index with bitmap failed, deviceId={}", deviceId);
        }
    }


    /**
     * 查询数据库中对应的bitmap
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @return  bitmap数据
     */
    private byte[] queryIndexBitmap(DeviceId deviceId, int tableId) {
        Map<String,Object> filter = new HashMap<>();
        filter.put(IndexTableInfo.TABLE_FIELD_DEVICEID, deviceId.toString());
        filter.put(IndexTableInfo.TABLE_FIELD_TABLEID, tableId);
        List<Map<String, Object>> data = databaseApi.query(IndexTableInfo.TABLE_NAME, filter);
        if (CollectionUtils.isNotEmpty(data)) {
            String base64 = (String) data.get(0).get(IndexTableInfo.TABLE_FIELD_BITMAP);
            return Base64.getDecoder().decode(base64);
        }
        return null;
    }

    /**
     * 更新bitmap内容
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @param bitMapData    bitmap数据
     */
    private void updateIndexBitmap(DeviceId deviceId, int tableId, byte[] bitMapData) {
        Map<String, Object> filter = new HashMap<>();
        filter.put(IndexTableInfo.TABLE_FIELD_DEVICEID, deviceId.toString());
        filter.put(IndexTableInfo.TABLE_FIELD_TABLEID, tableId);
        Map<String, Object> update = new HashMap<>();
        update.put(IndexTableInfo.TABLE_FIELD_BITMAP, Base64.getEncoder().encodeToString(bitMapData));
        long rows = databaseApi.update(IndexTableInfo.TABLE_NAME, filter, update);
        if (rows <= 0) {
            LOGGER.error("update new allcate liner table index failed.");
        }
    }

    /**
     * 新增bitmap信息
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @param bitMapData    bitmap数据
     */
    private void addIndexBitmap(DeviceId deviceId, int tableId, byte[] bitMapData) {
        Map<String, Object> document = new HashMap<>();
        document.put(IndexTableInfo.TABLE_FIELD_DEVICEID, deviceId.toString());
        document.put(IndexTableInfo.TABLE_FIELD_TABLEID, tableId);
        document.put(IndexTableInfo.TABLE_FIELD_BITMAP, Base64.getEncoder().encodeToString(bitMapData));
        boolean ret = databaseApi.insert(IndexTableInfo.TABLE_NAME, document);
        if (!ret) {
            LOGGER.error("add index bitmap failed, deviceId={}, tableId={}", deviceId, tableId);
        }
    }

    /**
     * 维护线性表的Index信息在mongodb中的表信息（字段和表名称）
     */
    private static class IndexTableInfo {
        /**
         * Index维护表的名称
         */
        private static final String TABLE_NAME = "liner_table_index";

        /**
         * 表字段：deviceId
         */
        private static final String TABLE_FIELD_DEVICEID = "deviceId";
        /**
         * 表字段：tableId
         */
        private static final String TABLE_FIELD_TABLEID = "tableId";
        /**
         * 表字段：bitmap
         */
        private static final String TABLE_FIELD_BITMAP = "bitmap";
    }
}
