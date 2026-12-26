package glassjava;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Variables of one scope (the global program, or one method call). */
public class SymbolTable {
    public static class Symbol {
        private final Type type;
        private Object value;

        private Symbol(Type type) { this.type = type; }
        public Type type() { return type; }
        public Object value() { return value; }

        /** Stores a value, widening int to double when the variable is a double. */
        public void setValue(Object newValue) {
            value = Values.convert(newValue, type);
        }
    }

    private final Map<String, Symbol> symbols = new HashMap<>();

    public Symbol declare(String name, Type type) {
        Symbol symbol = new Symbol(type);
        symbols.put(name, symbol);
        return symbol;
    }

    public Symbol lookup(String name) { return symbols.get(name); }

    /** The names declared right now; used to remember where a block started. */
    public Set<String> names() { return new HashSet<>(symbols.keySet()); }

    /** Forgets everything declared after names() was taken (end of a block). */
    public void keepOnly(Set<String> names) { symbols.keySet().retainAll(names); }
}
