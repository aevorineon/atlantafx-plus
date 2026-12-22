package io.github.aevorineon.atlantafxpuls.controls;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.beans.value.*;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.text.TextAlignment;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

/** 可组合的表单行，支持可观察验证、异步安全规则及字段生命周期。 */
public final class PulsForm extends VBox {
    public enum Trigger { CHANGE, BLUR, SUBMIT }
    public enum LabelPosition { LEFT, RIGHT, TOP }
    public enum Size { SMALL, DEFAULT, LARGE }
    public enum AsteriskPosition { LEFT, RIGHT, HIDDEN }
    public enum Status { UNCHECKED, VALIDATING, SUCCESS, ERROR }
    /** 字段级外观配置；null 表示继承表单设置。 */
    public record Appearance(LabelPosition labelPosition, Double labelWidth, boolean required,
                             Boolean showMessage, Boolean inlineMessage, Boolean statusIcon) {
        public Appearance {
            if (labelWidth!=null && (!Double.isFinite(labelWidth) || labelWidth<0))
                throw new IllegalArgumentException("Label width must be finite and nonnegative");
        }
    }
    public record Validation(String field, boolean valid, String message) {}
    public record FieldContext(String id, Node input, Label label,
                               ReadOnlyStringProperty error, ReadOnlyObjectProperty<Status> status) {}
    public record ValidationResult(boolean valid, boolean superseded, Map<String,String> errors) {}
    @FunctionalInterface public interface Validator<T> {
        CompletionStage<String> validate(T snapshot);
    }
    public record Rule<T>(Set<Trigger> triggers, Validator<T> validator) {
        public Rule {
            triggers=Set.copyOf(Objects.requireNonNull(triggers));
            Objects.requireNonNull(validator);
        }
        public static <T> Rule<T> sync(Function<? super T,String> check,Trigger... triggers) {
            Objects.requireNonNull(check);
            return async(value -> CompletableFuture.completedFuture(check.apply(value)),triggers);
        }
        public static <T> Rule<T> async(Validator<T> check,Trigger... triggers) {
            return new Rule<>(Set.copyOf(Arrays.asList(triggers)),check);
        }
    }
    private static final PseudoClass INVALID=PseudoClass.getPseudoClass("invalid");
    private static final PseudoClass VALIDATING=PseudoClass.getPseudoClass("validating");
    private static final String RULE_FAILURE="校验未完成，请重试";
    private final class Field {
        final String id;
        final Node input;
        final Label label=new Label();
        final ReadOnlyStringWrapper errorText=new ReadOnlyStringWrapper("");
        String caption;
        boolean validateEvent=true;
        Size sizeOverride;
        final Label error=new Label();
        final Label icon=new Label();
        final Label star=new Label("*");
        final HBox inputLine=new HBox(7);
        final ReadOnlyObjectWrapper<Status> state=new ReadOnlyObjectWrapper<>(Status.UNCHECKED);
        Appearance appearance=new Appearance(null,null,false,null,null,null);
        boolean checked;
        Supplier<?> modelValue;
        final VBox body;
        final HBox row=new HBox(8) {
            @Override protected void layoutChildren() {
                super.layoutChildren();
                if (label.getParent()!=this) {
                    label.setTranslateY(0);
                    return;
                }
                // 单选、开关等各有自己的皮肤高度；用实际交互子项，而不是固定上边距。
                Node anchor=label.getLabelFor();
                if (anchor==null) anchor=input;
                var measured=sceneToLocal(anchor.localToScene(anchor.getLayoutBounds()));
                double center=measured.getMinY()+Math.min(34,measured.getHeight())/2;
                label.setTranslateY(Math.max(0,center-label.getLayoutY()-label.getHeight()/2));
            }
        };
        final Supplier<String> sync;
        Runnable reset;
        Function<Trigger,List<Supplier<CompletionStage<String>>>> snapshot;
        Runnable disconnect=() -> {};
        Runnable captureBaseline=() -> {};
        CompletableFuture<Boolean> pending;
        long generation;
        String message="";
        Field(String id,String caption,Node input,Supplier<String> sync,Runnable reset) {
            this.id=id; this.input=input; this.sync=sync; this.reset=reset;
            this.caption=caption==null?"":caption;
            label.setText(this.caption+labelSuffix);
            label.getStyleClass().add("puls-form-label");
            label.setLabelFor(focusTarget(input));
            label.setWrapText(true);
            icon.getStyleClass().add("puls-form-status-icon");
            icon.setFocusTraversable(false);
            star.getStyleClass().add("puls-form-required");
            star.setAccessibleText("必填");
            inputLine.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(input,Priority.ALWAYS);
            error.setWrapText(true);
            error.setMaxWidth(Double.MAX_VALUE);
            error.setMinHeight(Region.USE_PREF_SIZE);
            error.getStyleClass().add("puls-form-error");
            error.setManaged(false); error.setVisible(false);
            body=new VBox(4);
            body.setMinWidth(0);
            body.setMinHeight(Region.USE_PREF_SIZE);
            body.getStyleClass().add("puls-form-body");
            row.setAlignment(Pos.TOP_LEFT);
            row.setMinHeight(Region.USE_PREF_SIZE);
            row.getStyleClass().add("puls-form-item");
            HBox.setHgrow(body,Priority.ALWAYS);
            layoutField(this);
        }
    }
    private final Map<String,Field> fields=new LinkedHashMap<>();
    private final FlowPane inlineRows=new FlowPane(14,10);
    private boolean inline;
    private String labelSuffix="";
    private Size size=Size.DEFAULT;
    private final ReadOnlyBooleanWrapper valid=new ReadOnlyBooleanWrapper(this,"valid",true);
    private final ReadOnlyBooleanWrapper validating=new ReadOnlyBooleanWrapper(this,"validating",false);
    private LabelPosition labelPosition=LabelPosition.LEFT;
    private double labelWidth=108;
    private boolean showMessage=true;
    private boolean inlineMessage;
    private boolean statusIcon;
    private boolean scrollToError=true;
    private boolean validateOnRuleChange=true;
    private AsteriskPosition asteriskPosition=AsteriskPosition.LEFT;
    private boolean resetting;
    private long validationPass;
    private Consumer<Validation> onValidate;
    public PulsForm() {
        super(12);
        getStyleClass().add("puls-form");
        inlineRows.getStyleClass().add("puls-form-inline");
        inlineRows.setAlignment(Pos.CENTER_LEFT);
        setMinHeight(Region.USE_PREF_SIZE);
    }
    public void addField(String id,String caption,Node input,Supplier<String> validator,Runnable reset) {
        attachField(id,caption,input,validator,reset);
    }
    public void addField(String id,String caption,Node input,Supplier<String> validator) { addField(id,caption,input,validator,null); }
    /** 可观察模型提供类型化快照，以及注册时记录的重置值。 */
    public <T> void addRulesField(String id,String caption,Node input,Property<T> model,List<Rule<T>> rules) {
        bindField(id,caption,input,model,rules);
    }
    /** 用于注册后修改规则或重置基准值的类型化句柄。 */
    public final class Binding<T> {
        private final Field field;
        private T initial;
        private List<Rule<T>> rules;
        private Binding(Field field,T initial,List<Rule<T>> rules) {
            this.field=field; this.initial=initial; this.rules=rules;
        }
        public T getInitialValue() { return initial; }
        public void setInitialValue(T value) { initial=value; }
        public List<Rule<T>> getRules() { return rules; }
        public void setRules(List<Rule<T>> values) {
            if (fields.get(field.id)!=field) throw new IllegalStateException("Field is no longer registered");
            rules=List.copyOf(values);
            validationPass++;
            invalidate(field);
            updateError(field,null,false);
            if (validateOnRuleChange) start(field,Trigger.SUBMIT);
        }
    }
    public <T> Binding<T> bindField(String id,String caption,Node input,Property<T> model,List<Rule<T>> rules) {
        Objects.requireNonNull(model);
        var initial=model.getValue();
        var registered=List.copyOf(rules);
        var field=attachField(id,caption,input,null,null);
        var binding=new Binding<>(field,initial,registered);
        field.modelValue=model::getValue;
        field.reset=() -> model.setValue(binding.initial);
        field.captureBaseline=() -> binding.initial=model.getValue();
        field.snapshot=trigger -> {
            T value=model.getValue();
            if (field.appearance.required() && (value==null || value instanceof CharSequence text && text.toString().isBlank()
                    || value instanceof Collection<?> items && items.isEmpty()))
                return List.of(() -> CompletableFuture.completedFuture("此项必填"));
            return binding.rules.stream().filter(rule -> trigger==Trigger.SUBMIT || rule.triggers().contains(trigger))
                    .<Supplier<CompletionStage<String>>>map(rule -> () -> rule.validator().validate(value)).toList();
        };
        ChangeListener<T> onChange=(obs,before,after) -> {
            if (!resetting) {
                validationPass++;
                invalidate(field);
                if (field.validateEvent) start(field,Trigger.CHANGE);
            }
        };
        ChangeListener<Node> focus=(obs,before,after) -> {
            if (!resetting && field.validateEvent && within(field.input,before) && !within(field.input,after)) start(field,Trigger.BLUR);
        };
        ChangeListener<Scene> scene=(obs,before,after) -> {
            if (before!=null) before.focusOwnerProperty().removeListener(focus);
            if (after!=null) after.focusOwnerProperty().addListener(focus);
        };
        model.addListener(onChange);
        input.sceneProperty().addListener(scene);
        if (input.getScene()!=null) input.getScene().focusOwnerProperty().addListener(focus);
        field.disconnect=() -> {
            model.removeListener(onChange);
            input.sceneProperty().removeListener(scene);
            if (input.getScene()!=null) input.getScene().focusOwnerProperty().removeListener(focus);
        };
        return binding;
    }
    /** 绑定实际模型的叶节点，也可同步编辑器属性。 */
    public <T> Binding<T> bindModelField(PulsFormModel model,PulsFormModel.Path path,Class<T> type,
            String caption,Node input,Property<T> editor,List<Rule<T>> rules) {
        return bindStableModelField(Objects.requireNonNull(path).toString(),model,path,type,caption,input,editor,rules);
    }
    /**
     * 获取当前路径的类型化叶节点，由宿主提供的稳定标识作为字段键。
     * 移动同一数组中其他元素的位置，不会将此字段重新绑定到别的元素。
     */
    public <T> Binding<T> bindStableModelField(String stableId,PulsFormModel model,PulsFormModel.Path path,
            Class<T> type,String caption,Node input,Property<T> editor,List<Rule<T>> rules) {
        Objects.requireNonNull(stableId);
        Objects.requireNonNull(path);
        var value=Objects.requireNonNull(model).property(path,type);
        if (editor!=null && editor.isBound()) throw new IllegalArgumentException("Editor property is already bound");
        var binding=bindField(stableId,caption,input,value,rules);
        if (editor!=null && editor!=value) {
            try { editor.bindBidirectional(value); }
            catch(RuntimeException failure) { removeField(stableId); throw failure; }
            var disconnect=binding.field.disconnect;
            binding.field.disconnect=() -> { editor.unbindBidirectional(value); disconnect.run(); };
        }
        return binding;
    }
    public <T> Binding<T> bindModelField(PulsFormModel model,String path,Class<T> type,
            String caption,Node input,Property<T> editor,List<Rule<T>> rules) {
        return bindModelField(model,PulsFormModel.Path.parse(path),type,caption,input,editor,rules);
    }
    private Field attachField(String id,String caption,Node input,Supplier<String> validator,Runnable reset) {
        Objects.requireNonNull(id); Objects.requireNonNull(input);
        if (id.isBlank() || fields.containsKey(id)) throw new IllegalArgumentException("Invalid or duplicate field id: "+id);
        if (input.getParent()!=null) throw new IllegalArgumentException("Field input already has a parent");
        var field=new Field(id,caption,input,validator,reset);
        fields.put(id,field);
        applySize(field);
        if (inline) inlineRows.getChildren().add(field.row); else getChildren().add(field.row);
        return field;
    }
    public boolean removeField(String id) {
        var field=resolve(id);
        if (field==null) return false;
        fields.remove(field.id);
        validationPass++;
        field.disconnect.run();
        invalidate(field);
        field.input.pseudoClassStateChanged(INVALID,false);
        field.inputLine.getChildren().remove(field.input);
        inlineRows.getChildren().remove(field.row);
        getChildren().remove(field.row); refreshState();
        return true;
    }
    /** 调整显示和验证顺序，不移除编辑器或丢弃当前结果。 */
    public boolean moveField(String id,int toIndex) {
        var field=find(id);
        var ordered=new ArrayList<>(fields.values());
        if (toIndex<0 || toIndex>=ordered.size()) throw new IndexOutOfBoundsException(toIndex);
        int previous=ordered.indexOf(field);
        if (previous==toIndex) return false;
        ordered.remove(previous);
        ordered.add(toIndex,field);
        fields.clear();
        for (var item:ordered) fields.put(item.id,item);
        var container=inline?inlineRows.getChildren():getChildren();
        // 只重排受影响的位置，不移动宿主额外添加的子节点。
        var ranks=new IdentityHashMap<Node,Integer>();
        for (int i=0;i<ordered.size();i++) ranks.put(ordered.get(i).row,i);
        var positions=container.stream().filter(ranks::containsKey).map(container::indexOf).sorted().toList();
        // ObservableList 的置换保留父节点、Scene 和焦点关系。
        var keys=new IdentityHashMap<Node,Integer>();
        for (int i=0;i<container.size();i++) keys.put(container.get(i),i);
        for (var item:ordered) keys.put(item.row,positions.get(ranks.get(item.row)));
        javafx.collections.FXCollections.sort(container,Comparator.comparingInt(keys::get));
        return true;
    }
    public List<String> getFieldIds() { return List.copyOf(fields.keySet()); }
    public List<FieldContext> getFieldContexts() { return fields.values().stream().map(this::context).toList(); }
    public FieldContext getFieldContext(String id) { return context(find(id)); }
    private FieldContext context(Field field) {
        return new FieldContext(field.id,field.input,field.label,field.errorText.getReadOnlyProperty(),
                field.state.getReadOnlyProperty());
    }
    public void setFieldLabel(String id,String caption) {
        var field=find(id); field.caption=Objects.requireNonNull(caption);
        field.label.setText(caption+labelSuffix); renderError(field);
    }
    /** 对于自定义复合控件，将标签指向可交互子项；分组标签可传入 null。 */
    public void setFieldLabelTarget(String id,Node target) {
        var field=find(id);
        if (target!=null && !within(field.input,target)) throw new IllegalArgumentException("Label target must be within its field");
        field.label.setLabelFor(target);
    }
    public void setFieldValidateEvent(String id,boolean enabled) {
        var field=find(id); field.validateEvent=enabled;
        if (!enabled) { validationPass++; invalidate(field); }
    }
    public void setSize(Size size) {
        this.size=Objects.requireNonNull(size);
        fields.values().forEach(this::applySize);
    }
    public Size getSize() { return size; }
    /** null 恢复当前表单尺寸；DEFAULT 明确采用默认密度。 */
    public void setFieldSize(String id,Size size) {
        var field=find(id);
        field.sizeOverride=size;
        applySize(field);
    }
    private void applySize(Field field) {
        var preset=field.sizeOverride==null?size:field.sizeOverride;
        field.row.getStyleClass().removeAll("puls-form-size-small","puls-form-size-default","puls-form-size-large");
        field.row.getStyleClass().add("puls-form-size-"+preset.name().toLowerCase(Locale.ROOT));
    }
    public void setLabelSuffix(String suffix) {
        labelSuffix=Objects.requireNonNull(suffix);
        fields.values().forEach(field -> { field.label.setText(field.caption+labelSuffix); renderError(field); });
    }
    public boolean isInline() { return inline; }
    public void setInline(boolean enabled) {
        if (inline==enabled) return;
        List<HBox> rows=fields.values().stream().map(field -> field.row).toList();
        inline=enabled;
        if (enabled) {
            getChildren().removeAll(rows);
            inlineRows.getChildren().setAll(rows); getChildren().add(inlineRows);
        } else {
            inlineRows.getChildren().clear(); getChildren().remove(inlineRows);
            getChildren().addAll(rows);
        }
    }
    public Node getField(String id) { return find(id).input; }
    public void setLabelPosition(LabelPosition value) { labelPosition=Objects.requireNonNull(value); fields.values().forEach(this::layoutField); }
    public void setLabelWidth(double width) {
        if (!Double.isFinite(width) || width<0) throw new IllegalArgumentException("Label width must be finite and nonnegative");
        labelWidth=width; fields.values().forEach(this::layoutField);
    }
    public void setShowMessage(boolean show) { showMessage=show; fields.values().forEach(this::renderError); }
    public void setInlineMessage(boolean show) { inlineMessage=show; fields.values().forEach(this::layoutField); }
    public void setStatusIcon(boolean show) { statusIcon=show; fields.values().forEach(this::renderError); }
    public void setAsteriskPosition(AsteriskPosition value) {
        asteriskPosition=Objects.requireNonNull(value); fields.values().forEach(this::renderError);
    }
    public void setScrollToError(boolean scroll) { scrollToError=scroll; }
    public void setValidateOnRuleChange(boolean enabled) { validateOnRuleChange=enabled; }
    public void setFieldAppearance(String id,Appearance value) {
        var field=find(id); field.appearance=Objects.requireNonNull(value); layoutField(field);
    }
    public Status getFieldStatus(String id) { return find(id).state.get(); }
    public ReadOnlyObjectProperty<Status> fieldStatusProperty(String id) { return find(id).state.getReadOnlyProperty(); }
    public Map<String,Object> getModelValues() {
        var values=new LinkedHashMap<String,Object>();
        fields.forEach((id,field) -> { if (field.modelValue!=null) values.put(id,field.modelValue.get()); });
        return Collections.unmodifiableMap(values);
    }
    public void setOnValidate(Consumer<Validation> listener) { onValidate=listener; }
    public void setFieldError(String id,String message) {
        var field=find(id); invalidate(field); updateError(field,message,false);
    }
    private void layoutField(Field field) {
        var options=field.appearance;
        var position=options.labelPosition()==null?labelPosition:options.labelPosition();
        var width=options.labelWidth()==null?labelWidth:options.labelWidth();
        boolean inline=options.inlineMessage()==null?inlineMessage:options.inlineMessage();
        field.row.getChildren().clear();
        field.inputLine.getChildren().clear();
        field.body.getChildren().clear();
        field.inputLine.getChildren().addAll(field.input,field.icon);
        if (inline) field.inputLine.getChildren().add(field.error);
        if (position==LabelPosition.TOP) {
            if (!field.label.getStyleClass().contains("puls-form-label-top")) field.label.getStyleClass().add("puls-form-label-top");
            field.label.setMinWidth(0); field.label.setPrefWidth(Region.USE_COMPUTED_SIZE);
            field.label.setMaxWidth(Double.MAX_VALUE);
            field.label.setTranslateY(0);
            field.label.setAlignment(Pos.CENTER_LEFT); field.label.setTextAlignment(TextAlignment.LEFT);
            field.label.getStyleClass().remove("puls-form-label-right");
            field.body.getChildren().setAll(field.label,field.inputLine);
            field.row.getChildren().setAll(field.body);
        } else {
            field.label.getStyleClass().remove("puls-form-label-top");
            boolean right=position==LabelPosition.RIGHT;
            field.label.setMinWidth(width); field.label.setPrefWidth(width); field.label.setMaxWidth(width);
            field.label.setAlignment(right?Pos.CENTER_RIGHT:Pos.CENTER_LEFT);
            field.label.setTextAlignment(right?TextAlignment.RIGHT:TextAlignment.LEFT);
            field.label.getStyleClass().remove("puls-form-label-right");
            if (right) field.label.getStyleClass().add("puls-form-label-right");
            field.body.getChildren().setAll(field.inputLine);
            field.row.getChildren().setAll(field.label,field.body);
        }
        field.error.setPrefWidth(inline?140:Region.USE_COMPUTED_SIZE);
        field.error.setMaxWidth(inline?160:Double.MAX_VALUE);
        field.error.setMinWidth(inline?64:0);
        if (!inline) field.body.getChildren().add(field.error);
        renderError(field);
    }
    public static Supplier<String> required(Supplier<String> value,String error) {
        return () -> { String current=value.get(); return current==null || current.isBlank() ? error : null; };
    }
    /** 异步规则使用 validateAsync()；等待异步规则时本方法返回 false。 */
    public boolean validate() { return validateAsync().toCompletableFuture().getNow(false); }
    public boolean validate(String field) { return validateFieldAsync(field).toCompletableFuture().getNow(false); }
    public CompletionStage<Boolean> validateFieldAsync(String id) { return start(find(id),Trigger.SUBMIT); }
    public CompletionStage<Boolean> validateAsync() {
        return validateSelected(List.copyOf(fields.values()),true).thenApply(ValidationResult::valid);
    }
    /** 只检查这些字段。空输入不检查字段，与无参数的重置或清除不同。 */
    public CompletionStage<ValidationResult> validateFields(Collection<String> ids) {
        return validateSelected(ids.stream().map(this::find).distinct().toList(),false);
    }
    private CompletionStage<ValidationResult> validateSelected(List<Field> checked,boolean focus) {
        final long pass=focus?++validationPass:validationPass;
        var results=new ArrayList<CompletableFuture<Boolean>>();
        var generations=new long[checked.size()];
        for (int i=0;i<checked.size();i++) {
            var item=checked.get(i);
            results.add(start(item,Trigger.SUBMIT));
            generations[i]=item.generation;
        }
        return CompletableFuture.allOf(results.toArray(CompletableFuture<?>[]::new)).thenApply(ignored -> {
            if (focus && pass!=validationPass) return new ValidationResult(false,true,Map.of());
            Map<String,String> errors=new LinkedHashMap<>();
            Field first=null;
            for (int i=0;i<checked.size();i++) {
                var field=checked.get(i);
                if (field.generation!=generations[i]) return new ValidationResult(false,true,Map.of());
                if (!results.get(i).getNow(false)) {
                    if (field.message.isEmpty()) return new ValidationResult(false,true,Map.of());
                    if (first==null) first=field;
                    errors.put(field.id,field.message);
                }
            }
            if (focus && first!=null) {
                if (scrollToError) scrollToField(first.id);
                Node labelFocus=first.label.getLabelFor();
                if (labelFocus==null || labelFocus.isDisabled()) labelFocus=focusTarget(first.input);
                if (!labelFocus.isDisabled()) labelFocus.requestFocus();
            }
            return new ValidationResult(errors.isEmpty(),false,Collections.unmodifiableMap(errors));
        });
    }
    /** 滚动并聚焦字段标签所关联的实际可编辑子项。 */
    public boolean focusField(String id) {
        var field=find(id);
        var target=field.label.getLabelFor();
        if (target==null || target.isDisabled() || !target.isVisible()) target=focusTarget(field.input);
        if (target.getScene()==null || target.isDisabled() || !target.isVisible()) return false;
        scrollToField(id);
        target.requestFocus();
        return true;
    }
    public boolean scrollToField(String id) {
        var field=find(id);
        for (var parent=field.row.getParent();parent!=null;parent=parent.getParent()) {
            if (parent instanceof ScrollPane pane && pane.getContent()!=null && within(pane.getContent(),field.row)) {
                pane.applyCss(); pane.layout();
                Node content=pane.getContent();
                var target=content.sceneToLocal(field.row.localToScene(field.row.getBoundsInLocal()));
                var bounds=content.getLayoutBounds();
                double viewport=pane.getViewportBounds().getHeight();
                double room=bounds.getHeight()-viewport;
                if (room>0 && pane.getVmax()>pane.getVmin()) {
                    double pos=(pane.getVvalue()-pane.getVmin())/(pane.getVmax()-pane.getVmin())*room;
                    double top=target.getMinY()-bounds.getMinY(), end=target.getMaxY()-bounds.getMinY();
                    if (end>pos+viewport || top<pos)
                        pane.setVvalue(pane.getVmin()+Math.clamp(top/room,0,1)*(pane.getVmax()-pane.getVmin()));
                }
                return true;
            }
        }
        return false;
    }
    public Map<String,String> getErrors() {
        Map<String,String> errors=new LinkedHashMap<>();
        fields.forEach((id,field) -> { if (!field.message.isEmpty()) errors.put(id,field.message); });
        return Collections.unmodifiableMap(errors);
    }
    public void captureInitialValues(String... ids) {
        for (var field:selection(ids)) field.captureBaseline.run();
    }
    public void clearFieldValidation(String id) { clearValidation(id); }
    public void resetField(String id) { reset(id); }
    public void clearValidation() { clearValidation(new String[0]); }
    public void clearValidation(String... ids) {
        validationPass++;
        for (var field:selection(ids)) { invalidate(field); updateError(field,null,false); }
    }
    public void reset() { reset(new String[0]); }
    public void reset(String... ids) {
        validationPass++;
        resetting=true;
        try {
            for (var field:selection(ids)) {
                invalidate(field);
                if (field.reset!=null) field.reset.run();
                updateError(field,null,false);
            }
        } finally { resetting=false; }
    }
    private List<Field> selection(String... ids) {
        return ids.length==0 ? List.copyOf(fields.values()) : Arrays.stream(ids).map(this::find).distinct().toList();
    }
    public boolean isValid() { return valid.get(); }
    public ReadOnlyBooleanProperty validProperty() { return valid.getReadOnlyProperty(); }
    public boolean isValidating() { return validating.get(); }
    public ReadOnlyBooleanProperty validatingProperty() { return validating.getReadOnlyProperty(); }
    private Field find(String id) {
        var field=resolve(id);
        if (field==null) throw new IllegalArgumentException("Unknown field: "+id);
        return field;
    }
    private Field resolve(String id) {
        var direct=fields.get(id);
        if (direct!=null || id==null) return direct;
        try { return fields.get(PulsFormModel.Path.parse(id).toString()); }
        catch (IllegalArgumentException invalid) { return null; }
    }
    private CompletableFuture<Boolean> start(Field field,Trigger trigger) {
        if (field.snapshot==null) {
            if (trigger!=Trigger.SUBMIT) return CompletableFuture.completedFuture(field.message.isEmpty());
            String problem;
            try { problem=field.sync==null?null:field.sync.get(); }
            catch(RuntimeException failure) { problem=RULE_FAILURE; }
            updateError(field,problem,true);
            return CompletableFuture.completedFuture(field.message.isEmpty());
        }
        var sequence=field.snapshot.apply(trigger);
        if (sequence.isEmpty()) {
            if (trigger==Trigger.SUBMIT) updateError(field,null,true);
            return CompletableFuture.completedFuture(field.message.isEmpty());
        }
        invalidate(field);
        long token=field.generation;
        var task=new CompletableFuture<Boolean>();
        field.pending=task;
        field.body.pseudoClassStateChanged(VALIDATING,true);
        renderError(field);
        refreshState();
        step(field,token,sequence,0);
        return task;
    }
    private void step(Field field,long token,List<Supplier<CompletionStage<String>>> sequence,int next) {
        if (field.generation!=token) return;
        if (next==sequence.size()) { finish(field,token,null); return; }
        try {
            Objects.requireNonNull(sequence.get(next).get()).whenComplete((message,failure) -> {
                Runnable apply=() -> {
                    if (field.generation!=token) return;
                    if (failure!=null) finish(field,token,RULE_FAILURE);
                    else if (message!=null && !message.isBlank()) finish(field,token,message);
                    else step(field,token,sequence,next+1);
                };
                if (Platform.isFxApplicationThread()) apply.run(); else Platform.runLater(apply);
            });
        } catch(RuntimeException failure) { finish(field,token,RULE_FAILURE); }
    }
    private void finish(Field field,long token,String error) {
        if (field.generation!=token) return;
        var task=field.pending;
        field.pending=null;
        field.body.pseudoClassStateChanged(VALIDATING,false);
        updateError(field,error,true);
        if (task!=null) task.complete(field.message.isEmpty());
    }
    private void invalidate(Field field) {
        field.generation++;
        var pending=field.pending;
        field.pending=null;
        field.body.pseudoClassStateChanged(VALIDATING,false);
        renderError(field);
        if (pending!=null) pending.complete(false);
        refreshState();
    }
    private void updateError(Field field,String message,boolean notify) {
        field.message=message==null || message.isBlank() ? "" : message;
        field.checked=notify || !field.message.isEmpty();
        field.errorText.set(field.message);
        renderError(field);
        refreshState();
        if (notify && onValidate!=null) {
            try { onValidate.accept(new Validation(field.id,field.message.isEmpty(),field.message)); }
            catch(RuntimeException listenerFailure) {
                var thread=Thread.currentThread();
                thread.getUncaughtExceptionHandler().uncaughtException(thread,listenerFailure);
            }
        }
    }
    private void renderError(Field field) {
        var options=field.appearance;
        var state=field.pending!=null ? Status.VALIDATING : !field.message.isEmpty() ? Status.ERROR :
                field.checked ? Status.SUCCESS : Status.UNCHECKED;
        field.state.set(state);
        boolean error=state==Status.ERROR;
        boolean showErrors=options.showMessage()==null?showMessage:options.showMessage();
        boolean showIcon=options.statusIcon()==null?statusIcon:options.statusIcon();
        field.error.setText(field.message);
        field.error.setVisible(error && showErrors);
        field.error.setManaged(error && showErrors);
        field.icon.setVisible(showIcon && state!=Status.UNCHECKED);
        field.icon.setManaged(field.icon.isVisible());
        field.icon.setText(switch(state) { case ERROR -> "!"; case SUCCESS -> "✓"; case VALIDATING -> "…"; default -> ""; });
        field.icon.setAccessibleText(switch(state) { case ERROR -> field.message; case SUCCESS -> "校验通过";
            case VALIDATING -> "校验中"; default -> ""; });
        field.icon.pseudoClassStateChanged(INVALID,error);
        field.icon.pseudoClassStateChanged(VALIDATING,state==Status.VALIDATING);
        field.label.setGraphic(options.required() && asteriskPosition!=AsteriskPosition.HIDDEN ? field.star : null);
        field.label.setContentDisplay(asteriskPosition==AsteriskPosition.RIGHT?ContentDisplay.RIGHT:ContentDisplay.LEFT);
        field.label.setAccessibleText(field.label.getText()+(options.required()?"，必填":""));
        field.input.pseudoClassStateChanged(INVALID,error);
        field.body.pseudoClassStateChanged(INVALID,error);
        field.row.requestLayout();
    }
    private void refreshState() {
        valid.set(fields.values().stream().noneMatch(field -> !field.message.isEmpty()));
        validating.set(fields.values().stream().anyMatch(field -> field.pending!=null));
    }
    private static Node focusTarget(Node node) {
        if (!node.isDisabled() && (node instanceof Control || node.isFocusTraversable())) return node;
        if (node instanceof Parent parent) {
            for (var child:parent.getChildrenUnmodifiable()) {
                var target=focusTarget(child);
                if (!target.isDisabled() && (target instanceof Control || target.isFocusTraversable())) return target;
            }
        }
        return node;
    }
    private static boolean within(Node root,Node target) {
        for (var node=target;node!=null;node=node.getParent()) if (node==root) return true;
        return false;
    }
}
