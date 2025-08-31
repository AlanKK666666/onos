#!/bin/bash
set -e
# 当前脚本路径
CURRENT_DIR=$(dirname "$(readlink -f "$0")")
cd "$CURRENT_DIR" || exit 1

# 设置一些常量
# before use this http-server,config host known_hosts
# http-server
HTTP_SERVER="192.168.150.17"
# http-server user
HTTP_SERVER_USER="seadevdeploy"
# offline docker image path
OFFLINE_DOCKER_IMAGE_PATH="/var/www/html/Seanet/cdn-live-project/linux/offline_docker/"
# bin target tar.gz path
BIN_TARGET_PATH="/var/www/html/Seanet/cdn-live-project/linux"
DOCKER_REGISTRY="192.168.150.110:15000"
# dev docker registry
DEV_IMAGE_REGISTRY="$DOCKER_REGISTRY/seanet/controller"
# release docker registry
RELEASE_IMAGE_REGISTRY="$DOCKER_REGISTRY/seanet/controller"

# 发送消息到飞书群的函数
send_message_to_feishu() {
    local message="$1"
    local webhook_url="https://open.feishu.cn/open-apis/bot/v2/hook/9ed4263b-f846-4fed-89db-d8a2cd9d5b93"
    curl -X POST -H 'Content-Type: application/json' -d "{\"msg_type\":\"text\",\"content\":{\"text\":\"$message\"}}" "$webhook_url"
}

# 构建镜像并推送到仓库
build_and_push_image() {
    local build_type="$1"
    local build_branch="$2"

    # 构建和推送镜像
    mkdir -p ./target
    # dont chmod?
    TARGET_OUT_FILE="$CURRENT_DIR/bazel-out/k8-fastbuild/bin/onos.tar.gz"
    chmod 777 -R "$TARGET_OUT_FILE"
    cp "$TARGET_OUT_FILE" ./target/
    # Dockerfile
    cp Dockerfile ./target
    # dont chmod?
    chmod 777 -R ./target/*
    # build docker
    echo "start build docker image"
    cd target
    # docker image name
    docker_image=$image_registry:$image_version
    docker build -t "$docker_image" .
    echo 'build complete,push to registry'
    # todo检查docker的配置insecure-registries
    docker login -u admin -p seanet@888 $DOCKER_REGISTRY
    docker push "$docker_image"
    docker_offline_package=controller_$image_version.tar.gz
    OfflineDockerImageFilePath="$OFFLINE_DOCKER_IMAGE_PATH$docker_offline_package"
    ReleaseTarFilePath="$BIN_TARGET_PATH/SeaCentralCtl_RC_$image_version"_X86.tar.gz
    if [ "$build_type" = "release" ]; then
      echo 'release mode will export docker offline package'
      docker save -o "$docker_offline_package" "$docker_image"
      echo "offlineDockerImageFilePath= $OfflineDockerImageFilePath"
      scp "$docker_offline_package" $HTTP_SERVER_USER@$HTTP_SERVER:$OFFLINE_DOCKER_IMAGE_PATH
      # onos.tar.gz
      # scp onos.tar.gz seadevdeploy@192.168.150.17:/var/www/html/Seanet/cdn-live-project/linux/SeaCentralCtl_RC_3.1.1.2_X86.tar.gz
      # scp onos.tar.gz seadevdeploy@192.168.150.17:/var/www/html/Seanet/cdn-live-project/linux/SeaCentralCtl_DEV_3.1.1.2_X86.tar.gz
      scp "onos.tar.gz" $HTTP_SERVER_USER@$HTTP_SERVER:$BIN_TARGET_PATH/SeaCentralCtl_RC_$image_version_X86.tar.gz
    fi

    # 发送消息
    send_message_to_feishu " Build complete. \n [dockerImage]: $docker_image \n [offlineDockerImageFilePath]: $OfflineDockerImageFilePath \n [releaseTarFilePath]: $ReleaseTarFilePath \n [buildType]: $build_type \n [commitId]: $git_last_commit \n [commitAuthor]: $git_last_commit_author"
}

# 清理和构建
clean_and_build() {
    echo "Cleaning and building..."
#    每次clean后重新编译的时间过长，clean暂时注释掉
#    bazel clean
    bazel build onos
}

# 拉取最新代码
update_code() {
    git fetch --all
    git checkout -f "$build_branch"
    git pull origin "$build_branch"
}

# 主函数
main() {
    local build_type="$1"
    local build_branch="$2"

    # 确定镜像仓库
    if [ "$build_type" = "release" ]; then
        image_registry="$RELEASE_IMAGE_REGISTRY"
    elif [ "$build_type" = "dev" ]; then
        image_registry="$DEV_IMAGE_REGISTRY"
    else
        echo "Invalid build type. Use 'release' or 'dev'."
        exit 1
    fi

    # 更新代码
    update_code

    # 获取git信息
    git_last_commit=$(git show -s --format=%s)
    git_last_commit_id=$(git rev-parse --short HEAD)
    git_last_commit_author=$(git show -s --format=%an)

    # 确定镜像版本
    if [ "$build_type" = "release" ]; then
        image_version="$build_branch"
    elif [ "$build_type" = "dev" ]; then
        image_version="${build_branch}_${git_last_commit_id}"
    fi
    # 特殊字符处理
    # shellcheck disable=SC2001
    image_version=$(echo "$image_version" | sed 's/[^a-zA-Z0-9_.-]/_/g')

    # 构建和推送镜像
    clean_and_build
    build_and_push_image "$build_type" "$build_branch"
}

# 调用主函数
main "$1" "$2"