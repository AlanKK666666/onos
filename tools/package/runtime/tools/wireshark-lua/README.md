# wireshark-lua
## 使用方式
以前升级需要在Wireshark的安装目录中找到init.lua文件，并在最后添加自定义的lua插件。

但是wireshark升级到4.2版本后 init.lua放在原来的路径不起作用了，导致使用之前的方式指定自定义的插件无效。

把老版本的init.lua放在 wireshark/plugins的目录下就可以装载自己的lua脚本了。

注意：init.lua加载的自定义lua插件，还是放在之前的路径下

参考:
https://seanetnetworktech.feishu.cn/wiki/AgZzwAS6OiHZcokbCOCceq9Lnnh