import java.util.*;

/** Immutable vector clock for causal comparison across named replicas. */
public final class VectorClock {
    public enum Order { BEFORE, AFTER, EQUAL, CONCURRENT }
    private final Map<String,Long> counters;
    public VectorClock() { counters=Map.of(); }
    private VectorClock(Map<String,Long> values) { counters=Map.copyOf(values); }
    public static VectorClock fromSnapshot(Map<String,Long> values) {
        var clean = new HashMap<String,Long>();
        values.forEach((id,value)->{
            if(id==null||id.isBlank()||value==null||value<0)throw new IllegalArgumentException("Invalid counter");
            if(value>0)clean.put(id,value);
        });
        return new VectorClock(clean);
    }
    @Override public boolean equals(Object other){return other instanceof VectorClock clock && counters.equals(clock.counters);}
    @Override public int hashCode(){return counters.hashCode();}
    private long get(String node) { return counters.getOrDefault(node,0L); }
    public Map<String,Long> snapshot() { return counters; }
    public VectorClock tick(String node) {
        if(node==null || node.isBlank()) throw new IllegalArgumentException("empty replica id");
        var next=new HashMap<>(counters);
        next.put(node,Math.incrementExact(get(node)));
        return new VectorClock(next);
    }
    public VectorClock merge(VectorClock other) {
        var next=new HashMap<>(counters);
        other.counters.forEach((id,value)->next.merge(id,value,Math::max));
        return new VectorClock(next);
    }
    public VectorClock receive(String localNode, VectorClock incoming) { return merge(incoming).tick(localNode); }
    public Order compare(VectorClock other) {
        var keys=new HashSet<>(counters.keySet());
        keys.addAll(other.counters.keySet());
        boolean less=false, greater=false;
        for(String key:keys) {
            less |= get(key)<other.get(key);
            greater |= get(key)>other.get(key);
            if(less&&greater)return Order.CONCURRENT;
        }
        if(less&&greater) return Order.CONCURRENT;
        if(less) return Order.BEFORE;
        if(greater) return Order.AFTER;
        return Order.EQUAL;
    }
    public String toString() { return new TreeMap<>(counters).toString(); }
    public static void main(String[] args) {
        var a=new VectorClock().tick("A");
        var b=new VectorClock().tick("B");
        var c=b.receive("B",a);
        System.out.println(a+" vs "+b+": "+a.compare(b));
        System.out.println("B receives A: "+c);
        System.out.println(a+" vs "+c+": "+a.compare(c));
    }
}
