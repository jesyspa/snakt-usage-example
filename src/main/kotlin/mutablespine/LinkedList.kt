package jesyspa.mutablespine

import org.jetbrains.kotlin.formver.plugin.AlwaysVerify
import org.jetbrains.kotlin.formver.plugin.Borrowed
import org.jetbrains.kotlin.formver.plugin.Unique
import org.jetbrains.kotlin.formver.plugin.postconditions

// A singly-linked list whose spine is unique: every node is reachable through
// exactly one `next`, so a holder of the head is the only route to the whole
// list. `value` is plain data and is not tracked.
//
// Every algorithm here is recursive. A loop is the idiomatic shape for most of
// them, but the checker rejects it: advancing a cursor with
// `current = current.next` moves the unique `next` field out of the node the
// cursor points at, and the state joined at the loop head keeps that field
// moved, so the following iteration reads a moved reference. Recursion has no
// such join -- each call borrows the node it is handed and restores it on
// return, so the caller's list survives the walk intact.
class Node(var value: Int, var next: @Unique Node?)

// Traversals take the list `@Borrowed`: they read it and hand it back, so the
// caller keeps its handle on the list.

// The one place where a Viper specification and the uniqueness annotations
// currently compose: a postcondition that does not mention the borrowed
// parameter. Naming `list` inside the block is rejected with an argument
// locality mismatch, since a contract is checked in the global heap and a
// borrowed reference is local, so `(list == null) implies (res == 0)` -- the
// spec worth having -- cannot be stated here.
@AlwaysVerify
fun length(list: @Borrowed Node?): Int {
    postconditions<Int> { res -> res >= 0 }
    return if (list == null) 0 else 1 + length(list.next)
}

fun sum(list: @Borrowed Node?): Int =
    if (list == null) 0 else list.value + sum(list.next)

fun contains(list: @Borrowed Node?, value: Int): Boolean =
    if (list == null) false
    else if (list.value == value) true
    else contains(list.next, value)

// Payload updates also go through a borrowed spine: `value` is not unique, so
// writing it disturbs nothing the walk depends on.

fun mapValues(list: @Borrowed Node?, f: (Int) -> Int) {
    if (list == null) return
    list.value = f(list.value)
    mapValues(list.next, f)
}

fun incrementValues(list: @Borrowed Node?) = mapValues(list) { value -> value + 1 }

// Building a new list needs no access to the old one's spine, so the source is
// borrowed and the result is a fresh unique list.
fun copyMapped(list: @Borrowed Node?, f: (Int) -> Int): @Unique Node? =
    if (list == null) null else Node(f(list.value), copyMapped(list.next, f))

// Restructuring takes the list `@Unique`: the caller gives up its handle and
// gets a new one back.

fun pushFront(list: @Unique Node?, value: Int): @Unique Node = Node(value, list)

// The head is dropped rather than returned: reading `list.next` moves the tail
// out of the head, which leaves the head holding a moved reference, and the
// checker rejects handing that back to the caller.
fun detachHead(list: @Unique Node): @Unique Node? = list.next

// Reversal rewrites the spine in place, so it consumes the list and returns the
// new head. The iterative form of this loop -- writing the previous node into
// the field just read -- does not merely fail the check: it does not terminate,
// so the recursive form is the only one available.
fun reverse(list: @Unique Node?): @Unique Node? = reverseOnto(list, null)

private fun reverseOnto(list: @Unique Node?, reversed: @Unique Node?): @Unique Node? {
    if (list == null) return reversed
    val rest: @Unique Node? = list.next
    list.next = reversed
    return reverseOnto(rest, list)
}

fun listOfValues(values: List<Int>): @Unique Node? {
    var list: @Unique Node? = null
    for (value in values.reversed()) {
        list = pushFront(list, value)
    }
    return list
}

fun valuesOf(list: @Borrowed Node?): List<Int> =
    if (list == null) emptyList() else listOf(list.value) + valuesOf(list.next)
