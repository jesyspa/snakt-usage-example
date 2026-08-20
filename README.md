# SnaKt usage example

A small Gradle project that applies the [SnaKt](https://github.com/JetBrains/SnaKt)
compiler plugin, for trying the plugin out the way a user of it would.

## Building

The plugin is consumed from `mavenLocal`, so publish it from a SnaKt checkout
first:

    ./gradlew publishToMavenLocal    # in the SnaKt repo

then, here:

    ./gradlew build

## What the plugin is asked to do

    formver {
        checkUniqueness(true)
        checkLocality(true)
    }

Both checks are off by default. With them on, the `@Unique` and `@Borrowed`
annotations in the sources are enforced at compile time.

## Contents

`src/main/kotlin/mutablespine` — a linked list whose spine is unique and
reassignable: length, sum, contains, push front, detach head, value map, and
in-place reversal.

`src/main/kotlin/readonlyspine` — the same list with `val next`, so the chain is
fixed once built and only the payloads are mutable. Reversal copies rather than
rewrites.

Every algorithm is recursive. A loop is the idiomatic shape for most of them,
but the checker rejects it: advancing a cursor with `current = current.next`
moves the unique `next` field out of the node the cursor points at, and the
state joined at the loop head keeps it moved, so the next iteration reads a
moved reference. Each recursive call instead borrows the node it is handed and
restores it on return, which leaves the caller's list intact.
