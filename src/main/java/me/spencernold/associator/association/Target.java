package me.spencernold.associator.association;

import me.spencernold.associator.database.Tag;

public class Target<T> {

    private final Identifier<T> id;
    private final Tag[] targets;

    public Target(Identifier<T> id, Tag... targets) {
        this.id = id;
        this.targets = targets;
    }

    public Identifier<T> getId() {
        return id;
    }

    public Tag[] getTargets() {
        return targets;
    }
}
