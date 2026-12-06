package hu.nye.progtech.rushhour.ui.command;

import java.util.EnumSet;
import java.util.List;
import java.util.regex.Matcher;

import hu.nye.progtech.rushhour.persistence.PlayerStats;

/** scores - a legtöbb győzelemmel rendelkező játékosok ranglistája. */
public class ScoresCommand extends Command {

    private static final int TOP_PLAYERS = 10;

    public ScoresCommand() {
        super("scores", "scores", "a legtöbbet nyerő játékosok ranglistája", "^scores$",
                EnumSet.allOf(GamePhase.class));
    }

    @Override
    public void execute(GameContext context, Matcher matcher) {
        List<PlayerStats> players = context.getPlayerRepository().findTopPlayers(TOP_PLAYERS);
        if (players.isEmpty()) {
            context.getOut().println("Még nincs mentett győzelem.");
            return;
        }
        context.getOut().println("Ranglista:");
        int rank = 1;
        for (PlayerStats player : players) {
            context.getOut().println(String.format("  %2d. %-20s %d győzelem", rank, player.name(), player.wins()));
            rank++;
        }
    }
}
