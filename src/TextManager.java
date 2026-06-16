public class TextManager {
    private final String input;
    private int position;
    private int line;
    private int column;

    public TextManager(String input) {
        this.input = input;
        this.position = 0;
        this.line = 1;
        this.column = 1;
    }

    public boolean isAtEnd() {
        return position >= input.length();
    }

    public char PeekCharacter() {
        if (isAtEnd()) {
            return '\0';
        }
        return input.charAt(position);
    }

    public char PeekCharacter(int dist) {
        if (position + dist >= input.length()) {
            return '\0';
        }
        return input.charAt(position + dist);
    }

    public char GetCharacter() {
        if (isAtEnd()) {
            return '\0';
        }
        char Character = input.charAt(position);
        position++;
        return Character;
    }
    public int GetLine() {
        if (!isAtEnd() && input.charAt(position) == '\n') {
            line++;
            column = 1;
        }
        return line;
    }

    public int GetColumn() {
        if (!isAtEnd() && input.charAt(position) == '\n') {
            column = 1;
        } else {
            column++;
        }
        return column;
    }

}
