@file:JvmName("EntityUtils")
package io.potatogun.endlessdead.entity;

import io.potatogun.endlessdead.Pools;
import io.potatogun.gdxhelper.collections.invoke;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.pools.use;

import java.util.function.Consumer;

/**
 * 지정한 대상과 같은 팀인지 확인한다.
 *
 * @param entity 비교 대상
 * @return 같은 팀 여부
 */
@JvmName("isSameTeam") inline fun Entity.isSameTeamWith(entity: Entity): Boolean = (this is TeamMember && entity is TeamMember && team != null && entity.team != null && team == entity.team);

/**
 * 주변 개체를 순회하면서 작업을 실행한다. (코틀린 전용)
 *
 * @param maxDistance 최대 거리
 * @param callback    실행할 서브루틴
 */
@JvmSynthetic inline fun Entity.forEachNearby(maxDistance: Float, callback: (Entity) -> Unit) {
	val world = this.world;
	if(world == null) return;
	Pools.entityArray.use { nearbyEntities ->
		world.entities.getNearby(this, maxDistance, nearbyEntities);
		for(i in 0 until nearbyEntities.size) {
			val entity = nearbyEntities(i);
			callback(entity);
		}
	};
}

/**
 * 주변 개체를 순회하면서 작업을 실행한다. (자바 전용)
 *
 * 람다가 인라인되지 못하고 쓸 데 없이 변수 캡처 등이 발생할 수 있으므로 사용을 권장하지 않는다.
 *
 * @param maxDistance 최대 거리
 * @param callback    실행할 서브루틴
 */
@Deprecated(message = "using this function is discouraged due to lambda overhead such as variable capturing", level = DeprecationLevel.WARNING)
@SinceKotlin("9999.9")
fun Entity.forEachNearby(maxDistance: Float, callback: Consumer<Entity>) {
	forEachNearby(maxDistance, callback::accept);
}

/**
 * 월드의 중심으로 순간이동한다.
 */
inline fun Entity.teleportToCenter() {
	val world = this.world;
	if(world == null) return;
	teleport(world.width * 0.5f + 0.1f, world.height * 0.5f + 0.1f);  // 0.1: 렌더링 버그를 막기 위한 미세 오프셋
}
