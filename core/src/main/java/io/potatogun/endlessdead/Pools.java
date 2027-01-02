package io.potatogun.endlessdead;

import io.potatogun.endlessdead.item.Item;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.pools.ArrayPool;
import io.potatogun.gdxhelper.pools.MutablePositionPool;
import io.potatogun.gdxhelper.pools.StringPool;

/**
 * 쓰레기 수집을 줄이기 위한 객체 풀이다.
 */
public final class Pools {
	public static final ArrayPool<Entity> entityArray = new ArrayPool<>(128, false, true, io.potatogun.gdxhelper.util.ArraySuppliers.entity);
	public static final ArrayPool<Item> itemArray = new ArrayPool<>(128, true, true, ArraySuppliers.item);
	public static final MutablePositionPool position = new MutablePositionPool();
	public static final StringPool string = new StringPool(128);

	private Pools() {
		throw new UnsupportedOperationException("this class cannot be instantiated");
	}
}
