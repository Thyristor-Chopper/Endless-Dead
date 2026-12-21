import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode
import org.jetbrains.dokka.gradle.DokkaExtension

plugins {
	kotlin("jvm") version "2.5.0" apply false
	id("org.jetbrains.kotlin.android") version "2.5.0" apply false
	id("org.jetbrains.dokka-javadoc") version "2.2.0" apply false
}

buildscript {
	if(gradle.rootProject.findProject(":android") != null) {
		dependencies {
			classpath("com.android.tools.build:gradle:8.10.0")
		}
	}
}

allprojects {
	if(name == "gdxhelper") {
		return@allprojects
	}

	repositories {
		google()
		mavenCentral()
		gradlePluginPortal()
	}
}

subprojects {
	if(name == "gdxhelper") {
		return@subprojects
	}

	tasks.withType<JavaCompile>().configureEach {
		// package-info.java 한글 깨짐 방지
		options.encoding = "UTF-8"

		// Windows XP 호환성
		sourceCompatibility = "1.8"
		targetCompatibility = "1.8"
	}

	tasks.withType<KotlinCompile>().configureEach {
		compilerOptions {
			// Windows XP 호환성
			jvmTarget.set(JvmTarget.JVM_1_8)
			freeCompilerArgs.add("-Xallow-pre-17-runtime-jdk")

			// 최적화
			//   -Xlambdas=indy: 코틀린 람다 함수를 invoke 메쏘드가 있는 별도 클래스를 만드는 대신 'invoke dynamic'를 사용한다. 디컴파일해서 비교했을 때 '메쏘드명$lambda$순번' static method을 만든다.
			//   -Xstring-concat=indy: 문자열 조합 관련 최적화. 자바 8에서는 적용되지 않지만 일단은 넣어둠.
			//   -Xno-call-assertions: 자바 함수 호출 반환 값에 대해 null 검사를 제거한다. 이 정도는 내가 알아서 한다. (-Xno-param-assertions는 desktop을 제외하고는 안전을 위해 생략)
			//   -Xno-receiver-assertions: 인라인 함수나 확장함수 호출 시 매개변수 null 검사를 제거한다. 어차피 함수 body 내에서 null 검사를 또 수행하며 인라인 함수는 컴파일러가 먼저 잡는다.
			freeCompilerArgs.addAll(listOf("-Xlambdas=indy", "-Xstring-concat=indy", "-Xno-call-assertions", "-Xno-receiver-assertions", "-Xno-source-debug-extension"))

			// NOTHING_TO_INLINE - 어차피 jvm이 자동으로 인라인 하고 뭐 효과가 미미하고 어쩌구 저쩌구 하는데 그건 내가 판단할 일이다. 내가 알아서 로우레벨까지 관리하고 신경 쓴다고.
			// UNCHECKED_CAST - 자바 컴파일러도 입 다물고 조용히 있는데 코틀린만 참 귀찮게 한다니까.
			freeCompilerArgs.addAll(listOf("-Xwarning-level=NOTHING_TO_INLINE:disabled", "-Xwarning-level=UNCHECKED_CAST:disabled"))

			// SinceKotlin 트릭으로 자바 전용 API를 코틀린에서만 숨길 때 나오는 경고 죽이기
			freeCompilerArgs.add("-Xwarning-level=NEWER_VERSION_IN_SINCE_KOTLIN:disabled")

			// 인터페이스 최적화
			//   자바 8 인터페이스의 default void f() { ... }문법을 쓴다. 디컴파일해서 비교하니까 DefaultImpls 내부 클래스를 만드는 것보다
			//   훨씬 깔끔하고 효율적이다. (코틀린 1.x은 -Xjvm-default=all)
			jvmDefault = JvmDefaultMode.NO_COMPATIBILITY
		}
	}

	plugins.withId("org.jetbrains.dokka-javadoc") {
		extensions.configure<DokkaExtension> {
			dokkaSourceSets.configureEach {
				enableJdkDocumentationLink.set(false)
			}

			// 32비트 운영체제에서 2기가 힙 할당으로 실패 방지
			dokkaGeneratorIsolation = ClassLoaderIsolation()
		}
	}
}
