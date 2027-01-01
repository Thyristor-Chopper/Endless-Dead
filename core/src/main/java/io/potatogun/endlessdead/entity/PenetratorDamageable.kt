package io.potatogun.endlessdead.entity;

/**
 * 관통 방어력이 있는 개체 (관통하는 총알의 체력을 감소시키는 개체)
 */
interface PenetratorDamageable {
	/**
	 * 관통 방어력 (관통할 때 관통자에게 주는 대미지)
	 */
	val penetrationDamage: Int;
}
