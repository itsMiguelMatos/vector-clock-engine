import java.util.*;
public class CausalInboxTest {
    static void check(boolean ok) { if(!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        VectorClock a1 = new VectorClock().tick("A");
        var a = new CausalInbox.Event<>("A",a1,"a1");
        var b = new CausalInbox.Event<>("B",a1.tick("B"),"b1");
        var a2 = new CausalInbox.Event<>("A",b.clock().tick("A"),"a2");
        var inbox = new CausalInbox<String>(2);
        check(inbox.accept(a2).isEmpty());
        check(inbox.accept(b).isEmpty());
        check(inbox.accept(b).isEmpty() && inbox.pendingCount()==2);
        try { inbox.accept(new CausalInbox.Event<>("C",a2.clock().tick("C"),"c1")); throw new AssertionError(); }
        catch(IllegalStateException expected) {}
        check(inbox.accept(a).equals(List.of(a,b,a2)));
        check(inbox.pendingCount()==0 && inbox.accept(a2).isEmpty());
        check(inbox.checkpoint().equals(a2.clock()));
        check(new CausalInbox<String>(1,inbox.checkpoint()).accept(a).isEmpty());

        var random = new Random(18);
        var events = new ArrayList<CausalInbox.Event<Integer>>();
        var clock = new VectorClock();
        for(int i=0;i<100;i++){
            String sender="R"+(i%5);
            clock=clock.tick(sender);
            events.add(new CausalInbox.Event<>(sender,clock,i));
        }
        var expected=List.copyOf(events);
        Collections.shuffle(events,random);
        var receiver = new CausalInbox<Integer>(100);
        var received = new ArrayList<CausalInbox.Event<Integer>>();
        events.forEach(e->received.addAll(receiver.accept(e)));
        check(received.equals(expected));
        System.out.println("CausalInboxTest OK; 100 shuffled broadcasts");
    }
}
