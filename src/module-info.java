module MemoryGame {
    requires javafx.graphics;
    requires javafx.controls;
    requires javafx.fxml;
    exports MemoryGame;
    opens MemoryGame to javafx.fxml;
}
