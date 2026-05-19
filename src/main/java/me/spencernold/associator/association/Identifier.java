package me.spencernold.associator.association;

import me.spencernold.associator.database.Tag;

public abstract class Identifier<T> {

    private final Tag<T> tag;

    public Identifier(Tag<T> tag) {
        this.tag = tag;
    }

    public Tag<T> getTag() {
        return tag;
    }

    public abstract T decode(Object object);
    public abstract Object encode(T value);
}
