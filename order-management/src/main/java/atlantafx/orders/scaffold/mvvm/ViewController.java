/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.mvvm;

/** 控制器只做视图连线；构造器显式接收 ViewModel 或提供所需服务，无反射实例化。 */
public interface ViewController<M extends ViewModel> {
    M viewModel();
}
