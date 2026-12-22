/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.scaffold.access.AccessDeniedException;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.OrderDemoProfiles;
import atlantafx.orders.scaffold.access.PermissionView;
import atlantafx.orders.scaffold.ui.AdminFeedback;
import atlantafx.orders.scaffold.ui.AdminImages;
import atlantafx.orders.scaffold.ui.AdminSurfaces;
import atlantafx.orders.scaffold.ui.AdminTables;
import static atlantafx.orders.scaffold.access.OrderAccess.*;
import atlantafx.base.controls.CustomTextField;
import atlantafx.base.layout.InputGroup;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.CatalogDetails;
import atlantafx.orders.domain.OrderStore.CatalogProduct;
import io.github.aevorineon.atlantafxpuls.controls.AtlantaDescriptions;
import io.github.aevorineon.atlantafxpuls.controls.AtlantaTable;
import io.github.aevorineon.atlantafxpuls.controls.Avatar;
import io.github.aevorineon.atlantafxpuls.controls.Badge;
import io.github.aevorineon.atlantafxpuls.controls.Cascader;
import io.github.aevorineon.atlantafxpuls.controls.ImageCropPane;
import io.github.aevorineon.atlantafxpuls.controls.Popconfirm;
import io.github.aevorineon.atlantafxpuls.controls.PulsForm;
import io.github.aevorineon.atlantafxpuls.controls.PulsInputNumber;
import io.github.aevorineon.atlantafxpuls.controls.PulsInputTag;
import io.github.aevorineon.atlantafxpuls.controls.Upload;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

/** 商品与库存实际业务页。覆盖图片、分类、标签、补货、检索和安全删除。 */
final class ProductCatalog {
    private static final String CSS=ProductCatalog.class.getResource("order-workspace.css").toExternalForm();
    private static final List<Cascader.Option<String>> CATEGORIES=List.of(
        branch("office","办公用品",leaf("office/support","支架与护具"),leaf("office/id","工牌与耗材")),
        branch("tech","数码配件",leaf("tech/cables","线材"),leaf("tech/charging","充电配件")),
        branch("tools","工具仓储",leaf("tools/boxes","工具箱"),leaf("tools/consumables","工具耗材")),
        leaf("other","其他商品"));
    private enum Stock { ALL("全部库存"),REORDER("待补货"),OUT("无可售"),RESERVED("有预留");
        final String name;
        Stock(String name){this.name=name;}
        @Override public String toString(){return name;}
    }
    private final OrderStore store;
    private final AccessSession access;
    private final StackPane surface;
    private final VBox root=new VBox(12);
    private final AtlantaTable<CatalogProduct> table=AdminTables.frame(new AtlantaTable<>());
    private final CustomTextField search=new CustomTextField();
    private final Cascader<String> categoryFilter=new Cascader<>();
    private final ComboBox<Stock> filter=new ComboBox<>(FXCollections.observableArrayList(Stock.values()));
    private final ChoiceBox<Integer> pageSize=new ChoiceBox<>(FXCollections.observableArrayList(10,20,50));
    private final Label summary=new Label(),notice=new Label(),pageLocation=new Label();
    private final Button previous=button("products-prev","上一页"),next=button("products-next","下一页");
    private final HBox pager=new HBox(8,previous,pageLocation,next);
    private final Label empty=new Label();
    private final Badge lowBadge;
    private final Map<String,Image> thumbnails=new LinkedHashMap<>(48,0.75f,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String,Image> ignored){return size()>40;}
    };
    private List<CatalogProduct> snapshot=List.of();
    private int page;
    private boolean changingQuery, rendering;

    ProductCatalog(OrderStore store,StackPane surface) {
        this(store,surface,new AccessSession(OrderDemoProfiles.Profile.DEMO_ADMIN.principal()));
    }

    ProductCatalog(OrderStore store,StackPane surface,AccessSession access) {
        this.access=Objects.requireNonNull(access);
        this.store=Objects.requireNonNull(store);
        this.surface=Objects.requireNonNull(surface);
        root.setId("products-page");
        root.setMinWidth(0);
        root.getStyleClass().add("commerce-workspace");
        AdminSurfaces.page(root);
        root.getStylesheets().add(CSS);
        var heading=new Label("商品与库存");
        heading.getStyleClass().add("commerce-title");
        var caption=new Label("维护可售目录、商品封面和补货阈值。可售 = 现货 − 订单预留。");
        caption.getStyleClass().add("commerce-caption");
        caption.setWrapText(true);
        summary.getStyleClass().add("commerce-summary");

        search.setId("products-search");
        search.setPromptText("SKU、商品名称或标签");
        search.setPrefWidth(210);
        search.setAccessibleText("搜索商品");
        var clear=button("products-clear-search","清空");
        clear.disableProperty().bind(search.textProperty().isEmpty());
        clear.setOnAction(e->search.clear());
        var query=new InputGroup(search,clear);
        search.textProperty().addListener((o,a,b)->firstPage());

        categoryFilter.setId("products-category-filter");
        categoryFilter.setAccessibleText("筛选商品分类");
        categoryFilter.setOptions(CATEGORIES);
        categoryFilter.setAllowBranchSelection(true);
        categoryFilter.valueProperty().addListener((o,a,b)->firstPage());
        filter.setId("products-stock-filter");
        filter.setAccessibleText("筛选库存");
        filter.setValue(Stock.ALL);
        filter.valueProperty().addListener((o,a,b)->firstPage());
        var perPage=new HBox(6,new Label("每页"),pageSize);
        perPage.setAlignment(Pos.CENTER_LEFT);
        var reset=button("products-reset-filters","重置筛选");
        reset.setOnAction(e->changeFilters(Stock.ALL));
        reset.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
            ()->(search.getText()==null || search.getText().isBlank()) && categoryFilter.getValue()==null &&
                Objects.requireNonNullElse(filter.getValue(),Stock.ALL)==Stock.ALL,
            search.textProperty(),categoryFilter.valueProperty(),filter.valueProperty()));
        var filters=toolbar("products-filters",query,categoryFilter,filter,reset,perPage);

        var create=button("products-new","新增商品");
        create.getStyleClass().add("accent");
        create.setOnAction(e->edit(null));
        var inspect=button("products-details","查看详情");
        inspect.setOnAction(e->details(selected()));
        var update=button("products-edit","编辑商品");
        update.setOnAction(e->edit(selected()));
        var remove=button("products-delete","删除商品");
        remove.setOnAction(e->confirmRemoval(remove));
        for(var action:List.of(create,update,remove)) PermissionView.showWhen(action,access,PRODUCTS_WRITE.capability());
        for(var action:List.of(inspect,update,remove))
            action.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        var replenish=button("products-replenish","查看待补货");
        replenish.setOnAction(e->changeFilters(Stock.REORDER));
        lowBadge=new Badge(replenish);
        lowBadge.setTone(Badge.Tone.WARNING);
        lowBadge.setOffset(5,-4);
        var actions=toolbar("products-actions",create,inspect,update,remove,lowBadge);

        buildTable();
        pageSize.setId("products-page-size");
        pageSize.setValue(10);
        pageSize.valueProperty().addListener((o,a,b)->firstPage());
        previous.setOnAction(e->{page--;render();});
        next.setOnAction(e->{page++;render();});
        pager.setAlignment(Pos.CENTER_LEFT);
        pager.setId("products-pagination");
        notice.setId("products-notice");
        notice.setWrapText(true);
        notice.setVisible(false);
        notice.managedProperty().bind(notice.visibleProperty());
        root.getChildren().addAll(new VBox(4,heading,caption,summary),filters,actions,notice,table,pager);
        VBox.setVgrow(table,Priority.ALWAYS);
    }

    Node view(){return root;}
    void refresh(){thumbnails.clear();snapshot=access.allows(PRODUCTS_READ.capability())?store.catalogProducts():List.of();render();}
    private CatalogProduct selected(){return table.getSelectionModel().getSelectedItem();}
    private void firstPage(){if(!changingQuery){page=0;render();}}
    private void changeFilters(Stock mode) {
        changingQuery=true;
        try { search.clear(); categoryFilter.clear(); filter.setValue(mode); }
        finally { changingQuery=false; }
        firstPage();
    }

    private static FlowPane toolbar(String id,Node... children) {
        var row=AdminSurfaces.toolbar(new FlowPane(8,8,children));
        row.setId(id);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinWidth(0);
        return row;
    }

    private void buildTable() {
        table.setId("products-table");
        table.setMinHeight(135);
        empty.getStyleClass().add("commerce-empty");
        empty.setWrapText(true);
        empty.setMinWidth(0);
        table.setPlaceholder(empty);
        table.setStriped(true);
        var cover=table.addColumn("封面",it->it);
        cover.setSortable(false);
        cover.setMinWidth(54);cover.setPrefWidth(64);cover.setMaxWidth(78);
        cover.setCellFactory(c->new TableCell<>() {
            {setAlignment(Pos.CENTER);}
            @Override protected void updateItem(CatalogProduct item,boolean empty) {
                super.updateItem(item,empty);
                setGraphic(empty || item==null?null:avatar(item,30));
            }
        });
        table.addOverflowColumn("SKU",it->it.product().sku(),s->s).setPrefWidth(116);
        table.addOverflowColumn("商品名称",it->it.product().name(),s->s).setPrefWidth(140);
        table.addOverflowColumn("分类",it->categoryLabel(it.details().category()),s->s).setPrefWidth(104);
        var price=table.addColumn("单价",it->it.product().price());
        price.setPrefWidth(75);
        price.setCellFactory(c->new TableCell<>() {
            @Override protected void updateItem(BigDecimal value,boolean empty) {
                super.updateItem(value,empty);setText(empty || value==null?null:money(value));
            }
        });
        table.addColumn("现货",it->it.product().stock()).setPrefWidth(65);
        table.addColumn("预留",it->it.product().reserved()).setPrefWidth(65);
        table.addColumn("可售",it->it.product().available()).setPrefWidth(65);
        table.setRowFactory(t->{
            var row=new TableRow<CatalogProduct>();
            row.setOnMouseClicked(e->{if(e.getButton()==javafx.scene.input.MouseButton.PRIMARY && e.getClickCount()==2&&!row.isEmpty()) details(row.getItem());});
            return row;
        });
        table.setRowTone(it->it.product().available()==0?AtlantaTable.RowTone.DANGER:
            it.needsReorder()?AtlantaTable.RowTone.WARNING:AtlantaTable.RowTone.NONE);
        table.setOnKeyPressed(e->{if(e.getCode()==KeyCode.ENTER && selected()!=null){e.consume();details(selected());}});
        table.setSortPolicy(t->{if(!rendering) firstPage();return true;});
    }

    private List<CatalogProduct> matchingRows() {
        String needle=search.getText()==null?"":search.getText().strip().toLowerCase(Locale.ROOT);
        String category=categoryFilter.getValue();
        Stock mode=Objects.requireNonNullElse(filter.getValue(),Stock.ALL);
        var rows=snapshot.stream().filter(item->{
            var product=item.product();var attributes=item.details();
            return (category==null || category.equals(attributes.category()) || attributes.category().startsWith(category+"/")) &&
                (needle.isEmpty() || product.sku().toLowerCase(Locale.ROOT).contains(needle)
                    || product.name().toLowerCase(Locale.ROOT).contains(needle)
                    || attributes.tags().stream().anyMatch(t->t.toLowerCase(Locale.ROOT).contains(needle))) &&
                switch(mode){
                    case ALL -> true;
                    case REORDER -> item.needsReorder();
                    case OUT -> product.available()==0;
                    case RESERVED -> product.reserved()>0;
                };
        });
        if(table.getComparator()!=null) rows=rows.sorted(table.getComparator());
        return rows.toList();
    }

    private void reveal(String sku) {
        var matched=matchingRows();
        int limit=Objects.requireNonNullElse(pageSize.getValue(),10);
        for(int i=0;i<matched.size();i++) if(sku.equals(matched.get(i).product().sku())) {
            page=i/limit; render(matched,sku); table.scrollTo(i%limit); return;
        }
        // 保留当前筛选；不可见的保存结果由反馈文字解释。
        showNotice("已保存商品 "+sku+"；当前筛选未包含该商品。",false);
    }

    private void render() {
        String key=selected()==null?null:selected().product().sku();
        render(matchingRows(),key);
    }

    private void render(List<CatalogProduct> matched,String key) {
        int limit=Objects.requireNonNullElse(pageSize.getValue(),10);
        int pages=Math.max(1,(matched.size()+limit-1)/limit);
        page=Math.clamp(page,0,pages-1);
        int from=page*limit,to=Math.min(from+limit,matched.size());
        rendering=true;
        try {
            table.getSelectionModel().clearSelection();
            table.getItems().setAll(matched.subList(from,to));
        } finally { rendering=false; }
        empty.setText(snapshot.isEmpty()?"暂无商品档案。":"没有符合条件的商品。可调整关键词、分类或库存筛选。");
        if(key!=null) table.getItems().stream().filter(row->key.equals(row.product().sku())).findFirst()
            .ifPresent(row->table.getSelectionModel().select(row));
        int low=(int)snapshot.stream().filter(CatalogProduct::needsReorder).count();
        lowBadge.setCount(low);
        summary.setText("显示 "+matched.size()+" / "+snapshot.size()+" 种商品 · "+low+" 种需要补货");
        pageLocation.setText((page+1)+" / "+pages);
        previous.setDisable(page==0);next.setDisable(page+1>=pages);
        pager.setVisible(pages>1);pager.setManaged(pages>1);
    }

    private Avatar avatar(CatalogProduct item,int size) {
        var name=item.product().name();
        var image=new Avatar(name.substring(0,name.offsetByCodePoints(0,1)),size);
        image.setAvatarShape(Avatar.Shape.SQUARE);
        image.setAccessibleText(name+"的封面");
        if(item.details().hasCover()) {
            Image cover=size<=32?thumbnails.computeIfAbsent(item.product().sku(),key->decode(item.details().cover(),48)):decode(item.details().cover(),0);
            if(cover!=null) image.setImage(cover);
        }
        return image;
    }

    private void details(CatalogProduct item) {
        if(!access.allows(PRODUCTS_READ.capability()) || item==null) return;
        var product=item.product();var details=item.details();
        var summary=new AtlantaDescriptions();
        summary.setId("product-detail-summary");
        summary.setBordered(false); // 信息分组已描边，描述网格不再嵌套第二层边框。
        summary.setColumns(2);
        summary.setLabelWidth(80);
        var cover=avatar(item,58);
        var picture=button("products-view-cover","预览封面");
        var image=decode(details.cover(),0);
        picture.setDisable(image==null);
        picture.setOnAction(e->{
            if(access.allows(PRODUCTS_READ.capability()))
                AdminImages.preview((StackPane)picture.getScene().lookup("#product-dialog-surface"),image,product.name()+"的封面");
        });
        var tags=new Label(details.tags().isEmpty()?"未设置":String.join("、",details.tags()));
        tags.setWrapText(true);
        summary.setItems(List.of(new AtlantaDescriptions.Item("SKU",product.sku()),
            new AtlantaDescriptions.Item("分类",categoryLabel(details.category())),
            new AtlantaDescriptions.Item("单价",money(product.price())),
            new AtlantaDescriptions.Item("补货阈值",Integer.toString(details.reorderPoint())),
            new AtlantaDescriptions.Item("现货",Integer.toString(product.stock())),
            new AtlantaDescriptions.Item("预留",Integer.toString(product.reserved())),
            new AtlantaDescriptions.Item("可售",Integer.toString(product.available())),
            new AtlantaDescriptions.Item("库存状态",item.needsReorder()?"待补货":"库存正常"),
            new AtlantaDescriptions.Item("标签",tags,2)));
        var coverRow=new HBox(12,cover,picture);coverRow.setAlignment(Pos.CENTER_LEFT);
        var contents=OrderDialogChrome.detailSection("商品信息",coverRow,summary);
        var viewport=OrderDialogChrome.scrollBody(contents,root.getScene().getWindow(),370);
        var dialog=dialog("商品详情 · "+product.name(),viewport);
        dialog.getDialogPane().getButtonTypes().add(new ButtonType("完成",ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.show();
    }

    private void confirmRemoval(Button anchor) {
        if(!access.allows(PRODUCTS_WRITE.capability())) return;
        var current=selected();
        if(current==null) return;
        AdminFeedback.popconfirm(anchor,"确定删除“"+current.product().name()+"”？已被订单引用的商品无法删除。",confirm->{
            confirm.setWidth(310);
            confirm.setConfirmText("删除商品");
            confirm.setConfirmTone(Popconfirm.ButtonTone.DANGER);
            confirm.setOnConfirm(()->{
                try {
                    access.require(PRODUCTS_WRITE.capability());
                    if(!store.deleteCatalogProduct(current)) throw new IllegalStateException("商品已经不存在，请刷新。");
                    refresh();showNotice("已删除商品 "+current.product().name(),false);
                } catch(IOException failure){showNotice("删除未保存，请检查工作区文件权限。",true);}
                catch(IllegalStateException | AccessDeniedException failure){showNotice(failure.getMessage(),true);}
            });
        });
    }

    private void edit(CatalogProduct current) {
        if(!access.allows(PRODUCTS_WRITE.capability())) return;
        var product=current==null?null:current.product();
        var attributes=current==null?CatalogDetails.EMPTY:current.details();
        var sku=new TextField(product==null?"":product.sku());
        sku.setId("product-sku");
        sku.setEditable(product==null);
        var name=new TextField(product==null?"":product.name());
        name.setId("product-name");
        var price=number("product-price",product==null?BigDecimal.ZERO:product.price(),2);
        var stock=number("product-stock",BigDecimal.valueOf(product==null?0:product.stock()),0);
        var reorder=number("product-reorder",BigDecimal.valueOf(attributes.reorderPoint()),0);
        var category=new Cascader<String>();
        category.setId("product-category");
        category.setOptions(CATEGORIES);
        if(!attributes.category().isEmpty()) {
            String value=attributes.category();
            int separator=value.indexOf('/');
            category.selectValues(separator<0?List.of(value):List.of(value.substring(0,separator),value));
        }
        var tags=new PulsInputTag();
        tags.setId("product-tags");
        tags.setMaxTags(8);tags.setAutomaticColors(true);tags.setSaveOnBlur(true);
        tags.getEditor().setPromptText("输入后按 Enter 添加");
        tags.getTags().setAll(attributes.tags());
        var cover=new CoverPick(attributes.cover());

        var form=new PulsForm();
        form.setId("products-form");
        form.getStyleClass().add("commerce-editor-form");
        form.setLabelWidth(95);
        form.setStatusIcon(true);
        form.setScrollToError(true);
        form.addField("sku","SKU",sku,()->sku.getText().strip().matches("[A-Za-z0-9][A-Za-z0-9._-]{0,39}")?null:"请输入 1–40 位字母、数字或 . _ -。");
        form.addField("name","商品名称",name,()->name.getText().isBlank() || name.getText().strip().length()>100?"请输入 1–100 字的商品名称。":null);
        form.addField("price","单价（元）",price,()->!validNumber(price)? "请输入有效的非负金额。":null);
        form.addField("stock","现货数量",stock,()->!validNumber(stock)?"请输入有效的非负整数。":
            product!=null && stock.getValue().intValue()<product.reserved()?"不能少于已预留的 "+product.reserved()+" 件。":null);
        form.addField("reorder","补货阈值",reorder,()->!validNumber(reorder)?"请输入有效的补货阈值。":null);
        form.addField("category","商品分类",category,()->null);
        form.addField("tags","搜索标签",tags,()->tags.getTags().stream().anyMatch(t->t.length()>24)?"每个搜索标签最多 24 字。":null);
        form.addField("cover","商品封面",cover.view(),cover::validation);
        var error=new Label();
        error.setId("commerce-form-error");error.getStyleClass().add("commerce-error");
        error.setWrapText(true);error.visibleProperty().bind(error.textProperty().isNotEmpty());error.managedProperty().bind(error.visibleProperty());
        var box=new VBox(8,error,form);
        var scroll=OrderDialogChrome.scrollBody(box,root.getScene().getWindow(),510);
        var dialog=dialog(product==null?"新增商品":"编辑商品",scroll);
        var submit=new ButtonType("保存商品",ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(new ButtonType("取消",ButtonBar.ButtonData.CANCEL_CLOSE),submit);
        var save=(Button)dialog.getDialogPane().lookupButton(submit);
        save.setId("commerce-save");save.getStyleClass().add("accent");
        save.addEventFilter(ActionEvent.ACTION,e->{
            error.setText("");
            tags.commit();
            if(!form.validate()){e.consume();return;}
            try {
                access.require(PRODUCTS_WRITE.capability());
                var revised=new CatalogDetails(category.getValue(),tags.getTags(),reorder.getValue().intValueExact(),cover.bytes());
                var saved=product==null?store.createCatalogProduct(sku.getText(),name.getText(),price.getValue(),stock.getValue().intValueExact(),revised):
                    store.reviseCatalogProduct(current,name.getText(),price.getValue(),stock.getValue().intValueExact(),revised);
                refresh();
                showNotice("已保存商品 "+saved.product().name(),false);
                reveal(saved.product().sku());
            } catch(IOException failure){e.consume();error.setText("保存未完成，请检查工作区文件权限。");}
            catch(IllegalArgumentException | IllegalStateException | ArithmeticException | AccessDeniedException failure){
                e.consume();error.setText(Objects.requireNonNullElse(failure.getMessage(),"商品数据不符合当前库存状态。"));
            }
        });
        dialog.setOnHidden(e->cover.upload.abort());
        dialog.show();
    }

    private final class CoverPick {
        private record Decoded(Path source,CompletableFuture<byte[]> task) {}
        final Upload upload=new Upload();
        Decoded converted;
        final byte[] prior;
        final Label hint=new Label();
        final Button remove=button("products-remove-cover","移除已有封面");
        final Button preview=button("products-preview-cover","预览封面");
        final Button crop=button("products-crop-cover","裁切正方形");
        final VBox wrapper;
        byte[] cropped;
        boolean removed;

        CoverPick(byte[] saved) {
            prior=saved;
            upload.setId("product-cover-upload");
            upload.setPickerLabel("选择 PNG / JPEG");
            upload.setListType(Upload.ListType.PICTURE_CARD);
            upload.setMultiple(false);
            upload.setMaxFiles(1);
            upload.setMaxBytes(ProductImageCodec.MAX_INPUT);
            upload.setAccept(path->path.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpg|jpeg)"));
            upload.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG / JPEG 图片","*.png","*.jpg","*.jpeg"));
            upload.setExceedPolicy(Upload.ExceedPolicy.REPLACE_SINGLE);
            upload.setAutoUpload(true);
            upload.setSubmitButtonVisible(false);
            upload.setCancellableUploader((path,progress)->{
                var task=CompletableFuture.supplyAsync(()->{
                    try { return ProductImageCodec.normalize(path); }
                    catch(IOException failure){throw new CompletionException(failure);}
                });
                // 只在 FX 线程替换当前任务。较早的解码晚完成时，不会覆盖新文件的结果。
                converted=new Decoded(path,task);
                return new Upload.UploadTask(task.thenAccept(_->{}),()->task.cancel(true));
            });
            upload.setOnRejected(items->hint.setText("请选择 4 MiB 以内的本地 PNG / JPEG。"));
            upload.setOnStatusChanged(entry->{
                if(entry.getStatus()==Upload.Status.FAILED) hint.setText("无法读取或缩小该图片，旧封面不会被替换。");
                else updateHint();
            });
            upload.setOnQueueChanged(change->{
                if(!change.after().equals(change.before())) cropped=null;
                if(change.after().isEmpty()) converted=null;
                updateHint();
            });
            upload.setOnPreview(entry->preview(entry.getStatus()==Upload.Status.COMPLETE?bytes():new byte[0]));
            preview.setOnAction(e->preview(bytes()));
            crop.setOnAction(e->crop());
            remove.setOnAction(e->{upload.clearFiles();cropped=null;removed=true;updateHint();});
            hint.setWrapText(true);hint.getStyleClass().add("commerce-caption");
            var actions=new FlowPane(8,6,preview,crop,remove);
            wrapper=new VBox(5,upload,actions,hint);
            updateHint();
        }
        Node view(){return wrapper;}
        byte[] bytes(){
            if(cropped!=null) return cropped;
            var entry=upload.getEntries().isEmpty()?null:upload.getEntries().getFirst();
            var ready=converted;
            if(entry!=null && entry.getStatus()==Upload.Status.COMPLETE && ready!=null &&
                    ready.source().equals(entry.getPath()) && !ready.task().isCompletedExceptionally()) {
                byte[] bytes=ready.task().getNow(null);
                if(bytes!=null) return bytes;
            }
            return removed?new byte[0]:prior;
        }
        String validation(){
            if(upload.getEntries().isEmpty()) return null;
            return switch(upload.getEntries().getFirst().getStatus()){
                case COMPLETE -> null;
                case FAILED,CANCELED -> "移除失败的图片或选择另一张图片后再保存。";
                default -> "正在读取封面，请稍候。";
            };
        }
        private void updateHint(){
            boolean chosen=!upload.getEntries().isEmpty();
            boolean has=bytes().length>0;
            preview.setDisable(!has);
            crop.setDisable(!has || validation()!=null);
            remove.setDisable(!has && !chosen);
            hint.setText(cropped!=null?"已裁切封面；保存商品后生效。":chosen?"封面在保存商品时写入本地工作区；没有网络上传。":
                has?"已保存本地封面，可替换或移除。":"选填。支持拖入 4 MiB 以内的 PNG / JPEG。");
        }
        private void crop() {
            byte[] before=bytes();
            var image=decode(before,0);
            if(image==null) return;
            var editor=new ImageCropPane();
            editor.setId("product-image-crop");
            editor.setSource(image);
            var details=new Label("保存商品后使用裁切结果；取消不会更改封面。");
            details.setWrapText(true);
            var modal=dialog("裁切商品封面",new VBox(10,editor,details),crop.getScene().getWindow());
            var apply=new ButtonType("使用裁切结果",ButtonBar.ButtonData.OK_DONE);
            modal.getDialogPane().getButtonTypes().addAll(new ButtonType("取消",ButtonBar.ButtonData.CANCEL_CLOSE),apply);
            var applyButton=(Button)modal.getDialogPane().lookupButton(apply);
            applyButton.setId("products-apply-crop");
            applyButton.getStyleClass().add("accent");
            applyButton.addEventFilter(ActionEvent.ACTION,e->{
                var selected=editor.selection();
                try {
                    cropped=ProductImageCodec.crop(before,(int)selected.getMinX(),(int)selected.getMinY(),(int)selected.getWidth());
                    updateHint();
                } catch(IOException cause){
                    e.consume();details.setText("无法应用裁切，原封面未修改。");
                }
            });
            modal.show();
        }
        private void preview(byte[] bytes) {
            var current=decode(bytes,0);
            if(current!=null)
                AdminImages.preview((StackPane)preview.getScene().lookup("#product-dialog-surface"),current,"商品封面预览");
        }
    }

    private Dialog<ButtonType> dialog(String title,Node content) {
        return dialog(title,content,surface.getScene().getWindow());
    }

    private Dialog<ButtonType> dialog(String title,Node content,javafx.stage.Window owner) {
        var box=OrderDialogChrome.dialog(owner,title,content,585);
        var pane=box.getDialogPane();
        pane.getStylesheets().add(CSS);
        pane.getContent().setId("product-dialog-surface");
        return box;
    }

    private void showNotice(String text,boolean error){
        notice.setText(text);
        notice.getStyleClass().removeAll("commerce-error","commerce-success");
        notice.getStyleClass().add(error?"commerce-error":"commerce-success");
        notice.setVisible(true);
    }
    private static PulsInputNumber number(String id,BigDecimal value,int precision) {
        var n=new PulsInputNumber();n.setId(id);n.getEditor().setId(id+"-editor");
        n.setControlsPosition(PulsInputNumber.ControlsPosition.RIGHT);
        n.setBounds(BigDecimal.ZERO,BigDecimal.valueOf(1_000_000));
        n.setPrecision(precision);
        n.setFormatter(new javafx.util.StringConverter<>() {
            @Override public String toString(BigDecimal value){return value==null?"":value.toPlainString();}
            @Override public BigDecimal fromString(String text){
                if(!text.matches(precision==0?"[0-9]{1,7}":"[0-9]{1,7}(\\.[0-9]{1,2})?"))
                    throw new IllegalArgumentException("只接受有效数字。");
                var parsed=new BigDecimal(text);
                if(parsed.compareTo(BigDecimal.valueOf(1_000_000))>0) throw new IllegalArgumentException("数值超出范围。");
                return parsed;
            }
        });
        n.setStep(precision==0?BigDecimal.ONE:new BigDecimal("0.01"));
        n.setValue(value);
        return n;
    }
    private static boolean validNumber(PulsInputNumber input){
        return input.commit() && !input.isInvalid() && input.getValue()!=null;
    }
    private static Image decode(byte[] bytes,int size){
        if(bytes.length==0) return null;
        var image=new Image(new ByteArrayInputStream(bytes),size,size,true,true);
        return image.isError()?null:image;
    }
    private static String money(BigDecimal value){return NumberFormat.getCurrencyInstance(Locale.CHINA).format(value);}
    private static Button button(String id,String text){var button=new Button(text);button.setId(id);return button;}
    private static Cascader.Option<String> branch(String id,String label,Cascader.Option<String> first,Cascader.Option<String> second) {
        return new Cascader.Option<>(id,label,List.of(first,second));
    }
    private static Cascader.Option<String> leaf(String id,String label){return new Cascader.Option<>(id,label);}
    private static String categoryLabel(String id) {
        if(id.isEmpty()) return "未分类";
        for(var category:CATEGORIES) {
            if(category.value().equals(id)) return category.label();
            for(var leaf:category.children()) if(leaf.value().equals(id)) return leaf.label();
        }
        return id;
    }
}
