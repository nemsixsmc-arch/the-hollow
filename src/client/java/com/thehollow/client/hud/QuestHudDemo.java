package com.thehollow.client.hud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/**
 * TEMPORARY test scaffold for Stage 2. It is deleted in Stage 3.
 *
 * <p>Plays the HUD animation by itself every time you join a world so it can be checked
 * without the story system:
 * <pre>
 *   0s   BUILD A HOUSE.   (big in the middle, moves to the corner after 10s)
 *   30s  quest completed  ("QUEST COMPLETE" toast)
 *   35s  SLEEP IN YOUR BED.  (same animation again)
 * </pre>
 * In Stage 3 the server decides which quest is active and sends it to the client, so this
 * class goes away.
 */
public final class QuestHudDemo {

	private static final int COMPLETE_AT_TICKS = 30 * 20;
	private static final int SECOND_QUEST_AT_TICKS = 35 * 20;

	/** Ticks since joining the world, or -1 when not in a world. */
	private static int ticks = -1;

	private QuestHudDemo() {
	}

	public static void register() {
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			ticks = 0;
			QuestHud.clear();
			QuestHud.showQuest("BUILD A HOUSE.", "You need a place to sleep tonight.");
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ticks = -1;
			QuestHud.clear();
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (ticks < 0 || client.level == null) {
				return;
			}
			ticks++;
			if (ticks == COMPLETE_AT_TICKS) {
				QuestHud.completeQuest();
			} else if (ticks == SECOND_QUEST_AT_TICKS) {
				QuestHud.showQuest("SLEEP IN YOUR BED.", "Rest until morning.");
			}
		});
	}
}
