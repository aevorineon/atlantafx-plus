/*
 * SPDX-License-Identifier: MIT
 *
 * Copyright (c) 2014, 2021, ControlsFX
 * All rights reserved.
 * <p>
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 * * Redistributions of source code must retain the above copyright
 * notice, this list of conditions and the following disclaimer.
 * * Redistributions in binary form must reproduce the above copyright
 * notice, this list of conditions and the following disclaimer in the
 * documentation and/or other materials provided with the distribution.
 * * Neither the name of ControlsFX, any associated website, nor the
 * names of its contributors may be used to endorse or promote products
 * derived from this software without specific prior written permission.
 * <p>
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL CONTROLSFX BE LIABLE FOR ANY
 * DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package atlantafx.base.controls;

import atlantafx.base.controls.Breadcrumbs.BreadCrumbItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.SkinBase;
import javafx.scene.control.TreeItem.TreeModificationEvent;
import org.jspecify.annotations.Nullable;

/**
 * {@link Breadcrumbs}控件的默认外皮.
 */
public class BreadcrumbsSkin<T> extends SkinBase<Breadcrumbs<T>> {

    protected static final PseudoClass FIRST = PseudoClass.getPseudoClass("first");
    protected static final PseudoClass LAST = PseudoClass.getPseudoClass("last");

    protected final EventHandler<TreeModificationEvent<Object>> treeChildrenModifiedHandler =
        _ -> updateBreadCrumbs();

    public BreadcrumbsSkin(final Breadcrumbs<T> control) {
        super(control);

        control.selectedCrumbProperty().addListener(
            (_, old, val) -> updateSelectedPath(old, val)
        );
        updateSelectedPath(getSkinnable().selectedCrumbProperty().get(), null);
    }

    @Override
    protected void layoutChildren(double x, double y, double width, double height) {
        double controlHeight = getSkinnable().getHeight();
        double nodeX = x, nodeY;

        for (int i = 0; i < getChildren().size(); i++) {
            Node node = getChildren().get(i);

            double nodeWidth = snapSizeX(node.prefWidth(height));
            double nodeHeight = snapSizeY(node.prefHeight(-1));

            // 面包屑中的中节点
            nodeY = nodeHeight < controlHeight ? (controlHeight - nodeHeight) / 2 : y;

            node.resizeRelocate(nodeX, nodeY, nodeWidth, nodeHeight);
            nodeX += nodeWidth;
        }
    }

    @Override
    protected double computeMinWidth(double height, double topInset, double rightInset,
                                     double bottomInset, double leftInset) {
        double width = 0;
        for (Node node : getChildren()) {
            if (!node.isManaged()) {
                continue;
            }
            width += snapSizeX(node.prefWidth(height));
        }

        return width + rightInset + leftInset;
    }

    protected void updateSelectedPath(@Nullable BreadCrumbItem<T> old, @Nullable BreadCrumbItem<T> val) {
        if (old != null) {
            old.removeEventHandler(BreadCrumbItem.childrenModificationEvent(), treeChildrenModifiedHandler);
        }
        if (val != null) {
            val.addEventHandler(BreadCrumbItem.childrenModificationEvent(), treeChildrenModifiedHandler);
        }
        updateBreadCrumbs();
    }

    protected void updateBreadCrumbs() {
        getChildren().clear();
        BreadCrumbItem<T> selectedTreeItem = getSkinnable().getSelectedCrumb();
        Node divider;
        if (selectedTreeItem != null) {
            // 在第一个节点前可选择插入分隔符
            divider = createDivider(null);
            if (divider != null) {
                divider.pseudoClassStateChanged(FIRST, true);
                divider.pseudoClassStateChanged(LAST, false);
                getChildren().add(divider);
            }

            List<BreadCrumbItem<T>> crumbs = constructFlatPath(selectedTreeItem);
            for (BreadCrumbItem<T> treeItem : crumbs) {
                ButtonBase crumb = createCrumb(treeItem);
                crumb.pseudoClassStateChanged(FIRST, treeItem.isFirst());
                crumb.pseudoClassStateChanged(LAST, treeItem.isLast());
                getChildren().add(crumb);

                // 为了灵活起见,用户有责任决定
                // whether insert divider after the last node or not
                divider = createDivider(treeItem);
                if (divider != null) {
                    if (treeItem.isLast()) {
                        divider.pseudoClassStateChanged(FIRST, false);
                        divider.pseudoClassStateChanged(LAST, true);
                    }
                    getChildren().add(divider);
                }
            }
        }
    }

    /**
     * 构造一个平面的屑列表.
     *
     * @param bottomMost 路径末端的克姆节点
     */
    protected List<BreadCrumbItem<T>> constructFlatPath(BreadCrumbItem<T> bottomMost) {
        List<BreadCrumbItem<T>> path = new ArrayList<>();

        BreadCrumbItem<T> current = bottomMost;
        do {
            path.add(current);
            current.setFirst(false);
            current.setLast(false);
            current = (BreadCrumbItem<T>) current.getParent();
        } while (current != null);

        Collections.reverse(path);

        // 如果路径由单个项目组成,则它视为第一,但不是最后一个
        if (!path.isEmpty()) {
            path.getFirst().setFirst(true);
        }
        if (path.size() > 1) {
            path.getLast().setLast(true);
        }

        return path;
    }

    protected ButtonBase createCrumb(BreadCrumbItem<T> treeItem) {
        ButtonBase crumb = getSkinnable().getCrumbFactory().call(treeItem);
        crumb.setMnemonicParsing(false);

        if (!crumb.getStyleClass().contains("crumb")) {
            crumb.getStyleClass().add("crumb");
        }

        // 聆听每个面包屑的动作事件
        crumb.setOnAction(_ -> onBreadCrumbAction(treeItem));

        return crumb;
    }

    protected @Nullable Node createDivider(@Nullable BreadCrumbItem<T> treeItem) {
        Node divider = getSkinnable().getDividerFactory().call(treeItem);
        if (divider == null) {
            return null;
        }

        if (!divider.getStyleClass().contains("divider")) {
            divider.getStyleClass().add("divider");
        }

        return divider;
    }

    /**
     * 当面包屑 得到动作事件.
     *
     * @param crumbModel 接获了动作事件的碎屑
     */
    protected void onBreadCrumbAction(BreadCrumbItem<T> crumbModel) {
        final Breadcrumbs<T> breadCrumbBar = getSkinnable();

        // fire the composite event in the breadCrumbBar
        Event.fireEvent(breadCrumbBar, new Breadcrumbs.BreadCrumbActionEvent<>(crumbModel));

        // 导航到被点击的碎屑
        if (breadCrumbBar.isAutoNavigationEnabled()) {
            breadCrumbBar.setSelectedCrumb(crumbModel);
        }
    }
}
