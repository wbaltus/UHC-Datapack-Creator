package uhc.tools;

import uhc.core.data.CommunityFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/** Everything that is done between seasons: creating teams, and calculating ranks and statistics. */
public final class Main {

    private static final String HELP = """
            Use one of these commands:
              teams                Create teams, and answer a few questions
              teams auto [save]    Create teams with the suggested size. With save, playerConnections.txt is updated
              read-log [folder] [season]
                                   Make the results of a season from the server log. Without a folder, run/logs is used
              add-season <file>    Add these results to all files, after you checked them
              add-rank <file>      Add the results of a season, and calculate the new ranks. Only changes the statistics
              update-stats         Calculate all statistics again from the files in Seasons, after a correction in one of them
              rankings [data]      Write the rankings for Reddit. With [data], to Statistics/Output instead of Reddit/rankings.md
              pages                Write the pages with statistics for GitHub again, after a change in the texts for Reddit
              export [data]        Write the statistics to text files
              chart <name> [data]  Show a chart: ranks, scores, players or connections
            [data] is the name of a file in Statistics, such as DataS61. Without it, the latest season is used.""";

    private Main() {}

    public static void main(String[] arguments) {
        try {
            run(arguments);
        } catch (IOException | IllegalArgumentException | IllegalStateException e) {
            System.err.println(e.getMessage());
            System.exit(1);
        }
    }

    static void run(String... arguments) throws IOException {
        final List<String> rest = Arrays.asList(arguments).subList(Math.min(1, arguments.length), arguments.length);
        switch (arguments.length == 0 ? "" : arguments[0]) {
            case "teams" -> createTeams(rest);
            case "read-log" -> readLog(rest);
            case "add-season" -> addSeason(rest, new Scanner(System.in));
            case "add-rank" -> addRank(rest);
            case "update-stats" -> updateStats();
            case "rankings" -> {
                final StatData data = load(rest, 0);
                final Path target = rest.isEmpty() ? new RedditFiles(StatData.COMMUNITY_FOLDER).rankings()
                        : StatData.OUTPUT_FOLDER.resolve("rankings" + data.seasons.getLast().name() + ".md");
                final String text = RedditText.post(data);
                StatData.writeLines(target, List.of(text), "");
                System.out.println("Saved " + target + ", with " + RedditFiles.describeLength(text) + ".");
            }
            case "pages" -> {
                final StatsPost post = new RedditFiles(StatData.COMMUNITY_FOLDER).readStats();
                for (Map.Entry<Path, String> page : StatsPages.write(StatData.COMMUNITY_FOLDER, post, StatData.loadLatest()).entrySet()) {
                    StatData.writeLines(page.getKey(), List.of(page.getValue()), "");
                    System.out.println("Saved " + page.getKey());
                }
            }
            case "export" -> {
                final StatData data = load(rest, 0);
                StatData.writeOutput("playerData.txt", ExportPlayerData.lines(data), " \n");
                StatData.writeOutput("seasonData.txt", ExportSeasonData.lines(data), " \n");
                StatData.writeOutput("playerConnections.txt", ExportPlayerConnectivityData.lines(data), " \n");
            }
            case "chart" -> showChart(rest);
            default -> System.out.println(HELP);
        }
    }

    private static StatData load(List<String> arguments, int index) throws IOException {
        return arguments.size() > index ? StatData.load(arguments.get(index)) : StatData.loadLatest();
    }

    private static PreviousNames previousNames(StatData data) throws IOException {
        return PreviousNames.read(new CommunityFiles(StatData.COMMUNITY_FOLDER), data);
    }

    private static void createTeams(List<String> arguments) throws IOException {
        final CommunityFiles files = new CommunityFiles(StatData.COMMUNITY_FOLDER);
        final TeamGenerator generator = new TeamGenerator(files, StatData.loadLatest());
        if (arguments.contains("auto")) {
            generator.runAutomatic(arguments.contains("save"));
        } else {
            final LiveTeamView view = new LiveTeamView();
            try {
                generator.runInteractive(new Scanner(System.in), view);
                view.releaseForeground();
            } catch (IOException | RuntimeException e) {
                view.close();
                throw e;
            }
        }
        System.out.println("The teams are saved in " + files.folder().resolve("teams.txt") + ". Use /uhc teams in the game.");
    }

    /** Writes a file with everything that is known about a season, so that somebody can correct it. */
    private static void readLog(List<String> arguments) throws IOException {
        final Path folder = Path.of(arguments.isEmpty() ? "run/logs" : arguments.getFirst());
        final String season = arguments.size() > 1 ? "S" + arguments.get(1).replaceFirst("^S", "") : null;
        final List<MatchLogReader.Match> all = MatchLogReader.read(folder);
        final MatchLogReader.Match match = MatchLogReader.choose(all, season);
        final Path target = StatData.COMMUNITY_FOLDER.resolve("Seasons").resolve(match.report().season + ".txt");
        if (Files.exists(target)) {
            throw new IOException(target + " already exists. Remove it first if you want to lose your corrections.");
        }
        MatchLogReader.findNewPlayers(match.report(), StatData.loadLatest(), new CommunityFiles(StatData.COMMUNITY_FOLDER).readPlayers());
        StatData.writeLines(target, match.report().toLines(match.notes()), "\n");

        System.out.println("The logs contain " + all.size() + " match(es). This is the one of " + match.report().date + ":");
        printResults(match.report());
        match.notes().values().forEach(System.out::println);
        if (!match.decided()) System.out.println("Check this: the log has no victory. Change victory:none if somebody won.");
        System.out.println("Check and correct " + target + ". Then use add-season " + target.toString().replace('\\', '/'));
    }

    static void printResults(SeasonReport report) {
        System.out.println("Winner: " + (report.winners().isEmpty() ? "nobody" : report.winner + (report.captured ? ", with the Control Point" : "")));
        if (!report.rules.format().isEmpty()) System.out.println("Rules: " + String.join(", ", report.rules.format()));
        System.out.println("Traitors: " + (report.traitors.isEmpty() ? "none" : String.join(", ", report.traitors)));
        System.out.println("Iron man: " + (report.ironMen.isEmpty() ? "unknown" : String.join(", ", report.ironMen)));
        if (!report.newPlayers.isEmpty()) System.out.println("New players: " + String.join(", ", report.newPlayers));
        report.toResults().results().stream().sorted(Comparator.comparingInt(SeasonResults.Result::position)).forEach(result ->
                System.out.printf("%3d %-17s %-10s %d kill(s)%s%n", result.position(), result.name(), result.team(), result.kills(),
                        result.won() ? ", won" : ""));
    }

    static void addSeason(List<String> arguments, Scanner answers) throws IOException {
        if (arguments.isEmpty()) {
            throw new IllegalArgumentException("Use add-season <file>, with a file that was made with read-log.");
        }
        final StatData data = StatData.loadLatest();
        final SeasonReport report = SeasonReport.read(Path.of(arguments.getFirst()), previousNames(data));
        final SeasonUpdate update = new SeasonUpdate(StatData.COMMUNITY_FOLDER, data, report);
        System.out.println("Results of " + report.season + ", " + report.date + ":");
        printResults(report);
        update.warnings().forEach(warning -> System.out.println("Warning: " + warning));
        System.out.println("These files will change:");
        update.files().forEach(file -> System.out.println("  " + file));
        System.out.println("Save the changes? (y/n)");
        if (!answers.hasNextLine() || !answers.nextLine().trim().equalsIgnoreCase("y")) {
            System.out.println("Nothing is changed.");
            return;
        }
        update.save();
        System.out.println("The season is added. Copy these texts to Reddit:");
        for (Path file : update.redditFiles()) {
            System.out.println("  " + file + ": " + RedditFiles.describeLength(Files.readString(file)));
        }
    }

    private static void updateStats() throws IOException {
        final StatsUpdate update = new StatsUpdate(StatData.COMMUNITY_FOLDER);
        final List<Path> changed = update.changedFiles();
        update.save();
        System.out.println(changed.isEmpty() ? "All statistics are up to date." : "These files are changed:");
        changed.forEach(file -> System.out.println("  " + file));
    }

    private static void addRank(List<String> arguments) throws IOException {
        if (arguments.isEmpty()) {
            throw new IllegalArgumentException("Use add-rank <file>, with the results of the season.");
        }
        final StatData data = StatData.loadLatest();
        final SeasonResults results = SeasonResults.read(Path.of(arguments.getFirst()), previousNames(data));
        final Path target = StatData.DATA_FOLDER.resolve("Data" + results.season() + ".txt");
        if (Files.exists(target)) {
            throw new IOException(target + " already exists. Remove it first to calculate the season again.");
        }
        results.addTo(data);
        data.save(target);
        System.out.println("Saved " + target + ". The new ranks for players.txt:");
        data.players.stream().filter(player -> player.active && !Double.isNaN(player.rank))
                .sorted(Comparator.comparingDouble((StatPlayer player) -> player.rank).reversed())
                .forEach(player -> System.out.println(player.name + ": " + Math.round(player.rank)));
    }

    private static void showChart(List<String> arguments) throws IOException {
        final String name = arguments.isEmpty() ? "" : arguments.getFirst();
        final StatData data = load(arguments, 1);
        switch (name) {
            case "ranks" -> RankDisplay.create(data).show("Rank history");
            case "scores" -> ScoreStatistics.create(data).show("Score statistics");
            case "players" -> PlayersPerSeason.create(data).show("Players per season");
            case "connections" -> PlayerConnections.create(data).show("Player connections");
            default -> throw new IllegalArgumentException("Use chart with ranks, scores, players or connections.");
        }
    }
}
