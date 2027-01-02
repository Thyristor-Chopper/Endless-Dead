package io.potatogun.endlessdead.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Application.ApplicationType;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputListener as GdxInputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Touchpad;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;

import io.potatogun.endlessdead.EndlessDead;
import io.potatogun.endlessdead.Pools;
import io.potatogun.endlessdead.TitleBar;
import io.potatogun.endlessdead.entity.Bullet;
import io.potatogun.endlessdead.entity.LivingEntity;
import io.potatogun.endlessdead.entity.Player;
import io.potatogun.endlessdead.entity.Trap;
import io.potatogun.endlessdead.entity.isSameTeamWith;
import io.potatogun.endlessdead.entity.manager.getClosestOf;
import io.potatogun.endlessdead.entity.zombie.Zombie;
import io.potatogun.endlessdead.item.Cooldownable;
import io.potatogun.endlessdead.item.Item;
import io.potatogun.endlessdead.item.LimitedUsable;
import io.potatogun.endlessdead.item.Rarity;
import io.potatogun.endlessdead.item.Shootable;
import io.potatogun.endlessdead.item.Usable;
import io.potatogun.endlessdead.util.loadTexture;
import io.potatogun.endlessdead.world.SpecialWorld;
import io.potatogun.gdxhelper.InputListeners;
import io.potatogun.gdxhelper.Window;
import io.potatogun.gdxhelper.entity.isIn;
import io.potatogun.gdxhelper.entity.manager.countOf;
import io.potatogun.gdxhelper.screen.SubtitlesDrawable;
import io.potatogun.gdxhelper.screen.WorldProjector;
import io.potatogun.gdxhelper.timer.RepeatingTimer;
import io.potatogun.gdxhelper.timer.Timer;
import io.potatogun.gdxhelper.timer.TimerManager;
import io.potatogun.gdxhelper.util.Input;
import io.potatogun.gdxhelper.util.isMobile as isMobilePlatform;
import io.potatogun.gdxhelper.util.parseSeconds;
import io.potatogun.gdxhelper.util.rgb;
import io.potatogun.gdxhelper.widget.Button;
import io.potatogun.gdxhelper.widget.ProgressBar;
import io.potatogun.gdxhelper.widget.Widget;
import io.potatogun.gdxhelper.world.World;

import java.util.function.BooleanSupplier;

import kotlin.math.round;

/**
 * 게임 목적에 맞게 HUD와 체력 정보, 총 정보 등을 표시해주는 월드 뷰어.
 *   이쪽에는 우리 게임의 목적에 맞게 HP 미터기, 일시 정지 처리, 게임 오버 화면 등이 모두 구현되어 있다.
 */
class ZombieWorldProjector : WorldProjector(font = EndlessDead.instance.resources.font), SubtitlesDrawable {
	private val game = EndlessDead.instance;
	private val noWorldOverlay = rgb(64, 64, 64);  // 원래보다 많이 어둡게
	private val frozenOverlay = rgb(0, 0, 0, 0.5f);
	private val solidColor: Texture;
	// 제목 표시줄에 표시할 정보의 인덱스
	private var currentTitleInfo = 0;
	// 로드된 월드가 없을 때 보일 placeholder 배경
	private val lzStillCut = lazy(LazyThreadSafetyMode.NONE) { loadTexture("title/still_cut.bmp") };
	// 타이머
	private val timers = TimerManager();
	// 자막 관련 필드들.
	private var subtitlesTimer: Timer? = null;
	override val subtitlesDuration = 3f;
	override val subtitlesColor = Color.WHITE;
	private var currentSubtitlesMessage: CharSequence = "";
	private var currentSubtitlesColor = subtitlesColor;
	@get:JvmName("isSubtitlesVisible") private val subtitlesVisible: Boolean
		inline get() = (subtitlesTimer != null);
	private var attackTarget: LivingEntity? = null;  // 매 업데이트 시 개체가 죽으면 초기화되므로 굳이 WeakReference 쓸 필요 없음
	private val enemyBarColor = rgb(205, 46, 46);
	private val friendBarColor = rgb(132, 208, 132);
	private val playerNameColor = rgb(156, 213, 155);
	private val enemyNameColor = rgb(247, 215, 215);
	private val friendNameColor = rgb(215, 247, 215);
	private val scoreColor = rgb(255, 255, 255, 0.8f);
	private val gunCooldownBarX = Widget.DimensionSupplier { Window.width - 215f };
	private val infiniteGunCooldownBarX = Widget.DimensionSupplier { Window.width - 75f };
	// 단추들
	private val resumeButton: Button;
	private val replayButton: Button;
	private val titleButton: Button;
	private val quitButton: Button;
	private val reviveButton: Button;
	// 미터기들
	private val hpIndicator: ProgressBar;
	private val targetIndicator: ProgressBar;
	private val ammoIndicator: ProgressBar;
	private val cooldownIndicator: ProgressBar;
	// 화면접촉식 장치용 인터페이스
	private val isMobile = isMobilePlatform;
	/**
	 * 조이스틱 객체를 가져온다. 모바일에서만 있다.
	 *
	 * 자바에서는 getJoystick()로 가져온다.
	 */
	val joystick: Touchpad?;
	private var joystickPointer = -1;
	val shootJoystick: Touchpad?;
	private var shootJoystickPointer = -1;
	private val previousItemButton: Button;
	private val nextItemButton: Button;
	private val openContainerButton: Button?;
	private val useButton: Button?;
	private val instantGame = java.lang.Boolean.getBoolean("zombie.instantGame");

	init {
		// 단색용 텍스처 생성
		Pixmap(1, 1, Pixmap.Format.RGBA8888).run {
			setColor(Color.WHITE);
			fill();
			solidColor = Texture(this);
			dispose();
		};

		val resources = game.resources;

		// 미터기 추가
		hpIndicator = ProgressBar({ 9f }, { Window.height - 38f }, { 180f }, skin = resources.smoothProgressBar, color = rgb(73, 186, 73)).also { addWidget(it) };
		targetIndicator = ProgressBar({ 210f }, { Window.height - 38f }, { 180f }, skin = resources.smoothProgressBar, color = enemyBarColor).apply { hide() }.also { addWidget(it) };
		ammoIndicator = ProgressBar({ Window.width - 145f }, { 10f }, { 130f }, skin = resources.chunkedProgressBar, color = rgb(15, 116, 240), style = ProgressBar.Style.CHUNKED).apply { hide() }.also { addWidget(it) };
		cooldownIndicator = ProgressBar(gunCooldownBarX, { 10f }, { 60f }, skin = resources.smoothProgressBar, color = Color.SCARLET).apply { hide() }.also { addWidget(it) };

		// 일시 중지 및 게임 오버 단추
		resumeButton = Button({ Window.width * 0.5f - 195f }, { 120f }, { 120f }, caption = "Resume", skin = resources.primaryButton) {
			game.gameManager.resume();
		}.apply { hide() }.also { addOverlayWidget(it) };
		replayButton = Button({ Window.width * 0.5f - 195f }, { 120f }, { 120f }, caption = "Replay", skin = resources.primaryButton, onClick = this::replay).apply { hide() }.also { addOverlayWidget(it) };
		titleButton = Button({ Window.width * 0.5f - 60f }, { 120f }, { 120f }, caption = "Back to title", skin = resources.button) {
			disposeParentWorld();
			unloadWorld(dispose = true);
			clearSubtitles();
			game.gameManager.standBy();
		}.apply { hide() }.also { addOverlayWidget(it) };
		quitButton = Button({ Window.width * 0.5f + 75f }, { 120f }, { 120f }, caption = "Quit", skin = resources.button) {
			disposeParentWorld();
			unloadWorld(dispose = true);
			Gdx.app.exit();
		}.apply { hide() }.also { addOverlayWidget(it) };
		reviveButton = Button({ Window.width * 0.5f - 60f }, { 80f }, { 120f }, caption = "Revive", skin = resources.button) {
			game.gameManager.revive();
		}.apply {
			hide();
		}.also { addOverlayWidget(it) };

		if(instantGame) {
			replayButton.disable();
			titleButton.disable();
		}

		// 제목 표시줄 정보 전환
		timers.register(RepeatingTimer(3f, { (game.gameManager.isPlaying || game.gameManager.isPaused) && isProjecting }) {
			currentTitleInfo++;
			if(currentTitleInfo >= TitleInfoType.size)
				currentTitleInfo = 0;
			updateTitleBarInfo();
		});

		// 오버레이 단추 표시 또는 숨기기
		game.gameManager.attachStateObserver {
			when {
				game.gameManager.isPlaying -> {
					replayButton.hide();
					reviveButton.hide();
					resumeButton.hide();
					titleButton.hide();
					quitButton.hide();
				}
				game.gameManager.isPaused -> {
					replayButton.hide();
					reviveButton.hide();
					resumeButton.show();
					titleButton.show();
					quitButton.show();
				}
				game.gameManager.isGameOver -> {
					TitleBar.stats = null;

					replayButton.show();
					game.player?.let { player ->
						if(!player.hasRevived && player.scoreManager.score >= 5000)
							reviveButton.show();
						else
							reviveButton.hide();
					} ?: run { reviveButton.hide() };
					resumeButton.hide();
					titleButton.show();
					quitButton.show();
				}
			}
		};

		val itemSwitcherCondition = BooleanSupplier { val player = game.player; game.gameManager.isPlaying && player != null && !player.inventory.isEmpty };
		previousItemButton = Button(8f, 2f, 28f, 28f, caption = "<", skin = resources.button) {
			game.player?.selectPreviousItem();
		}.apply {
			setVisibleCondition(itemSwitcherCondition);
		}.also { addWidget(it) };
		nextItemButton = Button(8f + 28f + 8f, 2f, 28f, 28f, caption = ">", skin = resources.button) {
			game.player?.selectNextItem();
		}.apply {
			setVisibleCondition(itemSwitcherCondition);
		}.also { addWidget(it) };

		if(isMobile || java.lang.Boolean.getBoolean("zombie.forceTouchControls")) {
			joystick = Touchpad(0f, Touchpad.TouchpadStyle().apply {
				background = TextureRegionDrawable(resources.textures.getShared("joystick_background"));
				knob = TextureRegionDrawable(resources.textures.getShared("joystick_knob"));
			});
			shootJoystick = Touchpad(0f, Touchpad.TouchpadStyle().apply {
				background = TextureRegionDrawable(resources.textures.getShared("joystick_background"));
				knob = TextureRegionDrawable(resources.textures.getShared("joystick_knob_secondary"));
			});
			setJoystickBounds();

			openContainerButton = Button(8f, 72f, 72f, 32f, caption = "Open", skin = resources.button) {
				game.player?.interactContainer();
			}.apply {
				setVisibleCondition { game.gameManager.isPlaying };
			}.also { addWidget(it) };
			useButton = Button(8f, 136f, 72f, 32f, caption = "Use", skin = resources.primaryButton) {
				game.player?.let { player ->
					player.selectedItem?.let { player.useItem(it) };
				};
			}.apply {
				setVisibleCondition { val selectedItem = game.player?.selectedItem; game.gameManager.isPlaying && selectedItem is Usable && selectedItem !is Shootable };
			}.also { addWidget(it) };
		} else {
			joystick = null;
			shootJoystick = null;

			openContainerButton = null;
			useButton = null;
		}
	}

	private fun disposeParentWorld() {
		projectingWorld?.let { world ->
			if(world !is SpecialWorld) return@let;
			val mainWorld = world.mainWorld;
			if(mainWorld != null)
				game.taskQueue.post(mainWorld, WorldProjector.safeDisposeWorld);
		};
	}

	override fun loadWorld(world: World, disposePrevious: Boolean) {
		super.loadWorld(world, disposePrevious);
		updateTitleBarInfo();
	}

	override fun unloadWorld(dispose: Boolean): Boolean {
		val result = super.unloadWorld(dispose);
		updateTitleBarInfo();
		clearSubtitles();
		return result;
	}

	// 창 최소화(아이콘 표시) 시 자동 일시 중지
	override fun pause() {
		if(game.gameManager.isPlaying)
			game.gameManager.pause();
	}

	override fun resize(width: Int, height: Int) {
		super.resize(width, height);
		setJoystickBounds();
	}

	override fun show() {
		Gdx.input.setCatchKey(Input.BACK, true);
	}

	override fun hide() {
		Gdx.input.setCatchKey(Input.BACK, false);
	}

	override fun onKeyDown(code: Int): Boolean {
		when(code) {
			Input.BACK -> {
				when {
					game.gameManager.isPlaying	-> game.gameManager.pause();
					game.gameManager.isPaused	-> game.gameManager.resume();
					game.gameManager.isGameOver	-> game.gameManager.standBy();
				}
				return true;
			}
		}

		// 확대, 축소
		if(isProjecting && game.gameManager.isPlaying)
			if(Input.isKeyPressed(Input.CTRL))
				when(code) {
					// 확대
					Input.PLUS, Input.EQUALS, Input.NUMPAD_PLUS -> {  // equals는 숫자글쇠가 없는 자판 배려용
						val zoomLevel = this.zoomLevel;
						if(zoomLevel < 2.95f) {
							val newLevel = zoomLevel + 0.1f;
							this.zoomLevel = newLevel;
							drawSubtitles("Zoom level: ${round(newLevel * 10).toInt() * 10}%");
							return true;
						}
					}

					// 축소
					Input.MINUS, Input.NUMPAD_MINUS -> {
						val zoomLevel = this.zoomLevel;
						if(zoomLevel > 0.35f) {
							val newLevel = zoomLevel - 0.1f;
							this.zoomLevel = newLevel;
							drawSubtitles("Zoom level: ${round(newLevel * 10).toInt() * 10}%");
							return true;
						}
					}

					// 초기화
					Input.NUM_0, Input.NUMPAD_0 -> {
						if(this.zoomLevel != 1f) {
							this.zoomLevel = 1f;
							drawSubtitles("Zoom level: 100%");
							return true;
						}
					}
				}

		return false;
	}

	override fun onTouchDrag(x: Int, y: Int, pointer: Int): Boolean {
		var processed = super.onTouchDrag(x, y, pointer);

		val x = x.toFloat();
		val y = y.toFloat();
		if(joystick != null && (joystick.isTouched || isInActorBounds(joystick, x, y)) && pointer == joystickPointer) {
			val joystickHeight = joystick.height;
			(joystick.listeners[0] as GdxInputListener).touchDragged(null, x - joystick.x, joystickHeight - y + (Window.height - joystick.y - joystickHeight), pointer);
			processed = true;
		}
		if(shootJoystick != null && (shootJoystick.isTouched || isInActorBounds(shootJoystick, x, y)) && pointer == shootJoystickPointer) {
			val joystickHeight = shootJoystick.height;
			(shootJoystick.listeners[0] as GdxInputListener).touchDragged(null, x - shootJoystick.x, joystickHeight - y + (Window.height - shootJoystick.y - joystickHeight), pointer);
			processed = true;
		}
		return processed;
	}

	override fun onTouchDown(x: Int, y: Int, pointer: Int, button: Int): Boolean {
		var processed = super.onTouchDown(x, y, pointer, button);

		val x = x.toFloat();
		val y = y.toFloat();
		if(joystick != null && isInActorBounds(joystick, x, y)) {
			val joystickHeight = joystick.height;
			processed = (joystick.listeners[0] as GdxInputListener).touchDown(null, x - joystick.x, joystickHeight - y + (Window.height - joystick.y - joystickHeight), pointer, button) || processed;
			joystickPointer = pointer;
		}
		if(shootJoystick != null && isInActorBounds(shootJoystick, x, y)) {
			val joystickHeight = shootJoystick.height;
			processed = (shootJoystick.listeners[0] as GdxInputListener).touchDown(null, x - shootJoystick.x, joystickHeight - y + (Window.height - shootJoystick.y - joystickHeight), pointer, button) || processed;
			shootJoystickPointer = pointer;
		}
		return processed;
	}

	override fun onTouchUp(x: Int, y: Int, pointer: Int, button: Int): Boolean {
		var processed = super.onTouchUp(x, y, pointer, button);

		val x = x.toFloat();
		val y = y.toFloat();
		if(joystick != null && pointer == joystickPointer) {
			val joystickHeight = joystick.height;
			(joystick.listeners[0] as GdxInputListener).touchUp(null, x - joystick.x, joystickHeight - y + (Window.height - joystick.y - joystickHeight), pointer, button);
			joystickPointer = -1;
			processed = true;
		}
		if(shootJoystick != null && pointer == shootJoystickPointer) {
			val joystickHeight = shootJoystick.height;
			(shootJoystick.listeners[0] as GdxInputListener).touchUp(null, x - shootJoystick.x, joystickHeight - y + (Window.height - shootJoystick.y - joystickHeight), pointer, button);
			shootJoystickPointer = -1;
			processed = true;
		}
		return processed;
	}

	private inline fun isInActorBounds(actor: Actor, mouseX: Float, mouseY: Float): Boolean {
		if(!actor.isVisible) return false;
		val mouseY = Window.height - mouseY;
		val x = actor.x;
		val y = actor.y;
		return mouseX >= x && mouseX <= x + actor.width && mouseY >= y && mouseY <= y + actor.height;
	}

	private fun setJoystickBounds() {
		if(joystick == null || shootJoystick == null) return;  // 둘 중 하나만 null인 경우는 없음
		val size = Window.height * 0.25f;
		val knobSize = size * 0.421875f;
		val margin = 48f;
		joystick.setBounds(Window.width - size - margin, margin, size, size);
		joystick.style.knob.let {
			it.minWidth = knobSize;
			it.minHeight = knobSize;
		};
		joystick.setDeadzone(size * 0.5f * 0.2f);
		val shootMargin = 40f;
		shootJoystick.setBounds(margin + shootMargin, margin, size, size);
		shootJoystick.style.knob.let {
			it.minWidth = knobSize;
			it.minHeight = knobSize;
		};
		shootJoystick.setDeadzone(size * 0.5f * 0.5f);
	}

	override fun update(delta: Float) {
		timers.update(delta);

		when {
			game.gameManager.isPlaying	-> updatePlaying(delta);
			game.gameManager.isPaused	-> updatePaused();
			game.gameManager.isGameOver	-> updateGameOver();
		}
	}

	/**
	 * 게임 진행 중 상태에서 매 프레임 처리 — 카메라 이동, 객체 갱신, 충돌 체크
	 *
	 * @param delta 직전 프레임과의 간격 (초)
	 */
	private inline fun updatePlaying(delta: Float) {  // update에서만 한 번 쓰이기 때문에 inline이다.
		super.update(delta);

		shootJoystick?.setVisible(game.player?.selectedItem is Shootable);

		val player = game.player;
		val world = player?.world;
		if(world != null && isProjecting(world))
			attackTarget = player.lastAttackVictim?.takeIf { isValidAttackTarget(it, player) } ?: run { world.entities.getClosestOf<LivingEntity>(player, 456f) { isValidAttackTarget(it, player) } };

		// 미터기 정보 갱신
		updateProgressBars();

		// 일시 정지
		detectPauseKey();
	}

	/**
	 * 창 제목에 정보를 표시한다.
	 */
	private fun updateTitleBarInfo() {
		val world: World? = projectingWorld;
		val player = game.player;
		if(world == null || player == null || !player.isIn(world)) {
			TitleBar.stats = null;
			return;
		}

		val currentTitleType = TitleInfoType.byIndex(currentTitleInfo);
		if(currentTitleType == TitleInfoType.OPENED) {
			val string = Pools.string.obtain();
			string.append("Opened chests: ");
			string.append(player.statistics.openedContainerCount);
			TitleBar.stats = string;
			Pools.string.free(string);
		} else if(currentTitleType == TitleInfoType.KILLED) {
			val string = Pools.string.obtain();
			string.append("Killed zombies: ");
			string.append(player.statistics.killedZombieCount);
			TitleBar.stats = string;
			Pools.string.free(string);
		} else if(currentTitleType == TitleInfoType.FIRED) {
			val string = Pools.string.obtain();
			string.append("Fired: ");
			string.append(player.statistics.fireCount);
			TitleBar.stats = string;
			Pools.string.free(string);
		} else if(currentTitleType == TitleInfoType.SURVIVED) {
			val string = Pools.string.obtain();
			string.append("Survived duration: ");
			parseSeconds(player.statistics.survivedDuration, "m", "s", output = string, append = true);
			TitleBar.stats = string;
			Pools.string.free(string);
		} else if(currentTitleType == TitleInfoType.DAMAGE) {
			val string = Pools.string.obtain();
			string.append("Total damage: ");
			string.append(player.statistics.totalDamage);
			TitleBar.stats = string;
			Pools.string.free(string);
		} else if(currentTitleType == TitleInfoType.ZOMBIES) {
			val string = Pools.string.obtain();
			string.append("Current zombies: ");
			string.append(world.entities.countOf<Zombie>());
			TitleBar.stats = string;
			Pools.string.free(string);
		} else {
			TitleBar.stats = null;
		}
	}

	/**
	 * 미터기 정보를 갱신한다.
	 */
	private inline fun updateProgressBars() {  // updatePlaying에서만 한 번 쓰이기 때문에 inline이다.
		if(projectingWorld == null) {
			hpIndicator.hide();
			targetIndicator.hide();
			ammoIndicator.hide();
			cooldownIndicator.hide();
			return;
		}

		val player = game.player;
		if(player != null) {
			// 체력 미터기 처리
			hpIndicator.apply {
				value = player.health.toFloat() / player.maxHealth;
				show();
			};

			targetIndicator.apply {
				val target = attackTarget;
				if(target != null) {
					color = if(target.isSameTeamWith(player)) friendBarColor else enemyBarColor;
					value = target.health.toFloat() / target.maxHealth;
					show();
				} else {
					hide();
				}
			};

			// 총 관련 미터기 처리
			val holding: Item? = player.selectedItem;
			if(holding is LimitedUsable) {
				val remaining = holding.remainingUses;
				val maxUses = holding.maxUses;
				// 총의 ammo를 미터기로 표시
				ammoIndicator.apply {
					if(maxUses > 0) {
						value = remaining.toFloat() / holding.maxUses;
						show();
					} else {
						hide();
					}
				};
			} else {
				ammoIndicator.hide();
			}

			if(holding is Cooldownable) {
				// 총의 공격 쿨타임 표시
				if(holding.interval > 0.2f) {
					val cooldown = holding.remainingCooldown;
					val interval = holding.interval;
					if(interval > 0f && cooldown > 0f)
						cooldownIndicator.apply {
							value = cooldown / interval;
							if(holding is LimitedUsable && holding.maxUses > 0)
								cooldownIndicator.setX(gunCooldownBarX);
							else
								cooldownIndicator.setX(infiniteGunCooldownBarX);
							show();
						};
					else
						cooldownIndicator.hide();
				} else {
					cooldownIndicator.hide();
				}
			} else {
				cooldownIndicator.hide();
			}
		} else {
			hpIndicator.hide();
			targetIndicator.hide();
			ammoIndicator.hide();
			cooldownIndicator.hide();
		}
	}

	private inline fun isValidAttackTarget(target: LivingEntity?, player: Player) = target != null && !target.isInvincible && target !is Bullet && target !is Trap && target.isAlive && target.distanceTo(player) <= 456f;

	/**
	 * 일시 정지 상태에서 매 프레임 로직
	 *
	 * 객체 업데이트(super.update)를 호출하지 않음.
	 *   세상이 그대로 멈춰있는 상태가 됨.
	 */
	private inline fun updatePaused() {  // update에서만 한 번 쓰이기 때문에 inline이다.
		// 일시 정지 키 누름 감지
		detectPauseKey();
	}

	/**
	 * 게임 오버 상태에서 매 프레임 처리
	 */
	private inline fun updateGameOver() {  // update에서만 한 번 쓰이기 때문에 inline이다.
		// ESC 키가 '막 눌린 순간' 앱 종료.
		//   isKeyJustPressed로 한 이유: 누르고 있는 동안 매 프레임 exit이 호출되지 않게.
		if(Input.isKeyJustPressed(Input.ESCAPE))
			Gdx.app.exit();

		// R 키나 사이띄개를 누르면 다시 시작
		if(!instantGame)
			if(Input.isKeyJustPressed(Input.R) || Input.isKeyJustPressed(Input.SPACE))
				replay();
	}

	/**
	 * <Esc>나 P 글쇠가 눌렸을 때를 감지해서 일시 정지하거나 계속한다.
	 */
	private fun detectPauseKey() {
		// P키를 누르면 일시 정지 <-> 게임 진행 중 상태 토글!
		val resumeKeyPressed = Input.isKeyJustPressed(Input.SPACE);
		if(Input.isKeyJustPressed(Input.P) || Input.isKeyJustPressed(Input.ESCAPE) || resumeKeyPressed) {
			if(game.gameManager.isPlaying && !resumeKeyPressed)
				game.gameManager.pause();
			else if(game.gameManager.isPaused)
				game.gameManager.resume();
		}
	}

	// updateGameOver에서는 직접 대입되라고 인라인이고 replayButton 콜백에서는 일반 함수
	private inline fun replay() {
		clearSubtitles();
		disposeParentWorld();
		game.gameManager.newGame();
	}

	/**
	 * 일시 정지 시나 게임 오버 시 메시지와 컨트롤 표시
	 */
	override fun drawOverlay() {
		// 일시 정지 시 어둡게 변경
		if(!game.gameManager.isPlaying)
			drawFrozenOverlay();

		// ── 상태별로 그리는 것이 다름 ──
		when {
			// 플레이 중에는 추가로 그릴 것 없음
			game.gameManager.isPaused	-> drawPausedMessage();  // 일시정지 화면 그리기
			game.gameManager.isGameOver	-> drawGameOverMessage();
		}
	}

	/**
	 * 화면에 어두운 오버레이(주로 모달용)를 만든다.
	 */
	private inline fun drawFrozenOverlay() {  // render에서만 한 번 쓰이기 때문에 inline이다.
		batch.color = frozenOverlay;
		batch.draw(solidColor, 0f, 0f, Window.width, Window.height);
		batch.color = Color.WHITE;
	}

	/**
	 * 일시 정지 시 띄우는 메시지를 그린다.
	 */
	private inline fun drawPausedMessage() {  // render에서만 한 번 쓰이기 때문에 inline이다.
		drawText(
			text = "PAUSED",
			x = 0f,
			y = Window.height * 0.5f + 20f,
			color = Color.YELLOW,
			scale = 2.0f,
			width = Window.width,
			align = Align.center
		);

		if(!isMobile)
			drawText(
				text = "Press <P> or <Esc> or <Space> to resume",
				x = 0f,
				y = Window.height * 0.5f - 20f,
				color = Color.WHITE,
				scale = 1.0f,
				width = Window.width,
				align = Align.center
			);
	}

	/**
	 * 게임 오버 시 화면 중앙에 띄우는 안내 메시지를 그린다.
	 */
	private inline fun drawGameOverMessage() {  // render에서만 한 번 쓰이기 때문에 inline이다.
		val topOffset = if(isMobile) 110f else 0f;

		drawText(
			text = "YOU DIED!",
			x = 0f,
			y = Window.height * 0.5f + 40f + topOffset,
			color = Color.RED,
			scale = 2.0f,
			width = Window.width,
			align = Align.center
		);

		if(!isMobile)
			drawText(
				text = if(instantGame) "Press <Esc> to quit" else "Press <Esc> to quit or press <R> or <Space> to replay",
				x = 0f,
				y = Window.height * 0.5f + 10f,
				color = Color.WHITE,
				scale = 1.0f,
				width = Window.width,
				align = Align.center
			);

		// 통계
		val player = game.player;
		if(player != null) {
			val string = Pools.string.obtain();

			string.append("Opened containers: ");
			string.append(player.statistics.openedContainerCount);
			string.append("\nKilled zombies: ");
			string.append(player.statistics.killedZombieCount);
			string.append("\nFired: ");
			string.append(player.statistics.fireCount);
			string.append("\nSurvived duration: ");
			parseSeconds(player.statistics.survivedDuration, "m", "s", output = string, append = true);
			string.append("\nTotal damage: ");
			string.append(player.statistics.totalDamage);
			string.append("\nFinal score: ");
			string.append(player.scoreManager.score);
			drawText(
				text = string,
				x = Window.width * 0.5f - 70f,
				y = Window.height * 0.5f - 20f + topOffset,
				color = Color.LIGHT_GRAY,
				scale = 1.0f
			);

			Pools.string.free(string);
		}
	}

	// 로딩된 월드가 없을 때 placeholder 배경
	override fun drawBackground() {
		if(projectingWorld != null) return;

		// 표시할 월드가 없을 때 보일 placeholder (일반적으로 볼 일은 없다.)
		batch.color = noWorldOverlay;
		batch.draw(lzStillCut.value, 0f, 0f, Window.width, Window.height);
		batch.color = Color.WHITE;
	}

	override fun drawContents() {
		// 월드 및 자막 그리기
		super.drawContents();

		if(game.gameManager.isPlaying) {
			joystick?.draw(batch, 1f);
			if(shootJoystick != null && shootJoystick.isVisible)
				shootJoystick.draw(batch, 1f);
		}

		// 자막이 있으면 표시
		if(subtitlesVisible)
			drawText(
				text = currentSubtitlesMessage,
				x = 0f,
				y = 20f,
				color = currentSubtitlesColor,
				scale = 1.0f,
				width = Window.width,
				align = Align.center
			);

		// ── 항상 보이는 UI ──
		drawHud();
	}

	override fun drawSubtitles(message: CharSequence, duration: Float, color: Color) {
		subtitlesTimer?.let {
			timers.unregister(it);
			subtitlesTimer = null;
		};
		currentSubtitlesMessage = message;
		currentSubtitlesColor = color;
		subtitlesTimer = Timer(duration, { EndlessDead.instance.gameManager.isPlaying }) {
			currentSubtitlesMessage = "";
			currentSubtitlesColor = Color.WHITE;  // 초깃값으로 복원하여 메모리를 점유하지 않게 함
			subtitlesTimer = null;
		}.also { timers.register(it) };
	}

	private fun clearSubtitles() {
		subtitlesTimer?.let {
			timers.unregister(it);
			subtitlesTimer = null;
		};
	}

	/**
	 * 항상 화면에 표시되는 정보 — HP 표시와 월드 중앙 표지를 그린다.
	 */
	private inline fun drawHud() {  // drawContents에서만 한 번 쓰이기 때문에 inline이다.
		if(!isProjecting) return;
		val player = game.player;
		if(player != null) {
			val string = Pools.string.obtain();

			// 1) UI 텍스트 (화면 고정) — 좌측 상단 HP 표시.
			//    카메라가 움직여도 항상 이 위치에 있다.
			string.append(player.name);
			string.append("  [ ");
			string.append(player.health);
			string.append(" ]");
			drawText(
				text = string,
				x = 10f,
				y = Window.height - 8f,   // 화면 y 축은 위로 증가 → 맨 위가 screenHeight
				color = playerNameColor,
				scale = 1.0f
			);
			string.clear();

			// 현재 플레이어가 들고 있는 아이템
			player.selectedItem?.let {
				val rarity = it.rarity;
				val leftMargin = if(previousItemButton.isVisible) 72f else 0f;
				batch.draw(it.texture, leftMargin + 8f, 4f, Item.sideLength, Item.sideLength);
				string.append(it.name);
				string.append(" [");
				string.append(player.selectedItemIndex + 1);
				string.append('/');
				string.append(player.inventory.size);
				string.append(']');
				drawText(
					text = string,
					x = leftMargin + 40f,
					y = 22f,
					color =
						if(rarity == Rarity.UNCOMMON)
							Color.YELLOW  // 마인크래프트 따라함
						else if(rarity == Rarity.RARE)
							Color.MAGENTA
						else
							Color.WHITE,
					scale = 1f
				);
				string.clear();
			};

			attackTarget?.let {
				string.append(it.name);
				string.append("  [ ");
				string.append(it.health);
				string.append(" ]");
				drawText(
					text = string,
					x = 211f,
					y = Window.height - 8f,
					color = if(player.isSameTeamWith(it)) friendNameColor else enemyNameColor,
					scale = 1.0f
				);
				string.clear();
			};

			// 점수
			string.append("Score: ");
			string.append(player.scoreManager.score);
			drawText(
				text = string,
				x = Window.width - 130f,
				y = Window.height - 10f,
				color = scoreColor,
				scale = 1.2f,
				width = 120f,
				align = Align.right
			);
			string.clear();

			Pools.string.free(string);
		}
	}

	override fun dispose() {
		super.dispose();
		solidColor.dispose();
		if(lzStillCut.isInitialized())
			lzStillCut.value.dispose();
	}

	/**
	 * 제목 표시줄에 표시할 정보 종류를 담는 열거형
	 */
	private enum class TitleInfoType {
		OPENED,
		KILLED,
		FIRED,
		SURVIVED,
		DAMAGE,
		ZOMBIES;

		companion object {
			@JvmField val cachedEntries = TitleInfoType.entries;
			@JvmField val size = cachedEntries.size;

			@JvmStatic inline fun byIndex(index: Int) = cachedEntries[index];
		}
	}
}
