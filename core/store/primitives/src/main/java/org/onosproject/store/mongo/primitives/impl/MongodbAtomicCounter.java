package org.onosproject.store.mongo.primitives.impl;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.onosproject.store.service.AtomicCounter;

/**
 * MongodbAtomicCounter<br>
 * _id存为计数器的名称，省去id的值并确保唯一
 *
 * @author puhaiyang
 */
public class MongodbAtomicCounter implements AtomicCounter {
    private final MongoCollection<Document> collection;
    private final String counterName;
    private final String COUNT_FIELD = "count";

    public MongodbAtomicCounter(String counterName, MongoDatabase mongoDatabase) {
        this.counterName = counterName;
        this.collection = mongoDatabase.getCollection(MongodbConstants.COUNTER_COLLECTION_NAME);
    }

    @Override
    public long incrementAndGet() {
        return addAndGet(1);
    }

    /**
     * 自增，并返回旧值
     *
     * @return old value
     */
    private Document findOneAndUpdate() {
        return findOneAndUpdate(1);
    }

    /**
     * 原子增加
     *
     * @param delta delta
     * @return old value
     */
    private Document findOneAndUpdate(long delta) {
        Document filter = new Document("_id", counterName);
        Bson update = Updates.combine(
                Updates.inc(COUNT_FIELD, delta),
                Updates.currentTimestamp(MongodbConstants.UPT_TIME_FIELD_NAME)
        );
        FindOneAndUpdateOptions findOneAndUpdateOptions = new FindOneAndUpdateOptions();
        findOneAndUpdateOptions.upsert(true);
        //will return old value
        return collection.findOneAndUpdate(filter, update, findOneAndUpdateOptions);
    }

    @Override
    public long getAndIncrement() {
        return getAndAdd(1);
    }

    @Override
    public long getAndAdd(long delta) {
        Document getAndInc = findOneAndUpdate(delta);
        if (getAndInc == null) {
            return 0;
        }
        return getAndInc.getLong(COUNT_FIELD);
    }

    @Override
    public long addAndGet(long delta) {
        Document getAndInc = findOneAndUpdate(delta);
        if (getAndInc == null) {
            return delta;
        }
        return getAndInc.getLong(COUNT_FIELD) + delta;
    }

    @Override
    public void set(long value) {
        Document filter = new Document("_id", counterName);
        Bson update = Updates.combine(
                Updates.set(COUNT_FIELD, value),
                Updates.currentTimestamp(MongodbConstants.UPT_TIME_FIELD_NAME)
        );
        collection.updateOne(filter, update);
    }

    @Override
    public boolean compareAndSet(long expectedValue, long updateValue) {
        Document filter = new Document("_id", counterName);
        filter.put(COUNT_FIELD, expectedValue);

        Bson update = Updates.combine(
                Updates.set(COUNT_FIELD, updateValue),
                Updates.currentTimestamp(MongodbConstants.UPT_TIME_FIELD_NAME)
        );
        UpdateResult updateResult = collection.updateOne(filter, update);
        return updateResult.getModifiedCount() == 1;
    }

    @Override
    public long get() {
        Document filter = new Document("_id", counterName);
        Document document = collection.find(filter).first();
        if (document == null) {
            return 0;
        }
        return document.getLong(COUNT_FIELD);
    }

    @Override
    public String name() {
        return counterName;
    }
}
