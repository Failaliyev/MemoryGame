package MemoryGame;

import javafx.animation.*;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.*;

/**
 * Memory — Modern JavaFX
 * Şərhlər: Azərbaycanca
 * UI mətni: Almanca (Zeit, Züge, Paare, Punkte; Menü: Neues Spiel, Neu starten və s.)
 * Xüsusiyyətlər: Flip animasiya, glass header, dark/light tema, responsive kart ölçüləri, konfetti qalibiyyətdə, +100 Punkte hər doğru cüt üçün.
 */
public class MemoryGame extends Application {

    /* ===== Tema (light/dark) ===== */
    enum Theme {
        LIGHT("#f5f7fb", "#ffffff", "#7B61FF", "#565bff", "#16181f", "#00C896"),
        DARK ("#0f111a", "#141824", "#7B61FF", "#4b50ff", "#e8ecf1", "#00e0a4");
        final String bg, card, primary, primary2, text, success;
        Theme(String bg, String card, String primary, String primary2, String text, String success) {
            this.bg=bg; this.card=card; this.primary=primary; this.primary2=primary2; this.text=text; this.success=success;
        }
    }
    private Theme currentTheme = Theme.LIGHT;

    private BorderPane root;
    private HeaderBar header;
    private GameBoard board;

    private Difficulty currentDifficulty = Difficulty.MEDIUM;

    public static void main(String[] args) { launch(args); }

   
    public void start(Stage stage) {
        root = new BorderPane();

        header = new HeaderBar(
                this::restartBoard,
                this::toggleTheme,
                this::promptNewGame,
                () -> switchBoard(Difficulty.EASY),
                () -> switchBoard(Difficulty.MEDIUM),
                () -> switchBoard(Difficulty.HARD)
        );

        switchBoard(currentDifficulty);

        Scene scene = new Scene(root, 920, 820, Color.web(currentTheme.bg));
        applyTheme(scene);

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.R) restartBoard();
            if (e.getCode() == KeyCode.N) promptNewGame();
            if (e.getCode() == KeyCode.T) toggleTheme();
        });

        stage.setTitle("Memory — Modern");
        stage.setScene(scene);
        stage.show();
    }

    private void applyTheme(Scene scene) {
        String css = """
            .glass-bar {
                -fx-background-color: rgba(255,255,255,0.08);
                -fx-background-radius: 24;
                -fx-padding: 12 16 12 16;
                -fx-border-color: rgba(0,0,0,0.12);
                -fx-border-radius: 24;
                -fx-border-width: 1;
            }
            .title {
                -fx-font-size: 20px;
                -fx-font-weight: bold;
                -fx-text-fill: %TEXT%;
            }
            .stat {
                -fx-font-size: 14px;
                -fx-text-fill: %TEXT%;
            }
            .btn {
                -fx-background-color: linear-gradient(to bottom right, %PRIM%, %PRIM2%);
                -fx-text-fill: white;
                -fx-font-weight: bold;
                -fx-background-radius: 14;
                -fx-padding: 8 14 8 14;
            }
            .btn:pressed { -fx-scale-x: 0.98; -fx-scale-y: 0.98; }
            .seg { -fx-background-color: rgba(255,255,255,0.08); -fx-background-radius: 12; -fx-padding: 6 10 6 10; }
        """.replace("%PRIM%", currentTheme.primary)
           .replace("%PRIM2%", currentTheme.primary2)
           .replace("%TEXT%", currentTheme.text);

        scene.getRoot().setStyle("-fx-background-color: " + currentTheme.bg + ";");
        scene.getStylesheets().clear();
        scene.getStylesheets().add("data:text/css," + encode(css));
    }

    private String encode(String s) {
        return s.replace("\n","%0A").replace(" ","%20").replace("#","%23")
                .replace("{","%7B").replace("}","%7D").replace(";","%3B")
                .replace(":","%3A").replace(",","%2C").replace("/","%2F");
    }

    private void toggleTheme() {
        currentTheme = (currentTheme == Theme.LIGHT) ? Theme.DARK : Theme.LIGHT;
        applyTheme(root.getScene());
        header.refreshTheme(currentTheme);
        if (board != null) board.refreshTheme(currentTheme);
    }

    private void promptNewGame() {
        Alert a = themedAlert(Alert.AlertType.CONFIRMATION, "Neues Spiel", "Schwierigkeit wählen");
        ButtonType bEasy = new ButtonType("Leicht (4×4)");
        ButtonType bMed  = new ButtonType("Mittel (5×4)");
        ButtonType bHard = new ButtonType("Schwer (6×6)");
        ButtonType bCancel = new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE);
        a.getButtonTypes().setAll(bEasy, bMed, bHard, bCancel);
        Optional<ButtonType> res = a.showAndWait();
        if (res.isPresent()) {
            if (res.get() == bEasy) switchBoard(Difficulty.EASY);
            else if (res.get() == bMed) switchBoard(Difficulty.MEDIUM);
            else if (res.get() == bHard) switchBoard(Difficulty.HARD);
        }
    }

    private Alert themedAlert(Alert.AlertType type, String title, String headerText) {
        Alert a = new Alert(type);
        DialogPane dp = a.getDialogPane();
        dp.setStyle("-fx-background-color: " + currentTheme.card + "; -fx-border-color: rgba(0,0,0,0.15); -fx-border-radius: 16; -fx-background-radius: 16;");
        a.setTitle(title);
        a.setHeaderText(headerText);
        return a;
    }

    private void switchBoard(Difficulty d) {
        currentDifficulty = d;
        header.resetAll();
        if (board != null) root.setCenter(null);
        board = new GameBoard(d.cols, d.rows, header, this::onWin, currentTheme);
        root.setTop(new VBox(header.menuBar(), header.statsBar())); // header üstə qalsın
        root.setCenter(board);
        BorderPane.setMargin(board, new Insets(18));
        board.requestFocus();
    }

    private void restartBoard() {
        header.resetForRestart();
        if (board != null) { board.restart(); board.requestFocus(); }
    }

    private void onWin(int moves, int seconds, int score) {
        header.stopTimer();
        String timeTxt = String.format("%02d:%02d", seconds / 60, seconds % 60);
        Alert a = themedAlert(Alert.AlertType.INFORMATION, "Gewonnen!", "🎉 Glückwunsch!");
        a.setContentText("Zeit: " + timeTxt + "\nZüge: " + moves + "\nPunkte: " + score);
        ButtonType bRestart = new ButtonType("Neu starten");
        ButtonType bNew = new ButtonType("Neues Spiel");
        ButtonType bClose = new ButtonType("Schließen");
        a.getButtonTypes().setAll(bRestart, bNew, bClose);
        Optional<ButtonType> res = a.showAndWait();
        if (res.isPresent()) {
            if (res.get() == bRestart) restartBoard();
            else if (res.get() == bNew) promptNewGame();
        }
    }

    enum Difficulty { EASY(4,4), MEDIUM(5,4), HARD(6,6);
        final int cols, rows; Difficulty(int c, int r){ cols=c; rows=r; } }
}


class HeaderBar extends VBox {
    private final Label title = new Label("Memory — Modern");
    private final Label timeLbl = new Label("Zeit: 00:00");
    private final Label movesLbl = new Label("Züge: 0");
    private final Label matchesLbl = new Label("Paare: 0");
    private final Label scoreLbl = new Label("Punkte: 0");

    private final Button btnRestart = new Button("Neu starten");
    private final Button btnTheme   = new Button("Thema");
    private final Button btnNew     = new Button("Neues Spiel");

    private final Button btnEasy  = new Button("Leicht");
    private final Button btnMed   = new Button("Mittel");
    private final Button btnHard  = new Button("Schwer");

    private final Runnable onRestart, onToggleTheme, onNewGame, onEasy, onMed, onHard;

    private Timeline timer;
    private int elapsedSec = 0;
    private boolean running = false;
    private int score = 0;

    private final HBox topBar = new HBox();
    private final HBox stats  = new HBox();

    HeaderBar(Runnable onRestart, Runnable onToggleTheme, Runnable onNewGame,
              Runnable onEasy, Runnable onMed, Runnable onHard) {
        this.onRestart = onRestart;
        this.onToggleTheme = onToggleTheme;
        this.onNewGame = onNewGame;
        this.onEasy = onEasy; this.onMed = onMed; this.onHard = onHard;

        topBar.setSpacing(12);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(12));
        topBar.getStyleClass().add("glass-bar");

        HBox seg = new HBox(8, styleBtn(btnEasy, onEasy), styleBtn(btnMed, onMed), styleBtn(btnHard, onHard));
        seg.getStyleClass().add("seg"); seg.setAlignment(Pos.CENTER_LEFT);

        HBox right = new HBox(8, styleBtn(btnTheme, onToggleTheme), styleBtn(btnNew, onNewGame), styleBtn(btnRestart, onRestart));
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);

        title.getStyleClass().add("title");
        topBar.getChildren().addAll(title, seg, spacer, right);

        for (Label l : new Label[]{timeLbl, movesLbl, matchesLbl, scoreLbl}) l.getStyleClass().add("stat");
        stats.setSpacing(16); stats.setAlignment(Pos.CENTER_LEFT);
        stats.setPadding(new Insets(0,12,12,12));
        stats.getChildren().addAll(timeLbl, movesLbl, matchesLbl, scoreLbl);

        setPadding(new Insets(12));

        timer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            elapsedSec++;
            updateTimeText();
        }));
        timer.setCycleCount(Timeline.INDEFINITE);
    }

    private Button styleBtn(Button b, Runnable r) {
        b.getStyleClass().add("btn");
        b.setOnAction(e -> r.run());
        b.setMinHeight(34);
        b.setOnMouseEntered(e -> animateScale(b, 1.0, 1.05));
        b.setOnMouseExited(e -> animateScale(b, 1.05, 1.0));
        return b;
    }
    private void animateScale(Node n, double from, double to) {
        ScaleTransition st = new ScaleTransition(Duration.millis(140), n);
        st.setFromX(from); st.setToX(to); st.setFromY(from); st.setToY(to); st.play();
    }

    HBox menuBar()  { return topBar; }
    HBox statsBar() { return stats; }

    void refreshTheme(MemoryGame.Theme theme) { /* rənglər CSS-dən gəlir */ }

    void startTimerIfNeeded() {
        if (!running) { running = true; timer.playFromStart(); }
    }
    void stopTimer() { timer.stop(); running = false; }

    void resetForRestart() {
        stopTimer();
        elapsedSec = 0; updateTimeText();
        setMoves(0); setMatches(0); setScore(0);
    }
    void resetAll() { resetForRestart(); }

    void setMoves(int moves)   { movesLbl.setText("Züge: " + moves); }
    void setMatches(int m)     { matchesLbl.setText("Paare: " + m); }
    void setScore(int s)       { score = s; scoreLbl.setText("Punkte: " + s); }
    void addScore(int delta)   { setScore(score + delta); }
    int  getScore()            { return score; }
    int  getElapsedSeconds()   { return elapsedSec; }

    private void updateTimeText() {
        int m = elapsedSec / 60, s = elapsedSec % 60;
        timeLbl.setText(String.format("Zeit: %02d:%02d", m, s));
    }
}


class GameBoard extends StackPane {
    private final int cols, rows, totalPairs;
    private final HeaderBar header;
    private final GridPane grid = new GridPane();
    private final List<CardView> cards = new ArrayList<>();
    private final List<String> symbols;
    private final Random rnd = new Random();
    private MemoryGame.Theme theme;

    private CardView firstOpen = null;
    private boolean inputLocked = false;
    private int moves = 0, matches = 0;

    interface WinListener { void onWin(int moves, int seconds, int score); }
    private final WinListener winListener;

    GameBoard(int cols, int rows, HeaderBar header, WinListener winListener, MemoryGame.Theme theme) {
        this.cols=cols; this.rows=rows; this.header=header; this.winListener=winListener; this.theme=theme;
        this.totalPairs = (cols * rows) / 2;

        setStyle("-fx-background-color: transparent;");
        grid.setHgap(14); grid.setVgap(14); grid.setAlignment(Pos.CENTER);
        getChildren().add(grid);

        symbols = generateShuffledSymbols(totalPairs);
        buildBoard();

        widthProperty().addListener((o,ov,nv) -> refreshCardSizes());
        heightProperty().addListener((o,ov,nv) -> refreshCardSizes());
    }

    void refreshTheme(MemoryGame.Theme t) { this.theme=t; for (CardView c: cards) c.applyTheme(t); }

    void restart() {
        Collections.shuffle(symbols, rnd);
        header.resetForRestart();
        moves = matches = 0; firstOpen = null; inputLocked = false;
        grid.getChildren().clear(); cards.clear(); buildBoard();
    }

    private void buildBoard() {
        Iterator<String> it = symbols.iterator();
        for (int r=0; r<rows; r++)
            for (int c=0; c<cols; c++) {
                if (!it.hasNext()) break;
                CardView card = new CardView(it.next(), this::onCardClicked, theme);
                cards.add(card); grid.add(card, c, r);
            }
        refreshCardSizes();

        SequentialTransition seq = new SequentialTransition();
        for (CardView cv : cards) {
            cv.setScaleX(0.8); cv.setScaleY(0.8); cv.setOpacity(0);
            ParallelTransition p = new ParallelTransition(
                    fade(cv, 0, 1, 220),
                    scale(cv, 0.8, 1.0, 0.8, 1.0, 220, Interpolator.EASE_OUT)
            );
            seq.getChildren().add(p);
        }
        seq.play();
    }

    private void refreshCardSizes() {
        double W = getWidth() <= 0 ? 900 : getWidth();
        double H = getHeight() <= 0 ? 700 : getHeight();
        double hGap = grid.getHgap(), vGap = grid.getVgap();
        double usableW = W - (cols - 1) * hGap - 40;
        double usableH = H - (rows - 1) * vGap - 40;
        double cellW = usableW / cols;
        double cellH = usableH / rows;
        double size = Math.max(72, Math.min(cellW, cellH));
        for (CardView c : cards) c.setCardSize(size);
    }

    private List<String> generateShuffledSymbols(int pairs) {
        String[] pool = {
            "🍎","🍌","🍓","🍇","🍒","🍑","🍉","🍍","🥝","🍋",
            "🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐨","🐯",
            "⚽","🏀","🏈","🎾","🏐","🎱","🎯","🎳","🛸","🚗",
            "🌙","⭐","☀️","🌈","⚡","🔥","❄️","💧","🍀","🌻",
            "🎵","🎧","🎸","🎹","🥁","🎮","🧩","♟️","🃏","🧠"
        };
        if (pairs > pool.length) throw new IllegalArgumentException("Çox cütlük istənilib: " + pairs);
        List<String> bag = new ArrayList<>(Arrays.asList(pool));
        Collections.shuffle(bag, rnd);
        List<String> selected = new ArrayList<>(pairs);
        for (int i = 0; i < pairs; i++) selected.add(bag.get(i));
        List<String> out = new ArrayList<>(pairs * 2);
        for (String s : selected) { out.add(s); out.add(s); }
        Collections.shuffle(out, rnd);
        return out;
    }

    private void onCardClicked(CardView card) {
        if (inputLocked || card.isMatched() || card.isRevealed()) return;

        if (moves == 0 && cards.stream().noneMatch(CardView::isRevealed))
            header.startTimerIfNeeded();

        card.flipToFront();

        if (firstOpen == null) {
            firstOpen = card;
        } else {
            moves++; header.setMoves(moves);
            checkPair(card);
        }
    }

    private void checkPair(CardView second) {
        if (firstOpen == null) return;
        if (Objects.equals(firstOpen.getSymbol(), second.getSymbol())) {
            firstOpen.setMatched(true); second.setMatched(true);
            pulse(firstOpen); pulse(second);
            firstOpen = null;
            matches++; header.setMatches(matches);
            header.addScore(100);
            if (matches == totalPairs) {
                celebrate();
                winListener.onWin(moves, header.getElapsedSeconds(), header.getScore());
            }
        } else {
            inputLocked = true;
            PauseTransition pause = new PauseTransition(Duration.millis(700));
            pause.setOnFinished(e -> {
                firstOpen.flipToBack();
                second.flipToBack();
                firstOpen = null;
                inputLocked = false;
            });
            pause.play();
        }
    }

    private void celebrate() {
        for (int i = 0; i < 24; i++) {
            Circle c = new Circle(4, Color.web(i % 2 == 0 ? "#ffd166" : "#06d6a0"));
            c.setTranslateX((Math.random() - 0.5) * 600);
            c.setTranslateY((Math.random() - 0.5) * 400);
            c.setOpacity(0);
            getChildren().add(c);

            ParallelTransition pt = new ParallelTransition(
                fade(c, 0, 1, 120),
                translate(c, 0, (Math.random() - 0.5) * 100, 0, (Math.random() - 0.5) * 100, 500),
                scale(c, 0.5, 1.6, 0.5, 1.6, 500, Interpolator.EASE_OUT)
            );
            pt.setOnFinished(ev -> {
                FadeTransition f = fade(c, 1, 0, 200);
                f.setOnFinished(e2 -> getChildren().remove(c));
                f.play();
            });
            pt.play();
        }
    }

    private static FadeTransition fade(Node n, double from, double to, int ms) {
        FadeTransition ft = new FadeTransition(Duration.millis(ms), n);
        ft.setFromValue(from); ft.setToValue(to); return ft;
    }
    private static ScaleTransition scale(Node n, double fx, double tx, double fy, double ty, int ms, Interpolator i) {
        ScaleTransition st = new ScaleTransition(Duration.millis(ms), n);
        st.setFromX(fx); st.setToX(tx); st.setFromY(fy); st.setToY(ty); st.setInterpolator(i); return st;
    }
    private static TranslateTransition translate(Node n, double fx, double tx, double fy, double ty, int ms) {
        TranslateTransition tt = new TranslateTransition(Duration.millis(ms), n);
        tt.setFromX(fx); tt.setToX(tx); tt.setFromY(fy); tt.setToY(ty); return tt;
    }
    private static void pulse(Node n) {
        ScaleTransition st = new ScaleTransition(Duration.millis(160), n);
        st.setFromX(1.0); st.setToX(1.08); st.setFromY(1.0); st.setToY(1.08);
        st.setAutoReverse(true); st.setCycleCount(2);
        st.play();
    }
}


class CardView extends StackPane {
    private final String symbol;
    private boolean revealed = false;
    private boolean matched = false;

    private final Label frontLabel = new Label();
    private final Label backLabel = new Label("?");
    private final StackPane front = new StackPane(frontLabel);
    private final StackPane back = new StackPane(backLabel);

    private final DropShadow shadow = new DropShadow(18, Color.rgb(0,0,0,0.22));

    private double size = 100;

    public CardView(String symbol, java.util.function.Consumer<CardView> onClick, MemoryGame.Theme theme) {
        this.symbol = symbol;
        setAlignment(Pos.CENTER);
        setPickOnBounds(false);

        applyTheme(theme);

        frontLabel.setText(symbol);
        frontLabel.setFont(Font.font(30));
        backLabel.setFont(Font.font(30));
        backLabel.setTextFill(Color.WHITE);

        front.setAlignment(Pos.CENTER);
        back.setAlignment(Pos.CENTER);

        getChildren().addAll(back, front);
        front.setVisible(false);

        setOnMouseEntered(e -> animateScale(1.0, 1.04));
        setOnMouseExited(e -> animateScale(1.04, 1.0));

        setOnMouseClicked(e -> onClick.accept(this));

        setEffect(shadow);

        applySize(size);
    }

    void applyTheme(MemoryGame.Theme theme) {
        String cardFace = "-fx-background-color: " + theme.card + "; -fx-background-radius: 18; -fx-border-radius: 18; -fx-border-color: rgba(0,0,0,0.10); -fx-border-width: 1;";
        String cardBack = "-fx-background-color: linear-gradient(to bottom right, " + theme.primary + ", " + theme.primary2 + "); -fx-background-radius: 18; -fx-border-radius: 18;";
        front.setStyle(cardFace);
        back.setStyle(cardBack);
        frontLabel.setTextFill(Color.web(theme.text));
    }

    void setCardSize(double s) { size = s; applySize(s); }
    private void applySize(double s) {
        setPrefSize(s, s); setMaxSize(s, s); setMinSize(s, s);
        front.setPrefSize(s, s); back.setPrefSize(s, s);
        frontLabel.setFont(Font.font(Math.max(22, s * 0.30)));
        backLabel.setFont(Font.font(Math.max(22, s * 0.30)));
    }

    String getSymbol() { return symbol; }
    boolean isRevealed() { return revealed; }
    boolean isMatched() { return matched; }
    void setMatched(boolean val) { matched = val; if (matched) { setDisable(true); setEffect(new DropShadow(20, Color.web("#00c896", 0.6))); } }

    void flipToFront() {
        if (revealed) return;
        flip(true);
        revealed = true;
    }
    void flipToBack() {
        if (!revealed || matched) return;
        flip(false);
        revealed = false;
    }

    private void flip(boolean toFront) {
        ScaleTransition s1 = new ScaleTransition(Duration.millis(120), this);
        s1.setFromX(1.0); s1.setToX(0.0);
        s1.setOnFinished(e -> { front.setVisible(toFront); back.setVisible(!toFront); });
        ScaleTransition s2 = new ScaleTransition(Duration.millis(120), this);
        s2.setFromX(0.0); s2.setToX(1.0);
        new SequentialTransition(s1, s2).play();
    }

    private void animateScale(double from, double to) {
        ScaleTransition st = new ScaleTransition(Duration.millis(140), this);
        st.setFromX(from); st.setToX(to); st.setFromY(from); st.setToY(to); st.play();
    }
}
