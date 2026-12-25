@echo off
echo ==============================================
echo  Compilation - Dental Management (School)
echo ==============================================

if not exist bin mkdir bin
if not exist lib mkdir lib

if not exist lib\mysql-connector-j.jar (
    echo [INFO] Telechargement du pilote MySQL JDBC Connector-J...
    powershell -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar' -OutFile 'lib\mysql-connector-j.jar'"
)

echo Compilation des sources Java...
javac -J-Xms32m -J-Xmx256m -J-XX:+UseSerialGC -encoding UTF-8 -cp "lib/*;src" -d bin src\dental\*.java src\dental\model\*.java src\dental\exception\*.java src\dental\util\*.java src\dental\database\*.java src\dental\dao\*.java src\dental\service\*.java src\dental\functional\*.java src\dental\ui\*.java 2> compile_errors.log

if %ERRORLEVEL% equ 0 (
    echo [SUCCES] Compilation reussie dans /bin !
    del compile_errors.log 2>nul
) else (
    echo [ERREUR] Echec de la compilation :
    type compile_errors.log
)
