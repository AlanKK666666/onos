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
package org.onosproject.core.impl;

import org.apache.commons.collections.CollectionUtils;
import org.onosproject.core.Version;
import org.onosproject.core.VersionService;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * Node version service implementation.
 */
@Component(immediate = true, service = VersionService.class)
public class VersionManager implements VersionService {

    private final Logger log = LoggerFactory.getLogger(getClass());

    private static final File VERSION_FILE = new File("../VERSION");
    private static Version version = Version.version("2.7.0");

    private static final File SEANET_VERSION_FILE = new File("../seanet.version");
    private static String seanetVersion = "1.0.0";

    @Activate
    protected void activate() {
        try {
            Path path = Paths.get(VERSION_FILE.getPath());
            List<String> versionLines = Files.readAllLines(path);
            if (versionLines != null && !versionLines.isEmpty()) {
                version = Version.version(versionLines.get(0));
            }
        } catch (IOException e) {
            // version file not found, using default
            log.trace("Version file not found", e);
        }
        try {
            Path path = Paths.get(SEANET_VERSION_FILE.getPath());
            List<String> versionLines = Files.readAllLines(path);
            if (CollectionUtils.isNotEmpty(versionLines)) {
                seanetVersion = versionLines.get(0).trim();
            }
        } catch (Exception e) {
            // version file not found, using default
            log.warn("parse SEANET Version err", e);
        }
        log.info("Started");
    }

    @Override
    public Version version() {
        return version;
    }

    @Override
    public String seanetVersion() {
        return seanetVersion;
    }
}
