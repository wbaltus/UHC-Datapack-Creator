package uhc.core.rules;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * The scores of the two control points. It only has simple fields, so that it can be saved.
 */
public final class ControlPoints {

    /** Something that has to be announced or shown. Control points are numbered 1 and 2. */
    public sealed interface Event {
        record Attacked(int point, Team team) implements Event {}
        record Abandoned(int point, Team team) implements Event {}
        /** A team reached a perk, numbered from 1. */
        record PerkReached(Team team, int perk) implements Event {}
        record SecondOpened() implements Event {}
        record Captured() implements Event {}
    }

    private static final class Point {
        private Map<Team, Integer> scores = new TreeMap<>();
        private Set<Team> present = EnumSet.noneOf(Team.class);
        private Team leader;
        private int record;
    }

    private final Point first = new Point();
    private final Point second = new Point();
    private Map<Team, Integer> totals = new TreeMap<>();
    private Map<Team, Integer> perks = new TreeMap<>();
    private boolean secondOpen;
    private boolean captured;

    /**
     * Updates the scores. Call this every second after the first control point has opened.
     *
     * @param onFirst  the teams with living players on the first control point.
     * @param onSecond the teams with living players on the second one. Ignored until it opens.
     * @param living   the teams with living players anywhere.
     */
    public List<Event> tick(GameConfig config, Set<Team> onFirst, Set<Team> onSecond, Set<Team> living) {
        final List<Event> events = new ArrayList<>();
        update(1, first, onFirst, config.controlPointRates().get(0), events);
        if (secondOpen) {
            update(2, second, onSecond, config.controlPointRates().get(1), events);
        }

        // Records, victory and perks use the totals of the previous second, like the datapack did.
        final int highest = highestTotal();
        if (!captured && highest >= config.winningScore()) {
            captured = true;
            events.add(new Event.Captured());
        }
        for (Team team : Team.values()) {
            while (living.contains(team) && perkOf(team) < config.perkScores().size()
                    && total(team) >= config.perkScores().get(perkOf(team))) {
                perks.merge(team, 1, Integer::sum);
                events.add(new Event.PerkReached(team, perkOf(team)));
            }
        }

        for (Team team : Team.values()) {
            final int total = first.scores.getOrDefault(team, 0) + second.scores.getOrDefault(team, 0);
            if (total > 0) totals.put(team, total);
        }
        if (!secondOpen && highestTotal() >= config.secondPointScore()) {
            secondOpen = true;
            events.add(new Event.SecondOpened());
        }
        return events;
    }

    private void update(int number, Point point, Set<Team> present, int rate, List<Event> events) {
        if (present.size() == 1) {
            point.scores.merge(present.iterator().next(), rate, Integer::sum);
        }
        for (Team team : Team.values()) {
            final boolean here = present.contains(team);
            final boolean wasHere = point.present.contains(team);
            if (here && !wasHere) events.add(new Event.Attacked(number, team));
            if (!here && wasHere) events.add(new Event.Abandoned(number, team));
            if (here && total(team) > point.record) {
                point.leader = team;
                point.record = total(team);
            }
        }
        point.present = EnumSet.noneOf(Team.class);
        point.present.addAll(present);
    }

    /** @return the teams with enough points to win, in team order. */
    public List<Team> winners(GameConfig config) {
        return totals.entrySet().stream()
                .filter(entry -> entry.getValue() >= config.winningScore())
                .map(Map.Entry::getKey).sorted().toList();
    }

    /** @return the score of a team on both control points. */
    public int total(Team team) {
        return totals.getOrDefault(team, 0);
    }

    /** @return the last perk of a team, or 0. */
    public int perkOf(Team team) {
        return perks.getOrDefault(team, 0);
    }

    /** @return the team whose color a control point has, or {@code null}. */
    public Team leader(int point) {
        return point(point).leader;
    }

    /** @return the score that the boss bar of a control point shows. */
    public int record(int point) {
        return point(point).record;
    }

    public boolean isSecondOpen() {
        return secondOpen;
    }

    private Point point(int number) {
        return switch (number) {
            case 1 -> first;
            case 2 -> second;
            default -> throw new IllegalArgumentException("There is no control point " + number + ".");
        };
    }

    private int highestTotal() {
        return totals.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    }
}
