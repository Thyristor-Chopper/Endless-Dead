@echo off

del /q src_packed.txt >nul 2>&1

for /r %%i in (*.kt *.java *.gradle *.gradle.kts *.cmd *.sh *.bat proguard*.pro *.gitmodules *.gitignore *.md *.txt *.bak *.xml gradle.properties* gradle-wrapper.properties*) do (
	if /i not "%%~nxi"=="gradlew.bat" (
		if /i not "%%~nxi"=="src_packed.txt" (
			echo %%i | find /i "\build\" > nul || (
				echo Packing: %%i
				echo ---- file: %%i ---->>src_packed.txt
				echo(>>src_packed.txt
				type "%%i">>src_packed.txt
				echo(>>src_packed.txt
				echo(>>src_packed.txt
				echo(>>src_packed.txt
			)
		)
	)
)

for /r %%i in (*.bmp *.dib *.rle *.pcx *.jpg *.tif *.gif *.tga *.png) do (
	echo %%i | find /i "\build\" > nul || (
		echo Packing: %%i
		echo ---- file: %%i ---->>src_packed.txt
		echo(>>src_packed.txt
		echo [binary file - %%~zi bytes]>>src_packed.txt
		echo(>>src_packed.txt
		xxd -l 1024 "%%i">>src_packed.txt
		echo(>>src_packed.txt
		echo(>>src_packed.txt
		echo(>>src_packed.txt
	)
)

for /r %%i in (*.wav *.ogg *.mp3) do (
	echo %%i | find /i "\build\" > nul || (
		echo Packing: %%i
		echo ---- file: %%i ---->>src_packed.txt
		echo(>>src_packed.txt
		echo [binary file - %%~zi bytes]>>src_packed.txt
		echo(>>src_packed.txt
		echo(>>src_packed.txt
		echo(>>src_packed.txt
	)
)

echo Adding commit history...
echo ---- Git commit history ---->>src_packed.txt
echo(>>src_packed.txt
git --no-pager log --reverse --pretty=format:"[%%ad] [%%cn] %%h: %%s" --date=format:"%%Y-%%m-%%d %%H:%%M:%%S">>src_packed.txt
echo(>>src_packed.txt

echo(
echo Saved to src_packed.txt.
pause
