import AST.*;
import java.util.*;

public class Interpreter {

    static class structure {
        String name;
        String type;
        int value;
        boolean unique;

        structure(String name, String type, boolean unique) {
            this.name = name;
            this.type = type;
            this.unique = unique;
            this.value = 0;
        }
    }
    //creates struct that stores data from the array lists
    static class StructInstance {
        ArrayList<structure> structures = new ArrayList<>();
    }

    static class Puzzle {
        ArrayList<Integer> vars = new ArrayList<>();
        int choice;
    }
    //stores variables into a unique struct instance

    private final ArrayList<String[]> definitions = new ArrayList<>();
    private final ArrayList<String> defNames = new ArrayList<>();
    private final ArrayList<String> structNames = new ArrayList<>();
    private final ArrayList<ArrayList<StructInstance>> structs = new ArrayList<>();

    private final ArrayList<structure> vars = new ArrayList<>();
    private final ArrayList<Integer> choices = new ArrayList<>();
    private final ArrayList<Puzzle> puzzles = new ArrayList<>();
    private final ArrayList<Integer> freeVars = new ArrayList<>();
    // stores definitions names structs structnames vars choices  puzzles and free variables all into arraylsits
    private Rules rules;
    private boolean found = false;

    public void Interpret(Nusha tree) throws Exception {

        rules = tree.rules;

        for (Definition d : tree.definitions.definition) {
            if (d.choices.isPresent()) {
                String[] arr = d.choices.get().choice.toArray(new String[0]);
                definitions.add(arr);
                defNames.add(d.definitionName);
            }
        }
        //reads through all definitions and puts it into an arrary keeping track of var names

        for (Variable v : tree.variables.variable) {
            Definition structDef = null;
            //finds struct def that matches variables type

            for (Definition d : tree.definitions.definition) {
                if (d.definitionName.equals(v.type) && d.nstruct.isPresent()) {
                    structDef = d;
                    break;
                }
                //runs until they find a struct definition match
            }
            if (structDef == null) throw new Exception("Struct definition not found for " + v.type);
            //error message
            int size = v.size.map(Integer::parseInt).orElse(1);
            ArrayList<StructInstance> instance = new ArrayList<>();

            for (int i = 0; i < size; i++) {
                StructInstance inst = new StructInstance();
                for (Entry e : structDef.nstruct.get().entry) {
                    inst.structures.add(new structure(e.name, e.type, Boolean.TRUE.equals(e.unique)));
                }
                instance.add(inst);
            }
            //loops through the size of the struct and creates a new struct that represents the field
            structNames.add(v.variableName);
            structs.add(instance);
        }
        //stores the names and array

        Map<String, Puzzle> puzzleMap = new HashMap<>();
        for (int s = 0; s < structs.size(); s++) {
            String structVar = structNames.get(s);
            //creates struct and assigns with apporitate key value
            for (StructInstance inst : structs.get(s)) {
                for (structure field : inst.structures) {
                    int definitionIndex = defNames.indexOf(field.type);
                    if (definitionIndex < 0) throw new Exception("Unknown type " + field.type);
                    int choice = definitions.get(definitionIndex).length;
                    //runs through the possible choices for this definition
                    int size = vars.size();
                    vars.add(field);
                    choices.add(choice);
                    //stores it into a global var list and checks for its options
                    if (field.unique) {
                        String key = structVar + "." + field.name;
                        Puzzle puzzle = puzzleMap.get(key);
                        if (puzzle == null) {
                            puzzle = new Puzzle();
                            puzzle.choice = choice;
                            puzzleMap.put(key, puzzle);
                            puzzles.add(puzzle);
                        }
                        //checks if this is the first time it sees an unique field then checks for options stores it then adds it to a list of useable options

                        puzzle.vars.add(size);
                    } else {
                        freeVars.add(size);
                    }
                    //if not just add to a list of fields for later use
                }
            }
        }

        if (puzzles.isEmpty()) {
            searchFree(0);
        } else {
            searchPuzzle(0);
        }
        //checks if there are any empt free variables otherwise search for another possible varaibles
    }

    // ---------- search over unique variables (by puzzle) ----------

    private void searchPuzzle(int puzzleIndex) throws Exception {
        if (found) return;
        if (puzzleIndex == puzzles.size()) {
            searchFree(0);
            return;
        }
        //base case

        Puzzle puzzle = puzzles.get(puzzleIndex);
        int i = puzzle.vars.size();
        boolean[] isAvaliable = new boolean[puzzle.choice];
        int[] perm = new int[i];
        //checks for avaliablity of this choice
        permutePuzzle(puzzle, 0, perm, isAvaliable, puzzleIndex);
        //check for possible permutations for this pizzle
    }

    private void permutePuzzle(Puzzle puzzle, int pos, int[] perm, boolean[] isAvailable, int puzzleIndex) throws Exception {
        if (found) return;
        if (pos == puzzle.vars.size()) {
            for (int i = 0; i < puzzle.vars.size(); i++)
                vars.get(puzzle.vars.get(i)).value = perm[i];
            searchPuzzle(puzzleIndex + 1);
            //assigns the permutation value into list
            return;
        }
        for (int i = 0; i < puzzle.choice; i++) {
            if (isAvailable[i]) continue;
            isAvailable[i] = true;
            perm[pos] = i;
            permutePuzzle(puzzle, pos + 1, perm, isAvailable, puzzleIndex);
            isAvailable[i] = false;
            if (found) return;
            //tests all possible option that is possible, skips if used already and if not mark as not avaiable
        }
    }


    private void searchFree(int freeIndex) throws Exception {
        if (found) return;
        if (freeIndex == freeVars.size()) {
            if (checkRules()) {
                printSolution();
                found = true;
            }
            return;
            //once all freebies are assigned test for rules
        }
        int varIndex = freeVars.get(freeIndex);
        int choiceCount = choices.get(varIndex);
        //checks for all possible values for free var
        for (int v = 0; v < choiceCount; v++) {
            vars.get(varIndex).value = v;
            searchFree(freeIndex + 1);
            if (found) return;
        }
        //loops through all values and assigns value to varaible until all are assigned
    }

    private boolean checkRules() throws Exception {
        if (rules == null) return true;
        for (Rule r : rules.rule) {
            if (!runRule(r)) return false;
        }
        //checks if they follow rules return false if fails any
        return true;
    }

    private boolean runRule(Rule r) throws Exception {
        if (r.thens == null || r.thens.isEmpty())
            return evalExpr(r.expression, null, null);
        return runComplexRule(r);
        //rusn through all simple rules then goes through complex rules
    }

    private boolean runComplexRule(Rule r) throws Exception {
        Expression cond = r.expression;
        String structVar = cond.left.variableName;
        int structIndex = structNames.indexOf(structVar);
        if (structIndex < 0) throw new Exception("Unknown struct variable " + structVar);
        ArrayList<StructInstance> instance = structs.get(structIndex);
        //gets all struct instances
        for (int i = 0; i < instance.size(); i++) {
            if (evalExpr(cond, i, structVar)) {
                for (Expression thenE : r.thens)
                    if (!evalExpr(thenE, i, structVar)) return false;
            }
        }
        // checks if passes conditions and expressions
        return true;
    }

    private boolean evalExpr(Expression exp, Integer instanceIndex, String structName) throws Exception {
        structure left = evalRef(exp.left, instanceIndex, structName);
        boolean rightIsVar = isVarRef(exp.right);
        //evaluates if right hand side is variable or literal
        boolean ifEqual;
        if (rightIsVar) {
            structure right = evalRef(exp.right, instanceIndex, structName);
            if (!left.type.equals(right.type))
                throw new Exception("Type mismatch in rule expression: " + exp);
            ifEqual = (left.value == right.value);
            //checks indexes to make sure they are equal
        } else {
            int opt = optionIndex(left.type, exp.right.variableName);
            ifEqual = (left.value == opt);
        }
        //same logic but reverse
        return (exp.op.type == Op.OpTypes.Equal) ? ifEqual : !ifEqual;
    }
    //apply operator


    private boolean isVarRef(VariableReference reference) {
        if (reference.vrmodifier.isPresent()) return true;
        return structNames.contains(reference.variableName);
    }
//checks if it has modifiers or is its a struct var

    private structure evalRef(VariableReference reference, Integer instanceIndex, String structName) throws Exception {
        String varName = reference.variableName;
        int structIndex = structNames.indexOf(varName);
        if (structIndex < 0) throw new Exception("Unknown variable: " + varName);
        ArrayList<StructInstance> instance = structs.get(structIndex);
//get struct instances
        VRModifier mod = reference.vrmodifier.orElse(null);
        int instIndex;

        if (mod != null && !mod.dot) {
            instIndex = Integer.parseInt(mod.size);
            if (instIndex < 0 || instIndex >= instance.size())
                throw new Exception("Index out of bounds: " + reference);
            mod = mod.vrmodifier.orElse(null);
            //move on to next modifier if it doesnt match
        } else {
            if (structName != null && structName.equals(varName) && instanceIndex != null)
                instIndex = instanceIndex;
            else
                throw new Exception("Missing index and no context: " + reference);
        }

        if (mod == null || !mod.dot)
            throw new Exception("Expected field after struct: " + reference);
        //must be a field access
        String fieldName = mod.part.orElseThrow(() -> new Exception("Missing field name: " + reference));
        if (mod.vrmodifier.isPresent())
            throw new Exception("Nested struct access not supported: " + reference);

        StructInstance inst = instance.get(instIndex);
        for (structure f : inst.structures)
            if (f.name.equals(fieldName)) return f;
        //return matching struct
        throw new Exception("Field " + fieldName + " not found in " + varName);
    }

    private int optionIndex(String type, String opt) throws Exception {
        int index = defNames.indexOf(type);
        if (index < 0) throw new Exception("Unknown type " + type);
        //checks for valid definition
        String[] arr = definitions.get(index);
        for (int i = 0; i < arr.length; i++)
            if (arr[i].equals(opt)) return i;
        //returns the index of a matchiing option
        throw new Exception("Unknown option " + opt + " for type " + type);
    }


    private void printSolution() throws Exception {
        System.out.println("SUCCESS:");
        for (int s = 0; s < structNames.size(); s++) {
            String varName = structNames.get(s);
            ArrayList<StructInstance> instance = structs.get(s);
            for (int i = 0; i < instance.size(); i++) {
                StructInstance inst = instance.get(i);
                for (structure f : inst.structures) {
                    int definitionIndex = defNames.indexOf(f.type);
                    if (definitionIndex < 0) throw new Exception("Unknown type " + f.type);
                    String val = definitions.get(definitionIndex)[f.value];
                    System.out.println(varName + "[" + i + "]." + f.name + " = " + val);

                    //retrives all the data from the arraylist and prints it out
                }
                System.out.println();
            }
        }
    }
}
