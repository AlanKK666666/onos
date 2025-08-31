#/bin/bash

URL='https://127.0.0.1/onos/v1/network/configuration'
USER=onos
PWD=RockAndRoll666!
CURL=`curl --user $USER:$PWD -X GET -k --header 'Accept: application/json' ${URL}`
CONFIG_PATH='/opt/onos/config'

rm -rf ${CONFIG_PATH}/network-cfg.json

if [ ! -d ${CONFIG_PATH} ];then
  mkdir -p ${CONFIG_PATH}
fi

touch ${CONFIG_PATH}/network-cfg.json 
echo $CURL>${CONFIG_PATH}/network-cfg.json


#component-configuration
URL='https://127.0.0.1/onos/v1/configuration'
USER=onos
PWD=RockAndRoll666!
CURL=`curl --user $USER:$PWD -X GET -k --header 'Accept: application/json' ${URL}`
CONFIG_PATH='/opt/onos/config'

rm -rf ${CONFIG_PATH}/component-cfg.json

if [ ! -d ${CONFIG_PATH} ];then
  mkdir -p ${CONFIG_PATH}
fi

touch ${CONFIG_PATH}/component-cfg.json
echo $CURL>${CONFIG_PATH}/component-cfg.json