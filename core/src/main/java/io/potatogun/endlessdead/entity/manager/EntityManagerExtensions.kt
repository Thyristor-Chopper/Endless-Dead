@file:JvmName("EntityQueries")
package io.potatogun.endlessdead.entity.manager;

import io.potatogun.endlessdead.Pools;
import io.potatogun.gdxhelper.collections.invoke;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.entity.manager.EntityManager;

/**
 * 지정한 종류와 조건의 개체들 중 지정한 개체로부터 가장 가까운 것을 반환한다. (코틀린 전용)
 *
 * 일반적으로 인라인하는 함수들에 비해 좀 크지만 바이트코드가 커지더라도 람다의 inline의 이득을 볼 수 있다.
 *
 * @param entity      기준 개체
 * @param maxDistance 최대 탐색 거리
 * @param condition   개체의 조건
 * @return 개체 (없으면 null)
 */
@JvmSynthetic inline fun <reified T : Entity> EntityManager.getClosestOf(entity: Entity, maxDistance: Float, crossinline condition: (T) -> Boolean): T? {
	if(entity.world?.entities !== this) return null;
	val view = this.view;
	if(view.isEmpty) return null;
	val entities = Pools.entityArray.obtain(view.size);
	getNearby(entity, maxDistance, entities);
	var closest: T? = null;
	var minDistance = Float.MAX_VALUE;
	for(i in 0 until entities.size) {
		val e = entities(i);
		if(e !== entity && e is T && condition(e)) {
			val distance = e.distanceTo(entity);
			if(distance <= minDistance && distance <= maxDistance) {
				minDistance = distance;
				closest = e;
			}
		}
	}
	Pools.entityArray.free(entities);
	return closest;
}
