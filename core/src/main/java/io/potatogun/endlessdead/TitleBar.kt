package io.potatogun.endlessdead;

import io.potatogun.gdxhelper.Window;

/**
 * 제목 표시줄 제어기
 */
object TitleBar {
	/**
	 * 제목 표시줄 제목의 base
	 */
	@get:JvmStatic @set:JvmStatic var base: CharSequence? = null
		set(value) {
			field = value;
			updateTitle();
		};
	/**
	 * 제목 표시줄 제목에 표시할 정보
	 */
	@get:JvmStatic @set:JvmStatic var info: CharSequence? = null
		set(value) {
			field = value;
			updateTitle();
		};
	/**
	 * 제목 표시줄 제목에 표시할 통계
	 */
	@get:JvmStatic @set:JvmStatic var stats: CharSequence? = null
		set(value) {
			field = value;
			updateTitle();
		};

	/**
	 * 제목 표시줄 제목을 갱신한다.
	 */
	private fun updateTitle() {
		val string = Pools.string.obtain();
		base?.let { string.append(it) };
		info?.let { string.append(" - "); string.append(it) };
		stats?.let { string.append(" / "); string.append(it) };
		Window.setTitle(string);
		Pools.string.free(string);
	}
}
