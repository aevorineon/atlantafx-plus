/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

/**
 * 代表验证规则的连锁行为.
 *
 * <p>这个enum决定是继续还是停止验证
 * (a)根据审定规则的结果制定的程序。
 */
public enum Cascade {

    /**
     * 表示审定进程应继续;
     * 以至下一个规则,即使当前规则失败。
     */
    CONTINUE,

    /**
     * 表示验证过程应当停止
     * 如果当前规则失败, 立即执行。
     */
    STOP
}
