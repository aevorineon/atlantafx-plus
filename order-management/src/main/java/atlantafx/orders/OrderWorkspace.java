/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.scaffold.access.AccessDeniedException;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.OrderDemoProfiles;
import atlantafx.orders.scaffold.access.PermissionView;
import atlantafx.orders.scaffold.ui.AdminSurfaces;
import atlantafx.orders.scaffold.ui.AdminTables;
import static atlantafx.orders.scaffold.access.OrderAccess.*;
import atlantafx.base.controls.Calendar;
import atlantafx.base.controls.SelectableTextFlow;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.Line;
import atlantafx.orders.domain.OrderStore.Order;
import atlantafx.orders.domain.OrderStore.Product;
import atlantafx.orders.domain.OrderStore.Status;
import io.github.aevorineon.atlantafxpuls.controls.AtlantaTable;
import io.github.aevorineon.atlantafxpuls.controls.AtlantaDescriptions;
import io.github.aevorineon.atlantafxpuls.controls.Autocomplete;
import io.github.aevorineon.atlantafxpuls.controls.Badge;
import io.github.aevorineon.atlantafxpuls.controls.ExpandableTableRows;
import io.github.aevorineon.atlantafxpuls.controls.MentionArea;
import io.github.aevorineon.atlantafxpuls.controls.PulsForm;
import io.github.aevorineon.atlantafxpuls.controls.PulsInputNumber;
import io.github.aevorineon.atlantafxpuls.controls.PulsMessageToast;
import io.github.aevorineon.atlantafxpuls.controls.Steps;
import io.github.aevorineon.atlantafxpuls.controls.Timeline;
import io.github.aevorineon.atlantafxpuls.controls.Transfer;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.text.Text;
import javafx.util.StringConverter;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

/** 商品、库存和订单页面；两个页面共享同一个持久化业务模型。须在 JavaFX 线程使用。 */
public final class OrderWorkspace {
    private static final String CSS=Objects.requireNonNull(OrderWorkspace.class.getResource("order-workspace.css")).toExternalForm();
    private static final int MAX_DRAFT_LINES = 50;
    private static final int MAX_LINE_QUANTITY = 100_000;
    private static final DateTimeFormatter RECORD_TIME=DateTimeFormatter
        .ofPattern("uuuu-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("MM-dd HH:mm").withZone(ZoneId.systemDefault());
    private final OrderStore store;
    private final AccessSession access;
    private final Paged<Product> products=new Paged<>("products",Product::sku);
    private final Paged<Order> orders=new Paged<>("orders",Order::id);
    private final VBox productPage;
    private final VBox orderPage;
    private final ChoiceBox<String> stockFilter=new ChoiceBox<>(FXCollections.observableArrayList("全部库存","有可售","无可售","有预留"));
    private final ChoiceBox<String> statusFilter=new ChoiceBox<>();
    private LocalDate orderCreatedOn;
    private final Calendar orderCalendar=new Calendar();
    private Runnable onChanged=()->{};
    private final Label productStats=new Label();
    private final Label orderStats=new Label();
    private final Label productNotice=new Label();
    private final Label orderNotice=new Label();

    /** 单独试运行订单演示时使用；组合应用应显式传入当前会话。 */
    public OrderWorkspace(OrderStore store) {
        this(store,new AccessSession(OrderDemoProfiles.Profile.DEMO_ADMIN.principal()));
    }

    public OrderWorkspace(OrderStore store,AccessSession access) {
        this.access=Objects.requireNonNull(access);
        this.store=Objects.requireNonNull(store);
        productPage=buildProducts();
        orderPage=buildOrders();
        refresh();
    }

    public Parent productsView() { return productPage; }
    public Parent ordersView() { return orderPage; }

    /** 写入订单成功后通知宿主；刷新、校验失败或关闭对话框不发送此通知。 */
    public void setOnChanged(Runnable callback) { onChanged=Objects.requireNonNull(callback); }

    /** 重读当前已提交的内存快照；用于同一工作台的跨页面改动。 */
    public void refresh() {
        var catalog=access.allows(PRODUCTS_READ.capability())?store.products():List.<Product>of();
        var data=access.allows(ORDERS_READ.capability())?store.orders():List.<Order>of();
        products.source(catalog);
        orders.source(data.stream().sorted(Comparator.comparing(Order::createdAt).reversed()).toList());
        productStats.setText("%d 个商品  /  %d 可售  /  %d 已预留".formatted(catalog.size(),
            catalog.stream().mapToLong(Product::available).sum(),catalog.stream().mapToLong(Product::reserved).sum()));
        orderStats.setText("%d 笔订单  /  %d 待确认  /  %d 待发货".formatted(data.size(),
            data.stream().filter(order->order.status()==Status.DRAFT).count(),
            data.stream().filter(order->order.status()==Status.CONFIRMED).count()));
    }

    private VBox buildProducts() {
        products.search.setPromptText("搜索 SKU 或商品名");
        stockFilter.setId("products-stock-filter");
        stockFilter.setValue("全部库存");
        stockFilter.setOnAction(event->products.reset());
        products.match=product->matches(products.search.getText(),product.sku(),product.name()) && switch(stockFilter.getValue()) {
            case "有可售"->product.available()>0;
            case "无可售"->product.available()==0;
            case "有预留"->product.reserved()>0;
            default->true;
        };
        products.table.addColumn("SKU",Product::sku).setPrefWidth(115);
        products.table.addOverflowColumn("商品名",Product::name,Function.identity()).setPrefWidth(240);
        moneyColumn(products.table,"单价",Product::price).setPrefWidth(110);
        products.table.addColumn("现货",Product::stock);
        products.table.addColumn("已预留",Product::reserved);
        products.table.addColumn("可售",Product::available);
        var create=button("products-new","新增商品",()->editProduct(null));
        create.getStyleClass().add("accent");
        var edit=button("products-edit","编辑",()->editProduct(products.selected()));
        var remove=button("products-delete","删除",this::deleteProduct);
        for(var action:List.of(create,edit,remove)) PermissionView.showWhen(action,access,PRODUCTS_WRITE.capability());
        bindSelection(products.table,edit,remove);
        activate(products.table,()->editProduct(products.selected()));
        return page("products-page","商品与库存","维护商品主档，追踪现货、订单预留及可售数量。",productStats,
            bar(products.search,stockFilter),bar(create,edit,remove),products,productNotice);
    }

    private VBox buildOrders() {
        orders.search.setPromptText("搜索订单号、客户或商品");
        statusFilter.setId("orders-status-filter");
        statusFilter.getItems().add("全部状态");
        for(var status:Status.values()) statusFilter.getItems().add(statusText(status));
        statusFilter.setValue("全部状态");
        statusFilter.setOnAction(event->orders.reset());
        orders.match=order->(orderCreatedOn==null || order.createdAt().atZone(ZoneId.systemDefault())
            .toLocalDate().equals(orderCreatedOn)) &&
            ("全部状态".equals(statusFilter.getValue()) || statusText(order.status()).equals(statusFilter.getValue())) &&
            (matches(orders.search.getText(),order.id(),order.customer()) ||
             order.lines().stream().anyMatch(line->matches(orders.search.getText(),line.sku(),line.name())));
        orders.table.addOverflowColumn("订单号",Order::id,Function.identity()).setPrefWidth(155);
        orders.table.addOverflowColumn("客户",Order::customer,Function.identity()).setPrefWidth(135);
        var status=orders.table.addColumn("状态",Order::status);
        status.setCellFactory(column->new TableCell<>() {
            @Override protected void updateItem(Status value,boolean empty) {
                super.updateItem(value,empty);
                setText(null);
                setGraphic(empty || value==null?null:statusTag(value));
            }
        });
        orders.table.addColumn("件数",order->order.lines().stream().mapToLong(OrderStore.Line::quantity).sum());
        moneyColumn(orders.table,"订单金额",Order::total).setPrefWidth(105);
        var updated=orders.table.addColumn("更新时间",Order::updatedAt);
        updated.setPrefWidth(105);
        updated.setCellFactory(_->new TableCell<>() {
            @Override protected void updateItem(Instant value,boolean empty) {
                super.updateItem(value,empty);
                setText(empty || value==null?null:TIME.format(value));
            }
        });
        var create=button("orders-new","创建订单",()->editOrder(null));
        create.getStyleClass().add("accent");
        var inspect=button("orders-detail","查看详情",()->viewOrder(orders.selected()));
        var edit=button("orders-edit","编辑草稿",()->editOrder(orders.selected()));
        bindSelection(orders.table,inspect);
        edit.disableProperty().bind(Bindings.createBooleanBinding(()->orders.selected()==null ||
            orders.selected().status()!=Status.DRAFT,orders.table.getSelectionModel().selectedItemProperty()));
        var change=new MenuButton("更改状态");
        change.setId("orders-transition");
        for(var action:List.of(create,edit,change)) PermissionView.showWhen(action,access,ORDERS_WRITE.capability());
        change.setDisable(true);
        orders.table.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{
            change.getItems().clear();
            if(b!=null) for(var next:OrderStore.allowedTransitions(b.status())) {
                var item=new MenuItem(actionText(next));
                item.setId("orders-to-"+next.name().toLowerCase(Locale.ROOT));
                item.setOnAction(event->transitionOrder(b,next));
                change.getItems().add(item);
            }
            change.setDisable(change.getItems().isEmpty());
        });
        var expand=new ExpandableTableRows<Order,String>(Order::id,OrderWorkspace::fittingLinePreview,40);
        expand.setMultiple(true);
        var expander=expand.expanderColumn();
        expander.setId("orders-inline-expander");
        orders.table.getColumns().addFirst(expander);
        orders.table.setRowFactory(table->{
            var row=expand.rowFactory().call(table);
            row.setOnMouseClicked(event->{
                var target=event.getPickResult().getIntersectedNode();
                while(target!=null && target!=row) {
                    if(target instanceof ButtonBase) return;
                    target=target.getParent();
                }
                if(!row.isEmpty() && event.getClickCount()==2) viewOrder(row.getItem());
            });
            return row;
        });
        activateWithEnter(orders.table,()->viewOrder(orders.selected()));
        var dateFilter=createdDateFilter();
        var reset=button("orders-reset-filters","重置筛选",()->orders.resetQuery(()->{
            orders.search.clear();
            statusFilter.setValue("全部状态");
            orderCalendar.setValue(null);
            setCreatedDate(dateFilter,null);
        }));
        reset.disableProperty().bind(Bindings.createBooleanBinding(
            ()->(orders.search.getText()==null || orders.search.getText().isBlank()) &&
                "全部状态".equals(statusFilter.getValue()) && orderCreatedOn==null,
            orders.search.textProperty(),statusFilter.valueProperty(),dateFilter.textProperty()));
        return page("orders-page","订单管理","从草稿到确认、发货和完成，库存变化随状态一并保存。",orderStats,
            bar(orders.search,statusFilter,dateFilter,reset),bar(create,inspect,edit,change),orders,orderNotice);
    }

    private static Node fittingLinePreview(Order value) {
        var joined=value.lines().stream().limit(3).map(line->line.name()+" × "+line.quantity())
            .collect(java.util.stream.Collectors.joining("  /  "));
        if(value.lines().size()>3) joined+="  ·  共 "+value.lines().size()+" 种";
        var label=new Label(joined);
        label.setTextOverrun(OverrunStyle.ELLIPSIS);
        label.setMaxWidth(Double.MAX_VALUE);
        label.getStyleClass().add("order-line-preview");
        return label;
    }

    private MenuButton createdDateFilter() {
        var menu=new MenuButton("创建日期");
        menu.setId("orders-date-filter");
        var calendar=orderCalendar;
        calendar.setId("orders-created-calendar");
        var apply=button("orders-date-apply","筛选此日",()->setCreatedDate(menu,calendar.getValue()));
        apply.disableProperty().bind(calendar.valueProperty().isNull());
        var clear=button("orders-date-clear","不限日期",()->{
            calendar.setValue(null);
            setCreatedDate(menu,null);
        });
        var contents=new VBox(8,calendar,bar(clear,apply));
        contents.setPadding(new Insets(6));
        menu.getItems().add(new CustomMenuItem(contents,false));
        return menu;
    }

    private void setCreatedDate(MenuButton menu,LocalDate date) {
        orderCreatedOn=date;
        menu.setText(date==null?"创建日期":date.toString());
        menu.hide();
        orders.reset();
    }

    private static <R> TableColumn<R,BigDecimal> moneyColumn(AtlantaTable<R> table,String title,Function<R,BigDecimal> amount) {
        var column=table.addColumn(title,amount);
        column.setCellFactory(unused->new TableCell<>() {
            { setAlignment(Pos.CENTER_RIGHT); }
            @Override protected void updateItem(BigDecimal item,boolean empty) {
                super.updateItem(item,empty);
                setText(empty || item==null?null:money(item));
            }
        });
        return column;
    }

    private static VBox page(String id,String heading,String caption,Label stats,FlowPane filters,FlowPane actions,
                             Paged<?> list,Label notice) {
        var title=new Label(heading);
        title.getStyleClass().add("commerce-title");
        var subtitle=new Label(caption);
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("commerce-caption");
        stats.getStyleClass().add("commerce-summary");
        notice.setWrapText(true);
        notice.setManaged(false);
        notice.setVisible(false);
        var intro=new VBox(5,title,subtitle,stats);
        filters.setId(id.replace("-page","-filters"));
        actions.setId(id.replace("-page","-actions"));
        var root=AdminSurfaces.page(new VBox(12,intro,filters,actions,notice,list.table,list.footer));
        root.setId(id);
        root.setMinWidth(0);
        root.getStyleClass().add("commerce-workspace");
        root.getStylesheets().add(CSS);
        VBox.setVgrow(list.table,Priority.ALWAYS);
        return root;
    }

    private void editProduct(Product selected) {
        if(!access.allows(PRODUCTS_WRITE.capability())) return;
        var sku=field("product-sku",selected==null?"":selected.sku());
        sku.setEditable(selected==null);
        var name=field("product-name",selected==null?"":selected.name());
        var price=field("product-price",selected==null?"":selected.price().toPlainString());
        var stock=field("product-stock",selected==null?"":Integer.toString(selected.stock()));
        var form=new GridPane();
        form.setHgap(12);
        form.setVgap(10);
        addField(form,0,"SKU",sku);
        addField(form,1,"商品名称",name);
        addField(form,2,"单价（元）",price);
        addField(form,3,"现货数量",stock);
        var hint=new Label(selected==null?"SKU 保存后不可修改。":"现货必须覆盖已预留数量（"+selected.reserved()+" 件）。");
        hint.setWrapText(true);
        confirmForm(productPage,selected==null?"新增商品":"编辑商品","保存",new VBox(12,form,hint),()->{
            var id=sku.getText().strip();
            if(id.isEmpty() || name.getText().isBlank()) throw new IllegalArgumentException("请填写 SKU 和商品名称。");
            var amount=parsePrice(price.getText());
            int onHand=parseCount(stock.getText(),true);
            access.require(PRODUCTS_WRITE.capability());
            return selected==null ? store.createProduct(id,name.getText().strip(),amount,onHand)
                : store.saveProduct(id,name.getText().strip(),amount,onHand);
        }).ifPresent(saved->{
            refresh();
            products.select(saved.sku());
            notice(productNotice,"已保存商品 "+saved.name(),false);
        });
    }

    private void deleteProduct() {
        if(!access.allows(PRODUCTS_WRITE.capability())) return;
        var selected=products.selected();
        if(selected==null) return;
        confirmForm(productPage,"删除商品","确认删除",new Label("删除 “"+selected.name()+"” （"+selected.sku()+"）？"),()->{
            access.require(PRODUCTS_WRITE.capability());
            if(!store.deleteProduct(selected.sku())) throw new IllegalStateException("该商品已不存在，请刷新列表。");
            return selected;
        }).ifPresent(removed->{refresh();notice(productNotice,"商品已删除",false);});
    }

    private void editOrder(Order selected) {
        if(!access.allows(ORDERS_WRITE.capability())) return;
        if(selected!=null && selected.status()!=Status.DRAFT) return;
        var catalog=store.products();
        if(catalog.isEmpty()) {notice(orderNotice,"请先在商品页面添加至少一个商品。",true);return;}
        var customer=new Autocomplete();
        customer.setId("order-customer-autocomplete");
        customer.getEditor().setId("order-customer");
        customer.getEditor().setPromptText("输入客户名称，匹配本地历史客户");
        customer.setSuggestions(store.orders().stream().map(Order::customer).distinct().toList());
        customer.setText(selected==null?"":selected.customer());
        customer.setMaxWidth(Double.MAX_VALUE);
        var note=new MentionArea();
        note.setId("order-note-mentions");
        note.setTriggers('#');
        note.setSuggestions(catalog.stream().map(Product::sku).toList());
        note.getEditor().setText(selected==null?"":selected.note());
        note.getEditor().setId("order-note");
        note.getEditor().setPromptText("备注会随订单保存。输入 # 可插入商品 SKU");
        note.getEditor().setPrefRowCount(2);
        note.getEditor().setWrapText(true);
        note.setMaxWidth(Double.MAX_VALUE);
        var form=new PulsForm();
        form.setId("order-edit-form");
        form.getStyleClass().add("commerce-editor-form");
        form.setLabelPosition(PulsForm.LabelPosition.RIGHT);
        form.setLabelWidth(90);
        form.setScrollToError(true);
        form.addRulesField("customer","客户名称",customer,customer.textProperty(),List.of(
            PulsForm.Rule.sync(value->value.isBlank()?"请填写客户名称。":
                value.strip().length()>120?"客户名称最多 120 字符。":null,
                PulsForm.Trigger.BLUR,PulsForm.Trigger.SUBMIT)));
        form.setFieldLabelTarget("customer",customer.getEditor());
        form.setFieldAppearance("customer",new PulsForm.Appearance(null,null,true,null,null,null));
        form.addRulesField("note","订单备注",note,note.getEditor().textProperty(),List.of(
            PulsForm.Rule.sync(value->value.strip().length()>1200?"订单备注最多 1200 字符。":null,
                PulsForm.Trigger.BLUR,PulsForm.Trigger.SUBMIT)));
        form.setFieldLabelTarget("note",note.getEditor());

        var picker=new ComboBox<>(FXCollections.observableArrayList(catalog));
        picker.setId("order-product-picker");
        picker.setPrefWidth(275);
        picker.setMaxWidth(330);
        picker.setPromptText("选择商品");
        picker.setConverter(new StringConverter<Product>() {
            @Override public String toString(Product p) { return p==null?"":p.name()+" · "+p.sku()+"（可售 "+p.available()+"）"; }
            @Override public Product fromString(String input) { return null; }
        });
        var quantity=new PulsInputNumber();
        quantity.setId("order-quantity-number");
        quantity.getEditor().setId("order-quantity");
        quantity.getEditor().setAccessibleText("订单商品件数");
        quantity.setPrefWidth(113);
        quantity.setMaxWidth(113);
        quantity.setPromptText("数量");
        quantity.setBounds(BigDecimal.ONE,BigDecimal.valueOf(MAX_LINE_QUANTITY));
        quantity.setPrecision(0);
        quantity.setFormatter(new StringConverter<>() {
            @Override public String toString(BigDecimal value) { return value.toPlainString(); }
            @Override public BigDecimal fromString(String text) {
                int count=parseCount(text,false);
                if (count>MAX_LINE_QUANTITY) throw new IllegalArgumentException("件数超出允许范围。");
                return BigDecimal.valueOf(count);
            }
        });
        quantity.setValue(BigDecimal.ONE);

        var savedLines=new HashMap<String,Line>();
        if(selected!=null) selected.lines().forEach(line->savedLines.put(line.sku(),line));
        var lines=new ListView<EditLine>();
        lines.setId("order-edit-lines");
        lines.setPrefHeight(126);
        lines.getStyleClass().add("commerce-line-list");
        lines.setPlaceholder(new Label("未添加商品"));
        lines.setCellFactory(unused->new ListCell<>() {
            @Override protected void updateItem(EditLine entry,boolean empty) {
                super.updateItem(entry,empty);
                setText(empty || entry==null?null:entry.displayName()+" · ×"+entry.quantity()+" · "+money(entry.subtotal()));
            }
        });
        if(selected!=null) for(var line:selected.lines())
            catalog.stream().filter(item->item.sku().equals(line.sku())).findFirst()
                .ifPresent(item->lines.getItems().add(new EditLine(item,line.quantity(),line)));
        lines.getSelectionModel().selectedItemProperty().addListener((o,a,b)->{
            if(b!=null) {picker.setValue(b.product());quantity.setValue(BigDecimal.valueOf(b.quantity()));}
        });

        var sum=new Label();
        sum.setId("order-edit-total");
        sum.getStyleClass().add("commerce-summary");
        sum.textProperty().bind(Bindings.createStringBinding(()->"合计 "+money(lines.getItems().stream()
            .map(EditLine::subtotal).reduce(BigDecimal.ZERO,BigDecimal::add)),lines.getItems()));
        var inlineError=new Label();
        inlineError.setWrapText(true);
        inlineError.getStyleClass().add("commerce-error");
        inlineError.visibleProperty().bind(inlineError.textProperty().isNotEmpty());
        inlineError.managedProperty().bind(inlineError.visibleProperty());
        var add=button("order-add-line","添加 / 更新",()->{
            try {
                var item=picker.getValue();
                if(item==null) throw new IllegalArgumentException("请先选择商品。");
                if(!quantity.commit() || quantity.getValue()==null)
                    throw new IllegalArgumentException("件数请输入 1–"+MAX_LINE_QUANTITY+" 的整数。");
                int count=quantity.getValue().intValueExact();
                var next=new EditLine(item,count,savedLines.get(item.sku()));
                var current=lines.getItems();
                for(int i=0;i<current.size();i++) {
                    if(current.get(i).product().sku().equals(item.sku())) {
                        current.set(i,next);
                        inlineError.setText("");
                        return;
                    }
                }
                if(current.size()>=MAX_DRAFT_LINES)
                    throw new IllegalArgumentException("订单最多可包含 "+MAX_DRAFT_LINES+" 种商品。");
                current.add(next);
                inlineError.setText("");
            } catch(IllegalArgumentException error) { inlineError.setText(error.getMessage()); }
        });
        var remove=button("order-remove-line","移除",()->lines.getItems().remove(lines.getSelectionModel().getSelectedItem()));
        remove.disableProperty().bind(lines.getSelectionModel().selectedItemProperty().isNull());
        var hint=new Label(selected==null?"草稿不会预留库存，确认订单时才检查可售数量。":"已有商品沿用草稿保存时的名称和单价；新增商品使用当前单价。确认前不预留库存。");
        hint.setWrapText(true);
        hint.getStyleClass().add("commerce-caption");
        var content=new VBox(12,form);
        var bulk=button("order-bulk-lines","批量选品",()->editLineSelection(content,catalog,lines,savedLines));
        var lineHeading=new Label("订单商品");
        lineHeading.getStyleClass().add("commerce-detail-heading");
        var itemsSection=new VBox(8,lineHeading,bar(picker,quantity,add,remove,bulk),inlineError,lines,sum,hint);
        itemsSection.getStyleClass().add("commerce-editor-section");
        content.getChildren().add(itemsSection);
        confirmForm(orderPage,selected==null?"创建订单":"编辑订单草稿","保存草稿",content,510,()->{
            if(!form.validate()) throw new IllegalArgumentException("请修正订单表单中的字段。");
            if(lines.getItems().isEmpty()) throw new IllegalArgumentException("请添加至少一件商品。");
            var items=new LinkedHashMap<String,Integer>();
            for(var line:lines.getItems()) items.put(line.product().sku(),line.quantity());
            access.require(ORDERS_WRITE.capability());
            return selected==null?store.createDraft(customer.getText().strip(),note.getEditor().getText().strip(),items):
                store.updateDraft(selected.id(),customer.getText().strip(),note.getEditor().getText().strip(),items);
        }).ifPresent(saved->{
            refresh();
            orders.select(saved.id());
            orderSuccess("已保存订单草稿 "+saved.id());
        });
    }

    private void editLineSelection(Parent owner,List<Product> catalog,ListView<EditLine> lines,Map<String,Line> savedLines) {
        var transfer=new Transfer<Product>();
        transfer.setId("order-bulk-transfer");
        transfer.setKeyFactory(Product::sku);
        transfer.setTextFactory(product->product.name()+" · "+product.sku()+" · 可售 "+product.available());
        transfer.setTitles("商品目录","本单商品");
        transfer.setButtonTexts("移回","选入");
        transfer.setFilterable(true);
        transfer.setFilterPrompts("按名称或 SKU 查找","筛选已选商品");
        transfer.getItems().setAll(catalog);
        transfer.setTargetOrder(Transfer.TargetOrder.PUSH);
        transfer.setChosenKeys(lines.getItems().stream().map(entry->entry.product().sku()).toList());
        transfer.setPrefHeight(310);
        var text=new Label("保留已有商品的件数和历史单价；新增商品默认 1 件。此处不改变库存。");
        text.setWrapText(true);
        confirmForm(owner,"批量选择订单商品","应用选品",new VBox(8,text,transfer),375,()->{
            var chosen=List.copyOf(transfer.getChosenItems());
            if(chosen.size()>MAX_DRAFT_LINES)
                throw new IllegalArgumentException("订单最多可包含 "+MAX_DRAFT_LINES+" 种商品。");
            return chosen;
        }).ifPresent(chosen->{
            var previous=new HashMap<String,EditLine>();
            lines.getItems().forEach(line->previous.put(line.product().sku(),line));
            lines.getItems().setAll(chosen.stream().map(product->previous.getOrDefault(product.sku(),
                new EditLine(product,1,savedLines.get(product.sku())))).toList());
        });
    }

    private void viewOrder(Order value) {
        if(!access.allows(ORDERS_READ.capability())) return;
        if(value==null) return;
        var reference=new Text(value.id());
        reference.getStyleClass().add("order-reference-text");
        var copy=new SelectableTextFlow(reference);
        copy.setId("order-copy-reference");
        // 订单编号为固定长度 UUID。网格试算窄列时不能将它当成会换很多行的正文。
        copy.prefHeightProperty().bind(Bindings.createDoubleBinding(
            () -> Math.ceil(reference.getFont().getSize() * 1.6), reference.fontProperty()));
        copy.setAccessibleText("订单编号："+value.id());
        var select=new MenuItem("全选编号");
        select.setOnAction(_->copy.selectAll());
        var copyMenu=new MenuItem("复制选中的编号");
        copyMenu.setOnAction(_->{
            if(!copy.getSelectedRangeAsString().isEmpty()) copy.copySelectedRangeToClipboard();
        });
        var copyAll=new MenuItem("复制完整订单编号");
        copyAll.setOnAction(_->{copy.selectAll();copy.copySelectedRangeToClipboard();});
        copy.setContextMenu(new ContextMenu(select,copyMenu,copyAll));

        var summary=new AtlantaDescriptions();
        summary.setId("order-record-summary");
        summary.setBordered(false); // 信息分组已描边，描述网格不再嵌套第二层边框。
        summary.setColumns(2);
        summary.setMinimumColumnWidth(230);
        summary.setLabelWidth(82);
        var fields=new ArrayList<>(List.of(new AtlantaDescriptions.Item("订单编号",copy,2),
            new AtlantaDescriptions.Item("客户",value.customer()),
            new AtlantaDescriptions.Item("状态",statusTag(value.status()),1),
            new AtlantaDescriptions.Item("订单金额",money(value.total())),
            new AtlantaDescriptions.Item("订单件数",Long.toString(value.lines().stream().mapToLong(Line::quantity).sum()))));
        summary.setItems(fields);
        var overview=OrderDialogChrome.detailSection("订单信息",summary);
        if(!value.note().isBlank()) {
            var noteLabel=new Label("备注");
            noteLabel.getStyleClass().add("commerce-detail-heading");
            var note=new Label(value.note());
            note.setId("order-record-note");
            note.setWrapText(true);
            note.setMinWidth(0);
            note.setMaxWidth(Double.MAX_VALUE);
            // 长备注独立按整卡宽度换行，不挤占订单编号等短字段所在的网格行。
            var notes=new VBox(5,noteLabel,note);
            notes.getStyleClass().add("commerce-detail-note");
            overview.getChildren().add(notes);
        }

        var steps=fulfillmentSteps(value.status());
        var items=AdminTables.frame(new AtlantaTable<Line>());
        items.setId("order-record-lines");
        items.setStriped(true);
        items.addOverflowColumn("商品",Line::name,Function.identity()).setPrefWidth(148);
        items.addOverflowColumn("SKU",Line::sku,Function.identity()).setPrefWidth(105);
        items.addColumn("件数",Line::quantity).setPrefWidth(56);
        moneyColumn(items,"成交单价",Line::price).setPrefWidth(88);
        moneyColumn(items,"小计",Line::total).setPrefWidth(100);
        items.getItems().setAll(value.lines());
        items.setPrefHeight(Math.clamp(48+31*value.lines().size(),100,220));

        var timeline=new Timeline();
        timeline.setId("order-record-timeline");
        timeline.getEntries().add(new Timeline.Entry(RECORD_TIME.format(value.createdAt()),"创建订单草稿",Badge.Tone.ACCENT));
        if(value.status()!=Status.DRAFT || !value.createdAt().equals(value.updatedAt())) {
            var last=value.status()==Status.DRAFT?"最后一次保存草稿":"最新状态："+statusText(value.status());
            var tone=value.status()==Status.CANCELLED?Badge.Tone.DANGER:Badge.Tone.SUCCESS;
            timeline.getEntries().add(new Timeline.Entry(RECORD_TIME.format(value.updatedAt()),last,tone));
        }
        var body=new VBox(14,
            overview,
            detailGroup("履约进度",steps),
            detailGroup("成交商品",items),
            detailGroup("订单记录",timeline));
        body.setId("order-detail-sections");
        var dialog=dialog(orderPage,"订单详情",dialogScroll(orderPage,body,480));
        dialog.getDialogPane().getButtonTypes().add(new ButtonType("关闭",ButtonBar.ButtonData.CANCEL_CLOSE));
        dialog.showAndWait();
    }

    private static VBox detailGroup(String title,Node content) {
        var label=new Label(title);
        label.getStyleClass().add("commerce-detail-heading");
        var group=new VBox(8,label,content);
        group.getStyleClass().add("commerce-detail-group");
        group.setMinWidth(0);
        return group;
    }

    private static Steps fulfillmentSteps(Status status) {
        // 旧格式没有保存取消前的状态，不推测已确认或已发货等历史阶段。
        var values=status==Status.CANCELLED
            ? List.of(new Steps.Step("草稿",""),new Steps.Step("已取消",""))
            : List.of(new Steps.Step("草稿",""),new Steps.Step("确认",""),new Steps.Step("发货",""),new Steps.Step("完成",""));
        var steps=new Steps(Orientation.HORIZONTAL,values);
        steps.setId("order-fulfillment-steps");
        steps.setSimple(true);
        int active=switch(status) {
            case DRAFT->0; case CONFIRMED,CANCELLED->1; case SHIPPED->2; case COMPLETED->4;
        };
        steps.setProgress(active,status==Status.CANCELLED);
        return steps;
    }

    private static ScrollPane dialogScroll(Parent owner,Node body,double cap) {
        var window=owner.getScene()==null?null:owner.getScene().getWindow();
        return OrderDialogChrome.scrollBody(body,window,cap);
    }

    private void orderSuccess(String text) {
        notice(orderNotice,text,false);
        onChanged.run();
        if(orderPage.getScene()!=null && orderPage.getScene().getWindow()!=null &&
                orderPage.getScene().getWindow().isShowing()) {
            PulsMessageToast.show(orderPage,text,PulsMessageToast.Tone.SUCCESS,
                PulsMessageToast.Position.TOP_CENTER,javafx.util.Duration.seconds(2.5));
        }
    }

    private void transitionOrder(Order value,Status next) {
        if(!access.allows(ORDERS_WRITE.capability())) return;
        var effect=switch(next) {
            case CONFIRMED->"确认将按订单数量预留库存。";
            case SHIPPED->"发货将扣减现货，并消耗已预留数量。";
            case COMPLETED->"确认完成后，订单将不再接受状态变更。";
            case CANCELLED->"取消订单会释放尚未发货的预留库存。";
            default->"";
        };
        var hint=new Label("客户："+value.customer()+"\n订单："+value.id()+"\n\n"+effect);
        hint.setWrapText(true);
        confirmForm(orderPage,actionText(next),actionText(next),hint,()->{
            access.require(ORDERS_WRITE.capability());
            return store.transition(value.id(),next);
        })
            .ifPresent(saved->{refresh();orders.select(saved.id());orderSuccess("订单状态更新为："+statusText(saved.status()));});
    }

    private static String statusText(Status value) {
        return switch(value) {
            case DRAFT->"草稿";
            case CONFIRMED->"已确认";
            case SHIPPED->"已发货";
            case COMPLETED->"已完成";
            case CANCELLED->"已取消";
        };
    }

    private static String actionText(Status value) {
        return switch(value) {
            case CONFIRMED->"确认订单";
            case SHIPPED->"标记发货";
            case COMPLETED->"完成订单";
            case CANCELLED->"取消订单";
            default->statusText(value);
        };
    }

    private static Label statusTag(Status status) {
        var label=new Label(statusText(status));
        label.getStyleClass().addAll("commerce-state","commerce-state-"+status.name().toLowerCase(Locale.ROOT));
        return label;
    }

    private static Dialog<ButtonType> dialog(Parent owner,String title,Node body) {
        var dialog=OrderDialogChrome.dialog(owner.getScene()==null?null:owner.getScene().getWindow(),title,body,600);
        dialog.getDialogPane().getStylesheets().add(CSS);
        return dialog;
    }

    private static <R> Optional<R> confirmForm(Parent owner,String title,String action,Node content,Write<R> save) {
        return confirmForm(owner,title,action,content,0,save);
    }

    private static <R> Optional<R> confirmForm(Parent owner,String title,String action,Node content,
                                                double scrollLimit,Write<R> save) {
        var error=new Label();
        error.setId("commerce-form-error");
        error.getStyleClass().add("commerce-error");
        error.setWrapText(true);
        error.setVisible(false);
        error.managedProperty().bind(error.visibleProperty());
        var box=new VBox(10,error,content);
        var scroll=scrollLimit>0?dialogScroll(owner,box,scrollLimit):null;
        var dialog=dialog(owner,title,scroll==null?box:scroll);
        var ok=new ButtonType(action,ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(new ButtonType("取消",ButtonBar.ButtonData.CANCEL_CLOSE),ok);
        var submit=(Button)dialog.getDialogPane().lookupButton(ok);
        submit.getStyleClass().add("accent");
        submit.setId("commerce-save");
        var result=new java.util.concurrent.atomic.AtomicReference<R>();
        submit.addEventFilter(ActionEvent.ACTION,event->{
            error.setVisible(false);
            try {result.set(save.apply());}
            catch(IOException problem) {event.consume();error.setText("无法保存本地数据，请检查文件权限并重试。");error.setVisible(true);}
            catch(IllegalArgumentException|IllegalStateException|AccessDeniedException problem) {
                event.consume();error.setText(Objects.requireNonNullElse(problem.getMessage(),"操作不符合当前数据状态。"));error.setVisible(true);
            }
            if(error.isVisible() && scroll!=null) scroll.setVvalue(scroll.getVmin());
        });
        return dialog.showAndWait().filter(ok::equals).map(ignored->result.get());
    }

    private static void notice(Label label,String message,boolean error) {
        label.setText(message);
        label.getStyleClass().removeAll("commerce-error","commerce-success");
        label.getStyleClass().add(error?"commerce-error":"commerce-success");
        label.setManaged(true);
        label.setVisible(true);
    }

    private static TextField field(String id,String text) {
        var field=new TextField(text);
        field.setId(id);
        return field;
    }

    private static void addField(GridPane grid,int row,String title,Control input) {
        var label=new Label(title);
        label.setLabelFor(input);
        grid.addRow(row,label,input);
        input.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(input,Priority.ALWAYS);
    }

    private static FlowPane bar(Node... controls) {
        var pane=AdminSurfaces.toolbar(new FlowPane(8,8));
        pane.setAlignment(Pos.CENTER_LEFT);
        pane.setMinWidth(0);
        pane.getChildren().addAll(controls);
        return pane;
    }

    private static Button button(String id,String title,Runnable action) {
        var button=new Button(title);
        button.setId(id);
        button.setOnAction(event->action.run());
        return button;
    }

    private static <R> void bindSelection(TableView<R> table,Button... buttons) {
        for(var button:buttons) button.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
    }

    private static <R> void activate(TableView<R> table,Runnable action) {
        table.setRowFactory(unused->{
            var row=new TableRow<R>();
            row.setOnMouseClicked(event->{if(!row.isEmpty() && event.getClickCount()==2) action.run();});
            return row;
        });
        activateWithEnter(table,action);
    }

    private static <R> void activateWithEnter(TableView<R> table,Runnable action) {
        table.setOnKeyPressed(event->{
            if(event.getCode()==KeyCode.ENTER && table.getSelectionModel().getSelectedItem()!=null) {
                event.consume();
                action.run();
            }
        });
    }

    private static boolean matches(String filter,String... values) {
        String needle=Objects.requireNonNullElse(filter,"").strip().toLowerCase(Locale.ROOT);
        return needle.isEmpty() || Arrays.stream(values).filter(Objects::nonNull)
            .anyMatch(value->value.toLowerCase(Locale.ROOT).contains(needle));
    }

    private static BigDecimal parsePrice(String value) {
        try {
            var raw=value.strip();
            if(!raw.matches("[0-9]{1,9}(\\.[0-9]{1,2})?")) throw new NumberFormatException();
            return new BigDecimal(raw).setScale(2,RoundingMode.UNNECESSARY);
        } catch(NumberFormatException error) {throw new IllegalArgumentException("单价请输入最多两位小数的非负金额。");}
    }

    private static int parseCount(String value,boolean allowZero) {
        try {
            var raw=value.strip();
            if(!raw.matches("[0-9]{1,9}")) throw new NumberFormatException();
            int result=Integer.parseInt(raw);
            if(!allowZero && result==0) throw new NumberFormatException();
            return result;
        } catch(NumberFormatException error) {throw new IllegalArgumentException(allowZero?"现货请输入非负整数。":"件数请输入正整数。");}
    }

    private static String money(BigDecimal value) {return NumberFormat.getCurrencyInstance(Locale.CHINA).format(value);}

    @FunctionalInterface private interface Write<R> {R apply() throws IOException;}
    private record EditLine(Product product,int quantity,Line snapshot) {
        String displayName(){return snapshot==null?product.name():snapshot.name();}
        BigDecimal subtotal(){
            return (snapshot==null?product.price():snapshot.price()).multiply(BigDecimal.valueOf(quantity));
        }
    }

    private static final class Paged<R> {
        final AtlantaTable<R> table=AdminTables.frame(new AtlantaTable<>());
        final TextField search;
        final HBox footer;
        final Label count=new Label();
        final Label empty=new Label();
        final HBox pagination;
        final ChoiceBox<Integer> maximum=new ChoiceBox<>(FXCollections.observableArrayList(10,20,50));
        final Button previous,next;
        final Function<R,String> key;
        List<R> input=List.of();
        Predicate<R> match=value->true;
        int page;
        boolean rendering, changingQuery;
        Paged(String id,Function<R,String> key) {
            this.key=key;
            table.setId(id+"-table");
            table.setMinHeight(130);
            table.setMinWidth(0);
            table.setStriped(true);
            empty.getStyleClass().add("commerce-empty");
            empty.setWrapText(true);
            table.setPlaceholder(empty);
            search=field(id+"-search","");
            search.setAccessibleText("orders".equals(id)?"搜索订单":"搜索商品");
            search.setPrefColumnCount(17);
            search.textProperty().addListener((o,a,b)->reset());
            maximum.setId(id+"-page-size");
            maximum.setValue(10);
            maximum.setOnAction(event->reset());
            previous=button(id+"-previous","上一页",()->{if(page>0) {page--;render(null);}});
            next=button(id+"-next","下一页",()->{page++;render(null);});
            pagination=new HBox(8,previous,next);
            pagination.setAlignment(Pos.CENTER_LEFT);
            pagination.managedProperty().bind(pagination.visibleProperty());
            footer=new HBox(9,count,pagination,maximum,new Label("条 / 页"));
            footer.setId(id+"-pagination");
            footer.getStyleClass().add("commerce-pagination");
            footer.setAlignment(Pos.CENTER_LEFT);
            table.setSortPolicy(view->{if(!rendering) reset();return true;});
        }
        R selected(){return table.getSelectionModel().getSelectedItem();}
        void source(List<R> data){var current=selected();input=List.copyOf(data);render(current==null?null:key.apply(current));}
        void reset(){if(!changingQuery){page=0;render(null);}}
        void resetQuery(Runnable edit) {
            changingQuery=true;
            try { edit.run(); }
            finally { changingQuery=false; }
            reset();
        }
        List<R> matches(){
            var data=input.stream().filter(match);
            var sort=table.getComparator();
            return (sort==null?data:data.sorted(sort)).toList();
        }
        void select(String id){
            var filtered=matches();
            for(int i=0;i<filtered.size();i++) if(id.equals(key.apply(filtered.get(i)))) {
                page=i/maximum.getValue();render(id);table.scrollTo(i%maximum.getValue());break;
            }
        }
        void render(String keep){
            var filtered=matches();
            int size=maximum.getValue();
            int pages=Math.max(1,(filtered.size()+size-1)/size);
            page=Math.clamp(page,0,pages-1);
            var visible=filtered.subList(Math.min(page*size,filtered.size()),Math.min((page+1)*size,filtered.size()));
            rendering=true;
            try {
                table.getSelectionModel().clearSelection();
                table.getItems().setAll(visible);
            }
            finally {rendering=false;}
            if(keep!=null) table.getItems().stream().filter(row->key.apply(row).equals(keep)).findFirst()
                .ifPresent(table.getSelectionModel()::select);
            int from=filtered.isEmpty()?0:page*size+1;
            int to=Math.min((page+1)*size,filtered.size());
            count.setText("显示 %d–%d / %d 条".formatted(from,to,filtered.size()));
            empty.setText(input.isEmpty()?"暂无记录。":"没有符合条件的记录。可调整筛选条件后重试。");
            previous.setDisable(page==0);
            next.setDisable(page+1>=pages);
            pagination.setVisible(pages>1);
        }
    }
}
