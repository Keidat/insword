package saint;

import java.util.UUID;

final class Combat {
    record Buff(String name, int strength, int speed, int seconds) {}
    private static final Buff[] BUFFS = {
        null, new Buff("거기까지 하지",1,1,5),
        new Buff("마지막 기회야",3,2,7), new Buff("더 이상은 못 참아",5,3,10)
    };
    int patience;
    long guardEnd, guardReady, letterReady, markEnd, recharge;
    UUID target;
    int charges = 2;

    boolean guard(long now, int duration) {
        if (now < guardReady) return false;
        guardEnd = now + duration;
        guardReady = now + 200;
        return true;
    }

    boolean block(long now) {
        if (now >= guardEnd) return false;
        guardEnd = 0;
        patience = Math.min(3, patience + 1);
        return true;
    }

    Buff consume() {
        Buff buff = BUFFS[patience];
        patience = 0;
        return buff;
    }

    void refill(long now) {
        while (charges < 2 && now >= recharge) {
            charges++;
            recharge += 100;
        }
    }

    boolean dash(long now) {
        refill(now);
        if (charges == 0) return false;
        if (charges-- == 2) recharge = now + 100;
        return true;
    }

    static String timer(long end, long now) {
        long remaining = end - now;
        return remaining <= 0 ? "" : " " + ((remaining+19)/20) + "초";
    }

    String status(long now) {
        String focus = charges < 2 ? "  집중"+timer(recharge,now) : "";
        String guard = now < guardEnd ? "  ⚔ 방어 중" : now < guardReady ? "  패링"+timer(guardReady,now) : "";
        String letter = now < markEnd ? "  결투"+timer(markEnd,now)
            : now < letterReady ? "  간찰"+timer(letterReady,now) : "";
        return focus + guard + letter;
    }

    void unmark(UUID id) {
        if (id.equals(target)) {
            target = null;
            markEnd = 0;
        }
    }

    double multiplier(UUID victim, long now) {
        return now < markEnd && victim.equals(target) ? 1.5 : 1;
    }
}
