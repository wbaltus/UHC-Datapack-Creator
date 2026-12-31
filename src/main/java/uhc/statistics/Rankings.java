package uhc.statistics;

import java.io.IOException;

/**
 * Writes the rankings for Reddit to a text file (Rankings.m).
 */
public class Rankings {

    public static void main(String[] args) throws IOException {
        StatData data = StatData.load(args);
        String season = data.seasons.get(data.seasons.size() - 1).name();
        StatData.writeOutput("RedditRankings" + season + ".txt", RedditText.redditText(data), " \n\n");
    }
}
