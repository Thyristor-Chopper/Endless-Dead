package io.potatogun.endlessdead.entity;

/**
 * 자신의 몸 자체가 공격수단인 개체
 *
 * PenetratorDamageable의 상위호환이다
 */
interface BodyDamageable {
	/**
	 * 다른 개체에 닿았을 때 몸 대미지
	 */
	val bodyDamage: Int;
}
