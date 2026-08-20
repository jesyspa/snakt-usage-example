package jesyspa.readonlyspine

import org.jetbrains.kotlin.formver.plugin.Unique

fun readonlySpineDemo() {
    // A unique list whose spine is fixed at construction: nothing else can
    // reach these nodes, and nothing can rewrite the chain.
    val frozen: @Unique RoNode? = listOfValues(listOf(1, 2, 3))
    println("length: " + length(frozen))
    println("contains 2: " + contains(frozen, 2))

    // The payloads are still ours to change, through the same borrowed walk.
    incrementValues(frozen)
    println("incremented: " + valuesOf(frozen))

    // Reversal has to copy: the source is only borrowed, and it survives.
    val reversed: @Unique RoNode? = copyReversed(frozen)
    println("original: " + valuesOf(frozen))
    println("reversed copy: " + valuesOf(reversed))
}
