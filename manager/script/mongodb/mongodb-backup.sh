#!/bin/bash
docker exec mongo sh -c 'mongodump --authenticationDatabase admin -u admin -p seanet666! --db=onos --out=/data/backup/mongodump-`date +%Y%m%d%H%M`'