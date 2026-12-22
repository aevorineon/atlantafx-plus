/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import javafx.scene.layout.Pane;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StyleMapTest {

    Pane node;
    StyleMap styleMap;

    @BeforeEach
    void setup() {
        node = new Pane();
        styleMap = StyleMap.on(node);
    }

    @Test
    @DisplayName("on() should create a new map and cache it in node properties")
    void testOnCreatesAndCachesInstance() {
        StyleMap secondCallMap = StyleMap.on(node);

        assertThat(styleMap).isNotNull();
        assertThat(secondCallMap).isSameAs(styleMap);
    }

    @Test
    @DisplayName("get() should return value by key or null if key is absent")
    void testGet() {
        styleMap.set("-fx-pref-width", "100px");

        assertThat(styleMap.get("-fx-pref-width")).isEqualTo("100px");
        assertThat(styleMap.get("-fx-pref-height")).isNull();
    }

    @Test
    @DisplayName("set() should update attributes")
    void testSet() {
        styleMap.set("-fx-background-color", "blue");
        assertThat(styleMap.get("-fx-background-color")).isEqualTo("blue");

        // 更新现有财产
        styleMap.set("-fx-background-color", "red");
        assertThat(styleMap.get("-fx-background-color")).isEqualTo("red");

        // 通过 null应去掉密钥
        styleMap.set("-fx-background-color", null);
        assertThat(styleMap.get("-fx-background-color")).isNull();
        assertThat(styleMap.attributes()).doesNotContainKey("-fx-background-color");
    }

    @Test
    @DisplayName("remove() should remove attribute")
    void testRemove() {
        styleMap.set("-fx-padding", "10px");
        assertThat(styleMap.get("-fx-padding")).isEqualTo("10px");

        // 删除已存在的密钥
        styleMap.remove("-fx-padding");
        assertThat(styleMap.get("-fx-padding")).isNull();

        // 删除不存在的密钥 不应丢出或改变状态
        styleMap.remove("-fx-padding");
        assertThat(styleMap.get("-fx-padding")).isNull();
    }

    @Test
    @DisplayName("clear() should remove all attributes")
    void testClear() {
        styleMap
            .set("-fx-font-size", "14px")
            .set("-fx-text-fill", "black");

        assertThat(styleMap.attributes()).hasSize(2);

        styleMap.clear();

        assertThat(styleMap.attributes()).isEmpty();
        assertThat(styleMap.toString()).isEmpty();

        // 在空地图上重复调用
        styleMap.clear();
        assertThat(styleMap.attributes()).isEmpty();
    }

    @Test
    @DisplayName("attributes() returns an unmodifiable snapshot")
    void testAttributes() {
        styleMap.set("-fx-border-width", "1px");

        Map<String, String> copy = styleMap.attributes();
        assertThat(copy).containsEntry("-fx-border-width", "1px");

        // 验证不可更改性
        assertThatThrownBy(() -> copy.put("-fx-border-width", "2px"))
            .isInstanceOf(UnsupportedOperationException.class);

        styleMap.set("-fx-border-width", "5px");
        assertThat(copy.get("-fx-border-width")).isEqualTo("1px");
        assertThat(styleMap.get("-fx-border-width")).isEqualTo("5px");
    }

    @Test
    @DisplayName("toString() should return correct CSS")
    void testToString() {
        assertThat(styleMap.toString()).isEmpty();

        styleMap
            .set("-fx-border-color", "white")
            .set("-fx-border-width", "0");

        assertThat(styleMap.toString()).isEqualTo("-fx-border-color:white;-fx-border-width:0;");
    }

    @Test
    @DisplayName("apply() should update node style only when unbound")
    void testApply() {
        styleMap.set("-fx-rotate", "45");

        // 未绑定状态, 应用( ) 工程
        styleMap.apply();
        assertThat(node.getStyle()).isEqualTo("-fx-rotate:45;");

        styleMap.bind();
        styleMap.set("-fx-rotate", "90");

        // 绑定状态, 应用( ) 被忽略
        styleMap.apply();
        assertThat(node.getStyle()).isEqualTo("-fx-rotate:90;");
    }

    @Test
    @DisplayName("bind() should automatically update node style")
    void testBind() {
        assertThat(styleMap.isBound()).isFalse();

        styleMap.bind();
        assertThat(styleMap.isBound()).isTrue();

        styleMap.set("-fx-opacity", "0.5");
        assertThat(node.getStyle()).isEqualTo("-fx-opacity:0.5;");

        // 重复绑定( ) 呼叫( 概率检查)
        styleMap.bind();
        assertThat(styleMap.isBound()).isTrue();
    }

    @Test
    @DisplayName("unbind() should disconnect style map from styleProperty")
    void testUnbind() {
        styleMap
            .bind()
            .set("-fx-min-width", "100px");

        assertThat(node.getStyle()).isEqualTo("-fx-min-width:100px;");
        assertThat(styleMap.isBound()).isTrue();

        styleMap.unbind();

        assertThat(styleMap.isBound()).isFalse();
        assertThat(node.styleProperty().isBound()).isFalse();

        // 取消连接后自动更新停止
        styleMap.set("-fx-min-width", "200px");
        assertThat(node.getStyle()).isEqualTo("-fx-min-width:100px;"); // 节点上的样式保持不变

        // 应用程序( )再次工作
        styleMap.apply();
        assertThat(node.getStyle()).isEqualTo("-fx-min-width:200px;");

        // 重复的未连接() 呼叫是安全的
        styleMap.unbind();
        assertThat(styleMap.isBound()).isFalse();
    }

    @Test
    @DisplayName("notifyMapChanged() should trigger binding recalculation")
    void testFireChanged() {
        styleMap.bind().set("-fx-pref-height", "50px");
        styleMap.fireChanged();

        // ensure binding responds and applies updated toString()
        assertThat(node.getStyle()).isEqualTo(styleMap.toString());
    }

    @Test
    @DisplayName("set() should atomically set all attributes and trigger fireChanged once")
    void testSetMap() {
        styleMap.bind();

        Map<String, String> styles = Map.of(
            "-fx-pref-width", "100px",
            "-fx-pref-height", "200px"
        );

        styleMap.set(styles);

        assertThat(styleMap.get("-fx-pref-width")).isEqualTo("100px");
        assertThat(styleMap.get("-fx-pref-height")).isEqualTo("200px");
        assertThat(node.getStyle()).contains("-fx-pref-width:100px;", "-fx-pref-height:200px;");

        // 通过空映射不应触发更改或失败
        styleMap.set(Map.of());
        assertThat(styleMap.attributes()).hasSize(2);
    }

    @Test
    @DisplayName("remove() should atomically remove multiple attributes")
    void testRemoveMultiple() {
        styleMap.bind()
            .set("-fx-pref-width", "100px")
            .set("-fx-pref-height", "200px")
            .set("-fx-padding", "10px");

        styleMap.remove("-fx-pref-width", "-fx-pref-height");

        assertThat(styleMap.get("-fx-pref-width")).isNull();
        assertThat(styleMap.get("-fx-pref-height")).isNull();
        assertThat(styleMap.get("-fx-padding")).isEqualTo("10px");
        assertThat(node.getStyle()).isEqualTo("-fx-padding:10px;");

        styleMap.remove(List.of("-fx-padding"));
        assertThat(styleMap.attributes()).isEmpty();
        assertThat(node.getStyle()).isEmpty();
    }
}