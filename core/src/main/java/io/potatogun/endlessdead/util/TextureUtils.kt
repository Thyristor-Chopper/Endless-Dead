@file:JvmName("TextureUtils")
package io.potatogun.endlessdead.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;

/**
 * 지정한 화일 이름의 텍스처를 가져온다.
 *
 * @param path 화일 이름 또는 경로
 * @return 불러온 텍스처 객체
 */
inline fun loadTexture(path: String): Texture = Texture(Gdx.files.internal("textures/$path"));
