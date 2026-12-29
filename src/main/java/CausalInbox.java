import java.util.*;

/**
 * In-memory causal delivery for broadcasts. Each sender increments its own
 * counter once per broadcast; receiving does not create a broadcast event.
 */
public final class CausalInbox<T> {
    public record Event<T>(String sender, VectorClock clock, T payload) {
        public Event {
            Objects.requireNonNull(clock);
            if(sender == null || sender.isBlank() || clock.snapshot().getOrDefault(sender,0L) < 1)
                throw new IllegalArgumentException("missing sender sequence");
        }
        public long sequence() { return clock.snapshot().get(sender); }
    }

    private record Identity(String sender, long sequence) {}
    private final int capacity;
    private final Map<Identity,Event<T>> pending = new LinkedHashMap<>();
    private VectorClock delivered;

    public CausalInbox(int capacity) { this(capacity, new VectorClock()); }

    public CausalInbox(int capacity, VectorClock checkpoint) {
        if(capacity < 1) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
        this.delivered = Objects.requireNonNull(checkpoint);
    }

    public synchronized VectorClock checkpoint() { return delivered; }
    public synchronized int pendingCount() { return pending.size(); }

    /**
     * Returns newly deliverable events in causal order. Duplicate deliveries return an empty list.
     * A full buffer still accepts an immediately deliverable event, which can unblock the queue.
     */
    public synchronized List<Event<T>> accept(Event<T> event) {
        Objects.requireNonNull(event);
        var id = new Identity(event.sender(),event.sequence());
        if(event.sequence() <= delivered.snapshot().getOrDefault(event.sender(),0L)) return List.of();
        var previous = pending.get(id);
        if(previous != null) {
            if(!previous.equals(event)) throw new IllegalArgumentException("conflicting pending event identity");
            return List.of();
        }
        var result = new ArrayList<Event<T>>();
        if(ready(event)) deliver(event,result);
        else {
            if(pending.size() >= capacity) throw new IllegalStateException("causal buffer full");
            pending.put(id,event);
            return List.of();
        }
        boolean moved;
        do {
            moved = false;
            for(var it = pending.values().iterator(); it.hasNext();) {
                Event<T> candidate = it.next();
                if(ready(candidate)) {
                    it.remove();
                    deliver(candidate,result);
                    moved = true;
                }
            }
        } while(moved);
        return List.copyOf(result);
    }

    private boolean ready(Event<T> event) {
        long seen = delivered.snapshot().getOrDefault(event.sender(),0L);
        if(seen == Long.MAX_VALUE || event.sequence() != seen + 1) return false;
        for(var entry:event.clock().snapshot().entrySet())
            if(!entry.getKey().equals(event.sender()) &&
                    entry.getValue() > delivered.snapshot().getOrDefault(entry.getKey(),0L)) return false;
        return true;
    }

    private void deliver(Event<T> event,List<Event<T>> result) {
        delivered = delivered.merge(event.clock());
        result.add(event);
    }
}
