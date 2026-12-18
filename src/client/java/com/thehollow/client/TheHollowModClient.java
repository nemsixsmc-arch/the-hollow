package com.thehollow.client;

import com.thehollow.TheHollowMod;
import net.fabricmc.api.ClientModInitializer;

/**
 * Client-only entrypoint of The Hollow.
 *
 * <p>Only code that needs the rendering side of the game belongs here or below this package:
 * the quest HUD, entity renderers and models, screen effects (shake, blackout, jumpscare).
 */
public class TheHollowModClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		TheHollowMod.LOGGER.info("The Hollow client initialized.");

		// Planned client registration (added stage by stage):
		//   Stage 2: quest HUD overlay
		//   Stage 4/5: entity renderer + model layer
		//   Stage 9: jumpscare / screen effects
	}
}
