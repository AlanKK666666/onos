/*
 * Copyright 2018-present Open Networking Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.onosproject.store.mongo.primitives.impl.async;

import org.onosproject.store.mongo.primitives.impl.MongodbAtomicCounter;
import org.onosproject.store.service.AsyncAtomicCounter;

import java.util.concurrent.CompletableFuture;

import static org.onosproject.store.mongo.primitives.impl.MongodbFutures.adaptFuture;


/**
 * Atomix atomic counter.
 */
public class AsyncMongodbAtomicCounter implements AsyncAtomicCounter {
    private final MongodbAtomicCounter mongodbCounter;

    public AsyncMongodbAtomicCounter(MongodbAtomicCounter mongodbCounter) {
        this.mongodbCounter = mongodbCounter;
    }

    @Override
    public String name() {
        return mongodbCounter.name();
    }

    @Override
    public CompletableFuture<Long> incrementAndGet() {
        return adaptFuture(CompletableFuture.completedFuture(mongodbCounter.incrementAndGet()));
    }

    @Override
    public CompletableFuture<Long> getAndIncrement() {
        return adaptFuture(CompletableFuture.completedFuture(mongodbCounter.getAndIncrement()));
    }

    @Override
    public CompletableFuture<Long> getAndAdd(long delta) {
        return adaptFuture(CompletableFuture.completedFuture(mongodbCounter.getAndAdd(delta)));
    }

    @Override
    public CompletableFuture<Long> addAndGet(long delta) {
        return adaptFuture(CompletableFuture.completedFuture(mongodbCounter.addAndGet(delta)));
    }

    @Override
    public CompletableFuture<Long> get() {
        return adaptFuture(CompletableFuture.completedFuture(mongodbCounter.get()));
    }

    @Override
    public CompletableFuture<Void> set(long value) {
        return adaptFuture(CompletableFuture.runAsync(()->mongodbCounter.set(value)));
    }

    @Override
    public CompletableFuture<Boolean> compareAndSet(long expectedValue, long updateValue) {
        return adaptFuture(CompletableFuture.completedFuture(mongodbCounter.compareAndSet(expectedValue, updateValue)));
    }
}
