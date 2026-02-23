/**
 * Class for a piece in checkers.
 * 
 * @author vzhao
 */
public class Piece {
    // Determines which player owns the piece
    private final boolean isRed;
    // Determines if piece is king
    private boolean isKing;
    
    /**
     * Constructor for piece.
     * @param isRed True if piece is red, false otherwise.
     */
    public Piece(boolean isRed) {
        // Init values
        this.isRed = isRed;
        this.isKing = false;
    }

    /**
     * Constructor for deep copying a piece.
     * @param copyPiece The piece to copy.
     */
    public Piece(Piece copyPiece) {
        this.isRed = copyPiece.isRed;
        this.isKing = copyPiece.isKing;
    }
    
    /**
     * Method returns piece color.
     * @return True if piece is red.
     */
    public boolean isRed() {
        return this.isRed;
    }

    /**
     * Method returns piece king status.
     * @return Returns true if piece is king.
     */
    public boolean isKing() {
        return this.isKing;
    }

    /**
     * Method promotes piece by turning isKing to true.
     */
    public void promote() {
        this.isKing = true;
    }
}
