import AST.*;
import java.util.Optional;
import java.util.LinkedList;
 /* Nusha EBNF Key

    Definitions = Definition*
    Definition = IDENTIFIER "=" (Choices | Struct) NEWLINE
    Choices = "{" IDENTIFIER ( "," IDENTIFIER )* "}"
    Struct  = "[" Entry ( "," Entry )* "]"
    Entry = "unique"? IDENTIFIER IDENTIFIER

    Variables = Variable*
    Variable = "var" IDENTIFIER ":" IDENTIFIER ( "{" NUMBER "}" )? NEWLINE

    Rules = Rule*
    Rule = Expression ( " => " NEWLINE INDENT Expression* DEDENT )?
    Expression = VariableReference Op VariableReference
    Op = "=" | "!="
    VariableReference = IDENTIFIER VRModifier?
    VRModifier = "." IDENTIFIER VRModifier? | ( "[" NUMBER "]" ) VRModifier?
    */

public class NushaFall2025Parser {

    public NushaFall2025Parser() {}

    // reads each token
    public Optional<Nusha> Nusha(LinkedList<Token> tokens) throws SyntaxErrorException {
        TokenManager tm = new TokenManager(tokens);
        Nusha nusha = new Nusha();
        nusha.definitions = new Definitions();
        nusha.variables = new Variables();
        nusha.rules = new Rules();

        while (!tm.Done()) {
            while (tm.MatchAndRemove(Token.TokenTypes.NEWLINE).isPresent()) {} // skip empty lines
            Token first = tokens.peekFirst();
            if (first == null) break;

            if (first.Type == Token.TokenTypes.IDENTIFIER && tokens.size() > 1 && tokens.get(1).Type == Token.TokenTypes.EQUAL) {
                nusha.definitions.definition.add(parseDefinition(tm)); // parse definition
                continue;
            }

            if (first.Type == Token.TokenTypes.VAR) {
                Optional<Variable> var = parserVariable(tm);
                if (var.isPresent()) nusha.variables.variable.add(var.get()); // parse variable
                else throw new SyntaxErrorException("Invalid variable at line " , tm.getLine(), tm.getColumn());
                continue;
            }

            if (first.Type == Token.TokenTypes.IDENTIFIER) {
                nusha.rules.rule.add(parseRule(tm)); // parse rule
                continue;
            }

            if (first.Type == Token.TokenTypes.NEWLINE || first.Type == Token.TokenTypes.INDENT || first.Type == Token.TokenTypes.DEDENT) {
                tm.MatchAndRemove(first.Type); // skip formatting
                continue;
            }

            throw new SyntaxErrorException("Unexpected token at line " , tm.getLine() , tm.getColumn());
        }

        return Optional.of(nusha);
    }

    // parses varaible according to EBNF
    private Optional<Variable> parserVariable(TokenManager tm) throws SyntaxErrorException {
        if (tm.MatchAndRemove(Token.TokenTypes.VAR).isEmpty()) return Optional.empty();
        Optional<Token> nameToken = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        Optional<Token> colonToken = tm.MatchAndRemove(Token.TokenTypes.COLON);
        Optional<Token> typeToken = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (nameToken.isEmpty() || colonToken.isEmpty() || typeToken.isEmpty()) throw new SyntaxErrorException("Invalid variable at line " , tm.getLine(), tm.getColumn());

        Variable v = new Variable();
        v.variableName = nameToken.get().Value.orElse("");
        v.type = typeToken.get().Value.orElse("");
        v.size = Optional.empty();

        if (tm.MatchAndRemove(Token.TokenTypes.LEFTBRACE).isPresent()) {
            Optional<Token> sizeToken = tm.MatchAndRemove(Token.TokenTypes.NUMBER);
            if (sizeToken.isEmpty()) throw new SyntaxErrorException("Expected size at line " , tm.getLine(), tm.getColumn());
            if (tm.MatchAndRemove(Token.TokenTypes.RIGHTBRACE).isEmpty()) throw new SyntaxErrorException("Expected ']' at line " , tm.getLine(), tm.getColumn());
            v.size = Optional.of(sizeToken.get().Value.orElse(""));
        }

        tm.MatchAndRemove(Token.TokenTypes.NEWLINE);
        return Optional.of(v);
    }

    // parses definitions using the EBNF
    private Definition parseDefinition(TokenManager tm) throws SyntaxErrorException {
        Optional<Token> tName = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (tName.isEmpty()) throw new SyntaxErrorException("Expected name at line " , tm.getLine(),tm.getColumn());
        String name = tName.get().Value.orElse("");

        if (tm.MatchAndRemove(Token.TokenTypes.EQUAL).isEmpty()) throw new SyntaxErrorException("Expected '=' at line " , tm.getLine() , tm.getColumn());

        // choices definition
        if (tm.MatchAndRemove(Token.TokenTypes.LEFTCURLY).isPresent()) {
            Choices choices = new Choices();
            Optional<Token> firstChoice = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
            if (firstChoice.isEmpty()) throw new SyntaxErrorException("Expected choice at line " , tm.getLine(), tm.getColumn());
            choices.choice.add(firstChoice.get().Value.orElse(""));
            while (tm.MatchAndRemove(Token.TokenTypes.COMMA).isPresent()) {
                Optional<Token> nxt = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
                if (nxt.isEmpty()) throw new SyntaxErrorException("Expected choice after ',' at line " , tm.getLine(), tm.getColumn());
                choices.choice.add(nxt.get().Value.orElse(""));
            }
            if (tm.MatchAndRemove(Token.TokenTypes.RIGHTCURLY).isEmpty()) throw new SyntaxErrorException("Expected '}' at line " , tm.getLine(), tm.getColumn());
            tm.MatchAndRemove(Token.TokenTypes.NEWLINE);

            Definition def = new Definition();
            def.definitionName = name;
            def.choices = Optional.of(choices);
            def.nstruct = Optional.empty();
            return def;
        }

        // defines and parses struct according to EBNF

        if (tm.MatchAndRemove(Token.TokenTypes.LEFTBRACE).isPresent()) {
            NStruct nstruct = new NStruct();
            do {
                Entry entry = new Entry();
                entry.unique = tm.MatchAndRemove(Token.TokenTypes.UNIQUE).isPresent();
                Optional<Token> typeToken = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
                if (typeToken.isEmpty()) throw new SyntaxErrorException("Expected type at line " , tm.getLine(), tm.getColumn());
                entry.type = typeToken.get().Value.orElse("");
                Optional<Token> nameToken = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
                if (nameToken.isEmpty()) throw new SyntaxErrorException("Expected name at line " , tm.getLine(), tm.getColumn());
                entry.name = nameToken.get().Value.orElse("");
                nstruct.entry.add(entry);
            } while (tm.MatchAndRemove(Token.TokenTypes.COMMA).isPresent());

            if (tm.MatchAndRemove(Token.TokenTypes.RIGHTBRACE).isEmpty()) throw new SyntaxErrorException("Expected '}' at line " , tm.getLine(),tm.getColumn());
            tm.MatchAndRemove(Token.TokenTypes.NEWLINE);

            Definition def = new Definition();
            def.definitionName = name;
            def.nstruct = Optional.of(nstruct);
            def.choices = Optional.empty();
            return def;
        }

        throw new SyntaxErrorException("Expected '{' or '[' after '=' at line " , tm.getLine(), tm.getColumn());
    }

    // parser for rules following EBNF
    private Rule parseRule(TokenManager tm) throws SyntaxErrorException {
        Expression expr = parseExpression(tm);
        Rule rule = new Rule();
        rule.expression = expr;

        Optional<Token> yields = tm.MatchAndRemove(Token.TokenTypes.YIELDS);
        if (yields.isPresent()) {
            tm.MatchAndRemove(Token.TokenTypes.NEWLINE);
            if (tm.MatchAndRemove(Token.TokenTypes.INDENT).isEmpty()) throw new SyntaxErrorException("Expected INDENT at line " , tm.getLine() , tm.getColumn());
            while (true) {
                tm.MatchAndRemove(Token.TokenTypes.NEWLINE);
                if (tm.MatchAndRemove(Token.TokenTypes.DEDENT).isPresent()) {
                    tm.MatchAndRemove(Token.TokenTypes.NEWLINE);
                    break;
                }
                rule.thens.add(parseExpression(tm)); // parse then expressions
                tm.MatchAndRemove(Token.TokenTypes.NEWLINE);
            }
        } else tm.MatchAndRemove(Token.TokenTypes.NEWLINE);

        return rule;
    }

    // parses for expressions
    private Expression parseExpression(TokenManager tm) throws SyntaxErrorException {
        //checks the left side
        VariableReference left = parseVariableReference(tm);
        Op op = new Op();
        if (tm.MatchAndRemove(Token.TokenTypes.EQUAL).isPresent()) op.type = Op.OpTypes.Equal;
        else if (tm.MatchAndRemove(Token.TokenTypes.NOTEQUAL).isPresent()) op.type = Op.OpTypes.NotEqual;
        else throw new SyntaxErrorException("Expected '=' or '!=' at line " , tm.getLine(), tm.getColumn());

        Optional<Token> rightToken = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (rightToken.isEmpty()) throw new SyntaxErrorException("Expected identifier at line " , tm.getLine() , tm.getColumn());
        VariableReference right = new VariableReference();
        right.variableName = rightToken.get().Value.orElse("");
        right.vrmodifier = Optional.empty();

        Expression expr = new Expression();
        expr.left = left;
        expr.op = op;
        expr.right = right;
        return expr;
    }

    // parses variable references
    private VariableReference parseVariableReference(TokenManager tm) throws SyntaxErrorException {
        Optional<Token> nameToken = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (nameToken.isEmpty()) throw new SyntaxErrorException("Expected identifier at line " , tm.getLine() , tm.getColumn());
        VariableReference vr = new VariableReference();
        vr.variableName = nameToken.get().Value.orElse("");
        vr.vrmodifier = parseOptionalVRModifier(tm); // optional array or dot
        return vr;
    }

    // parses optional or .part after variable
    private Optional<VRModifier> parseOptionalVRModifier(TokenManager tm) throws SyntaxErrorException {
        if (tm.MatchAndRemove(Token.TokenTypes.LEFTBRACE).isPresent()) {
            Optional<Token> num = tm.MatchAndRemove(Token.TokenTypes.NUMBER);
            if (num.isEmpty()) throw new SyntaxErrorException("Expected array index at line " , tm.getLine(), tm.getColumn());
            if (tm.MatchAndRemove(Token.TokenTypes.RIGHTBRACE).isEmpty()) throw new SyntaxErrorException("Expected ']' at line " , tm.getLine(), tm.getColumn());
            VRModifier outer = new VRModifier();
            outer.dot = false;
            outer.part = Optional.empty();
            outer.vrmodifier = parseDotAfterArray(tm); // optional . after array
            outer.size = num.get().Value.orElse("");
            return Optional.of(outer);
        }
        if (tm.MatchAndRemove(Token.TokenTypes.DOT).isPresent()) {
            Optional<Token> part = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
            if (part.isEmpty()) throw new SyntaxErrorException("Expected identifier after '.' at line " , tm.getLine() , tm.getColumn());
            VRModifier vm = new VRModifier();
            vm.dot = true;
            vm.part = Optional.of(part.get().Value.orElse(""));
            vm.vrmodifier = Optional.empty();
            vm.size = "";
            return Optional.of(vm);
        }
        return Optional.empty();
    }

    // parses the definition of VR varaible
    private Optional<VRModifier> parseDotAfterArray(TokenManager tm) throws SyntaxErrorException {
        if (tm.MatchAndRemove(Token.TokenTypes.DOT).isPresent()) {
            Optional<Token> part = tm.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
            if (part.isEmpty()) throw new SyntaxErrorException("Expected identifier after '.' at line " , tm.getLine() ,tm.getColumn());
            VRModifier vm = new VRModifier();
            vm.dot = true;
            vm.part = Optional.of(part.get().Value.orElse(""));
            vm.vrmodifier = Optional.empty();
            vm.size = "";
            return Optional.of(vm);
        }
        return Optional.empty();
    }
}

