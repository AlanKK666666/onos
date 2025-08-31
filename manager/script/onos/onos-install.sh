#!/bin/bash
export SEANET_HOME=/opt/onos
cd /opt
tar -zxvf onos.tar.gz
mv onos-2.7.0 onos
mkdir -p onos/config
cp -f ~/cluster.json $SEANET_HOME/config/
cp -f ~/mongodb.json $SEANET_HOME/config/
nohup $SEANET_HOME/bin/onos-service start &