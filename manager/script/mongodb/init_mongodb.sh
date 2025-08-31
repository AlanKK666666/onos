#!/bin/bash
echo "**********************************************"
echo "Starting replica set initialize"
until mongosh --eval "print(\"waited for connection\")"
do
    sleep 10
done
echo "Connection finished"
echo "Creating replica set"

echo SETUP.sh time now: `date +"%T" `
mongosh -u ${MONGO_INITDB_ROOT_USERNAME} -p ${MONGO_INITDB_ROOT_PASSWORD} <<EOF
var cfg = {
    "_id": "seanetReplset",
    "members": [
        ${MONGO_INITIATE_MEMBERS}
    ]
};
rs.initiate(cfg);
rs.status();
use admin;
db.createUser(
  {user:"${MONGO_USERNAME}",pwd:"${MONGO_PASSWORD}",roles:[{role:"root",db:"admin"}]}
)
EOF
echo SETUP.sh finished time now: `date +"%T" `
