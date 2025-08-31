package org.onosproject.store.mongo.primitives.impl;

import org.apache.commons.lang3.StringUtils;
import org.onosproject.store.LargeValueSerializer;

import java.util.Objects;

public final class ConfigKey {
    public final Object subject;
    public final String configKey;
    public final String configClass;
    public final boolean largeValueStore;

    public boolean isLargeValueStore() {
        return largeValueStore;
    }

    // Create a key for pending configuration class
    public ConfigKey(Object subject, String configKey) {
        this.subject = subject;
        this.configKey = configKey;
        this.configClass = null;
        this.largeValueStore = StringUtils.endsWith(configKey, "LargeValueSerializer");
    }

    // Create a key for registered class configuration
    public ConfigKey(Object subject, Class<?> configClass) {
        this.subject = subject;
        this.configKey = null;
        this.configClass = configClass.getName();
        this.largeValueStore = configClass.isAnnotationPresent(LargeValueSerializer.class);
    }

    @Override
    public int hashCode() {
        return Objects.hash(subject, configKey, configClass);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj instanceof ConfigKey) {
            final ConfigKey other = (ConfigKey) obj;
            return Objects.equals(this.subject, other.subject)
                    && Objects.equals(this.configKey, other.configKey)
                    && Objects.equals(this.configClass, other.configClass);
        }
        return false;
    }
}