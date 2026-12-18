package com.thehollow;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common (server + integrated server) entrypoint of The Hollow.
 *
 * <p>Everything that touches game state lives on the server side and is registered from here:
 * entities, sounds, story progress, quest logic and networking. Client-only code (HUD,
 * renderers, effects) lives in {@code src/client} and starts from
 * {@link com.thehollow.client.TheHollowModClient}.
 *
 * <p>Stage 1 only boots the mod. Each later stage adds one registry class and calls it here.
 */
public class TheHollowMod implements ModInitializer {

	public static final String MOD_ID = "the_hollow";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("The Hollow is awake. Chapter 1: THE FIRST NIGHT");

		// Planned registration order (added stage by stage):
		//   Stage 3: story progress + quest persistence, server networking
		//   Stage 4: ModEntities (THE HOLLOW entity type + attributes)
		//   Stage 5: ModSounds (sound events)
		//   Stage 7: ModItems (mysterious notes, THE UNKNOWN BOOK)
	}
}
