# Vector Clock Engine

Wall-clock timestamps cannot reliably distinguish a newer update from two independent updates on different replicas. A vector clock captures what each replica has observed instead.

## An example with two writers

Two replicas start from the same empty clock. Both perform a local mutation while disconnected.

```text
Replica A          Replica B
    {}                 {}
     |                  |
   {A:1}   concurrent {B:1}
     |                  |
     +---- message ---->|
                     {A:1,B:2}
```

The first two updates are concurrent. After B receives A's event, it merges the counters by maximum and increments its own counter. A's earlier event now causally precedes B's receive event.

| A compared with B | Condition |
|:--|:--|
| BEFORE | Every A counter ≤ B and at least one is smaller |
| AFTER | Every A counter ≥ B and at least one is larger |
| EQUAL | All counters match |
| CONCURRENT | Some counters are smaller and some larger |

Absent replica IDs count as zero. The merge takes the component-wise maximum rather than summing counters, so duplicate clock merges are harmless. A receive is a separate causal event and does increment the local counter.

## API

```java
var a = new VectorClock().tick("A");
var b = new VectorClock().tick("B");
var afterReceive = b.receive("B", a);
System.out.println(a.compare(b));            // CONCURRENT
System.out.println(a.compare(afterReceive)); // BEFORE
```

The clock is immutable; a local update constructs a new snapshot, preserving the previous event's metadata. IDs are caller-supplied and should be stable per replica.

## Verification

The test exercises the four comparison relations, local increments, immutable snapshots, and merge commutativity, associativity and idempotence.

## Where it stops

Comparison and merge require O(r) time and memory for r replica IDs. The library does not implement replication, synchronisation, conflict resolution or removal of retired replicas. A vector clock identifies concurrent changes; it cannot decide which version of application data to keep.

## Build and test

Requires a JDK 17 or later. There are no external dependencies.

```bash
mkdir -p build
javac --release 17 -d build src/main/java/*.java src/test/java/*.java
java -cp build VectorClockTest
```

Run the example with `java -cp build VectorClock`.

Tested locally using OpenJDK 21 with Java 17 source/target settings.
