package io.github.aevorineon.atlantafxpuls.controls;

import javafx.beans.binding.Bindings;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** 正方形裁切选区，只读取已解码图像；不修改原图或写入文件。 */
public final class ImageCropPane extends VBox {
    private final StackPane viewport = new StackPane();
    private final ImageView preview = new ImageView();
    private final Slider zoom = slider(1,8,1,"裁切缩放"),
        horizontal = slider(0,1,.5,"水平位置"), vertical = slider(0,1,.5,"垂直位置");
    private final Label empty = new Label("暂无可裁切的图像");
    private Image source;
    private double grabX,grabY,originX,originY;
    private boolean changing;

    public ImageCropPane() {
        super(6);
        getStyleClass().add("ap-image-crop");
        getStylesheets().add(Border.stylesheet());
        viewport.getStyleClass().add("ap-image-viewport");
        zoom.setId("ap-crop-zoom"); horizontal.setId("ap-crop-horizontal"); vertical.setId("ap-crop-vertical");
        preview.setPreserveRatio(true);
        preview.fitWidthProperty().bind(Bindings.min(viewport.heightProperty(),viewport.widthProperty()));
        preview.fitHeightProperty().bind(preview.fitWidthProperty());
        viewport.setMinHeight(120);
        viewport.setPrefHeight(195);
        viewport.getChildren().addAll(preview,empty);
        getChildren().addAll(viewport,new Label("裁切缩放"),zoom,new Label("水平位置"),horizontal,new Label("垂直位置"),vertical);
        zoom.valueProperty().addListener(p->update());
        horizontal.valueProperty().addListener(p->update());
        vertical.valueProperty().addListener(p->update());
        viewport.setOnMousePressed(e->{
            if(source==null||e.getButton()!=MouseButton.PRIMARY)return;
            grabX=e.getSceneX();grabY=e.getSceneY();
            originX=horizontal.getValue();originY=vertical.getValue();
        });
        viewport.setOnMouseDragged(e->{
            if(source==null||!e.isPrimaryButtonDown())return;
            double side=selection().getWidth();
            double scale=side/Math.max(1,preview.getFitWidth());
            double w=source.getWidth()-side,h=source.getHeight()-side;
            if(w>0)horizontal.setValue(Math.clamp(originX-(e.getSceneX()-grabX)*scale/w,0,1));
            if(h>0)vertical.setValue(Math.clamp(originY-(e.getSceneY()-grabY)*scale/h,0,1));
        });
        update();
    }

    /** 传入已解码原图；传 null 清除，并重置裁切位置。 */
    public void setSource(Image image) {
        if(image!=null&&(image.isError()||image.getWidth()<1||image.getHeight()<1))
            throw new IllegalArgumentException("图像尚未载入或无法解码");
        changing=true;
        try {
            source=image;preview.setImage(image);zoom.setValue(1);horizontal.setValue(.5);vertical.setValue(.5);
        } finally { changing=false; }
        update();
    }

    /** 返回原图像素里的整数正方形选区，供调用者决定后续处理。 */
    public Rectangle2D selection() {
        if(source==null)throw new IllegalStateException("请先提供已解码的图像");
        int width=(int)source.getWidth(),height=(int)source.getHeight();
        int side=Math.max(1,(int)Math.floor(Math.min(width,height)/zoom.getValue()));
        return new Rectangle2D(Math.round((width-side)*horizontal.getValue()),Math.round((height-side)*vertical.getValue()),side,side);
    }

    private void update() {
        if(changing)return;
        boolean present=source!=null;
        empty.setVisible(!present); zoom.setDisable(!present);
        Rectangle2D box=present?selection():null;
        preview.setViewport(box);
        horizontal.setDisable(!present||box.getWidth()>=source.getWidth());
        vertical.setDisable(!present||box.getHeight()>=source.getHeight());
    }
    private static Slider slider(double min,double max,double value,String label) {
        var slider=new Slider(min,max,value);slider.setAccessibleText(label);return slider;
    }
}
