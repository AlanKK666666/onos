export SEANET_HOME=/opt/onos
export OC1=172.17.0.2
export OC2=172.17.0.3
#启动atomix
docker run -t -d --restart=always -p 5678:5678 -p 5679:5679 --name atomix atomix/atomix:3.1.9
#生成配置文件
$SEANET_HOME/tools/test/bin/atomix-gen-config 172.17.0.2 ~/atomix.conf 172.17.0.2 172.17.0.3
#拷贝配置文件
docker cp ~/atomix.conf atomix:/opt/atomix/conf/atomix.conf
#再次启动
docker restart atomix