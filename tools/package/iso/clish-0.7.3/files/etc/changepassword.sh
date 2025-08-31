#!/bin/bash
#$1 old password $2 new password $3 New password
if [ "$2" != "$3" ]; then
echo "[NEW passwords are different with each other. Please try again.]"
echo "[ERROR]"
else
if [ "$1" != $(cat /etc/clish/oldpassword) ]; then
echo "[OLD password is wrong. Please try again.]"
echo "[ERROR]"
else
echo hiliadmin:$2 | chpasswd
echo "[You have changed hiliadmin's password to $2 successfully.]"
echo "[SUCCESS]"
echo "$2" > /etc/clish/oldpassword
fi
fi