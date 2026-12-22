/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.samples;
import io.github.aevorineon.atlantafxplus.controls.Upload;
import javafx.scene.Node; import javafx.scene.control.*; import javafx.scene.layout.*; import javafx.stage.*;
import java.nio.file.*; import java.io.*; import java.util.*; import java.util.concurrent.*; import java.util.function.*; import java.util.zip.*;
final class UploadPageExamples {
    private static final long TWO_MIB=2L*1024*1024, MAX_BYTES=16L*1024*1024;
    static List<PlusExample> examples() { return List.of(
        e("basic","基础文件队列","选择文件后自动开始本地处理。",1,UploadPageExamples::basic), e("limit-cover","覆盖上一份文件","仅保留一份，活动任务不能静默替换。",2,UploadPageExamples::replace),
        e("avatar","头像校验","2 MiB 内的单张 PNG/JPEG，可预览。",3,UploadPageExamples::avatar),e("photo-wall","照片墙","图片卡片可查看、移除和加载样图。",4,UploadPageExamples::wall),
        e("custom-thumbnail","自定义缩略图","宿主节点显示文件名、字节数，保留控制按钮。",5,UploadPageExamples::custom),e("file-list-with-thumbnail","带缩略图的文件行","图片列表行展示真实缩略图。",6,UploadPageExamples::rowPics),
        e("file-list","受控文件列表","在宿主端倒序或清空列表。",7,UploadPageExamples::controlled),e("drag-and-drop","拖入文件","从系统或演示拖动源拖入文件。",8,UploadPageExamples::drag),
        e("directory","选择目录","后台扫描限定深度的真实目录，不跟随符号链接。",9,UploadPageExamples::directory),e("manual","手动提交","加入后再提交；可真正取消运行的本地任务。",10,UploadPageExamples::manual)); }
    private static PlusExample e(String id,String title,String summary,int marker,Supplier<Node> preview) { return new PlusExample(id,title,summary,preview,UploadPageExamples.class,marker); }
    //snippet_1:start
    private static Node basic() { var upload=local(); upload.setMaxFiles(3); upload.setAutoUpload(true); return panel(upload,seed(upload,2),notice(upload)); }
    //snippet_1:end
    //snippet_2:start
    private static Node replace() {
        var upload=local(); upload.setMultiple(false); upload.setMaxFiles(1); upload.setExceedPolicy(Upload.ExceedPolicy.REPLACE_SINGLE);
        return panel(upload,notice(upload));
    }
    //snippet_2:end
    //snippet_3:start
    private static Node avatar() {
        var upload=pictures(Upload.ListType.PICTURE_CARD); upload.setMultiple(false); upload.setMaxFiles(1); upload.setMaxBytes(TWO_MIB);
        upload.setExceedPolicy(Upload.ExceedPolicy.REPLACE_SINGLE); upload.setBeforeUpload(entry->entry.getSize()>0 && entry.getSize()<=TWO_MIB && image(entry.getPath()));
        upload.setBeforeUploadAsync(entry -> CompletableFuture.supplyAsync(() -> hasImageHeader(entry.getPath())));
        return panel(upload,seed(upload,1),notice(upload));
    }
    //snippet_3:end
    //snippet_4:start
    private static Node wall() { var upload=pictures(Upload.ListType.PICTURE_CARD); upload.setAutoUpload(true); return panel(upload,seed(upload,3),notice(upload)); }
    //snippet_4:end
    //snippet_5:start
    private static Node custom() {
        var upload=pictures(Upload.ListType.PICTURE_CARD);
        upload.setThumbnailFactory(entry->new VBox(4,new Label("本地图像"),new Label(entry.getPath().getFileName().toString()),new Label(entry.getSize()+" 字节")));
        return panel(upload,seed(upload,2),notice(upload));
    }
    //snippet_5:end
    //snippet_6:start
    private static Node rowPics() { var upload=pictures(Upload.ListType.PICTURE); return panel(upload,seed(upload,2),notice(upload)); }
    //snippet_6:end
    //snippet_7:start
    private static Node controlled() {
        var upload=local(); var reverse=new Button("倒序"); reverse.setOnAction(e->{ var paths=new ArrayList<>(upload.getEntries().stream().map(Upload.Entry::getPath).toList()); Collections.reverse(paths); upload.setFiles(paths); });
        var clear=new Button("清空列表"); clear.setOnAction(e->upload.setFiles(List.of())); return panel(upload,new HBox(8,seed(upload,3),reverse,clear),notice(upload));
    }
    //snippet_7:end
    //snippet_8:start
    private static Node drag() {
        var upload=local(); upload.setDragEnabled(true); var source=new Button("拖动此按钮的合成文件");
        source.setOnDragDetected(e->{
            try {
                var file=exampleImage(0); var data=new javafx.scene.input.ClipboardContent(); data.putFiles(List.of(file.toFile()));
                source.startDragAndDrop(javafx.scene.input.TransferMode.COPY).setContent(data); e.consume();
            } catch(IOException invalid) { source.setText("无法生成演示文件"); }
        }); return panel(source,upload,notice(upload));
    }
    //snippet_8:end
    //snippet_9:start
    private static Node directory() {
        var upload=local(); var pick=new Button("选择目录"); var result=new Label("目录选择需由使用者确认。");
        pick.setOnAction(e->{ var selected=new DirectoryChooser().showDialog(pick.getScene().getWindow());
            if(selected!=null) upload.addDirectory(selected.toPath(),6).whenComplete((count,error)->result.setText(error==null?"新增文件："+count:"不能读取此目录。")); });
        return panel(pick,upload,result,notice(upload));
    }
    //snippet_9:end
    //snippet_10:start
    private static Node manual() {
        var upload=local(); upload.setAutoUpload(false); upload.setSubmitButtonVisible(false);
        var submit=new Button("开始处理"); submit.setOnAction(e->upload.submit()); var stop=new Button("取消队列任务"); stop.setOnAction(e->upload.abort());
        return panel(upload,new HBox(8,seed(upload,2),submit,stop),notice(upload));
    }
    //snippet_10:end
    private static Upload local() {
        var upload=new Upload(); upload.setDragEnabled(false); upload.setMaxFiles(20); upload.setMaxBytes(MAX_BYTES);
        upload.setCancellableUploader((path,progress)->{
            var canceled=new java.util.concurrent.atomic.AtomicBoolean();
            var work=CompletableFuture.runAsync(()->{
                // 只在后台分段读取本地文件，方便宿主替换为自己的传输实现。
                try (var input=Files.newInputStream(path)) {
                    var page=new byte[8192]; long total=0; long size=Math.max(1,Files.size(path));
                    while(!canceled.get()) {
                        int n=input.read(page); if(n<0) return;
                        total+=n; if(total>MAX_BYTES) throw new IOException("文件超过本地演示限额");
                        progress.accept(Math.min(1,(double)total/size));
                    }
                } catch(IOException error) { throw new CompletionException(error); }
            }); return new Upload.UploadTask(work,()->{ canceled.set(true); work.cancel(true); });
        }); return upload;
    }
    private static Upload pictures(Upload.ListType type) {
        var u=local(); u.setListType(type); u.setAccept(UploadPageExamples::image);
        u.getExtensionFilters().setAll(new FileChooser.ExtensionFilter("PNG 和 JPEG","*.png","*.jpg","*.jpeg")); return u;
    }
    private static boolean hasImageHeader(Path path) {
        try (var input=Files.newInputStream(path)) {
            byte[] signature=input.readNBytes(8);
            return Arrays.equals(signature,new byte[]{(byte)0x89,0x50,0x4e,0x47,13,10,26,10})
                || (signature.length>=3 && signature[0]==(byte)0xff && signature[1]==(byte)0xd8
                    && signature[2]==(byte)0xff);
        } catch(IOException e) { return false; }
    }
    private static boolean image(Path path) { var name=path.getFileName().toString().toLowerCase(Locale.ROOT); return name.endsWith(".png")||name.endsWith(".jpg")||name.endsWith(".jpeg"); }
    private static Button seed(Upload upload,int count) {
        var b=new Button("载入合成样图"); b.setOnAction(e->{ try { var files=new ArrayList<Path>(); for(int i=0;i<count;i++) files.add(exampleImage(i)); upload.addFiles(files); } catch(IOException bad) { b.setText("无法创建样图"); } }); return b;
    }
    private static Path exampleImage(int index) throws IOException {
        var file=Files.createTempFile("plus-example-", ".png"); file.toFile().deleteOnExit();
        var pixels=new ByteArrayOutputStream();
        try (var data=new DeflaterOutputStream(pixels)) {
            for(int y=0;y<48;y++) { data.write(0); for(int x=0;x<80;x++){ boolean hill=y>34-x/4+Math.abs(x-40)/3; data.write(hill?64+index*34:190); data.write(hill?98:227-index*16); data.write(hill?152:244); } }
        }
        try (var out=new DataOutputStream(Files.newOutputStream(file))) {
            out.writeLong(0x89504E470D0A1A0AL);
            var header=new ByteArrayOutputStream(); try(var data=new DataOutputStream(header)) { data.writeInt(80); data.writeInt(48); data.write(new byte[]{8,2,0,0,0}); }
            chunk(out,"IHDR",header.toByteArray()); chunk(out,"IDAT",pixels.toByteArray()); chunk(out,"IEND",new byte[0]);
        } return file;
    }
    private static void chunk(DataOutputStream out,String tag,byte[] data) throws IOException {
        byte[] type=tag.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        var crc=new CRC32(); crc.update(type); crc.update(data); out.writeInt(data.length); out.write(type); out.write(data); out.writeInt((int)crc.getValue());
    }
    private static Label notice(Upload upload) {
        var label=new Label("演示只读取本地文件，不联网。"); label.setWrapText(true);
        upload.setOnStatusChanged(entry->label.setText(entry.getPath().getFileName()+" · "+entry.getStatus().name())); return label;
    }
    private static VBox panel(Node... child) { return new VBox(9,child); }
}
