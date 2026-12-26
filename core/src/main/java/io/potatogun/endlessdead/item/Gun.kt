package io.potatogun.endlessdead.item;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;

import io.potatogun.endlessdead.EndlessDead;
import io.potatogun.endlessdead.Pools;
import io.potatogun.endlessdead.entity.Bullet;
import io.potatogun.endlessdead.entity.LivingEntity;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.position.Position;
import io.potatogun.gdxhelper.screen.drawSubtitles;
import io.potatogun.gdxhelper.util.Updatable;
import io.potatogun.gdxhelper.util.max2;

import java.lang.Math.toRadians;

import kotlin.math.cos;
import kotlin.math.sin;

/**
 * 총 추상 클래스
 *
 * @param id       총 식별자
 * @param name     총 이름
 * @param settings 총 옵션
 * @throws IllegalArgumentException 총 옵션이 잘못된 경우
 */
abstract class Gun(id: String, name: String, settings: Item.Properties) : Item(id, name, settings), Shootable, LimitedUsable, Cooldownable, Updatable, Disposable {
	private val game = EndlessDead.instance;
	/**
	 * 총알 피해량
	 */
	val bulletDamage: Int;
	/**
	 * 총알 속도
	 */
	val bulletSpeed: Float;
	/**
	 * 총알 관통력
	 */
	val bulletPenetration: Int;
	/**
	 * 총알 관통 가능 여부
	 */
	@JvmField val isBulletPenetrable: Boolean;
	/**
	 * 발사 속도 (외부용)
	 */
	override val interval: Float
		get() = fireInterval;
	@JvmField protected val fireInterval: Float;  // X같은 코틀린 property must be initialized, be final, or be abstract
	/**
	 * 남은 쿨타임
	 */
	final override var remainingCooldown = 0f
		private set;
	/**
	 * 최대 총알 개수
	 */
	override val maxUses: Int
		get() = maxBullets;
	@JvmField protected val maxBullets: Int;  // property must be initialized, be final, or be abstract 때문에 중복해서 선언
	/**
	 * 남은 총탄 개수 (외부용 API)
	 */
	override val remainingUses: Int
		get() = bullets;
	/**
	 * 무한 총알 여부
	 */
	@JvmField protected val infiniteBullets: Boolean;
	val isBulletsInfinite: Boolean
		get() = infiniteBullets;
	/**
	 * 총알 지름
	 */
	@JvmField protected val bulletSize: Float;
	/**
	 * 총알 텍스처
	 */
	@JvmField protected val bulletTexture: Texture;
	/**
	 * 현재 쏘기 가능 여부
	 */
	@get:JvmName("canFire")
	val canFire: Boolean
		get() = (fireInterval == 0f || remainingCooldown <= 0f) && (infiniteBullets || bullets > 0);
	/**
	 * 남은 총탄 개수 (내부용)
	 */
	@JvmField protected var bullets = 0;  // 샷건이라는 하위클래스에서도 사용해야할 것 같아 private를 protected로 변경
	/**
	 * 총알 소진 시 자동 파괴 여부
	 */
	@Suppress("INAPPLICABLE_JVM_NAME")
	@get:JvmName("isAutoDestroyable")
	protected open val autoDestroy = true;
	@Suppress("INAPPLICABLE_JVM_NAME")
	@get:JvmName("isContinuousUseAllowed")
	override val allowContinuousUse = true;

	init {
		if(settings !is Properties)
			throw IllegalArgumentException("gun settings is not an instance of Gun.Properties");
		settings.fillDefaults();
		bulletDamage = settings.bulletDamage;
		bulletSpeed = settings.bulletSpeed;
		bulletPenetration = settings.bulletPenetration;
		isBulletPenetrable = settings.isBulletPenetrable;
		fireInterval = settings.fireInterval;
		maxBullets = settings.maxBullets;
		bullets = settings.bullets;
		infiniteBullets = settings.isBulletsInfinite;
		bulletSize = settings.bulletSize;
		bulletTexture = settings.bulletFaceTexture;

		game.updateListeners.register(this) { _, game -> game is EndlessDead && game.gameManager.isPlaying };
	}

	override fun update(delta: Float) {
		if(remainingCooldown > 0f)
			remainingCooldown = max2(remainingCooldown - delta, 0f);
	}

	/**
	 * 총 쏘기
	 *
	 * @param target  총알이 향할 좌표
	 * @param shooter 총알을 쏜 개체
	 * @return 쏜 총알 개수 (실패하면 0)
	 */
	override fun shoot(target: Position, shooter: Entity): Int {
		val world = shooter.world;
		if(world == null) return 0;
		val shooted: Int;
		if(canFire) {
			shooted = createBullets(target, shooter);
			if(fireInterval > 0f)
				remainingCooldown = fireInterval;
			game.resources.sounds.getShared("shoot").play();
		} else {
			if(shooter === game.player && remainingCooldown <= 0f)  // 쿨타임 외 다른 이유로 발사 실패 시
				world.projector?.drawSubtitles("Can't shoot now", color = Color.SALMON);
			shooted = 0;
		}

		// ammo가 다 떨어진 총은 파괴
		if(!infiniteBullets && bullets <= 0 && autoDestroy) {
			if(shooter === game.player) {
				world.projector?.drawSubtitles("$name destroyed; no more bullets left", color = Color.SALMON);
				game.resources.sounds.getShared("destroy").play();
			}
			destroy();
		}

		return shooted;
	}

	protected open fun createBullets(target: Position, shooter: Entity): Int {
		val world = shooter.world;
		if(world == null) return 0;
		val bullet = Bullet(world, shooter, target, bulletSpeed, bulletDamage, isBulletPenetrable, bulletPenetration, bulletSize, bulletTexture);
		world.entities.add(bullet);
		if(!infiniteBullets)
			bullets--;
		return 1;
	}

	/**
	 * 총을 든 개체가 보는 방향으로 총을 쏜다.
	 *
	 * @return 성공 여부
	 */
	override fun use(user: Entity?): Boolean {
		if(user == null) return false;

		// 개체 회전 각도에 맞는 임의의 위치를 생성한다.
		val world = user.world;
		if(world == null) return false;
		val radians = toRadians(user.getRotationAngle() + 90.0);
		val distance = max2(world.width, world.height);  // 그냥 100f 이상 가능한 한 큰 수면 된다.
		val targetX = cos(radians) * distance + user.x;
		val targetY = sin(radians) * distance + user.y;
		val target = Pools.position.obtain(targetX.toFloat(), targetY.toFloat());
		val result = shoot(target, user) > 0;
		Pools.position.free(target);
		return result;
	}

	override fun dispose() {
		game.updateListeners.unregister(this);
	}

	/**
	 * 총 아이템 옵션
	 *
	 * @property bulletDamage 총탄 피해량 (0 이상)
	 * @property bulletSpeed  총탄 속도 (0이면 지뢰처럼 안 움직임, 음수면 역방향으로 발사)
	 * @throws IllegalArgumentException 속성이 잘못된 경우
	 */
	open class Properties(@JvmField val bulletDamage: Int, @JvmField val bulletSpeed: Float) : Item.Properties() {
		@get:JvmSynthetic internal var bulletPenetration = Int.MAX_VALUE
			private set;
		@get:JvmSynthetic internal var isBulletPenetrable = false
			private set;
		@get:JvmSynthetic internal var fireInterval = 0f
			private set;
		@get:JvmSynthetic internal var bullets = 0
			private set;
		@get:JvmSynthetic internal var maxBullets = 0
			private set;
		@get:JvmSynthetic internal var isBulletsInfinite = true
			private set;
		@get:JvmSynthetic internal var bulletSize = 16f
			private set;
		@get:JvmSynthetic internal lateinit var bulletFaceTexture: Texture
			private set;

		init {
			if(bulletDamage < 0) throw IllegalArgumentException("invalid bullet damage");
		}

		/**
		 * 총알 관통력을 지정한다. 자동으로 penetrableBullets도 호출된다.
		 *
		 * @param penetration 총알 관통력
		 * @return 옵션 객체 자신
		 */
		fun bulletPenetration(penetration: Int): Properties {
			if(penetration <= 0) throw IllegalArgumentException("invalid value");
			this.bulletPenetration = penetration;
			this.isBulletPenetrable = true;
			return this;
		}

		/**
		 * 총알이 관통 가능하게 한다.
		 *
		 * @return 옵션 객체 자신
		 */
		fun penetrableBullets(): Properties {
			this.isBulletPenetrable = true;
			return this;
		}

		/**
		 * 발사 속도를 지정한다.
		 *
		 * @param fireInterval 발사 속도
		 * @return 옵션 객체 자신
		 */
		fun fireInterval(fireInterval: Float): Properties {
			if(fireInterval < 0f) throw IllegalArgumentException("invalid value");
			this.fireInterval = fireInterval;
			return this;
		}

		/**
		 * 처음 총알 개수를 지정하고 발사 가능한 총알 수를 제한한다.
		 *
		 * @param bullets 총알 개수
		 * @return 옵션 객체 자신
		 */
		fun bullets(bullets: Int): Properties {
			if(bullets <= 0) throw IllegalArgumentException("invalid value");
			if(bullets > maxBullets) maxBullets = bullets;
			this.bullets = bullets;
			if(maxBullets == 0) maxBullets = bullets;
			isBulletsInfinite = false;
			return this;
		}

		/**
		 * 최대 총알 개수를 지정한다.
		 *
		 * @param bullets 최대 총알 개수
		 * @return 옵션 객체 자신
		 */
		fun maxBullets(bullets: Int): Properties {
			if(bullets <= 0) throw IllegalArgumentException("invalid value");
			this.maxBullets = bullets;
			if(this.bullets == 0) this.bullets = bullets;
			isBulletsInfinite = false;
			return this;
		}

		/**
		 * 총알 크기를 지정한다. 
		 *
		 * @param size 총알 지름
		 * @return 옵션 객체 자신
		 */
		fun bulletSize(size: Float): Properties {
			if(size <= 0) throw IllegalArgumentException("invalid value");
			this.bulletSize = size;
			return this;
		}

		/**
		 * 총알 텍스처를 지정한다.
		 *
		 * @param texture 텍스처
		 * @return 옵션 객체 자신
		 */
		fun bulletTexture(texture: Texture): Properties {
			bulletFaceTexture = texture;
			return this;
		}

		override fun fillDefaults() {
			super.fillDefaults();
			if(!::bulletFaceTexture.isInitialized)
				bulletFaceTexture = EndlessDead.instance.resources.textures.getShared("bullet");
		}
	}
}
