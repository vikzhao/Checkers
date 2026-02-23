/**
 * Abstract class for the player in checkers.
 * Represents either human, random, or AI players.
 */
public abstract class Player {
    private final boolean isRed;

    public Player(boolean isRed) {
        this.isRed = isRed;
    }

    public boolean isRed() {
        return this.isRed;
    }

    /**
     * Subclasses must implement this to choose a move.
     */
    public abstract int[] getMove(Board board);
}
