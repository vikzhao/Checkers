import java.util.List;
import java.util.Random;

public class RandomPlayer extends Player {
    private Random rand = new Random();

    public RandomPlayer(boolean isRed) {
        super(isRed);
    }

    @Override
    public int[] getMove(Board board) {
        RLPlayer helper = new RLPlayer(isRed()); 
        List<int[]> moves = helper.getAllValidMoves(board, isRed());
        if (moves.isEmpty()) return null;
        return moves.get(rand.nextInt(moves.size()));
    }
}
