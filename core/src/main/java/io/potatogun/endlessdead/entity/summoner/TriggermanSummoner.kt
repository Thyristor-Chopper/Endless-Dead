package io.potatogun.endlessdead.entity.summoner;

import io.potatogun.endlessdead.EndlessDead;
import io.potatogun.endlessdead.entity.InventoryHolder;
import io.potatogun.endlessdead.entity.KillScorable;
import io.potatogun.endlessdead.entity.Triggerman;
import io.potatogun.endlessdead.entity.component.ItemDropComponent;
import io.potatogun.endlessdead.entity.listener.DamageListener;
import io.potatogun.endlessdead.inventory.LinearInventory;
import io.potatogun.endlessdead.item.TurboStreamliner;
import io.potatogun.endlessdead.item.TurretInstaller;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.entity.isIn;
import io.potatogun.gdxhelper.entity.manager.getClosestOf;
import io.potatogun.gdxhelper.timer.RepeatingTimer;
import io.potatogun.gdxhelper.timer.TimerManager;
import io.potatogun.gdxhelper.world.World;

import java.lang.Math.toRadians;

import kotlin.math.cos;
import kotlin.math.sin;
import kotlin.random.Random;

/**
 * 총잡이를 소환하는 기계. TriggermanSpawner와는 다르게 월드에서 보이는 개체이다.
 *
 * @param world 개체가 속한 세계
 * @param x	 개체의 X 위치
 * @param y	 개체의 Y 위치
 */
class TriggermanSummoner(world: World, x: Float, y: Float) : Summoner(world, "Triggerman Summoner", x, y, 72f, 85f, 8000, EndlessDead.instance.resources.textures.getShared("triggerman_summoner"), interval = 5f), InventoryHolder, DamageListener, KillScorable {
	private val game = EndlessDead.instance;
	override val damageInvincibilityDuration = 0.15f;
	override val inventory = LinearInventory();
	private val dropComponent = ItemDropComponent(this);
	override val isActive: Boolean
		get() {
			val player = game.player;
			return player != null && player.isIn(level);
		};
	override val killScore = 10000;
	@get:JvmName("getID") val id: Int;

	init {
		setOriginOffsetY(-9f);

		// 30초마다 300 피 회복
		timers.register(RepeatingTimer(30f) {
			heal(300);
		});

		// 처치 시 보상
		if(Random.nextInt(2) == 0)  // 50% 확률로 터보 스트림라이너
			inventory.addItem(TurboStreamliner());
		for(i in 1..(Random.nextInt(10) + 1))  // 1~10개의 포탑설치기
			inventory.addItem(TurretInstaller());

		id = ++lastID;
		team = "the_triggerman_army_${id}";
	}

	override fun update(delta: Float) {
		super.update(delta);

		game.player?.let {
			if(isActive)
				rotateTo(it);
		};
	}

	override fun summon() {
		if(Random.nextInt(2) != 0) return;  // 50% 확률로 소환
		val world = level;
		if(world == null) return;

		  // 소환기가 있는 위치에 생성. 소환기 텍스처에 구멍이 있고 거기서 총잡이가 월드로 나온다는 컨셉이다.
		val rad = toRadians(getRotationAngle().toDouble() + 90.0 + Random.nextInt(10).toDouble() - 5.0).toFloat();
		val distance = 52f;
		val triggerman = Triggerman(world, x + distance * cos(rad), y + distance * sin(rad)).apply { team = this@TriggermanSummoner.team };  // 총잡이 월드의 총잡이 서모너의 일반 총잡이와 다르게 이 소환기와 여기서 나온 총잡이끼리 모두 같은 팀이라 근원지가 같은 총잡이끼리 내분 불가능
		world.entities.add(triggerman);
	}

	// 죽으면 보상 떨구기
	override fun onDeath(killer: Entity?) {
		dropComponent.dropAll();
	}

	override fun dispose() {
		super<Summoner>.dispose();
		super<InventoryHolder>.dispose();
	}

	companion object {
		@JvmStatic private var lastID = -1;
	}
}
