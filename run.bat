@echo off
echo ==============================================
echo  Lancement - Dental Management (School)
echo ==============================================

java -Xms32m -Xmx256m -XX:+UseSerialGC -cp "bin;lib/*" dental.Main
