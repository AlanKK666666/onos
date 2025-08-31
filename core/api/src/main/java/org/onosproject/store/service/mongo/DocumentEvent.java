/*
 * Copyright 2015-present Open Networking Foundation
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
package org.onosproject.store.service.mongo;

import com.google.common.base.MoreObjects;

import java.util.Map;
import java.util.Objects;

/**
 * Representation of a MongoDatabaseImpl update notification.
 *
 * @author puhaiyang
 */
public class DocumentEvent {

    /**
     * DocumentEvent type.
     */
    public enum Type {
        /**
         * Entry inserted into the collection.
         */
        INSERT,

        /**
         * Existing document entry updated.
         */
        UPDATE,

        /**
         * Entry removed from collection.
         */
        REMOVE
    }

    private final String name;
    private final Type type;
    private final Map<String, Object> newValue;
    private final Map<String, Object> oldValue;

    /**
     * Creates a new event object.
     *
     * @param name          map name
     * @param currentValue  new value key is mapped to
     * @param previousValue value that was replaced
     */
    public DocumentEvent(String name, Map<String, Object> currentValue, Map<String, Object> previousValue) {
        this(currentValue != null ? previousValue != null ? Type.UPDATE : Type.INSERT : Type.REMOVE,
                name, currentValue, previousValue);
    }

    /**
     * Creates a new event object.
     *
     * @param type          event type
     * @param name          collection name
     * @param currentValue  new document is mapped to
     * @param previousValue value that was replaced
     */
    public DocumentEvent(Type type, String name, Map<String, Object> currentValue, Map<String, Object> previousValue) {
        this.type = type;
        this.name = name;
        this.newValue = currentValue;
        this.oldValue = previousValue;
    }

    /**
     * Returns the collection name.
     *
     * @return name of collection
     */
    public String name() {
        return name;
    }

    /**
     * Returns the type of the event.
     *
     * @return the type of event
     */
    public Type type() {
        return type;
    }


    /**
     * Returns the new value in the collection associated with the collection. If {@link #type()} returns {@code REMOVE},
     * this method will return {@code null}.
     *
     * @return the new value for collection
     */
    public Map<String, Object> newValue() {
        return newValue;
    }

    /**
     * Returns the value associated with the collection, before it was updated.
     *
     * @return previous value in collection for the collection
     */
    public Map<String, Object> oldValue() {
        return oldValue;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof DocumentEvent)) {
            return false;
        }

        DocumentEvent that = (DocumentEvent) o;
        return Objects.equals(this.name, that.name) &&
                Objects.equals(this.type, that.type) &&
                Objects.equals(this.newValue, that.newValue) &&
                Objects.equals(this.oldValue, that.oldValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, type, newValue, oldValue);
    }

    @Override
    public String toString() {
        return MoreObjects.toStringHelper(getClass())
                .add("name", name)
                .add("type", type)
                .add("newValue", newValue)
                .add("oldValue", oldValue)
                .toString();
    }
}
