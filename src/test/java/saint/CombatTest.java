package saint;
import java.util.UUID;

public class CombatTest {
    public static void main(String[] args) {
        Combat c = new Combat();
        assert c.dash(0) && c.dash(1) && !c.dash(99);
        c.refill(100);
        assert c.charges==1;
        c.refill(200);
        assert c.charges==2;
        assert c.guard(0,10) && !c.block(10) && !c.guard(199,10);
        long t=200;
        for (int n=1;n<=4;n++) {
            for (int i=0;i<n;i++,t+=200) {
                assert c.guard(t,10) && c.block(t+9) && !c.block(t+9);
            }
            int level=Math.min(n,3);
            Combat.Buff buff=c.consume();
            assert buff.strength()==level*2-1 && buff.speed()==level;
            assert buff.seconds()==new int[]{0,5,7,10}[level];
            assert c.consume()==null;
        }
        c.target=UUID.randomUUID();
        c.markEnd=300;
        assert c.multiplier(c.target,299)==1.5 && c.multiplier(c.target,300)==1;
        assert c.multiplier(UUID.randomUUID(),1)==1;
        assert c.status(299).contains("결투 1초");
        assert !c.status(300).contains("결투");
        assert Combat.timer(21,0).equals(" 2초");
        c.unmark(UUID.randomUUID());
        assert c.multiplier(c.target,100)==1.5;
        UUID old = c.target;
        c.unmark(old);
        assert c.multiplier(old,100)==1;
        System.out.println("Combat tests passed");
    }
}
