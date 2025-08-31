/*
 * Copyright 2017-present Open Networking Foundation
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

package nnnmc.seanet.controller.randomrate;

import java.util.Objects;

/**
 * MyTunnel application which provides forwarding between each pair of hosts via
 * MyTunnel protocol as defined in mytunnel.p4.
 * <p>
 * The app works by listening for host events. Each time a new host is
 * discovered, it provisions a tunnel between that host and all the others.
 */

public class RateEntry {

    private int rate;
    private boolean isRflag;


    public RateEntry(int rate, boolean isRflag) {
        this.rate = rate;
        this.isRflag = isRflag;
    }

    public int getRate() {
        return rate;
    }

    public void setRate(int rate) {
        this.rate = rate;
    }

    public boolean isRflag() {
        return isRflag;
    }

    public void setRflag(boolean rflag) {
        isRflag = rflag;
    }

    public boolean equals(Object object) {
        if (this == object) return true;
        if (object == null || getClass() != object.getClass()) return false;
        if (!super.equals(object)) return false;
        RateEntry rateEntry = (RateEntry) object;
        return rate == rateEntry.rate && isRflag == rateEntry.isRflag;
    }

    public int hashCode() {
        return Objects.hash(super.hashCode(), rate, isRflag);
    }

    @java.lang.Override
    public java.lang.String toString() {
        return "RateEntry{" +
                "rate=" + rate +
                ", isRflag=" + isRflag +
                '}';
    }
}

