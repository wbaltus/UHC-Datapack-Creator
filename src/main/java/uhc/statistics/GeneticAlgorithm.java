package uhc.statistics;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * Minimizes a function of integers between 1 and a maximum, subject to constraints. Replaces ga of MATLAB's Global
 * Optimization Toolbox, with the same population size, selection, constraint penalty and stopping criteria.
 */
public class GeneticAlgorithm {

    public enum Phase {INIT, ITERATION, DONE}

    /** Is informed of the best composition after each generation. */
    public interface Listener {
        void update(Phase phase, int[] best);
    }

    private static final double CROSSOVER_FRACTION = 0.8;
    private static final double ELITE_FRACTION = 0.05;
    private static final int MAX_STALL_GENERATIONS = 50;
    private static final double FUNCTION_TOLERANCE = 1e-6;
    private static final double CONSTRAINT_TOLERANCE = 1e-3;

    private final ToDoubleFunction<int[]> objective;
    private final Function<int[], double[]> constraints;
    private final int variables;
    private final int maximum;
    private final Random random;
    private final Listener listener;

    /**
     * @param constraints violated for each returned value that is larger than 0
     * @param listener    may be null
     */
    public GeneticAlgorithm(ToDoubleFunction<int[]> objective, Function<int[], double[]> constraints, int variables,
                            int maximum, Random random, Listener listener) {
        this.objective = objective;
        this.constraints = constraints;
        this.variables = variables;
        this.maximum = maximum;
        this.random = random;
        this.listener = listener;
    }

    private static class Individual {
        int[] genes;
        double objective;
        double violation;
    }

    /** Solutions within the constraints always come first, others are compared by the size of their violation. */
    private static final Comparator<Individual> BEST_FIRST = Comparator
            .comparingDouble((Individual individual) -> individual.violation)
            .thenComparingDouble(individual -> individual.objective);

    public int[] run(int[] initial) {
        int populationSize = Math.max(Math.min(10 * variables, 100), 40);
        int eliteCount = Math.max((int) (ELITE_FRACTION * populationSize), 1);
        int crossoverCount = (int) Math.round(CROSSOVER_FRACTION * (populationSize - eliteCount));

        Individual[] population = new Individual[populationSize];
        population[0] = evaluate(initial.clone());
        for (int i = 1; i < populationSize; i++) {
            population[i] = evaluate(random.ints(variables, 1, maximum + 1).toArray());
        }
        Arrays.sort(population, BEST_FIRST);
        notifyListener(Phase.INIT, population[0]);

        int stall = 0;
        for (int generation = 0; generation < 100 * variables && stall < MAX_STALL_GENERATIONS; generation++) {
            Individual[] next = Arrays.copyOf(population, populationSize);
            for (int i = eliteCount; i < populationSize; i++) {
                int[] genes = i < eliteCount + crossoverCount ? crossover(select(population), select(population)) : mutate(select(population));
                next[i] = evaluate(genes);
            }
            Arrays.sort(next, BEST_FIRST);
            boolean improved = population[0].violation - next[0].violation > FUNCTION_TOLERANCE
                    || next[0].violation <= population[0].violation && population[0].objective - next[0].objective > FUNCTION_TOLERANCE;
            stall = improved ? 0 : stall + 1;
            population = next;
            notifyListener(Phase.ITERATION, population[0]);
        }
        notifyListener(Phase.DONE, population[0]);
        return population[0].genes;
    }

    private Individual evaluate(int[] genes) {
        Individual individual = new Individual();
        individual.genes = genes;
        individual.objective = objective.applyAsDouble(genes);
        for (double constraint : constraints.apply(genes)) {
            if (constraint > CONSTRAINT_TOLERANCE) individual.violation += constraint;
        }
        return individual;
    }

    /** Binary tournament. */
    private int[] select(Individual[] population) {
        // The population is sorted, so the lowest index wins
        return population[Math.min(random.nextInt(population.length), random.nextInt(population.length))].genes;
    }

    private int[] crossover(int[] parent1, int[] parent2) {
        int[] child = parent1.clone();
        for (int i = 0; i < variables; i++) {
            if (random.nextBoolean()) child[i] = parent2[i];
        }
        return child;
    }

    /** Swaps two values, which keeps the team sizes intact, or changes a single one. */
    private int[] mutate(int[] parent) {
        int[] child = parent.clone();
        int first = random.nextInt(variables);
        if (random.nextBoolean()) {
            int second = random.nextInt(variables);
            child[first] = parent[second];
            child[second] = parent[first];
        } else {
            child[first] = random.nextInt(maximum) + 1;
        }
        return child;
    }

    private void notifyListener(Phase phase, Individual best) {
        if (listener != null) listener.update(phase, best.genes.clone());
    }
}
