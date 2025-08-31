/*
 * Copyright 2014-present Open Networking Foundation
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
package org.onosproject.net.statistic;

import com.google.common.base.MoreObjects;

import java.util.concurrent.TimeUnit;

import static com.google.common.base.Preconditions.checkArgument;

/**
 * Implementation of a load.
 */
public class DefaultLoad implements Load {

    private final boolean isValid;
    private final long current;
    private final long previous;
    private final long time;
    private final long interval;
    private final long currentValue;
    private final long previousValue;

    private TimeUnit timeUnit = TimeUnit.SECONDS;

    /**
     * Indicates the flow statistics poll interval in seconds.
     */
    private static long pollInterval = 10; // same as IMMEDIATE and SHORT flow live type

    /**
     * Creates an invalid load.
     */
    public DefaultLoad() {
        this.isValid = false;
        this.time = System.currentTimeMillis();
        this.current = -1;
        this.previous = -1;
        this.interval = pollInterval;
        this.currentValue = 0;
        this.previousValue = 0;
    }

    /**
     * Creates a load value from the parameters.
     *
     * @param current  the current value
     * @param previous the previous value
     */
    public DefaultLoad(long current, long previous) {
        this(current, previous, pollInterval);
    }

    /**
     * Creates a load value from the parameters.
     *
     * @param current  the current value
     * @param previous the previous value
     * @param interval poll interval for this load
     */
    public DefaultLoad(long current, long previous, long interval) {
        checkArgument(interval > 0, "Interval must be greater than 0");
        this.current = current;
        this.previous = previous;
        this.time = System.currentTimeMillis();
        this.isValid = true;
        this.interval = interval;
        this.currentValue = 0;
        this.previousValue = 0;
    }

    /**
     * Creates a load value from the parameters.
     *
     * @param current  the current value
     * @param previous the previous value
     * @param interval poll interval for this load
     * @param timeUnit timeUnit for interval
     */
    public DefaultLoad(long current, long previous, long interval, TimeUnit timeUnit) {
        checkArgument(interval > 0, "Interval must be greater than 0");
        this.current = current;
        this.previous = previous;
        this.time = System.currentTimeMillis();
        this.isValid = true;
        this.interval = interval;
        this.timeUnit = timeUnit == null ? TimeUnit.SECONDS : timeUnit;
        this.currentValue = 0;
        this.previousValue = 0;
    }

    /**
     * Creates a load value from the parameters.
     *
     * @param current  the current value
     * @param previous the previous value
     * @param currentValue the current value2
     * @param previousValue the previous value2
     */
    public DefaultLoad(long current, long previous, long currentValue, long previousValue) {
        this.current = current;
        this.previous = previous;
        this.currentValue = currentValue;
        this.previousValue = previousValue;
        this.isValid = true;
        this.time = System.currentTimeMillis();
        this.interval = 0;
    }

    /**
     * Sets the poll interval in seconds. Used solely for the purpose of
     * computing the load.
     *
     * @param newPollInterval poll interval duration in seconds
     */
    public static void setPollInterval(long newPollInterval) {
        pollInterval = newPollInterval;
    }

    @Override
    public long rate() {
        return (current - previous) * 1000 / interval();
    }

    @Override
    public long highRelReTxRate() {
        if (current - previous == 0) {
            return 0L;
        }
        return (currentValue-previousValue) * 1000 / (current - previous);
    }

    @Override
    public long latest() {
        return current;
    }

    @Override
    public boolean isValid() {
        return isValid;
    }

    @Override
    public long time() {
        return time;
    }

    /**
     * return the interval in ms
     * @return interval in ms
     */
    public long interval() {
        return TimeUnit.MILLISECONDS.convert(interval, timeUnit);
    }

    /**
     * return the traffic nums in interval
     * @return traffic nums
     */
    public long traffic() {
        return (current - previous);
    }

    @Override
    public String toString() {
        return MoreObjects.toStringHelper("Load").add("rate", rate())
                .add("latest", latest()).toString();

    }
}
