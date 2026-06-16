import AST.*;

import java.util.LinkedList;
import java.util.Map;
import java.util.HashMap;

public class Lexer {

    private final TextManager textManager;
    private final Map<String, Token.TokenTypes> keywords;
    private final LinkedList<Integer> indentCount;

    public Lexer(String input) {
        this.textManager = new TextManager(input);
        this.keywords = new HashMap<>();
        this.indentCount = new LinkedList<>();
        this.indentCount.add(0);
        storekeywords();
    }

    private void storekeywords() {
        keywords.put("var", Token.TokenTypes.VAR);
        keywords.put("unique", Token.TokenTypes.UNIQUE);
    }

    public LinkedList<Token> Lex() throws SyntaxErrorException {
        LinkedList<Token> listOfTokens = new LinkedList<>();

        while (!textManager.isAtEnd()) {
            char CurrentChar = textManager.PeekCharacter();

            if (Character.isLetter(CurrentChar)) {
                listOfTokens.add(readWord());
                // adds any read word into token

            } else if (CurrentChar == '\n') {
                textManager.GetCharacter();
                listOfTokens.add(new Token(Token.TokenTypes.NEWLINE, textManager.GetLine(), textManager.GetColumn()));
                int indentLevel = 0;

                while (!textManager.isAtEnd() && textManager.PeekCharacter() == ' ' && textManager.PeekCharacter(1) == ' '&& textManager.PeekCharacter(2) == ' ') {
                    textManager.GetCharacter();
                    indentLevel++;
                    //if next chars are spaces, it's a tab
                }

                if (!textManager.isAtEnd() && textManager.PeekCharacter() == '\n') {
                    continue;
                }//edge case

                int indentCurrent = indentCount.getLast();
                if (indentLevel > indentCurrent) {
                    indentCount.addLast(indentLevel);
                    listOfTokens.add(new Token(Token.TokenTypes.INDENT, textManager.GetLine(), textManager.GetColumn()));
                    //create indent if indent level is greater than current indent
                } else {
                    while (indentLevel < indentCurrent) {
                        indentCount.removeLast();
                        indentCurrent = indentCount.getLast();
                        listOfTokens.add(new Token(Token.TokenTypes.DEDENT, textManager.GetLine(), textManager.GetColumn()));
                    //create dedent if identCurrent is less than expected
                    }
                }

            } else if (Character.isWhitespace(CurrentChar)) {
                textManager.GetCharacter();
                // iterates past empty spaces

            } else if (Character.isDigit(CurrentChar)) {
                listOfTokens.add(readNumber());

            } else {
                listOfTokens.add(readCharacter());
            }
        }

        while (indentCount.size() > 1) {
            indentCount.removeLast();
            listOfTokens.add(new Token(Token.TokenTypes.DEDENT, textManager.GetLine(), textManager.GetColumn()));
        }
        //ends program dedented
        listOfTokens.add(new Token(Token.TokenTypes.NEWLINE, textManager.GetLine(), textManager.GetColumn()));
        return listOfTokens;
    }

    public Token readWord() {
        StringBuilder word = new StringBuilder();
        while (!textManager.isAtEnd() && (Character.isLetter(textManager.PeekCharacter()) || Character.isDigit(textManager.PeekCharacter()))) {
            word.append(textManager.GetCharacter());
            // continue appending letters until word ends
        }

        String wordString = word.toString();
        if (keywords.containsKey(wordString)) {
            return new Token(keywords.get(wordString), textManager.GetLine(), textManager.GetColumn());
            // check if token is a keyword
        } else {
            return new Token(Token.TokenTypes.IDENTIFIER, textManager.GetLine(), textManager.GetColumn(), wordString);
            // returns word as token with type IDENTIFIER and word
        }
    }

    public Token readNumber() {
        StringBuilder number = new StringBuilder();
        while (!textManager.isAtEnd() &&
                (Character.isDigit(textManager.PeekCharacter()) || textManager.PeekCharacter() == '.')) {
            number.append(textManager.GetCharacter());
            // continue appending number until end
        }
        String numberString = number.toString();
        return new Token(Token.TokenTypes.NUMBER, textManager.GetLine(), textManager.GetColumn(), numberString);
        // returns number as token with type NUMBER and its value
    }

    public Token readCharacter() throws SyntaxErrorException {
        // Check for multi-character tokens first
        if (textManager.PeekCharacter() == '=' && textManager.PeekCharacter(1) == '>') {
            textManager.GetCharacter();
            textManager.GetCharacter(); // consumes 2 because its 2 characters
            return new Token(Token.TokenTypes.YIELDS, textManager.GetLine(), textManager.GetColumn(), "=>");
        } else if (textManager.PeekCharacter() == '!' && textManager.PeekCharacter(1) == '=') {
            textManager.GetCharacter();
            textManager.GetCharacter(); // consumes 2 because its 2 characters
            return new Token(Token.TokenTypes.NOTEQUAL, textManager.GetLine(), textManager.GetColumn(), "!=");
        }

        char currentChar = textManager.GetCharacter();
        if (currentChar == '[') {
            return new Token(Token.TokenTypes.LEFTBRACE, textManager.GetLine(), textManager.GetColumn(), "[");
        } else if (currentChar == ']') {
            return new Token(Token.TokenTypes.RIGHTBRACE, textManager.GetLine(), textManager.GetColumn(), "]");
        } else if (currentChar == '{') {
            return new Token(Token.TokenTypes.LEFTCURLY, textManager.GetLine(), textManager.GetColumn(), "{");
        } else if (currentChar == '}') {
            return new Token(Token.TokenTypes.RIGHTCURLY, textManager.GetLine(), textManager.GetColumn(), "}");
        } else if (currentChar == ',') {
            return new Token(Token.TokenTypes.COMMA, textManager.GetLine(), textManager.GetColumn(), ",");
        } else if (currentChar == '=') {
            return new Token(Token.TokenTypes.EQUAL, textManager.GetLine(), textManager.GetColumn(), "=");
        } else if (currentChar == '.') {
            return new Token(Token.TokenTypes.DOT, textManager.GetLine(), textManager.GetColumn(), ".");
        } else if (currentChar == ':') {
            return new Token(Token.TokenTypes.COLON, textManager.GetLine(), textManager.GetColumn(), ":");
        } else {
            throw new SyntaxErrorException("Not valid syntax", textManager.GetLine(), textManager.GetColumn());
        }
    }
}
