#!/bin/bash

## generate root password
#python -c "import crypt, getpass, pwd; print(crypt.crypt(getpass.getpass(), '\$6\$fpcadmin\$'))"
##




TARGET_NAME=RoutingEngine
TARGET_VERSION=V1.0.0
OUT=${1:-/tmp}/$TARGET_NAME-$TARGET_VERSION-Installation-DVD.iso


echo "#####################"
echo ""
echo "build $OUT"
echo ""
echo "#####################"


[ -f /usr/bin/genisoimage ] || (echo "genisoimage not found" && exit 1)
[ -f /usr/bin/dos2unix ] || (echo "dos2unix not found" && exit 1)

#exec mount CentOS-7-x86_64-DVD-1810.iso /media/CentOS-7.6/

OLD_PWD=`pwd`

export CentOS_MEDIA=/media/CentOS-7.6

if [ ! -d "$CentOS_MEDIA" ] ; 
then
  mkdir -p $CentOS_MEDIA
fi

mount /dev/cdrom $CentOS_MEDIA

CentOS_BuildTag=`cat $CentOS_MEDIA/CentOS_BuildTag`

if [ '20181125-1500' != $CentOS_BuildTag ];then
	echo "Only Support CentOS-7.6!"
	exit -1;
fi

cur_path="$(cd "$(dirname "$0")" && pwd)"


# check ks.cfg
ksvalidator ${cur_path}/ks.cfg


ISO_ROOT=/tmp/${TARGET_NAME}-${TARGET_VERSION}-build-iso
ISO_SRC=$ISO_ROOT/source
ISO_TARGET=$ISO_ROOT/target
SQUASHFS_ROOT=$ISO_ROOT/squashfs-root


rm -rf $ISO_ROOT

mkdir $ISO_ROOT
mkdir $ISO_SRC
mkdir $ISO_TARGET


/usr/bin/rsync -a --exclude=Packages/ --exclude=repodata/ $CentOS_MEDIA/ $ISO_SRC
mkdir -p $ISO_SRC/{Packages,repodata}




#awk '{print $0}' ${cur_path}/install.log |xargs -i cp $CentOS_MEDIA/Packages/{}.rpm $ISO_SRC/Packages/
#/bin/cp -rf ${cur_path}/*.rpm $ISO_SRC/Packages/

/bin/cp -rf ${cur_path}/isolinux.cfg $ISO_SRC/isolinux/
sed -i "s/__PRODUCT_NAME__/${TARGET_NAME}/g" $ISO_SRC/isolinux/isolinux.cfg
sed -i "s/__PRODUCT_VERSION__/${TARGET_VERSION}/g" $ISO_SRC/isolinux/isolinux.cfg

cp -rf ${cur_path}/ks.cfg $ISO_SRC/isolinux/
sed -i "s/__PRODUCT_NAME__/${TARGET_NAME}/g" $ISO_SRC/isolinux/ks.cfg

cp $CentOS_MEDIA/repodata/*-x86_64-comps.xml $ISO_SRC/repodata/comps.xml

add_package(){
	pkg=$1
	cfg=$2
	if [ ! -f "${cur_path}/req/$pkg" ] ; then
		echo "$pkg is not exist!"
		return
	fi

	if [ $2 = "true" ]; then
		old_pkgs="<packagereq type=\"default\">sg3_utils-libs<\/packagereq>"
		new_pkgs="<packagereq type=\"default\">sg3_utils-libs<\/packagereq>\n\t\
		<packagereq type=\"default\">$pkg<\/packagereq>"

		sed -i "s/$old_pkgs/$new_pkgs/g" $ISO_SRC/repodata/comps.xml	
	fi
		

	dos2unix ${cur_path}/req/$pkg
	
	while read line
	do
		if [ -f "$CentOS_MEDIA/Packages/$line.rpm" ] ; then
			\cp -rf $CentOS_MEDIA/Packages/$line.rpm $ISO_SRC/Packages/
			continue
		fi
		if [ -f "${cur_path}/Packages/$line.rpm" ] ; then
			\cp -rf ${cur_path}/Packages/$line.rpm $ISO_SRC/Packages/
			continue
		fi
		if [ -f "/tmp/$line.rpm" ] ; then
			\cp -rf /tmp/$line.rpm $ISO_SRC/Packages/
			continue
		fi		
		
		
		if [ -n "$line" ]; then
    		echo "###########   $line.rpm  not found" 
		fi
		
	done  < ${cur_path}/req/$pkg
	
}


#routingengine
add_package routingengineinternal true
add_package python3 true



#os
add_package minimal false
add_package others false

add_package chrony true
add_package net-tools true
add_package dosfstools true
add_package unzip true
add_package bzip2 true
add_package wget true
add_package dos2unix true
add_package patch true
add_package patchutils true
add_package tcpdump true
add_package lftp true
add_package gdb true
add_package libcurl-devel true
add_package pcre-devel true




mkdir -p $SQUASHFS_ROOT
cd $ISO_TARGET
/usr/sbin/unsquashfs $ISO_SRC/LiveOS/squashfs.img
mount -o loop,rw $ISO_TARGET/squashfs-root/LiveOS/rootfs.img $SQUASHFS_ROOT
rm -rf $SQUASHFS_ROOT/usr/share/anaconda/pixmaps/rnotes
cp $cur_path/../../sidebar-logo.png $SQUASHFS_ROOT/usr/share/anaconda/pixmaps/
sed -i "s/{\"productName\": productName, \"productVersion\": productVersion}/{\"productName\": \"${TARGET_NAME}\", \"productVersion\": \"${TARGET_VERSION}\"}/g" $SQUASHFS_ROOT/usr/lib64/python2.7/site-packages/pyanaconda/product.py


umount $SQUASHFS_ROOT
/usr/sbin/mksquashfs $ISO_TARGET/squashfs-root/ $ISO_TARGET/squashfs.img
mv $ISO_TARGET/squashfs.img $ISO_SRC/LiveOS/squashfs.img



cd $ISO_SRC
createrepo -g repodata/comps.xml ./
genisoimage -joliet-long -V ${TARGET_NAME} -o $OUT -b isolinux/isolinux.bin -c isolinux/boot.cat -no-emul-boot -boot-load-size 4 -boot-info-table -R -J -v -cache-inodes -T -eltorito-alt-boot -e images/efiboot.img -no-emul-boot $ISO_SRC
isohybrid -v $OUT
implantisomd5 $OUT

cd $OLD_PWD

