import proguard.gradle.ProGuardTask

plugins {
	kotlin("jvm")
	id("org.jetbrains.dokka-javadoc")
	id("com.gradleup.shadow") version "8.3.11"  // 자바 8을 지원하는 마지막 버전
	application
}

dependencies {
	implementation(project(":core"))
	implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:1.10.0")  // 1.11.0 이상은 Windows XP에서 OpenAL 초기화 실패
	implementation("com.badlogicgames.gdx:gdx-platform:1.14.2:natives-desktop")

	implementation("org.lwjgl:lwjgl-tinyfd:3.2.3")
	runtimeOnly("org.lwjgl:lwjgl-tinyfd:3.2.3:natives-windows")
	runtimeOnly("org.lwjgl:lwjgl-tinyfd:3.2.3:natives-windows-x86")
	runtimeOnly("org.lwjgl:lwjgl-tinyfd:3.2.3:natives-macos")
	runtimeOnly("org.lwjgl:lwjgl-tinyfd:3.2.3:natives-linux")
	runtimeOnly("org.lwjgl:lwjgl-tinyfd:3.2.3:natives-linux-arm32")
	runtimeOnly("org.lwjgl:lwjgl-tinyfd:3.2.3:natives-linux-arm64")
}

buildscript {
    dependencies {
        classpath("com.guardsquare:proguard-gradle:7.2.2")  // 자바 8을 지원하는 마지막 버전
    }
}

application {
	mainClass.set("io.potatogun.endlessdead.desktop.DesktopLauncher")

	applicationDefaultJvmArgs = listOf("-XX:+IgnoreUnrecognizedVMOptions", "-XstartOnFirstThread", "-XX:CompileCommand=inline,kotlin/jvm/internal/Intrinsics.*")  // desktop:run으로 직접 실행할 때는 프로가드가 적용되지 않으므로 대신 Intrinsics 메쏘드들을 인라인함
}

tasks.shadowJar {
	archiveBaseName.set(rootProject.name)
	archiveClassifier.set("preoptimize")
	archiveVersion.set("")

	mergeServiceFiles()

	manifest {
		attributes["Main-Class"] = application.mainClass.get()
	}
}

// 코틀린 이 미친 컴파일러가 단언 연산자로 내가 null이 아니라고 하는데도 Intrinsics.checkNotNull 호출하고 자빠졌어 끄는 옵션도 없어서 그깟 이거 하나 때문에 프로가드 쓰게 만들어 증말
tasks.register<ProGuardTask>("proguard") {
	dependsOn(tasks.shadowJar)

	injars(tasks.shadowJar.get().archiveFile)
	outjars(layout.buildDirectory.file("libs/${rootProject.name}.jar"))

	val jmodsDir = file("${System.getProperty("java.home")}/jmods")
	if(jmodsDir.exists()) {
		libraryjars(mapOf("jarfilter" to "!**.jar", "filter" to "!module-info.class"), jmodsDir.listFiles { file -> file.extension == "jmod" }?.toList() ?: emptyList<File>())
	} else {
		libraryjars("${System.getProperty("java.home")}/lib/rt.jar")
	}

	configuration(rootProject.file("proguard-intrinsics.pro"))
}
