#！/bin/bash

# 产品名称
PRODUCT="SeaCentralCtl"

# 产品版本
PRODUCT_VERSION=$(git  rev-parse --abbrev-ref HEAD | grep -v HEAD || \
				  git  describe --exact-match HEAD 2>/dev/null || \
				  git  describe --tags HEAD || \
				  git  rev-parse HEAD | xargs git branch -r --contains | sed -n '2,2p' 2>/dev/null)

# spec文件不允许包含带'-','/'的字符，将带有'-','/'的字符替换为'_'
PRODUCT_VERSION=$(echo "$PRODUCT_VERSION" | tr '/-' '_')

# 目录路径定义
CURRENT_DIR=$(cd $(dirname "$0"); pwd)
ROOT_DIR=$(cd "$CURRENT_DIR"; pwd)
DATA_DIR=/data/onos-package

# push到远端的地址
DEPLOY_SERVER="192.168.150.17"
DEPLOY_USER="seadevdeploy"
DEPLOY_DIR="/var/www/html/Seanet/cdn-live-project/linux/"
push_remote=0

# 编译onos为rpm包
function rpm_build(){
	cd "$CURRENT_DIR"
	cd ../../..
	echo "[INFO]: current dir :"
	pwd
	echo "[INFO]: Start build onos..."
	bazel clean
	bazel build onos >/dev/null
	if [ ! -f bazel-bin/onos.tar.gz ];then
		echo "[ERROR]: bazel build onos failed, no onos.tar.gz exist in bazel-bin/"
		exit 1
	fi
	echo "[INFO]: Start build rpm..."
	rm -rf ~/rpmbuild/
	mkdir -p ~/rpmbuild/{BUILD,RPMS,SOURCES,SPECS,SRPMS,BUILDROOT}
	\cp bazel-bin/onos.tar.gz ~/rpmbuild/SOURCES
	\cp tools/package/rpm/onos.spec ~/rpmbuild/SPECS
	cd ~/rpmbuild/SPECS
	rpmbuild -bb --define="version $PRODUCT_VERSION" onos.spec >/dev/null
}

function build_tar() {
    cd "$CURRENT_DIR"
    cd ../../..
    echo "[INFO]: current dir :"
    pwd
    echo "[INFO]: Start build onos..."
    rm -f bazel-bin/seanet.version
    bazel build onos
    if [ ! -f bazel-bin/onos.tar.gz ];then
    	echo "[ERROR]: bazel build onos failed, no onos.tar.gz exist in bazel-bin/"
    	exit 1
    fi
}

function package_tar() {
    PREFIX="$1"
    ARCH="$2"
    TMP_DIR=${PRODUCT}${PREFIX}${PRODUCT_VERSION}${ARCH}
    TARGET=$TMP_DIR".tar.gz"

    build_tar
    if [ ! -d $DATA_DIR ];then
        mkdir -p $DATA_DIR
    fi
    tmp=$(date "+%Y%m%d")
    if [ ! -d "$DATA_DIR/$tmp" ];then
        mkdir -p "$DATA_DIR/$tmp"
    fi
    \cp bazel-bin/onos.tar.gz "$DATA_DIR/$tmp"
    cd "$DATA_DIR/$tmp"
    echo "[INFO]: current dir:"
    pwd
    mv onos.tar.gz "$TARGET"
    if [ $push_remote == 1 ];then
		sshpass -p "qwer1234" scp "${TARGET}" ${DEPLOY_USER}@${DEPLOY_SERVER}:${DEPLOY_DIR}
		echo "push ${TARGET} to ${DEPLOY_SERVER}:${DEPLOY_DIR} finished."
	fi
	echo "package finished, target path: $DATA_DIR/$tmp"
}

# 打包onos
function package(){
	PREFIX="$1"
	ARCH="$2"
	TMP_DIR=${PRODUCT}${PREFIX}${PRODUCT_VERSION}${ARCH}
	TARGET=$TMP_DIR".tar.gz"
	
	rpm_build
	rm -rf $DATA_DIR
	mkdir -p $DATA_DIR
	cd "$DATA_DIR"
	mkdir -p "$TMP_DIR"
	cp ~/rpmbuild/RPMS/x86_64/*.rpm "$TMP_DIR"
	cp "$ROOT_DIR"/tools/package/rpm/tn-centralctl-install.sh "$TMP_DIR"
	tar -zcvf "$TARGET" "$TMP_DIR"
	if [ $push_remote == 1 ];then
		sshpass -p "qwer1234" scp "${TARGET}" ${DEPLOY_USER}@${DEPLOY_SERVER}:${DEPLOY_DIR}
		echo "push ${TARGET} to ${DEPLOY_SERVER}:${DEPLOY_DIR} finished."
	fi
	echo "package central controller finished, local target path: $DATA_DIR"
}

function show_help(){
	sed -rn 's/^### ?//;T;p;' "$0"
}

function main(){
	case "$1" in
		"release")
			push_remote=1
			package "_RC_" "_X86"
		;;
		"release_local")
			push_remote=0
			package "_RC_" "_X86"
		;;
		"develop")
			push_remote=1
			package "_DEV_" "_X86"
		;;
		"develop_local")
			push_remote=0
			package "_DEV_" "_X86"
		;;
        "release_tar")
            push_remote=1
            package_tar "_RC_" "_X86"
        ;;
        "release_tar_local")
            push_remote=0
            package_tar "_RC_" "_X86"
        ;;
		*)
			show_help
	esac
}

main "$@"

###
###Seanet Central controller package shell script.central controller will be created
###package at local:/data/onos-package or push package to remote,this remote package
###could be download used follow address:
###
### wget --http-user=seanet --http-passwd=seanet666! http://192.168.150.17/Seanet/cdn-live-project/linux/
### wget --http-user=seanet --http-passwd=seanet666! http://210.75.225.221/Seanet/cdn-live-project/linux/
###
###Usage:
###    release                  create a release rpm package and push to remote
###    release_local            create a release rpm package at local
###    develop                  create a develop rpm package and push to remote
###    develop_local            create a develop rpm package at local
###    release_tar              create a release tar package and push to remote
###    release_tar_local        create a release tar package at local
###    h                        show this message
###
###
