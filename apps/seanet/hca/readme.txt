1）功能：
分层控制器代理模块，和控制模块以及中心控制器交互。


2）运行
运行
docker run -e CTLP="6645" -e CTLIP="192.168.186.10" -e CLUP="6643" -e CLUIP="192.168.8.206 192.168.8.207 192.168.8.208" onos_dev2/hca


3）生成镜像
docker build -t onos_dev2/hca .


4）用docker测试验证
前台启动
docker run -e CTLP="6645" -e CTLIP="192.168.186.10" -e CLUP="6643" -e CLUIP="192.168.8.206 192.168.8.207 192.168.8.208" onos_dev2/hca
列举正在运行的容器
docker ps
登录容器shell
docker exec -it ${container_id} bash
停止容器
docker stop ${container_id}
查看镜像
docker images
删除镜像
docker rmi onos_dev2/hca


5）上传镜像到本地库
docker login -uadmin -padmin 192.168.9.189:5001
docker image tag onos_dev2/hca 192.168.9.189:5001/onos_dev2/hca
docker push 192.168.9.189:5001/onos_dev2/hca


6）在k8s环境中运行
编写pod定义文件，hca.yaml

开发环境更新镜像后，需要在运行环境删除镜像
ctr -n k8s.io image rm 192.168.9.189:5001/onos_dev2/hca:latest
在k8s环境加载应用
kubectl apply -f hca.yaml
在k8s环境卸载应用
kubectl delete -f hca.yaml

查看pods
kubectl get pods
查看状态
kubectl describe pods hca
查看资源使用情况
kubectl top pods hca
进入pod
kubectl exec -ti hca  -- /bin/sh
