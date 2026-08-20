package jesyspa.readonlyspine

import org.jetbrains.kotlin.formver.plugin.AlwaysVerify
import org.jetbrains.kotlin.formver.plugin.Borrowed
import org.jetbrains.kotlin.formver.plugin.Unique
import org.jetbrains.kotlin.formver.plugin.postconditions

// The same list with a spine that cannot be reassigned: `next` is a `val`, so
// the chain is fixed once it is built and only the payload is mutable.
//
// Uniqueness and immutability answer different halves of the same question. The
// `val` spine says the shape a holder walks will not change under it; the
// `@Unique` says nobody else can reach that shape or the values hanging off it.
// Together they give a list whose values cannot change behind the holder's
// back: the only way to a node's `value` is through the one handle that owns
// the head.
//
// A `val` spine buys the loop form nothing. Advancing a cursor still moves
// `next` out of the node the cursor points at, and the loop-head join still
// keeps it moved, exactly as for a mutable spine. The recursive forms below are
// the ones that check.
class RoNode(var value: Int, val next: @Unique RoNode?)

// Traversals borrow the spine and give it back.

// The one place where a Viper specification and the uniqueness annotations
// currently compose: a postcondition that does not mention the borrowed
// parameter. Naming `list` inside the block is rejected with an argument
// locality mismatch, since a contract is checked in the global heap and a
// borrowed reference is local, so `(list == null) implies (res == 0)` -- the
// spec worth having -- cannot be stated here.
@AlwaysVerify
fun length(list: @Borrowed RoNode?): Int {
    postconditions<Int> { res -> res >= 0 }
    return if (list == null) 0 else 1 + length(list.next)
}

fun sum(list: @Borrowed RoNode?): Int =
    if (list == null) 0 else list.value + sum(list.next)

fun contains(list: @Borrowed RoNode?, value: Int): Boolean =
    if (list == null) false
    else if (list.value == value) true
    else contains(list.next, value)

// Payloads stay mutable through the borrowed spine: `val next` freezes the
// shape, not the contents.

fun mapValues(list: @Borrowed RoNode?, f: (Int) -> Int) {
    if (list == null) return
    list.value = f(list.value)
    mapValues(list.next, f)
}

fun incrementValues(list: @Borrowed RoNode?) = mapValues(list) { value -> value + 1 }

// Construction is the only way to shape the spine, so push front is a
// constructor call and detaching the head is a field read that consumes it.

fun pushFront(list: @Unique RoNode?, value: Int): @Unique RoNode = RoNode(value, list)

fun detachHead(list: @Unique RoNode): @Unique RoNode? = list.next

// With no writable `next` there is no in-place reversal: the reversed list is
// built as a copy, which leaves the source list borrowed and intact. The
// accumulator holds the part already reversed and becomes the tail of each new
// node.
fun copyReversed(list: @Borrowed RoNode?): @Unique RoNode? = copyReversedOnto(list, null)

private fun copyReversedOnto(list: @Borrowed RoNode?, reversed: @Unique RoNode?): @Unique RoNode? =
    if (list == null) reversed else copyReversedOnto(list.next, RoNode(list.value, reversed))

fun copyMapped(list: @Borrowed RoNode?, f: (Int) -> Int): @Unique RoNode? =
    if (list == null) null else RoNode(f(list.value), copyMapped(list.next, f))

fun listOfValues(values: List<Int>): @Unique RoNode? {
    var list: @Unique RoNode? = null
    for (value in values.reversed()) {
        list = pushFront(list, value)
    }
    return list
}

fun valuesOf(list: @Borrowed RoNode?): List<Int> =
    if (list == null) emptyList() else listOf(list.value) + valuesOf(list.next)
