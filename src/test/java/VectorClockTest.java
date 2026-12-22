public class VectorClockTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        var zero=new VectorClock();
        var a=zero.tick("A"); var b=zero.tick("B");
        check(a.compare(b)==VectorClock.Order.CONCURRENT);
        var c=b.receive("B",a);
        check(a.compare(c)==VectorClock.Order.BEFORE);
        check(c.compare(a)==VectorClock.Order.AFTER);
        check(a.merge(b).compare(b.merge(a))==VectorClock.Order.EQUAL);
        check(a.merge(a).compare(a)==VectorClock.Order.EQUAL);
        check(a.merge(b).merge(c).compare(a.merge(b.merge(c)))==VectorClock.Order.EQUAL);
        check(c.snapshot().get("B")==2);
        check(zero.snapshot().isEmpty());
        System.out.println("VectorClockTest OK");
    }
}
