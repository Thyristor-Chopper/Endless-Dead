package io.potatogun.endlessdead.entity.component;

import io.potatogun.endlessdead.Pools;
import io.potatogun.endlessdead.entity.DroppedItem;
import io.potatogun.endlessdead.entity.InventoryHolder;
import io.potatogun.endlessdead.entity.forEachNearby;
import io.potatogun.endlessdead.item.Item;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.util.max2;

import java.util.function.Predicate;

/**
 * 떨어진 아이템을 주울 수 있는 개체
 *
 * @property entity 사용자
 */
class ItemPickupComponent<InventoryEntity>(private val entity: InventoryEntity) where InventoryEntity : Entity, InventoryEntity : InventoryHolder {
	/**
	 * 주변에 떨어진 아이템 중 조건에 맞는 걸 줍는다.
	 *
	 * @param condition 줍기 조건
	 * @return 성공 여부
	 */
	@JvmOverloads fun pickupNearbyItems(condition: Predicate<Item>? = null): Boolean {
		var pickedUp = false;
		val maxLength = max2(entity.width, entity.height);
		entity.forEachNearby(maxLength + 63f) { e ->
			if(e !is DroppedItem) return@forEachNearby;
			if(!entity.collidesWith(e)) return@forEachNearby;
			if(condition == null || condition.test(e.item))
				if(e.pickup(entity))
					pickedUp = true;
		};
		return pickedUp;
	}

	/**
	 * 지정한 아이템이 주변에 떨어져 있으면 줍는다.
	 *
	 * @return 성공 여부
	 */
	fun pickupItem(item: Item): Boolean {
		val maxLength = max2(entity.width, entity.height);
		entity.forEachNearby(maxLength + 63f) { e ->
			if(e !is DroppedItem) return@forEachNearby;
			if(!entity.collidesWith(e)) return@forEachNearby;
			val droppedItem = e.item;
			if(item === droppedItem)
				return e.pickup(entity);
		};
		return false;
	}
}
