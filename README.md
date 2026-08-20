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

## What is checked, and what is proved

Uniqueness and locality violations are compile errors: a read of a moved
reference, a `@Unique` argument passed twice, a borrowed reference escaping.
That discipline is what these examples establish for every function here --
each `@Unique` handle is the only route to its nodes, and each `@Borrowed`
walk hands the list back intact.

Viper verification is separate and runs for functions carrying a contract or
`@AlwaysVerify`. Its failures are reported as *warnings*, so a green build is
not by itself evidence that a specification holds -- read the output. Gradle's
incremental compilation only re-reports diagnostics for files it recompiled;
`./gradlew clean build` shows all of them.

`length` carries the one specification that currently composes with the
uniqueness annotations: `postconditions<Int> { res -> res >= 0 }`. A
postcondition may not mention a `@Borrowed` or `@Unique` parameter -- contracts
are checked in the global heap, those references are local, and the mismatch is
an error -- so the specifications worth having, such as `(list == null) implies
(res == 0)`, cannot be stated about these functions. Two further limits sit
behind that one: a postcondition on a function returning `@Unique` crashes the
plugin, and a recursive `@Pure` function such as `length` cannot be referenced
from a contract at all, because Viper demands a `decreases` clause that has no
surface syntax here. Structural specifications -- that `reverse` reverses, that
`contains` agrees with membership -- are out of reach until those lift.

Every algorithm is recursive. A loop is the idiomatic shape for most of them,
but the checker rejects it: advancing a cursor with `current = current.next`
moves the unique `next` field out of the node the cursor points at, and the
state joined at the loop head keeps it moved, so the next iteration reads a
moved reference. Each recursive call instead borrows the node it is handed and
restores it on return, which leaves the caller's list intact.
