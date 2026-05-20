Option Explicit
Dim oShell, scriptDir, batPath
Set oShell = CreateObject("WScript.Shell")
scriptDir  = Left(WScript.ScriptFullName, InStrRev(WScript.ScriptFullName, "\"))
batPath    = scriptDir & "run.bat"
' 0 = ?n c?a s?, False = kh?ng ch? (ch?y n?n)
oShell.Run "cmd.exe /c """ & batPath & """", 0, False
Set oShell = Nothing
