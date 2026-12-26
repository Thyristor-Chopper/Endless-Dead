package io.potatogun.endlessdead.item;

import io.potatogun.endlessdead.EndlessDead;
import io.potatogun.endlessdead.entity.Player;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.screen.drawSubtitles;

/**
 * 속도 물약 - 속도 증가 아이템
 */
class SpeedPotion : Item("speed_potion", "Speed Potion", Item.Properties().rarity(Rarity.UNCOMMON)), Usable {
	private val game = EndlessDead.instance;

	// 포션을 사용하여 속도를 올린다.
	override fun use(user: Entity?): Boolean {
		if(user !is Player) return false;
		user.increaseSpeed(30f, 60f);
		if(user === game.player) {
			user.world?.projector?.drawSubtitles("Speed up!");
			game.resources.sounds.getShared("notify").play();
		}
		destroy();
		return true;
	}
}
