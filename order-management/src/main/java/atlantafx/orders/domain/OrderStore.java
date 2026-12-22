/* SPDX-License-Identifier: MIT */
package atlantafx.orders.domain;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

/** 订单仓库：每次成功写入都是完整的数据与库存事务。 */
public final class OrderStore {
    public enum Status { DRAFT, CONFIRMED, SHIPPED, COMPLETED, CANCELLED }

    /** 现货包含预留数量；可售量不包含已确认订单的预留。 */
    public record Product(String sku,String name,BigDecimal price,int stock,int reserved) {
        public Product {
            sku=productKey(sku); name=required(name,"商品名称",100); price=money(price);
            if (stock<0 || stock>MAX_STOCK || reserved<0 || reserved>stock)
                throw new IllegalArgumentException("商品库存或预留数无效。");
        }
        public int available() { return stock-reserved; }
    }
    /** 商品扩展属性随商品主记录原子保存；封面为已规范化的本地 PNG。 */
    public record CatalogDetails(String category,List<String> tags,int reorderPoint,byte[] cover) {
        public static final int MAX_COVER_BYTES=128*1024;
        static final int TOTAL_COVER_BYTES=8*1024*1024;
        public static final CatalogDetails EMPTY=new CatalogDetails("",List.of(),5,new byte[0]);

        public CatalogDetails {
            category=optional(category,"商品分类",60);
            var distinct=new LinkedHashSet<String>();
            if(tags!=null) {
                if(tags.size()>8) throw new IllegalArgumentException("每件商品最多 8 个标签。");
                for(var tag:tags) distinct.add(required(tag,"标签",24));
            }
            tags=List.copyOf(distinct);
            if(reorderPoint<0 || reorderPoint>MAX_STOCK) throw new IllegalArgumentException("补货阈值无效。");
            cover=cover==null?new byte[0]:cover.clone();
            if(cover.length>MAX_COVER_BYTES) throw new IllegalArgumentException("封面压缩后不能超过 128 KiB。");
            if(cover.length!=0 && !validCover(cover)) throw new IllegalArgumentException("封面不是有效大小的 PNG。");
        }
        private static boolean validCover(byte[] value) {
            if(value.length<45) return false;
            var header=java.nio.ByteBuffer.wrap(value);
            if(header.getLong()!=0x89504E470D0A1A0AL || header.getInt()!=13 || header.getInt()!=0x49484452) return false;
            int width=header.getInt(),height=header.getInt();
            return width>0 && width<=384 && height>0 && height<=384;
        }
        @Override public byte[] cover(){return cover.clone();}
        public boolean hasCover(){return cover.length>0;}
        int coverSize(){return cover.length;}
        @Override public boolean equals(Object other) {
            return other instanceof CatalogDetails value && category.equals(value.category) && tags.equals(value.tags)
                && reorderPoint==value.reorderPoint && Arrays.equals(cover,value.cover);
        }
        @Override public int hashCode(){return Objects.hash(category,tags,reorderPoint,Arrays.hashCode(cover));}
    }
    public record CatalogProduct(Product product,CatalogDetails details) {
        public CatalogProduct { Objects.requireNonNull(product); Objects.requireNonNull(details); }
        /** “缺货”另行展示；将可售量低于或等于阈值的商品归入补货队列。 */
        public boolean needsReorder(){return product.available()<=details.reorderPoint();}
    }

    /** 订单行保留保存时的商品名称和单价，不随目录改价变化。 */
    public record Line(String sku,String name,BigDecimal price,int quantity) {
        public Line {
            sku=productKey(sku); name=required(name,"商品名称",100); price=money(price);
            if (quantity<1 || quantity>MAX_QUANTITY) throw new IllegalArgumentException("数量范围为 1–"+MAX_QUANTITY+"。");
        }
        public BigDecimal total(){ return price.multiply(BigDecimal.valueOf(quantity)); }
    }
    public record Order(String id,String customer,String note,List<Line> lines,Status status,Instant createdAt,Instant updatedAt) {
        public Order {
            id=required(id,"单号",80);
            customer=required(customer,"客户名称",120);
            note=optional(note,"备注",1200);
            lines=List.copyOf(lines);
            if(lines.isEmpty() || lines.size()>MAX_LINES) throw new IllegalArgumentException("订单需包含 1–"+MAX_LINES+" 条商品。");
            if(lines.stream().map(Line::sku).distinct().count()!=lines.size()) throw new IllegalArgumentException("订单包含重复 SKU。");
            Objects.requireNonNull(status); Objects.requireNonNull(createdAt); Objects.requireNonNull(updatedAt);
            if(updatedAt.isBefore(createdAt)) throw new IllegalArgumentException("更新时间不得早于下单时间。");
        }
        public BigDecimal total() { return lines.stream().map(Line::total).reduce(BigDecimal.ZERO.setScale(2),BigDecimal::add); }
    }

    static final int MAX_PRODUCTS=2000, MAX_ORDERS=8000, MAX_LINES=50, MAX_STOCK=1_000_000, MAX_QUANTITY=100_000;
    private static final BigDecimal MAX_PRICE=new BigDecimal("1000000.00");
    private final OrderFile file;
    private final Clock clock;
    private volatile State state;

    private OrderStore(OrderFile file,Clock clock,State state){this.file=file;this.clock=clock;this.state=state;}

    /** 只在指定文件不存在时初始化空订单和初始示例商品。现有损坏文件不会被覆盖。 */
    public static OrderStore open(Path file) throws IOException { return open(file,Clock.systemUTC()); }
    static OrderStore open(Path path,Clock clock) throws IOException {
        var file=new OrderFile(path);
        return new OrderStore(file,Objects.requireNonNull(clock),file.initialize(OrderStore::seed));
    }
    public Path path() { return file.path(); }
    public synchronized void refresh() throws IOException { state=file.load(); }
    @FunctionalInterface interface CurrentOrderAction<T> { T use(Order order) throws IOException; }
    /** 按订单→独立台账的锁序保护对实时订单状态的只读校验。 */
    <T> T withCurrentOrder(String id,CurrentOrderAction<T> action) throws IOException {
        return file.withSnapshot(current -> action.use(needOrder(current,id)));
    }
    public List<Product> products(){ return products(state); }
    private static List<Product> products(State snapshot){
        var reserved=snapshot.reservations();
        return snapshot.products().values().stream().sorted(Comparator.comparing(Product::sku))
            .map(p -> new Product(p.sku(),p.name(),p.price(),p.stock(),reserved.getOrDefault(p.sku(),0))).toList();
    }
    public List<CatalogProduct> catalogProducts() {
        var snapshot=state;
        return products(snapshot).stream().map(product->new CatalogProduct(product,
            snapshot.catalogDetails().getOrDefault(product.sku(),CatalogDetails.EMPTY))).toList();
    }
    /** 同一个不可变快照中的订单与可售库存，供只读分析使用。 */
    public record AnalyticsSnapshot(List<Order> orders, List<Product> products) { }
    public AnalyticsSnapshot analyticsSnapshot() {
        var current = state;
        return new AnalyticsSnapshot(List.copyOf(current.orders().values()), products(current));
    }
    public List<Order> orders(){
        return state.orders().values().stream().sorted(Comparator.comparing(Order::createdAt).reversed().thenComparing(Order::id)).toList();
    }
    public static List<Status> allowedTransitions(Status from) {
        return switch(Objects.requireNonNull(from)) {
            case DRAFT -> List.of(Status.CONFIRMED,Status.CANCELLED);
            case CONFIRMED -> List.of(Status.SHIPPED,Status.CANCELLED);
            case SHIPPED -> List.of(Status.COMPLETED);
            case COMPLETED,CANCELLED -> List.of();
        };
    }
    /** 新建商品；在写入锁内判断 SKU，不能覆盖另一实例刚添加的记录。 */
    public synchronized Product createProduct(String sku,String name,BigDecimal price,int stock) throws IOException {
        return saveProduct(sku,name,price,stock,true,null,null).product();
    }
    /** 保留原有新增或更新行为；新建表单应使用 createProduct。 */
    public synchronized Product saveProduct(String sku,String name,BigDecimal price,int stock) throws IOException {
        return saveProduct(sku,name,price,stock,false,null,null).product();
    }
    public synchronized CatalogProduct createCatalogProduct(String sku,String name,BigDecimal price,int stock,CatalogDetails details) throws IOException {
        return saveProduct(sku,name,price,stock,true,Objects.requireNonNull(details),null);
    }
    /** 现货、商品详情或订单预留自打开窗口后改变时，要求刷新而不是静默覆盖它们。 */
    public synchronized CatalogProduct reviseCatalogProduct(CatalogProduct expected,String name,BigDecimal price,int stock,
            CatalogDetails details) throws IOException {
        Objects.requireNonNull(expected);
        return saveProduct(expected.product().sku(),name,price,stock,false,Objects.requireNonNull(details),expected);
    }
    private CatalogProduct saveProduct(String sku,String name,BigDecimal price,int stock,boolean createOnly,
            CatalogDetails details,CatalogProduct expected) throws IOException {
        var safe=new Product(sku,name,price,stock,0);
        return update(working -> {
            boolean exists=working.products().containsKey(safe.sku());
            if(createOnly && exists) throw new IllegalArgumentException("该 SKU 已存在，请刷新工作区后使用“编辑”。");
            if(!exists && working.products().size()>=MAX_PRODUCTS)
                throw new IllegalStateException("商品目录已达到上限。");
            int reserved=working.reservations().getOrDefault(safe.sku(),0);
            var oldDetails=working.catalogDetails().getOrDefault(safe.sku(),CatalogDetails.EMPTY);
            if(expected!=null) {
                var current=working.products().get(safe.sku());
                if(current==null || !expected.product().equals(new Product(current.sku(),current.name(),current.price(),current.stock(),reserved))
                    || !expected.details().equals(oldDetails))
                    throw new IllegalStateException("商品或预留量已变化，请取消编辑并刷新后重试。");
            }
            if(stock<reserved) throw new IllegalStateException("现货不能低于已预留的 "+reserved+" 件。");
            working.products().put(safe.sku(),safe);
            if(details!=null) {
                if(details.equals(CatalogDetails.EMPTY)) working.catalogDetails().remove(safe.sku());
                else working.catalogDetails().put(safe.sku(),details);
            }
            return new CatalogProduct(new Product(safe.sku(),safe.name(),safe.price(),safe.stock(),reserved), details==null?oldDetails:details);
        });
    }
    public synchronized boolean deleteProduct(String sku) throws IOException {
        return deleteProduct(productKey(sku),null);
    }
    public synchronized boolean deleteCatalogProduct(CatalogProduct expected) throws IOException {
        return deleteProduct(Objects.requireNonNull(expected).product().sku(),expected);
    }
    private boolean deleteProduct(String key,CatalogProduct expected) throws IOException {
        return update(working -> {
            var current=working.products().get(key);
            if(current==null) return false;
            if(expected!=null && (!current.name().equals(expected.product().name()) ||
                !current.price().equals(expected.product().price()) || current.stock()!=expected.product().stock() ||
                !working.catalogDetails().getOrDefault(key,CatalogDetails.EMPTY).equals(expected.details())))
                throw new IllegalStateException("商品已变化，请刷新后再删除。");
            if (working.orders().values().stream().anyMatch(o -> o.lines().stream().anyMatch(l -> l.sku().equals(key))))
                throw new IllegalStateException("该商品已被订单引用，不能删除。");
            working.catalogDetails().remove(key);
            return working.products().remove(key)!=null;
        });
    }
    public synchronized Order createDraft(String customer,String note,Map<String,Integer> items) throws IOException {
        return update(working -> {
            if(working.orders().size()>=MAX_ORDERS) throw new IllegalStateException("本地订单已达到上限。");
            String id;
            do { id="OR-"+UUID.randomUUID().toString().toUpperCase(Locale.ROOT); } while(working.orders().containsKey(id));
            Instant now=clock.instant();
            var order=new Order(id,customer,note,toLines(working,items,List.of()),Status.DRAFT,now,now);
            working.orders().put(id,order);
            return order;
        });
    }
    public synchronized Order updateDraft(String id,String customer,String note,Map<String,Integer> items) throws IOException {
        return update(working -> {
            var prior=needOrder(working,id);
            if(prior.status()!=Status.DRAFT) throw new IllegalStateException("只有草稿可编辑。");
            var revised=new Order(prior.id(),customer,note,toLines(working,items,prior.lines()),Status.DRAFT,prior.createdAt(),nowAfter(prior));
            working.orders().put(prior.id(),revised);
            return revised;
        });
    }
    public synchronized Order transition(String id,Status target) throws IOException {
        Objects.requireNonNull(target);
        return update(working -> {
            var prior=needOrder(working,id);
            if(!allowedTransitions(prior.status()).contains(target)) throw new IllegalStateException("当前状态不允许该操作。");
            if(target==Status.CONFIRMED) {
                var reserved=working.reservations();
                for(var line:prior.lines()) {
                    var item=working.products().get(line.sku());
                    int available=item.stock()-reserved.getOrDefault(line.sku(),0);
                    if(line.quantity()>available) throw new IllegalStateException(line.name()+" 可售库存不足，剩余 "+available+" 件。");
                }
            }
            if(target==Status.SHIPPED) {
                for(var line:prior.lines()) {
                    var current=working.products().get(line.sku());
                    working.products().put(line.sku(),new Product(current.sku(),current.name(),current.price(),current.stock()-line.quantity(),0));
                }
            }
            var revised=new Order(prior.id(),prior.customer(),prior.note(),prior.lines(),target,prior.createdAt(),nowAfter(prior));
            working.orders().put(prior.id(),revised);
            return revised;
        });
    }

    private Instant nowAfter(Order prior) {
        var now=clock.instant();
        return now.isBefore(prior.updatedAt())?prior.updatedAt():now;
    }
    private static Order needOrder(State working,String id) {
        var order=working.orders().get(required(id,"单号",80));
        if(order==null) throw new IllegalArgumentException("订单不存在。");
        return order;
    }
    private static List<Line> toLines(State working,Map<String,Integer> input,List<Line> original) {
        if(input==null || input.isEmpty() || input.size()>MAX_LINES) throw new IllegalArgumentException("请选择 1–"+MAX_LINES+" 种商品。");
        var prior=new HashMap<String,Line>();
        original.forEach(l -> prior.put(l.sku(),l));
        var output=new ArrayList<Line>();
        var seen=new HashSet<String>();
        for(var entry:input.entrySet()) {
            String sku=productKey(entry.getKey());
            if(!seen.add(sku)) throw new IllegalArgumentException("订单包含重复 SKU。");
            var product=working.products().get(sku);
            if(product==null) throw new IllegalArgumentException("商品不存在："+sku);
            if(entry.getValue()==null) throw new IllegalArgumentException("商品数量不可为空。");
            var previous=prior.get(sku);
            output.add(new Line(sku,previous==null?product.name():previous.name(),previous==null?product.price():previous.price(),entry.getValue()));
        }
        return List.copyOf(output);
    }
    private <T> T update(java.util.function.Function<State,T> change) throws IOException {
        var result=file.update(change);
        state=result.state();
        return result.value();
    }
    private static State seed(){
        var inventory=new LinkedHashMap<String,Product>();
        for(Product item:List.of(new Product("WRIST-001","护腕支架",new BigDecimal("39.90"),60,0),
            new Product("DESK-002","折叠桌面支架",new BigDecimal("129.00"),32,0),
            new Product("CABLE-003","编织数据线",new BigDecimal("29.90"),120,0),
            new Product("BOX-004","便携工具箱",new BigDecimal("159.00"),18,0),
            new Product("PASS-005","黑色工牌套装",new BigDecimal("19.50"),80,0))) inventory.put(item.sku(),item);
        return new State(inventory,new LinkedHashMap<>());
    }
    private static String productKey(String value){
        String key=required(value,"SKU",40);
        if(!key.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,39}")) throw new IllegalArgumentException("SKU 仅支持英文、数字、点、下划线和连字符。");
        return key.toUpperCase(Locale.ROOT);
    }
    private static BigDecimal money(BigDecimal price) {
        if(price==null || price.signum()<0 || price.compareTo(MAX_PRICE)>0 || price.scale()>16 || price.scale()<-10)
            throw new IllegalArgumentException("单价范围为 0–1000000，最多两位小数。");
        try{return price.setScale(2,RoundingMode.UNNECESSARY);}
        catch(ArithmeticException invalid){throw new IllegalArgumentException("单价最多保留两位小数。",invalid);}
    }
    private static String required(String value,String field,int max) {
        var text=optional(value,field,max);
        if(text.isBlank()) throw new IllegalArgumentException(field+"不能为空。");
        return text;
    }
    private static String optional(String value,String field,int max) {
        if(value==null) return "";
        String text=value.strip();
        if(text.length()>max || text.codePoints().anyMatch(c -> Character.isISOControl(c) && c!='\n' && c!='\r' && c!='\t'))
            throw new IllegalArgumentException(field+"格式或长度无效。");
        return text;
    }
    record State(LinkedHashMap<String,Product> products,LinkedHashMap<String,Order> orders,
                 LinkedHashMap<String,CatalogDetails> catalogDetails) {
        State(LinkedHashMap<String,Product> products,LinkedHashMap<String,Order> orders){this(products,orders,new LinkedHashMap<>());}
        Map<String,Integer> reservations(){
            var result=new HashMap<String,Integer>();
            for(var order:orders.values()) if(order.status()==Status.CONFIRMED)
                for(Line line:order.lines()) result.merge(line.sku(),line.quantity(),Math::addExact);
            return result;
        }
        void validate(){
            if(!products.keySet().containsAll(catalogDetails.keySet())) throw new IllegalArgumentException("商品详情引用未知 SKU。");
            if(catalogDetails.values().stream().mapToLong(CatalogDetails::coverSize).sum()>CatalogDetails.TOTAL_COVER_BYTES)
                throw new IllegalArgumentException("封面总容量超过 8 MiB，请先移除不用的封面。");
            var reserved=reservations();
            for(var order:orders.values()) for(var line:order.lines())
                if(!products.containsKey(line.sku())) throw new IllegalArgumentException("订单引用未知 SKU。");
            reserved.forEach((sku,count) -> {
                if(count>products.get(sku).stock()) throw new IllegalArgumentException("存储中的预留量超出现货。");
            });
        }
    }
}
