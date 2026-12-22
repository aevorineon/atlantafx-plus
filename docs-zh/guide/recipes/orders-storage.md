# 订单工作区与安全备份

订单工作台是单机示例。默认数据文件为用户主目录下 `.atlantafx-plus/orders/workspace.dat`，不是随源码解压到当前文件夹的文件。解压两个源码版本，不意味着它们各用独立台账。

## 用单独文件练习

在 Windows PowerShell 执行：

```powershell
$trial = Join-Path $env:LOCALAPPDATA 'AtlantaFXPlus\tutorial'
New-Item -ItemType Directory -Force -Path $trial | Out-Null
$env:PLUS_ORDERS_FILE = Join-Path $trial 'practice-workspace.dat'
mvn -Porders javafx:run
```

`PLUS_ORDERS_FILE` 由 Maven 子进程继承，适合源码入口。直接使用 Java 启动自建应用时，可传系统属性 `-Dplus.orders.file=路径`，其优先级高于该环境变量。若想让默认路径生效，只清除**当前终端**的变量（关闭测试实例后执行 `Remove-Item Env:PLUS_ORDERS_FILE`）。目录应可写并支持原子替换。

## 备份和试用新版

1. 退出所有仍可能写该工作区的窗口，确认待处理操作已结束。
2. 复制台账文件。旁边如有同名加 `.operations` 后缀的履约和售后文件，也一并复制；供应商模块已产生的 `.suppliers` 文件可一并备份，保持基名匹配。
3. 保留原件不动，把新版本指向独立目录内的**复制品**。操作前记录订单数量、关键草稿与库存。
4. 旧版本只应打开保留的旧格式文件。新版本能读 V1；首次成功保存非空商品扩展信息时会写 V2，早期仅支持 V1 的程序不能读 V2。重新解压旧源码不是恢复文件格式。已发生在 V2 文件的后续变更，不会自动回到保留的旧副本。

相邻的 `.lck` 文件是并发锁定位，不是工作区备份内容；不要在应用运行时删除锁文件。Java Preferences 保存主题、启动页和头像等本机偏好，和业务台账独立。切换数据路径不隔离 Java Preferences。CSV 是报表，不是恢复格式。

## 数据有什么边界

本地台账和履约文件未加密，可能含客户名和备注，请限制本机访问权限。写入使用同目录临时文件、文件同步及原子替换；不支持原子替换时应失败，而不是非原子覆盖。损坏、截断或未知版本会报错并保留原件；请先留存原件，再看正确的数据路径和版本。没有自动备份、网络共享盘一致性、断电后保留最后提交或服务器多用户事务的承诺。

