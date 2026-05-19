package me.spencernold.associator.database;

public class Tag<V> {

    private final String name;
    private final Type type;

    public Tag(String name, Type type) {
        this.name = name;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public Type getType() {
        return type;
    }

    public enum Type {

        NULL("NULL"),
        TEXT("TEXT"),
        REAL("REAL"),
        INTEGER("INTEGER"),
        BLOB("BLOB");

        private final String sql;

        Type(String sql) {
            this.sql = sql;
        }

        public String getQueryValue() {
            return sql;
        }

        @Override
        public String toString() {
            return getQueryValue();
        }
    }
}
