package jesyspa.mutablespine

import org.jetbrains.kotlin.formver.plugin.Unique

fun mutableSpineDemo() {
    // Traversals borrow, so the list is still ours afterwards.
    var list: @Unique Node? = listOfValues(listOf(1, 2, 3))
    println("length: " + length(list))
    println("sum: " + sum(list))
    println("contains 2: " + contains(list, 2))

    incrementValues(list)
    println("incremented: " + valuesOf(list))

    val doubled: @Unique Node? = copyMapped(list) { value -> value * 2 }
    println("doubled copy: " + valuesOf(doubled))

    // Restructuring consumes: `list` is handed over, and what comes back is the
    // only handle on the spine from here on.
    list = pushFront(list, 0)
    list = reverse(list)
    println("reversed: " + valuesOf(list))

    // Detaching the head drops it and keeps the tail.
    val head: @Unique Node = list ?: return
    val tail: @Unique Node? = detachHead(head)
    println("tail: " + valuesOf(tail))
}
