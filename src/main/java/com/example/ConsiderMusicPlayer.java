package com.example;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.animation.FadeTransition;

import javax.sound.midi.*;
import java.io.File;
import java.util.*;

public class ConsiderMusicPlayer extends Application {

    // 修改为相对路径：用户把音乐文件夹放在 exe 同级目录下的 music 文件夹
    private static final String MUSIC_ROOT = "music/";
    private static final String DEFAULT_BG_PATH = "bg.jpg";
    
    private Map<String, String> categoryDisplayToFolder = new LinkedHashMap<>();
    private Map<String, List<Song>> categoryMap = new LinkedHashMap<>();
    
    private VBox menuButtonBox;
    private Button currentSelectedBtn;
    private StackPane centerPane;
    private Label nowPlayingLabel;
    private Button playPauseBtn, prevBtn, nextBtn, stopBtn;
    private Slider progressSlider;
    private Label currentTimeLabel, totalTimeLabel;
    private Timeline progressTimer;
    private PlayerController player;
    private ObservableList<Song> currentPlaylist;
    private int currentIndex = -1;
    private BorderPane root;
    private boolean isDragging = false;
    
    private static final Map<String, String> FRIENDLY_NAMES = new LinkedHashMap<>();
    static {
        FRIENDLY_NAMES.put("500500(两首)", "🎵 500500");
        FRIENDLY_NAMES.put("alice-ridder(三首)", "🎭 Alice Ridder");
        FRIENDLY_NAMES.put("Crystal Forest ～smile of adieu～（两首）", "🌲 Crystal Forest");
        FRIENDLY_NAMES.put("GENESIS(十六首)", "🌍 GENESIS");
        FRIENDLY_NAMES.put("goddess用曲(十一首)", "👑 Goddess");
        FRIENDLY_NAMES.put("ontheheaven(两首)", "☁️ On The Heaven");
        FRIENDLY_NAMES.put("この雪が解けるまで（三首）", "❄️ この雪が解けるまで");
        FRIENDLY_NAMES.put("ねこみみおばけっこ ～春を探そう?～(六首)", "🐱 ねこみみおばけっこ");
        FRIENDLY_NAMES.put("オルゴール(十一首)", "🎵 オルゴール");
        FRIENDLY_NAMES.put("ゲーム風(十首)", "🎮 ゲーム風");
        FRIENDLY_NAMES.put("ピアノ(十八首)", "🎹 ピアノ");
        FRIENDLY_NAMES.put("其它", "📁 其它");
        FRIENDLY_NAMES.put("弓束成重様オリジナルWeb小説(四首)", "📖 弓束成重");
        FRIENDLY_NAMES.put("数字序号(十首)", "🔢 数字序号");
        FRIENDLY_NAMES.put("楽曲(八首)", "🎼 楽曲");
        FRIENDLY_NAMES.put("龍舌蘭 第一章～霈霖～", "🐉 龍舌蘭");
    }

    @Override
    public void start(Stage primaryStage) {
        player = new PlayerController();
        loadMusic();
        
        root = new BorderPane();
        root.setTop(createTopBar());
        root.setLeft(createLeftMenu());
        root.setCenter(createCenterArea());
        root.setBottom(createBottomBar());
        
        setDefaultBackground();
        
        Scene scene = new Scene(root, 1300, 750);
        primaryStage.setTitle("Consider Music Player");
        primaryStage.setScene(scene);
        primaryStage.show();
        
        startProgressTimer();
        showHomePage();
    }
    
    private void setDefaultBackground() {
        File bgFile = new File(DEFAULT_BG_PATH);
        if (bgFile.exists()) {
            try {
                String imagePath = bgFile.toURI().toString();
                root.setStyle("-fx-background-image: url('" + imagePath + "'); -fx-background-size: cover; -fx-background-position: center;");
                System.out.println("加载默认背景: " + DEFAULT_BG_PATH);
            } catch (Exception e) {
                root.setStyle("-fx-background-color: linear-gradient(to bottom, #0f0f1a, #1a1a2e);");
            }
        } else {
            root.setStyle("-fx-background-color: linear-gradient(to bottom, #0f0f1a, #1a1a2e);");
        }
    }
    
    private void loadMusic() {
        File rootDir = new File(MUSIC_ROOT);
        if (!rootDir.exists() || !rootDir.isDirectory()) {
            showError("音乐目录不存在: " + MUSIC_ROOT + "\n请将音乐文件夹放在程序同级目录下的 music 文件夹中");
            return;
        }
        
        File[] folders = rootDir.listFiles(File::isDirectory);
        if (folders != null) {
            for (File folder : folders) {
                String folderName = folder.getName();
                String displayName = FRIENDLY_NAMES.getOrDefault(folderName, "📁 " + folderName);
                categoryDisplayToFolder.put(displayName, folderName);
                
                List<Song> songs = new ArrayList<>();
                scanFolder(folder, songs);
                if (!songs.isEmpty()) {
                    categoryMap.put(folderName, songs);
                    System.out.println("✓ " + displayName + " (" + songs.size() + "首)");
                }
            }
        }
        System.out.println("共加载 " + categoryMap.size() + " 个分类");
    }
    
    private void scanFolder(File folder, List<Song> songs) {
        File[] files = folder.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) {
                    scanFolder(f, songs);
                } else {
                    String name = f.getName();
                    int dot = name.lastIndexOf('.');
                    if (dot > 0) {
                        String ext = name.substring(dot + 1).toLowerCase();
                        String type = getTypeFromExtension(ext);
                        if (type != null) {
                            songs.add(new Song(name.substring(0, dot), f.getAbsolutePath(), type));
                        }
                    }
                }
            }
        }
    }
    
    private String getTypeFromExtension(String ext) {
        switch (ext) {
            case "mid": case "midi": return "MIDI";
            case "wav": return "WAV";
            case "mp3": return "MP3";
            case "ogg": return "OGG";
            default: return null;
        }
    }
    
    private HBox createTopBar() {
        HBox top = new HBox();
        top.setStyle("-fx-background-color: rgba(0, 0, 0, 0.8); -fx-padding: 12 20;");
        top.setAlignment(Pos.CENTER_LEFT);
        
        Label title = new Label("🎵 Consider Music Player");
        title.setFont(Font.font("Microsoft YaHei", 18));
        title.setTextFill(Color.WHITE);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        Button bgBtn = new Button("🖼️ 换背景");
        bgBtn.setStyle("-fx-background-color: #0078d4; -fx-text-fill: white; -fx-font-size: 12; -fx-padding: 5 15; -fx-cursor: hand; -fx-background-radius: 5;");
        bgBtn.setOnAction(e -> chooseBackground());
        
        Button refreshBtn = new Button("🔄 刷新");
        refreshBtn.setStyle("-fx-background-color: #0078d4; -fx-text-fill: white; -fx-font-size: 12; -fx-padding: 5 15; -fx-cursor: hand; -fx-background-radius: 5;");
        refreshBtn.setOnAction(e -> refreshMusic());
        
        top.getChildren().addAll(title, spacer, bgBtn, refreshBtn);
        return top;
    }
    
    private void chooseBackground() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("选择背景图片");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("图片文件", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );
        File file = fileChooser.showOpenDialog(null);
        if (file != null) {
            try {
                String imagePath = file.toURI().toString();
                root.setStyle("-fx-background-image: url('" + imagePath + "'); -fx-background-size: cover; -fx-background-position: center;");
            } catch (Exception e) {
                root.setStyle("-fx-background-color: linear-gradient(to bottom, #0f0f1a, #1a1a2e);");
            }
        }
    }
    
    private VBox createLeftMenu() {
        VBox leftBox = new VBox();
        leftBox.setStyle("-fx-background-color: rgba(0, 0, 0, 0.7); -fx-padding: 15 10; -fx-background-radius: 10;");
        leftBox.setPrefWidth(260);
        leftBox.setEffect(new DropShadow(5, Color.BLACK));
        
        Label menuTitle = new Label("🎵 音乐库");
        menuTitle.setFont(Font.font("Microsoft YaHei", 16));
        menuTitle.setTextFill(Color.WHITE);
        menuTitle.setPadding(new Insets(0, 0, 10, 15));
        leftBox.getChildren().add(menuTitle);
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        
        menuButtonBox = new VBox();
        menuButtonBox.setStyle("-fx-background-color: transparent;");
        menuButtonBox.setSpacing(5);
        
        scrollPane.setContent(menuButtonBox);
        leftBox.getChildren().add(scrollPane);
        
        return leftBox;
    }
    
    private void addMenuButton(String text, String target) {
        Button btn = new Button(text);
        btn.setFont(Font.font("Microsoft YaHei", 13));
        btn.setTextFill(Color.WHITE);
        btn.setStyle("-fx-background-color: transparent; -fx-alignment: center-left; -fx-padding: 10 15; -fx-cursor: hand;");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setPrefHeight(40);
        
        btn.setOnMouseEntered(e -> {
            if (btn != currentSelectedBtn) {
                btn.setStyle("-fx-background-color: rgba(0, 120, 212, 0.5); -fx-alignment: center-left; -fx-padding: 10 15; -fx-cursor: hand; -fx-background-radius: 5;");
            }
        });
        btn.setOnMouseExited(e -> {
            if (btn != currentSelectedBtn) {
                btn.setStyle("-fx-background-color: transparent; -fx-alignment: center-left; -fx-padding: 10 15; -fx-cursor: hand;");
            }
        });
        
        btn.setOnAction(e -> {
            if (currentSelectedBtn != null) {
                currentSelectedBtn.setStyle("-fx-background-color: transparent; -fx-alignment: center-left; -fx-padding: 10 15; -fx-cursor: hand;");
            }
            btn.setStyle("-fx-background-color: #0078d4; -fx-alignment: center-left; -fx-padding: 10 15; -fx-cursor: hand; -fx-background-radius: 5;");
            currentSelectedBtn = btn;
            
            if (target.equals("home")) {
                showHomePage();
            } else {
                showCategoryPage(target);
            }
        });
        
        menuButtonBox.getChildren().add(btn);
    }
    
    private void updateMenuButtons() {
        menuButtonBox.getChildren().clear();
        
        addMenuButton("🏠 主页", "home");
        
        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: rgba(255,255,255,0.2);");
        sep.setPadding(new Insets(10, 0, 10, 0));
        menuButtonBox.getChildren().add(sep);
        
        for (String displayName : categoryDisplayToFolder.keySet()) {
            String folderName = categoryDisplayToFolder.get(displayName);
            addMenuButton(displayName, folderName);
        }
    }
    
    private StackPane createCenterArea() {
        centerPane = new StackPane();
        centerPane.setStyle("-fx-background-color: rgba(0, 0, 0, 0.3); -fx-background-radius: 10;");
        return centerPane;
    }
    
    private VBox createBottomBar() {
        VBox bar = new VBox(8);
        bar.setStyle("-fx-background-color: rgba(0, 0, 0, 0.85); -fx-padding: 10 20; -fx-background-radius: 10 10 0 0;");
        
        nowPlayingLabel = new Label("🎵 未播放");
        nowPlayingLabel.setFont(Font.font("Segoe UI Emoji", 12));
        nowPlayingLabel.setTextFill(Color.web("#dddddd"));
        
        HBox timeRow = new HBox(10);
        timeRow.setAlignment(Pos.CENTER);
        
        currentTimeLabel = new Label("00:00");
        currentTimeLabel.setFont(Font.font("Monospaced", 11));
        currentTimeLabel.setTextFill(Color.web("#aaaaaa"));
        
        progressSlider = new Slider(0, 100, 0);
        progressSlider.setPrefWidth(400);
        progressSlider.setStyle("-fx-control-inner-background: #3a3a4a;");
        
        totalTimeLabel = new Label("00:00");
        totalTimeLabel.setFont(Font.font("Monospaced", 11));
        totalTimeLabel.setTextFill(Color.web("#aaaaaa"));
        
        progressSlider.setOnMousePressed(e -> isDragging = true);
        progressSlider.setOnMouseReleased(e -> {
            isDragging = false;
            if (player.isPlaying() && player.getCurrentLength() > 0) {
                double newPos = progressSlider.getValue() / 100.0 * player.getCurrentLength();
                player.seek(newPos);
            }
        });
        
        timeRow.getChildren().addAll(currentTimeLabel, progressSlider, totalTimeLabel);
        
        HBox controls = new HBox(20);
        controls.setAlignment(Pos.CENTER);
        
        prevBtn = createFixedControlButton("⏮");
        playPauseBtn = createFixedControlButton("⏸");
        nextBtn = createFixedControlButton("⏭");
        stopBtn = createFixedControlButton("⏹");
        controls.getChildren().addAll(prevBtn, playPauseBtn, nextBtn, stopBtn);
        
        bar.getChildren().addAll(nowPlayingLabel, timeRow, controls);
        
        prevBtn.setOnAction(e -> playPrev());
        nextBtn.setOnAction(e -> playNext());
        stopBtn.setOnAction(e -> player.stop());
        playPauseBtn.setOnAction(e -> {
            if (player.isPlaying()) player.pause();
            else player.resume();
            updatePlayPauseButton();
        });
        
        return bar;
    }
    
    private Button createFixedControlButton(String text) {
        Button btn = new Button(text);
        btn.setFont(Font.font("Monospaced", 18));
        btn.setStyle("-fx-background-color: #3a3a4a; -fx-text-fill: white; -fx-cursor: hand; -fx-background-radius: 8;");
        btn.setMinWidth(60);
        btn.setPrefWidth(60);
        btn.setMaxWidth(60);
        btn.setMinHeight(40);
        btn.setPrefHeight(40);
        btn.setMaxHeight(40);
        return btn;
    }
    
    private void updatePlayPauseButton() {
        playPauseBtn.setText(player.isPlaying() ? "⏸" : "▶");
    }
    
    private String formatTime(double millis) {
        if (millis <= 0) return "00:00";
        int totalSeconds = (int) (millis / 1000);
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }
    
    private void showHomePage() {
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        scrollPane.setFitToWidth(true);
        
        VBox home = new VBox(20);
        home.setAlignment(Pos.TOP_CENTER);
        home.setPadding(new Insets(40));
        home.setStyle("-fx-background-color: transparent;");
        
        Label title = new Label("🎼 Consider");
        title.setFont(Font.font("Segoe UI Emoji", 48));
        title.setTextFill(Color.WHITE);
        title.setEffect(new DropShadow(3, Color.BLACK));
        
        VBox introCard = createGlassCard();
        Label introTitle = new Label("🎨 关于 Consider");
        introTitle.setFont(Font.font("Microsoft YaHei", 18));
        introTitle.setTextFill(Color.WHITE);
        Label introText = new Label(
            "Consider是一位才华横溢的音乐创作者，以其独特的旋律和深情的编曲闻名。\n\n" +
            "她的作品融合了古典与现代元素，融合了日式幻想与电子音效，\n" +
            "带给听众宁静与思考的空间。本软件收录了他的精选作品。"
        );
        introText.setFont(Font.font("Microsoft YaHei", 13));
        introText.setTextFill(Color.web("#e0e0e0"));
        introText.setWrapText(true);
        introCard.getChildren().addAll(introTitle, introText);
        
        VBox groupCard = createGlassCard();
        Label groupTitle = new Label("🔍 寻找 Consider 小组成员");
        groupTitle.setFont(Font.font("Microsoft YaHei", 18));
        groupTitle.setTextFill(Color.WHITE);
        Label groupText = new Label(
            "如果你也被Consider的音乐所打动，欢迎加入我们的寻找小组！\n\n" +
            "🎯 小组目标：发掘更多Consider的作品，整理他的音乐档案\n" +
            "📧 联系方式：Hikaruyoru@outlook.jp\n" +
            "💬 Discord：https://discord.gg/consider-fans"
        );
        groupText.setFont(Font.font("Microsoft YaHei", 13));
        groupText.setTextFill(Color.web("#e0e0e0"));
        groupText.setWrapText(true);
        groupCard.getChildren().addAll(groupTitle, groupText);
        
        VBox copyrightCard = createGlassCard();
        Label copyrightTitle = new Label("📄 版权声明");
        copyrightTitle.setFont(Font.font("Microsoft YaHei", 18));
        copyrightTitle.setTextFill(Color.WHITE);
        Label copyrightText = new Label(
            "本软件收录的音乐作品版权归Consider本人及其授权方所有。\n\n" +
            "本软件为开源学习项目，不用于商业用途。\n" +
            "如需商用，请联系版权所有者获取授权。\n\n" +
            "📚 参考资料：torio.mydns.jp"
        );
        copyrightText.setFont(Font.font("Microsoft YaHei", 13));
        copyrightText.setTextFill(Color.web("#e0e0e0"));
        copyrightText.setWrapText(true);
        copyrightCard.getChildren().addAll(copyrightTitle, copyrightText);
        
        VBox statsCard = createGlassCard();
        Label statsTitle = new Label("📊 音乐库统计");
        statsTitle.setFont(Font.font("Microsoft YaHei", 18));
        statsTitle.setTextFill(Color.WHITE);
        int totalSongs = categoryMap.values().stream().mapToInt(List::size).sum();
        Label statsText = new Label(
            "📁 分类数量：" + categoryMap.size() + "\n" +
            "🎵 总曲目数：" + totalSongs + "\n" +
            "✅ 支持格式：MIDI, WAV, MP3, OGG"
        );
        statsText.setFont(Font.font("Microsoft YaHei", 13));
        statsText.setTextFill(Color.web("#e0e0e0"));
        statsCard.getChildren().addAll(statsTitle, statsText);
        
        home.getChildren().addAll(title, introCard, groupCard, copyrightCard, statsCard);
        scrollPane.setContent(home);
        centerPane.getChildren().setAll(scrollPane);
        
        updateMenuButtons();
    }
    
    private VBox createGlassCard() {
        VBox card = new VBox(10);
        card.setStyle("-fx-background-color: rgba(0, 0, 0, 0.55); -fx-border-color: rgba(255, 255, 255, 0.15); -fx-border-radius: 15; -fx-background-radius: 15; -fx-padding: 20 25;");
        card.setEffect(new DropShadow(8, Color.BLACK));
        card.setMaxWidth(700);
        card.setAlignment(Pos.CENTER_LEFT);
        return card;
    }
    
    private void showCategoryPage(String folderName) {
        List<Song> songs = categoryMap.get(folderName);
        if (songs == null || songs.isEmpty()) return;
        
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        scrollPane.setFitToWidth(true);
        
        VBox container = new VBox(15);
        container.setPadding(new Insets(20));
        container.setStyle("-fx-background-color: transparent;");
        
        String displayName = getDisplayNameByFolderName(folderName);
        Label title = new Label(displayName + "  (" + songs.size() + "首)");
        title.setFont(Font.font("Segoe UI Emoji", 28));
        title.setTextFill(Color.WHITE);
        title.setEffect(new DropShadow(3, Color.BLACK));
        
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(20);
        grid.setPadding(new Insets(15));
        grid.setAlignment(Pos.CENTER);
        
        int col = 0, row = 0;
        for (Song s : songs) {
            VBox tile = createMusicTile(s, displayName);
            grid.add(tile, col, row);
            col++;
            if (col >= 4) {
                col = 0;
                row++;
            }
        }
        
        container.getChildren().addAll(title, grid);
        scrollPane.setContent(container);
        
        FadeTransition ft = new FadeTransition(Duration.millis(300), scrollPane);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();
        
        centerPane.getChildren().setAll(scrollPane);
    }
    
    private String getDisplayNameByFolderName(String folderName) {
        for (Map.Entry<String, String> entry : categoryDisplayToFolder.entrySet()) {
            if (entry.getValue().equals(folderName)) {
                return entry.getKey();
            }
        }
        return folderName;
    }
    
    private VBox createMusicTile(Song song, String categoryName) {
        VBox tile = new VBox(8);
        tile.setAlignment(Pos.CENTER);
        tile.setPrefSize(210, 150);
        tile.setStyle("-fx-background-color: rgba(30, 30, 40, 0.85); -fx-border-color: rgba(100, 100, 120, 0.5); -fx-border-radius: 12; -fx-background-radius: 12; -fx-cursor: hand;");
        tile.setPadding(new Insets(15));
        tile.setEffect(new DropShadow(5, Color.BLACK));
        
        String ext = getExtension(song.path);
        Label icon = new Label(getFileIcon(ext));
        icon.setFont(Font.font("Segoe UI Emoji", 38));
        
        String displayName = song.title.length() > 22 ? song.title.substring(0, 19) + "..." : song.title;
        Label name = new Label(displayName);
        name.setFont(Font.font("Microsoft YaHei", 13));
        name.setTextFill(Color.WHITE);
        name.setWrapText(true);
        name.setMaxWidth(170);
        name.setAlignment(Pos.CENTER);
        
        Label format = new Label(ext.toUpperCase());
        format.setFont(Font.font("Microsoft YaHei", 10));
        format.setTextFill(Color.web("#aaaaaa"));
        
        Button playBtn = new Button("▶ 播放");
        playBtn.setStyle("-fx-background-color: #0078d4; -fx-text-fill: white; -fx-font-size: 11; -fx-padding: 5 15; -fx-cursor: hand; -fx-background-radius: 6;");
        playBtn.setOnAction(e -> {
            currentPlaylist = FXCollections.observableArrayList(categoryMap.get(getFolderNameByDisplayName(categoryName)));
            currentIndex = currentPlaylist.indexOf(song);
            if (currentIndex == -1) currentIndex = 0;
            player.play(song);
            updatePlayPauseButton();
            nowPlayingLabel.setText("🎵 正在播放: " + categoryName + " - " + song.title);
        });
        
        tile.getChildren().addAll(icon, name, format, playBtn);
        
        tile.setOnMouseEntered(me -> {
            tile.setStyle("-fx-background-color: rgba(50, 50, 70, 0.95); -fx-border-color: #0078d4; -fx-border-width: 2; -fx-border-radius: 12; -fx-background-radius: 12;");
            tile.setEffect(new DropShadow(12, Color.BLACK));
        });
        tile.setOnMouseExited(me -> {
            tile.setStyle("-fx-background-color: rgba(30, 30, 40, 0.85); -fx-border-color: rgba(100, 100, 120, 0.5); -fx-border-radius: 12; -fx-background-radius: 12;");
            tile.setEffect(new DropShadow(5, Color.BLACK));
        });
        
        return tile;
    }
    
    private String getFolderNameByDisplayName(String displayName) {
        return categoryDisplayToFolder.get(displayName);
    }
    
    private String getExtension(String path) {
        int dot = path.lastIndexOf('.');
        return dot > 0 ? path.substring(dot + 1).toLowerCase() : "";
    }
    
    private String getFileIcon(String ext) {
        switch (ext) {
            case "mid": return "🎹";
            case "wav": return "🎶";
            case "mp3": return "🎵";
            case "ogg": return "🎧";
            default: return "🎼";
        }
    }
    
    private void playNext() {
        if (currentPlaylist == null || currentPlaylist.isEmpty()) return;
        currentIndex = (currentIndex + 1) % currentPlaylist.size();
        Song next = currentPlaylist.get(currentIndex);
        player.play(next);
        updatePlayPauseButton();
        nowPlayingLabel.setText("🎵 正在播放: " + next.title);
    }
    
    private void playPrev() {
        if (currentPlaylist == null || currentPlaylist.isEmpty()) return;
        currentIndex = (currentIndex - 1 + currentPlaylist.size()) % currentPlaylist.size();
        Song prev = currentPlaylist.get(currentIndex);
        player.play(prev);
        updatePlayPauseButton();
        nowPlayingLabel.setText("🎵 正在播放: " + prev.title);
    }
    
    private void refreshMusic() {
        categoryMap.clear();
        categoryDisplayToFolder.clear();
        loadMusic();
        updateMenuButtons();
        showHomePage();
    }
    
    private void startProgressTimer() {
        progressTimer = new Timeline(new KeyFrame(Duration.millis(500), e -> {
            if (!isDragging && player.isPlaying() && player.getCurrentLength() > 0) {
                double pos = player.getCurrentPosition() / player.getCurrentLength() * 100.0;
                progressSlider.setValue(pos);
                currentTimeLabel.setText(formatTime(player.getCurrentPosition()));
                totalTimeLabel.setText(formatTime(player.getCurrentLength()));
            }
        }));
        progressTimer.setCycleCount(Timeline.INDEFINITE);
        progressTimer.play();
    }
    
    private void showError(String msg) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setContentText(msg);
            alert.showAndWait();
        });
    }
    
    class Song {
        String title, path, type;
        Song(String title, String path, String type) {
            this.title = title; this.path = path; this.type = type;
        }
    }
    
    class PlayerController {
        private Sequencer sequencer;
        private MediaPlayer mediaPlayer;
        private boolean isMidi;
        private boolean isPaused;
        private long pauseTick;
        private double pauseTime;
        private boolean playing;
        private double currentLength;
        private double currentPosition;
        
        PlayerController() {
            try {
                sequencer = MidiSystem.getSequencer();
                sequencer.open();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        void play(Song song) {
            stop();
            try {
                File f = new File(song.path);
                if (!f.exists()) {
                    showError("文件不存在: " + song.path);
                    return;
                }
                if (song.type.equals("MIDI")) {
                    isMidi = true;
                    sequencer.setSequence(MidiSystem.getSequence(f));
                    sequencer.start();
                    currentLength = sequencer.getMicrosecondLength() / 1000.0;
                    playing = true;
                    currentPosition = 0;
                } else {
                    isMidi = false;
                    Media media = new Media(f.toURI().toString());
                    mediaPlayer = new MediaPlayer(media);
                    mediaPlayer.currentTimeProperty().addListener((obs, old, now) -> {
                        if (playing && !isDragging) currentPosition = now.toMillis();
                    });
                    mediaPlayer.setOnReady(() -> {
                        currentLength = media.getDuration().toMillis();
                        Platform.runLater(() -> totalTimeLabel.setText(formatTime(currentLength)));
                    });
                    mediaPlayer.play();
                    playing = true;
                    currentPosition = 0;
                    mediaPlayer.setOnEndOfMedia(() -> playNext());
                }
                isPaused = false;
            } catch (Exception e) {
                showError("播放失败: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        void pause() {
            if (playing && !isPaused) {
                if (isMidi && sequencer != null && sequencer.isRunning()) {
                    pauseTick = sequencer.getTickPosition();
                    sequencer.stop();
                } else if (mediaPlayer != null) {
                    pauseTime = mediaPlayer.getCurrentTime().toMillis();
                    mediaPlayer.pause();
                }
                isPaused = true;
                playing = false;
            }
        }
        
        void resume() {
            if (isPaused) {
                if (isMidi && sequencer != null) {
                    sequencer.setTickPosition(pauseTick);
                    sequencer.start();
                } else if (mediaPlayer != null) {
                    mediaPlayer.seek(Duration.millis(pauseTime));
                    mediaPlayer.play();
                }
                isPaused = false;
                playing = true;
            }
        }
        
        void stop() {
            if (sequencer != null && sequencer.isRunning()) {
                sequencer.stop();
                sequencer.setTickPosition(0);
            }
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.dispose();
                mediaPlayer = null;
            }
            playing = false;
            isPaused = false;
            currentPosition = 0;
            Platform.runLater(() -> {
                progressSlider.setValue(0);
                currentTimeLabel.setText("00:00");
                totalTimeLabel.setText("00:00");
            });
        }
        
        void seek(double positionMillis) {
            if (!playing) return;
            if (isMidi && sequencer != null) {
                long totalTicks = sequencer.getSequence().getTickLength();
                long newTick = (long) (totalTicks * Math.min(1.0, positionMillis / currentLength));
                sequencer.setTickPosition(newTick);
                currentPosition = positionMillis;
            } else if (mediaPlayer != null) {
                mediaPlayer.seek(Duration.millis(Math.min(positionMillis, currentLength)));
                currentPosition = positionMillis;
            }
            Platform.runLater(() -> {
                progressSlider.setValue(positionMillis / currentLength * 100.0);
                currentTimeLabel.setText(formatTime(positionMillis));
            });
        }
        
        boolean isPlaying() { return playing; }
        double getCurrentPosition() { return currentPosition; }
        double getCurrentLength() { return currentLength; }
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}