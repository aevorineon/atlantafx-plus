# 订单台账与版本兼容

工作台是本机演示。它没有支付、库存服务器或商家后台；金额、库存和状态只描述本机台账。运行真实订单测试前，请备份已有数据，优先使用单独的测试文件。

## 确认、出库与价格

- 草稿可确认或取消；确认后可发货或取消；发货后可完成。完成和取消均为终态。
- 确认前校验整单可售量，成功才统一预留。从确认状态取消会释放预留；发货一次性扣减现货并释放预留。失败不会提交部分订单。
- 可售量等于现货减去预留。现货不可改到预留以下，被任何已保存订单引用的 SKU 不能删除。后续调价不会改动已有明细里的商品名称与单价。
- 文件事务重新读取最新快照，因此两个实例不能各按自己的旧库存超卖。普通编辑不等于实时多人协作；其他实例改动后用 F5 重新读取。

## 订单和邻接文件

`workspace.dat` 是最多 32 MiB 的未加密 PORD 快照，包含商品、封面、客户名称、备注、订单及时间。第一次成功保存非空商品扩展属性会写入 V2；本版可打开此前的 V1，旧版无法打开 V2。因此不能把解压旧版程序当成回退数据。未知版本、截断或损坏会报错，不会被自动重置。确认目录可写且文件系统支持原子替换；若不支持则写入失败，而不是原地覆盖。

履约与售后另存为同目录同名前缀的 `.operations`，不会在登记交接时改写商品库存。退出程序再备份两份订单数据。若还要迁移供应商业务，则另外复制同基名的 `.suppliers` 文件；它不在订单台账格式中。相邻 `.lck` 是锁位置，不是业务数据；运行中不要删除。Windows 原子替换与目录权限不能由 Linux 测试推出。

本机偏好另用 Java Preferences；改用一个测试台账不会隔离头像、主题等偏好。工作台没有自动备份、跨机器同步或并发团队账户。

## V1 合成夹具

`order-management/src/test/resources/atlantafx/orders/domain/commerce-workspace-v1.dat` 来自旧版 `atlantafx-plus-commerce-source.zip` 中的 V1 OrderStore/OrderFile（源码包 SHA-256 `0a2faba52c54c49644e6d88bf1b1ef31039d73710806fef01e1c53ceabf9cf36`）。数据是草稿、待发货、已发货各一笔的虚构订单；夹具 SHA-256 是 `35629eb8e9ecc8b4c2cb87ede32d0bcd8fa60205178fb7f309f254fbe0f0d861`。

如需重新生成，用 JDK 25 单独编译旧版 V1 的两个类和 `qa/WriteCommerceV1Fixture.java`，向全新路径执行 `atlantafx.orders.domain.WriteCommerceV1Fixture`。随机单号会使字节哈希不同，不改变历史金额和库存预期。日常验证保留版本固定的测试资源。

```powershell
mvn -Porders -pl order-management -am -Dtest=CommerceV1MigrationTest,OrderStoreTest,OrderAnalyticsTest -Dsurefire.failIfNoSpecifiedTests=false test
```
