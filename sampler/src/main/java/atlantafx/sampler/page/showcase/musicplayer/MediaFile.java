/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.page.showcase.musicplayer;

import static atlantafx.sampler.page.showcase.musicplayer.MediaFile.Metadata.*;
import static atlantafx.sampler.page.showcase.musicplayer.Utils.copyImage;

import atlantafx.sampler.Resources;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javafx.scene.image.Image;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import org.jspecify.annotations.Nullable;

@SuppressWarnings("StringOperationCanBeSimplified")
record MediaFile(Path path) {

    private static final Map<String, Metadata> METADATA_CACHE = new HashMap<>();

    // JavaFX对媒体播放器的引用很弱,所以没有强的引用,玩家就可以是
    // 垃圾在准备之前就收集了,它永远不会进入召回.
    private static final Set<MediaPlayer> LOADING_PLAYERS = new HashSet<>();
    private static final Map<String, List<Consumer<Metadata>>> PENDING_CALLBACKS = new HashMap<>();

    // Sadly JavaFX Media API is not user-friendly. If you want to obtain any
    // 媒体文件元数据,您必须将其加载到媒体播放器实例中, 哪个
    // 成本很高,而且这种情形甚至不能重复使用。
    public void readMetadata(Consumer<Metadata> callback) {
        String key = path.toAbsolutePath().toString();

        Metadata cached = METADATA_CACHE.get(key);
        if (cached != null) {
            callback.accept(cached);
            return;
        }

        List<Consumer<Metadata>> pending = PENDING_CALLBACKS.get(key);
        if (pending != null) {
            pending.add(callback);
            return;
        }

        var media = new Media(path.toUri().toString());
        var mediaPlayer = new MediaPlayer(media);
        PENDING_CALLBACKS.put(key, new ArrayList<>(List.of(callback)));
        LOADING_PLAYERS.add(mediaPlayer);

        // 媒体信息是同步获得的,因此不一定
        // available immediately after instantiation of the class. All information
        // 如果案件与下列情况有关,应可提供:
        // MediaPlayer和该玩家已经向 Status.READY 状态过渡.
        mediaPlayer.setOnReady(() -> {
            Map<String, Object> metadata = media.getMetadata();
            var image = getTag(metadata, "image", Image.class, NO_IMAGE);
            // 复制所有确保媒体播放器被收集到的垃圾
            var result = new Metadata(
                new String(getTag(metadata, "title", String.class, NO_TITLE)),
                copyImage(image),
                new String(getTag(metadata, "artist", String.class, NO_ARTIST)),
                new String(getTag(metadata, "album", String.class, NO_ALBUM)),
                media.getDuration().toMillis()
            );
            METADATA_CACHE.put(key, result);

            LOADING_PLAYERS.remove(mediaPlayer);
            mediaPlayer.dispose();
            PENDING_CALLBACKS.remove(key).forEach(c -> c.accept(result));
        });

        mediaPlayer.setOnError(() -> {
            LOADING_PLAYERS.remove(mediaPlayer);
            mediaPlayer.dispose();
            PENDING_CALLBACKS.remove(key);
        });
    }

    public Media createMedia() {
        return new Media(path.toUri().toString());
    }

    private <T> T getTag(Map<String, Object> metadata, String key, Class<T> type, T defaultValue) {
        Object tag = metadata.get(key);
        return type.isInstance(tag) ? type.cast(tag) : defaultValue;
    }

    //*************************************************************************

    record Metadata(String title, @Nullable Image image, String artist, String album, double duration) {

        static final Image NO_IMAGE = new Image(
            Resources.getResourceAsStream("images/no-image.png"), 150, 150, true, false
        );

        static final Image NO_IMAGE_ALT = new Image(
            Resources.getResourceAsStream("images/papirus/mimetypes/audio-mp3.png"), 150, 150, true, false
        );

        static final String NO_TITLE = "Unknown title";
        static final String NO_ARTIST = "Unknown artist";
        static final String NO_ALBUM = "Unknown album";
    }
}
