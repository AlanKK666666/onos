#!/bin/bash

## generate root password
#python -c "import crypt, getpass, pwd; print(crypt.crypt(getpass.getpass(), '\$6\$fpcadmin\$'))"
##

OUT=`pwd`/${1:-CONTROLLER-V2.1.0.iso}
CONTROLLER_VERSION=${2:-2.1.0}
ONOS_VERSION=${3:-2.3.0}



echo "#####################"
echo ""
echo "build $OUT"
echo ""
echo "#####################"


[ -f /usr/bin/genisoimage ] || (echo "genisoimage not found" && exit 1)
[ -f /usr/bin/dos2unix ] || (echo "dos2unix not found" && exit 1)

#mkdir /media/CentOS-7.9/
#mount CentOS-7-x86_64-DVD-2009.iso /media/CentOS-7.9/
#grep -vwf patch.txt kvm.txt|sort

OLD_PWD=`pwd`

export CentOS_MEDIA=/media/CentOS-7.9

if [ ! -d "$CentOS_MEDIA" ] ; 
then
  mkdir -p $CentOS_MEDIA
fi

mount /dev/cdrom $CentOS_MEDIA

CentOS_BuildTag=`cat $CentOS_MEDIA/CentOS_BuildTag`

if [ '20201029-1700' != $CentOS_BuildTag ];then
	echo "Only Support CentOS-7.9!"
	exit -1;
fi

cur_path="$(cd "$(dirname "$0")" && pwd)"


# check ks.cfg
ksvalidator ${cur_path}/ks.cfg


ISO_ROOT=/tmp/onos-${ONOS_VERSION}-build-iso
ISO_SRC=$ISO_ROOT/source
ISO_TARGET=$ISO_ROOT/target
SQUASHFS_ROOT=$ISO_ROOT/squashfs-root
EFIBOOT_ROOT=$ISO_ROOT/efiboot-root


rm -rf $ISO_ROOT

mkdir $ISO_ROOT
mkdir $ISO_SRC
mkdir $ISO_TARGET



/usr/bin/rsync -a --exclude=Packages/ --exclude=repodata/ $CentOS_MEDIA/ $ISO_SRC
mkdir -p $ISO_SRC/{Packages,repodata}




#awk '{print $0}' ${cur_path}/install.log |xargs -i cp $CentOS_MEDIA/Packages/{}.rpm $ISO_SRC/Packages/
#/bin/cp -rf ${cur_path}/*.rpm $ISO_SRC/Packages/

/bin/cp -rf ${cur_path}/isolinux.cfg $ISO_SRC/isolinux/
sed -i "s/__PRODUCT_NAME__/CONTROLLER/g" $ISO_SRC/isolinux/isolinux.cfg
sed -i "s/__PRODUCT_VERSION__/$CONTROLLER_VERSION/g" $ISO_SRC/isolinux/isolinux.cfg

/bin/cp -rf ${cur_path}/grub.cfg $ISO_SRC/EFI/BOOT/
sed -i "s/__PRODUCT_NAME__/CONTROLLER/g" $ISO_SRC/EFI/BOOT/grub.cfg
sed -i "s/__PRODUCT_VERSION__/$CONTROLLER_VERSION/g" $ISO_SRC/EFI/BOOT/grub.cfg

#Edit grub.cfg inside the efiboot.img 
mkdir -p $EFIBOOT_ROOT
mount -o loop $ISO_SRC/images/efiboot.img $EFIBOOT_ROOT
cp -rf $ISO_SRC/EFI/BOOT/grub.cfg $EFIBOOT_ROOT/EFI/BOOT/
umount $EFIBOOT_ROOT

cp -rf ${cur_path}/ks.cfg $ISO_SRC/isolinux/
sed -i "s/__PRODUCT_NAME__/CONTROLLER/g" $ISO_SRC/isolinux/ks.cfg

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


#controller

#onos
add_package onos true
#pof-proxy
#add_package pof-proxy true
#routingengine
add_package routingengine true
#ovs
add_package openvswitch true
#kvm
add_package qemu-kvm true
add_package qemu-img true
add_package libvirt true
add_package libvirt-python true
add_package libvirt-client true
add_package virt-install true
#jdk
add_package java-11-openjdk true
#clish
add_package clish true
#clish
add_package telnet-server true
#update ssh
add_package openssh-update true


#os
add_package minimal false
add_package others false

add_package chrony true
add_package net-tools true
add_package lrzsz true
add_package dosfstools true
add_package efibootmgr true
add_package grub2-efi-x64 true
add_package shim-x64 true
add_package ntfs-3g true
add_package unzip true
add_package bzip2 true
add_package wget true
add_package dos2unix true
add_package patch true
add_package patchutils true
add_package tcpdump true
add_package lftp true
add_package gdb true







mkdir -p $SQUASHFS_ROOT
cd $ISO_TARGET
/usr/sbin/unsquashfs $ISO_SRC/LiveOS/squashfs.img
mount -o loop,rw $ISO_TARGET/squashfs-root/LiveOS/rootfs.img $SQUASHFS_ROOT
rm -rf $SQUASHFS_ROOT/usr/share/anaconda/pixmaps/rnotes
cp $cur_path/../sidebar-logo.png $SQUASHFS_ROOT/usr/share/anaconda/pixmaps/
sed -i "s/{\"productName\": productName, \"productVersion\": productVersion}/{\"productName\": \"CONTROLLER\", \"productVersion\": \"$CONTROLLER_VERSION\"}/g" $SQUASHFS_ROOT/usr/lib64/python2.7/site-packages/pyanaconda/product.py


umount $SQUASHFS_ROOT
/usr/sbin/mksquashfs $ISO_TARGET/squashfs-root/ $ISO_TARGET/squashfs.img
mv $ISO_TARGET/squashfs.img $ISO_SRC/LiveOS/squashfs.img



cd $ISO_SRC
createrepo -g repodata/comps.xml ./

genisoimage -joliet-long -V CONTROLLER -o $OUT -b isolinux/isolinux.bin -c isolinux/boot.cat -no-emul-boot -boot-load-size 4 -boot-info-table -R -J -v -cache-inodes -T -eltorito-alt-boot -e images/efiboot.img -no-emul-boot $ISO_SRC
isohybrid -v $OUT
implantisomd5 $OUT

cd $OLD_PWD

