@echo off
rem Quality gate for CineThread: tests + detekt + lint + release in ONE
rem Gradle invocation. Prints a 5-line summary; full log - build\gate.log
rem (gitignored). Usage: tools\gate.cmd  (from cmd / PowerShell, any dir).
setlocal
cd /d "%~dp0.."

call gradlew.bat :app:testDebugUnitTest :app:detekt :app:lintDebug :app:assembleRelease --console=plain > build\gate.log 2>&1
if errorlevel 1 goto fail

python -c "import glob,xml.etree.ElementTree as ET; r=[ET.parse(x).getroot() for x in glob.glob('app/build/test-results/testDebugUnitTest/TEST-*.xml')]; t=sum(int(x.get('tests',0)) for x in r); f=sum(int(x.get('failures',0))+int(x.get('errors',0)) for x in r); print('tests:   OK ({}, {} fail)'.format(t, f))"
echo detekt:  OK
echo lint:    OK
echo release: OK
echo GATE: PASS
exit /b 0

:fail
echo GATE: FAIL (full log: build\gate.log)
findstr /C:"FAILED" build\gate.log
exit /b 1
