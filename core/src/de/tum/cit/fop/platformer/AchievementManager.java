package de.tum.cit.fop.platformer;

import com.badlogic.gdx.utils.Json;
import java.util.ArrayDeque;
import java.util.HashSet;
import static de.tum.cit.fop.platformer.UiCanvas.*;

/** Matches event-driven goals and queues a short notice for each new unlock. */
final class AchievementManager {
    /** One externally configured goal with an optional permanent reward condition. */
    static final class Goal {
        String id, title, goal;
        GameEvent event;
        Reward reward;
    }

    private final CampaignProgress progress;
    private final ArrayDeque<String> queue = new ArrayDeque<>();
    private float remaining;
    Goal[] goals = {};
    String warning = "";

    /** Loads the bundled definitions, including previously earned legacy collectibles. */
    AchievementManager(CampaignProgress progress) {
        this.progress = progress;
        try {
            Json json = new Json();
            json.setTypeName(null);
            var definitions = json.fromJson(Goal[].class, GameAssets.resolveAsset("achievements.json"));
            var ids = new HashSet<String>();
            for (Goal g : definitions) {
                if (g.event == null || g.id == null || !ids.add(g.id) || g.goal == null || g.title == null)
                    throw new IllegalArgumentException();
            }
            goals = definitions;
            onEvent(GameEvent.POWER_UP);
        } catch (RuntimeException error) {
            warning = "Achievements unavailable. Check achievements.json.";
        }
    }

    /** Records each matching achievement once, even across restarts. */
    void onEvent(GameEvent event) {
        boolean changed = false;
        for (Goal g : goals) {
            if (g.event == event && (g.reward == null || progress.rewards.contains(g.reward))
                    && progress.unlocked.add(g.id)) {
                queue.add(g.title);
                changed = true;
            }
        }
        if (changed && event != GameEvent.LEVEL_COMPLETED) progress.save();
    }

    /** Keeps achievement banners inside a reserved HUD slot while playing. */
    String toast(float delta) {
        if (queue.isEmpty()) return "";
        if (remaining <= 0) remaining = 2;
        String text = "Unlocked   /   " + queue.peek();
        remaining -= delta;
        if (remaining <= 0) queue.remove();
        return text;
    }

    /** Shows queued achievements above the result panel. */
    void drawResult(UiCanvas ui, float delta) {
        if (queue.isEmpty()) return;
        float x = ui.width() / 2 - 170;
        float y = ui.height() - 26;
        ui.begin();
        ui.box(x, y - 16, 340, 32, INK);
        ui.box(x, y - 16, 4, 32, GOLD);
        ui.center(toast(delta), x, y, 340, 12, GOLD);
        ui.end();
    }
}
