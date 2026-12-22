package io.github.aevorineon.atlantafxplus.controls;

import java.util.*;
import javafx.beans.property.Property;
import javafx.beans.property.SimpleObjectProperty;

/** 对象或列表形式的表单数据，叶节点绑定类型化的 JavaFX 属性。 */
public final class PlusFormModel {
    public record Path(List<String> segments) {
        public Path {
            segments=List.copyOf(segments);
            if (segments.isEmpty() || segments.stream().anyMatch(String::isEmpty))
                throw new IllegalArgumentException("Path segments must not be empty");
        }
        public static Path of(String... segments) { return new Path(List.of(segments)); }
        public static Path parse(String text) {
            Objects.requireNonNull(text,"path");
            var segments=new ArrayList<String>();
            var token=new StringBuilder();
            boolean justClosed=false;
            for (int i=0;i<text.length();i++) {
                char c=text.charAt(i);
                if (c=='\\') {
                    if (++i>=text.length() || justClosed) throw badPath(text);
                    token.append(text.charAt(i));
                } else if (c=='[') {
                    if (token.length()>0) { segments.add(token.toString()); token.setLength(0); }
                    else if (!justClosed) throw badPath(text);
                    int end=text.indexOf(']',i+1);
                    if (end<0 || !text.substring(i+1,end).matches("0|[1-9][0-9]*")) throw badPath(text);
                    segments.add(text.substring(i+1,end)); i=end; justClosed=true;
                } else if (c=='.') {
                    if (token.length()>0) { segments.add(token.toString()); token.setLength(0); }
                    else if (!justClosed) throw badPath(text);
                    if (i+1>=text.length()) throw badPath(text);
                    justClosed=false;
                } else {
                    if (c==']' || justClosed) throw badPath(text);
                    token.append(c);
                }
            }
            if (token.length()>0) segments.add(token.toString());
            if (segments.isEmpty()) throw badPath(text);
            return new Path(segments);
        }
        private static IllegalArgumentException badPath(String text) { return new IllegalArgumentException("Invalid form path: "+text); }
        @Override public String toString() {
            return String.join(".",segments.stream().map(s -> s.replace("\\","\\\\").replace(".","\\.")
                .replace("[","\\[").replace("]","\\]")).toList());
        }
    }
    private static final class Slot<T> {
        final Class<T> type;
        final Property<T> value;
        Slot(Class<T> type,Property<T> value) { this.type=type; this.value=value; }
    }
    private final Map<String,Object> root;
    public PlusFormModel(Map<String,?> initial) {
        Objects.requireNonNull(initial);
        root=copyMap(initial,new IdentityHashMap<>());
    }
    public Object read(String path) { return read(Path.parse(path)); }
    public Object read(Path path) { return snapshotValue(locate(path)); }
    public void set(String path,Object value) { set(Path.parse(path),value); }
    public void set(Path path,Object value) {
        Object old=locate(path);
        if (old instanceof Slot<?> slot) assign(slot,value);
        else if (old instanceof Property<?> property) {
            throw new IllegalArgumentException("Resolve the typed property before writing "+path);
        } else {
            if (hasBoundLeaves(old)) throw new IllegalArgumentException("Cannot replace a branch with bound leaves; update its leaves instead");
            assignPath(path,copy(value,new IdentityHashMap<>()));
        }
    }
    @SuppressWarnings("unchecked")
    public <T> Property<T> property(Path path,Class<T> type) {
        Objects.requireNonNull(type);
        Object old=locate(path);
        if (old instanceof Slot<?> slot) {
            if (type!=slot.type) throw new IllegalArgumentException("Property already has type "+slot.type.getSimpleName());
            return (Property<T>)slot.value;
        }
        Object current=old instanceof Property<?> supplied?supplied.getValue():old;
        if (current instanceof Map || current instanceof List)
            throw new IllegalArgumentException("Bind a leaf path, not a nested object or list: "+path);
        if (current!=null && !type.isInstance(current)) throw new IllegalArgumentException("Type mismatch at "+path);
        Property<T> prop=old instanceof Property<?> p?(Property<T>)p:new SimpleObjectProperty<>(this,path.toString(),type.cast(current));
        assignPath(path,new Slot<>(type,prop));
        return prop;
    }
    public <T> Property<T> property(String path,Class<T> type) { return property(Path.parse(path),type); }

    /** 追加对象或值，不改变已有索引绑定的属性标识。 */
    public int append(Path listPath,Object value) {
        var list=asList(locate(listPath));
        list.add(copy(value,new IdentityHashMap<>()));
        return list.size()-1;
    }
    /** 先解绑要移除的行；余下的稳定标识绑定保留叶节点标识。 */
    public Object removeIndex(Path listPath,int index) { return snapshotValue(asList(locate(listPath)).remove(index)); }

    public boolean moveIndex(Path listPath,int from,int to) {
        var items=asList(locate(listPath));
        Objects.checkIndex(from,items.size());
        Objects.checkIndex(to,items.size());
        if (from==to) return false;
        items.add(to,items.remove(from));
        return true;
    }

    public Map<String,Object> snapshot() { return snapshotMap(root); }
    private Object locate(Path path) {
        Objects.requireNonNull(path);
        Object cursor=root;
        for (String token:path.segments) cursor=child(cursor,token);
        return cursor;
    }
    private static Object child(Object parent,String segment) {
        if (parent instanceof Map<?,?> map && map.containsKey(segment)) return map.get(segment);
        if (parent instanceof List<?> list) return list.get(index(segment,list.size()));
        throw new IllegalArgumentException("No model segment: "+segment);
    }
    @SuppressWarnings("unchecked")
    private void assignPath(Path path,Object value) {
        Object parent=root;
        List<String> segments=path.segments;
        for (int i=0;i<segments.size()-1;i++) parent=child(parent,segments.get(i));
        String key=segments.getLast();
        if (parent instanceof Map<?,?> map && map.containsKey(key)) ((Map<String,Object>)map).put(key,value);
        else if (parent instanceof List<?> list) ((List<Object>)list).set(index(key,list.size()),value);
        else throw new IllegalArgumentException("No model slot: "+path);
    }
    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object target) {
        if (!(target instanceof List<?> list)) throw new IllegalArgumentException("Expected a list path");
        return (List<Object>)list;
    }
    private static int index(String text,int length) {
        try {
            if (text.matches("0|[1-9][0-9]*")) {
                int index=Integer.parseInt(text);
                if (index<length) return index;
            }
        } catch (NumberFormatException ignored) { }
        throw new IllegalArgumentException("No list index: "+text);
    }
    private static <T> void assign(Slot<T> slot,Object value) {
        if (value!=null && !slot.type.isInstance(value)) throw new IllegalArgumentException("Expected "+slot.type.getSimpleName());
        slot.value.setValue(slot.type.cast(value));
    }
    private static Object copy(Object value,IdentityHashMap<Object,Boolean> active) {
        if (value instanceof Map<?,?> map) return copyMap(map,active);
        if (value instanceof List<?> list) {
            enter(list,active);
            try {
                var copied=new ArrayList<Object>(list.size());
                for (var item:list) copied.add(copy(item,active));
                return copied;
            } finally { active.remove(list); }
        }
        return value;
    }
    private static Map<String,Object> copyMap(Map<?,?> map,IdentityHashMap<Object,Boolean> active) {
        enter(map,active);
        try {
            var copied=new LinkedHashMap<String,Object>();
            map.forEach((key,value) -> {
                if (!(key instanceof String s) || s.isEmpty()) throw new IllegalArgumentException("Form model keys must be nonempty strings");
                copied.put(s,copy(value,active));
            });
            return copied;
        } finally { active.remove(map); }
    }
    private static boolean hasBoundLeaves(Object value) {
        if (value instanceof Slot<?> || value instanceof Property<?>) return true;
        if (value instanceof Map<?,?> map) return map.values().stream().anyMatch(PlusFormModel::hasBoundLeaves);
        return value instanceof List<?> list && list.stream().anyMatch(PlusFormModel::hasBoundLeaves);
    }
    private static void enter(Object container,IdentityHashMap<Object,Boolean> active) {
        if (active.put(container,true)!=null) throw new IllegalArgumentException("Cyclic form model");
    }
    private static Object snapshotValue(Object data) {
        return snapshotValue(data,new IdentityHashMap<>());
    }
    private static Object snapshotValue(Object data,IdentityHashMap<Object,Boolean> active) {
        if (data instanceof Slot<?> slot) return snapshotValue(slot.value.getValue(),active);
        if (data instanceof Property<?> property) {
            enter(property,active);
            try { return snapshotValue(property.getValue(),active); }
            finally { active.remove(property); }
        }
        if (data instanceof Map<?,?> map) return snapshotMap(map,active);
        if (data instanceof List<?> list) {
            enter(list,active);
            try {
                var result=new ArrayList<Object>();
                for (var item:list) result.add(snapshotValue(item,active));
                return Collections.unmodifiableList(result);
            } finally { active.remove(list); }
        }
        return data;
    }
    private static Map<String,Object> snapshotMap(Map<?,?> map) { return snapshotMap(map,new IdentityHashMap<>()); }
    private static Map<String,Object> snapshotMap(Map<?,?> map,IdentityHashMap<Object,Boolean> active) {
        enter(map,active);
        try {
            var result=new LinkedHashMap<String,Object>();
            map.forEach((key,value) -> {
                if (!(key instanceof String s)) throw new IllegalArgumentException("Form model keys must be strings");
                result.put(s,snapshotValue(value,active));
            });
            return Collections.unmodifiableMap(result);
        } finally { active.remove(map); }
    }
}
