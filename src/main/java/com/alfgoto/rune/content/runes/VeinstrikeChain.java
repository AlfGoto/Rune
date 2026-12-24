package com.alfgoto.rune.content.runes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.Function;

/** Who a Veinstrike reaches, ring after ring. Plain rules: no Bukkit. */
final class VeinstrikeChain {

    /** {@code to} is reached from {@code from}. Ring 1 is linked to the first one, ring 2 to ring 1... */
    record Link<T>(T from, T to, int ring) {}

    private VeinstrikeChain() {}

    /**
     * The links from {@code first}, nearest ring first. At most {@code most} are reached, {@code first} included.
     *
     * @param linked the ones linked to one of them, nearest first
     */
    static <T> List<Link<T>> spread(T first, int most, Function<T, List<T>> linked) {
        List<Link<T>> links = new ArrayList<>();
        Set<T> reached = new HashSet<>();
        reached.add(first);
        Queue<Link<T>> open = new ArrayDeque<>();
        open.add(new Link<>(first, first, 0));
        while (!open.isEmpty() && reached.size() < most) {
            Link<T> at = open.remove();
            for (T next : linked.apply(at.to())) {
                if (reached.size() >= most) {
                    break;
                }
                if (reached.add(next)) {
                    Link<T> link = new Link<>(at.to(), next, at.ring() + 1);
                    links.add(link);
                    open.add(link);
                }
            }
        }
        return links;
    }
}
