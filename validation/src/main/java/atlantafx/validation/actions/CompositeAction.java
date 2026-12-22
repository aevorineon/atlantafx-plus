/* SPDX-License-Identifier: MIT */

package atlantafx.validation.actions;

import java.util.List;

/**
 * 代表将多个行动组合成一个单位的行动。
 *
 * <p> 执行这一行动,就代表了对每项基本行动的逐一呼吁。
 */
public interface CompositeAction extends Action {

    /**
     * 返回该综合行动所包含的基本行动清单。
     */
    List<Action> unwrap();
}