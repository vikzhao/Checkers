import java.util.List;
import java.util.Random;

public class SemiRandomPlayer extends Player {
    private Random rand = new Random();

    public SemiRandomPlayer(boolean isRed) {
        super(isRed);
    }

    @Override
    public int[] getMove(Board board) {
        RLPlayer helper = new RLPlayer(isRed()); 
        List<int[]> validMoves = helper.getAllValidMoves(board, isRed());

        if (validMoves.isEmpty()) return null;

        // pick random move 80 percent of time and greedy rest
        if (rand.nextDouble() < 0.8) {
            return validMoves.get(rand.nextInt(validMoves.size()));
        } else {
            for (int[] move : validMoves) {
                // Check for jump/ capture
                if (Math.abs(move[0] - move[2]) == 2) { 
                    return move;
                }
            }
            // Fallback to random
            return validMoves.get(rand.nextInt(validMoves.size()));
        }
    }
}
