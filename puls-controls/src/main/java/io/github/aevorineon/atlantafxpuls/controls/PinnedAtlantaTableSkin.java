/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.geometry.Bounds;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.skin.TableColumnHeader;
import javafx.scene.control.skin.TableViewSkin;
import java.util.*;

/**
 * 使用同一个原生 TableView 的表头和单元格实现边缘固定。
 * 不创建第二份列、行、焦点或选择模型。
 */
final class PinnedAtlantaTableSkin<S> extends TableViewSkin<S> {
    private final AtlantaTable<S> table;
    private final Map<Node, Saved> changed = new IdentityHashMap<>();
    private final Set<ScrollBar> bars=Collections.newSetFromMap(new IdentityHashMap<>());
    private final InvalidationListener update=unused->queue();
    private boolean queued;
    private boolean disposed;

    private record Saved(double translation,double viewOrder) {}

    PinnedAtlantaTableSkin(AtlantaTable<S> table){
        super(table);
        this.table=table;
        getVirtualFlow().needsLayoutProperty().addListener(update);
        table.widthProperty().addListener(update);
        table.fixedCellSizeProperty().addListener(update);
        table.effectiveNodeOrientationProperty().addListener(update);
        table.pinRevisionProperty().addListener(update);
    }

    @Override protected void layoutChildren(double x,double y,double width,double height){
        super.layoutChildren(x,y,width,height);
        if(table!=null)sync();
    }

    private void queue(){
        if(queued||disposed)return;
        queued=true;
        Platform.runLater(()->{queued=false;if(!disposed)sync();});
    }

    public void dispose(){
        disposed=true;
        getVirtualFlow().needsLayoutProperty().removeListener(update);
        table.widthProperty().removeListener(update);
        table.fixedCellSizeProperty().removeListener(update);
        table.effectiveNodeOrientationProperty().removeListener(update);
        table.pinRevisionProperty().removeListener(update);
        for(var bar:bars)bar.valueProperty().removeListener(update);
        bars.clear();
        restoreExcept(Collections.emptySet());
        table.setPinActive(false);
        super.dispose();
    }

    private void deactivate(){
        restoreExcept(Collections.emptySet());
        table.setPinActive(false);
    }

    private void sync(){
        if(table.getScene()==null||!table.canPaintPins()||
           table.getEffectiveNodeOrientation()==NodeOrientation.RIGHT_TO_LEFT){
            deactivate();return;
        }
        var flow=getVirtualFlow();
        for(Node node:flow.lookupAll(".scroll-bar"))
            if(node instanceof ScrollBar bar&&bars.add(bar))bar.valueProperty().addListener(update);

        var pane=flow.lookup(".clipped-container");
        if(pane==null||pane.getClip()==null){deactivate();return;}
        // VirtualFlow 平移内容同时反向移动裁切矩形；用真实裁切视口，不用内容原点。
        Bounds raw=pane.getClip().getBoundsInParent(), viewport=pane.localToScene(raw);
        double available=viewport.getWidth();
        if(available<=1||raw.getWidth()<=1){deactivate();return;}
        double scale=available/raw.getWidth();
        var left=leaves(table.leftPinned()); var right=leaves(table.rightPinned());
        double fixed=width(left)+width(right);
        double centerWidth=width(table.getVisibleLeafColumns())-fixed;
        if(left.isEmpty()&&right.isEmpty()||fixed*scale>available-Math.min(36,Math.max(0,centerWidth))){
            deactivate();return;
        }
        var slots=new IdentityHashMap<TableColumn<?,?>,Double>();
        double x=viewport.getMinX();
        for(var col:left){slots.put(col,x);x+=col.getWidth()*scale;}
        x=viewport.getMaxX()-width(right)*scale;
        for(var col:right){slots.put(col,x);x+=col.getWidth()*scale;}

        Set<Node> keep=Collections.newSetFromMap(new IdentityHashMap<>());
        var top=new IdentityHashMap<TableColumn<?,?>,Double>();
        for(var panel:table.leftPinned())putTop(panel,slots,top);
        for(var panel:table.rightPinned())putTop(panel,slots,top);
        var headerNodes=new java.util.HashSet<>(getTableHeaderRow().lookupAll(".column-header"));
        headerNodes.addAll(getTableHeaderRow().lookupAll(".nested-column-header"));
        for(Node node:headerNodes) {
            if(node instanceof TableColumnHeader header&&top.containsKey(header.getTableColumn())&&!withinPinnedAncestor(header,top)){
                place(header,top.get(header.getTableColumn()),"atp-frozen-header");
                keep.add(header);
            }
        }

        // 只处理原生 VirtualFlow 已经挂载的行；虚拟滚动和选择从不复制。
        for(Node node:flow.lookupAll(".table-row-cell")) {
            if(!(node instanceof TableRow<?> row)||row.isEmpty()||!row.isVisible())continue;
            for(Node child:row.getChildrenUnmodifiable()) {
                if(child instanceof TableCell<?,?> cell&&slots.containsKey(cell.getTableColumn())){
                    place(cell,slots.get(cell.getTableColumn()),"atp-frozen-cell");
                    keep.add(cell);
                }
            }
        }
        restoreExcept(keep);
        table.setPinActive(!keep.isEmpty());
    }

    private boolean withinPinnedAncestor(Node node,Map<TableColumn<?,?>,Double> top){
        for(Node p=node.getParent();p!=null&&p!=getTableHeaderRow();p=p.getParent())
            if(p instanceof TableColumnHeader h&&top.containsKey(h.getTableColumn()))return true;
        return false;
    }
    private void putTop(TableColumn<S,?> panel,Map<TableColumn<?,?>,Double> slots,Map<TableColumn<?,?>,Double> out){
        var leaves=leaves(List.of(panel));
        if(!leaves.isEmpty()&&slots.containsKey(leaves.getFirst()))out.put(panel,slots.get(leaves.getFirst()));
    }

    private List<TableColumn<S,?>> leaves(List<? extends TableColumn<S,?>> panels) {
        var out=new ArrayList<TableColumn<S,?>>();
        for(var parent:panels)addLeaves(parent,out);
        return out;
    }
    private void addLeaves(TableColumn<S,?> column,List<TableColumn<S,?>> out){
        if(!column.isVisible())return;
        if(column.getColumns().isEmpty()){out.add(column);return;}
        for(var sub:column.getColumns())addLeaves(sub,out);
    }

    private double width(List<? extends TableColumn<?,?>> cols){
        return cols.stream().mapToDouble(TableColumn::getWidth).sum();
    }

    private void place(Node node,double wanted,String css){
        Parent parent=node.getParent();
        if(parent==null)return;
        Bounds screen=node.localToScene(node.getLayoutBounds());
        double existing=parent.sceneToLocal(screen.getMinX(),screen.getMinY()).getX();
        double target=parent.sceneToLocal(wanted,screen.getMinY()).getX();
        changed.computeIfAbsent(node,n->new Saved(n.getTranslateX(),n.getViewOrder()));
        double move=node.getTranslateX()+target-existing;
        if(Math.abs(node.getTranslateX()-move)>.08)node.setTranslateX(move);
        if(node.getViewOrder()!=-100)node.setViewOrder(-100);
        if(!node.getStyleClass().contains(css))node.getStyleClass().add(css);
    }

    private void restoreExcept(Set<Node> keep){
        var entries=changed.entrySet().iterator();
        while(entries.hasNext()){
            var e=entries.next();var node=e.getKey();if(keep.contains(node))continue;
            node.setTranslateX(e.getValue().translation());node.setViewOrder(e.getValue().viewOrder());
            node.getStyleClass().removeAll("atp-frozen-cell","atp-frozen-header");
            entries.remove();
        }
    }
}
