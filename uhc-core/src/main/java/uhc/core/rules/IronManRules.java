package uhc.core.rules;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Finds the iron man: the last player without damage. */
public final class IronManRules {

    private IronManRules() {}

    /** @return the iron man, if only one player has no damage. */
    public static <T> Optional<T> duringMatch(Collection<T> undamaged) {
        return undamaged.size() == 1 ? Optional.of(undamaged.iterator().next()) : Optional.empty();
    }

    /** @return everybody to announce after a victory: all players without damage, or else the one that was found before. */
    public static <T> List<T> afterVictory(Collection<T> undamaged, Optional<T> ironMan) {
        return undamaged.isEmpty() ? ironMan.stream().toList() : List.copyOf(undamaged);
    }
}
