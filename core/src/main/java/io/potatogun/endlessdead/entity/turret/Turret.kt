package io.potatogun.endlessdead.entity.turret;

import com.badlogic.gdx.graphics.Texture;

import io.potatogun.endlessdead.entity.InventoryHolder;
import io.potatogun.endlessdead.entity.InventoryItemSelector;
import io.potatogun.endlessdead.entity.ItemSelectable;
import io.potatogun.endlessdead.entity.LivingEntity;
import io.potatogun.endlessdead.entity.PenetratorDamageable;
import io.potatogun.endlessdead.entity.Targetable;
import io.potatogun.endlessdead.entity.ai.RotateToTarget;
import io.potatogun.endlessdead.entity.ai.ShootTarget;
import io.potatogun.endlessdead.inventory.SingleItemInventory;
import io.potatogun.endlessdead.item.Item;
import io.potatogun.endlessdead.item.Shootable;
import io.potatogun.gdxhelper.world.World;

import java.lang.Math.toDegrees;

import kotlin.math.atan2;
import kotlin.random.Random;

/**
 * 포탑 - 자동 총알 발사 기계
 */
abstract class Turret private constructor(world: World, name: String, x: Float, y: Float, width: Float, height: Float, gun: Item?, health: Int, isPermanent: Boolean, texture: Texture, final override val inventory: SingleItemInventory) : LivingEntity(world, name, x, y, width, height, health, texture), InventoryHolder, ItemSelectable by InventoryItemSelector(inventory), PenetratorDamageable, Targetable {
	private val rotator = RotateToTarget(this);
	private val shooter = ShootTarget(this);
	override val penetrationDamage = (health * 0.005f).toInt();  // 체력의 절반의 100분의 1
	override val damageInvincibilityDuration = 0.05f;
	@Suppress("INAPPLICABLE_JVM_NAME")
	@get:JvmName("canTakeBodyDamage")
	override val canTakeBodyDamage = false;

	/**
	 * 포탑을 생성한다.
	 *
	 * @param world       속한 세계
	 * @param name        개체 표시 이름
	 * @param x           X 좌표
	 * @param y           Y 좌표
	 * @param gun         포탑의 총
	 * @param health      포탑의 체력
	 * @param isPermanent 포탑이 영구적인지의 여부(죽지 못하는지)
	 * @param texture     개체 텍스처
	 */
	@JvmOverloads constructor(world: World, name: String, x: Float, y: Float, width: Float, height: Float, gun: Item?, health: Int, isPermanent: Boolean = false, texture: Texture) : this(world, name, x, y, width, height, gun, health, isPermanent, texture, SingleItemInventory());

	init {
		if(gun != null && gun !is Shootable)
			throw IllegalArgumentException("item is not shootable");

		gun?.let {
			inventory.addItem(it);
			selectItem(it);
		};
		rotate(Random.nextInt(360).toFloat());
		if(isPermanent) isInvincible = true;
	}

	override fun update(delta: Float) {
		super.update(delta);
		rotator.update(delta);
		shooter.update(delta);
	}

	override fun dispose() {
		super<LivingEntity>.dispose();
		super<InventoryHolder>.dispose();
	}
}
