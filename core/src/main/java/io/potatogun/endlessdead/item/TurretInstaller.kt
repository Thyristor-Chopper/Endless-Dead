package io.potatogun.endlessdead.item;

import io.potatogun.endlessdead.EndlessDead;
import io.potatogun.endlessdead.entity.ItemSelectable;
import io.potatogun.endlessdead.entity.Player;
import io.potatogun.endlessdead.entity.TeamMember;
import io.potatogun.endlessdead.entity.turret.FriendlyTurret;
import io.potatogun.endlessdead.entity.turret.HostileTurret;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.screen.drawSubtitles;

/**
 * 좀비 공격 포탑 설치기 아이템
 */
class TurretInstaller : Item("turret_installer", "Turret Installer", Item.Properties().rarity(Rarity.RARE)), Usable {
	private val game = EndlessDead.instance;

	override fun use(user: ItemSelectable): Boolean {
		if(user.selectedItem !== this) return false;
		if(user !is Entity) return false;
		val world = user.world;
		if(world == null) return false;
		world.entities.add(
			if(user is TeamMember && user.team == "friends") FriendlyTurret(world, user.x, user.y)  // 플레이어도 포함
			else HostileTurret(world, user.x, user.y)
		);
		if(user is Player) {
			world.projector?.drawSubtitles("Installed the turret");
			game.resources.sounds.getShared("notify").play();
		}
		destroy();
		return true;
	}
}
