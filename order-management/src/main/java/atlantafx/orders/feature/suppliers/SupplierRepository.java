/* SPDX-License-Identifier: MIT */
package atlantafx.orders.feature.suppliers;

import java.io.IOException;
import java.util.List;
import java.util.function.UnaryOperator;

/** 数据边界：生产接入可改为数据库或服务端 API，保持用例和界面分离。 */
public interface SupplierRepository {
    List<Supplier> load() throws IOException;

    /** 在一次事务中读取最新数据、应用更改，再返回已提交快照。 */
    List<Supplier> update(UnaryOperator<List<Supplier>> change) throws IOException;
}
