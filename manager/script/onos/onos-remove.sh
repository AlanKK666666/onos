#!/bin/bash
export SEANET_HOME=/opt/onos
systemctl stop onos.service
rm -rf $SEANET_HOME
